package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/**
 * Portal detection and dimension travel.
 * Finds nearest nether/end portal, navigates to it, and enters.
 * Ported from UtilityPortalTraveler.
 */
public final class UsePortalSkill implements Skill {
    private static final int PORTAL_SEARCH_RADIUS = 32;
    private static final int PORTAL_SEARCH_HEIGHT = 16;
    private static final double PORTAL_ENTER_DISTANCE_SQ = 4.0;
    private static final double APPROACH_SPEED = 0.95;
    private static final int NAV_TIMEOUT_TICKS = 600;

    private String targetDimension;
    private BlockPos targetPortalPos;
    private int ticksSinceNavStart;

    public UsePortalSkill(String targetDimension) {
        this.targetDimension = targetDimension == null || targetDimension.isBlank()
            ? "" : targetDimension.toLowerCase(java.util.Locale.ROOT);
    }

    @Override
    public String name() { return "use_portal"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("use_portal")
            .controls(ControlLane.MOVE, ControlLane.HAND)
            .timeoutTicks(600)
            .interruptPolicy(InterruptPolicy.NO_INTERRUPT)
            .preconditions(Precondition.lifecycleReady())
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // Read dimension from context args if available
        if (ctx != null && ctx.args() != null) {
            JsonObject args = ctx.args();
            if (args.has("dimension")) {
                String dim = args.get("dimension").getAsString();
                if (dim != null && !dim.isBlank()) {
                    this.targetDimension = dim.toLowerCase(java.util.Locale.ROOT);
                }
            }
            if (this.targetDimension.isEmpty() && ctx.targetDimension() != null && !ctx.targetDimension().isBlank()) {
                this.targetDimension = ctx.targetDimension().toLowerCase(java.util.Locale.ROOT);
            }
        }
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        String resolvedTarget = this.targetDimension.isEmpty()
            ? resolveTargetDimension(serverWorld) : this.targetDimension;

        // Check if already in target dimension
        String currentDim = serverWorld.getRegistryKey().getValue().getPath();
        if (resolvedTarget.equals(currentDim)) {
            return SkillResult.success("already in " + currentDim);
        }

        // Find portal
        if (this.targetPortalPos == null) {
            this.targetPortalPos = findPortal(companion, serverWorld, resolvedTarget);
            if (this.targetPortalPos == null) {
                return SkillResult.failed(FailureCode.TARGET_GONE, "no portal found for " + resolvedTarget, true);
            }
        }

        // Navigation timeout
        this.ticksSinceNavStart++;
        if (this.ticksSinceNavStart > NAV_TIMEOUT_TICKS) {
            return SkillResult.failed(FailureCode.TIMEOUT, "portal navigation timeout", true);
        }

        // Check distance
        double distSq = companion.getBlockPos().getSquaredDistance(this.targetPortalPos);
        if (distSq > PORTAL_ENTER_DISTANCE_SQ) {
            companion.getNavigation().startMovingTo(
                this.targetPortalPos.getX() + 0.5,
                this.targetPortalPos.getY(),
                this.targetPortalPos.getZ() + 0.5,
                APPROACH_SPEED
            );
            return SkillResult.running("approaching portal, dist=" + (int) Math.sqrt(distSq), Math.max(0.01f, Math.min(0.99f, (float) this.ticksSinceNavStart / (float) NAV_TIMEOUT_TICKS)));
        }

        // Enter portal
        companion.getNavigation().startMovingTo(
            this.targetPortalPos.getX() + 0.5,
            this.targetPortalPos.getY(),
            this.targetPortalPos.getZ() + 0.5,
            APPROACH_SPEED
        );
        companion.swingHand(Hand.MAIN_HAND);
        return SkillResult.success("entering portal to " + resolvedTarget);
    }

    /**
     * Finds the nearest portal block matching the target dimension.
     */
    public static BlockPos findPortal(CompanionEntity companion, ServerWorld world, String dimension) {
        if (companion == null || world == null) return null;
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;

        for (BlockPos pos : BlockPos.iterate(
                center.add(-PORTAL_SEARCH_RADIUS, -PORTAL_SEARCH_HEIGHT, -PORTAL_SEARCH_RADIUS),
                center.add(PORTAL_SEARCH_RADIUS, PORTAL_SEARCH_HEIGHT, PORTAL_SEARCH_RADIUS))) {
            BlockState state = world.getBlockState(pos);
            if (state == null) continue;

            boolean isTarget = false;
            if ("the_nether".equals(dimension) || "overworld".equals(dimension)) {
                isTarget = state.isOf(Blocks.NETHER_PORTAL);
            }
            if ("the_end".equals(dimension)) {
                isTarget = state.isOf(Blocks.END_PORTAL) || state.isOf(Blocks.END_GATEWAY);
            }
            if (isTarget) {
                double dist = center.getSquaredDistance(pos);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = pos.toImmutable();
                }
            }
        }
        return best;
    }

    /**
     * Checks if companion is near any portal block (within 2 blocks).
     */
    public static boolean isNearPortal(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) return false;
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-2, -1, -2), center.add(2, 2, 2))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (state != null && (state.isOf(Blocks.NETHER_PORTAL)
                || state.isOf(Blocks.END_PORTAL) || state.isOf(Blocks.END_GATEWAY))) {
                return true;
            }
        }
        return false;
    }

    private String resolveTargetDimension(ServerWorld world) {
        String current = world.getRegistryKey().getValue().getPath();
        if ("the_nether".equals(current) || "the_end".equals(current)) {
            return "overworld";
        }
        return "the_nether";
    }

    @Override
    public void cancel() {
        this.targetPortalPos = null;
        this.ticksSinceNavStart = 0;
        this.targetDimension = "";
    }
}
