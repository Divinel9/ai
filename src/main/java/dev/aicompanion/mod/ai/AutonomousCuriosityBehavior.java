package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Curiosity-driven exploration behavior.
 * Investigates new structures, examines unusual blocks, reports findings to player.
 */
public final class AutonomousCuriosityBehavior {
    private static final long CHECK_INTERVAL_TICKS = 60L;
    private static final int SCAN_RADIUS = 8;
    private static final int MAX_FINDINGS = 32;
    private static final double INVESTIGATION_SPEED = 0.8D;
    private static final double ARRIVAL_DISTANCE_SQ = 4.0D;

    private final Deque<Finding> findings = new ArrayDeque<>();
    private BlockPos investigationTarget;
    private long lastCheckTick;

    public int tick(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return 0;
            long gameTime = companion.getWorld().getTime();
            if (gameTime - lastCheckTick < CHECK_INTERVAL_TICKS) return 0;
            lastCheckTick = gameTime;

            if (investigationTarget != null) {
                return continueInvestigation(companion);
            }

            BlockPos interesting = scanForInteresting(companion);
            if (interesting != null) {
                investigationTarget = interesting;
                companion.getNavigation().startMovingTo(
                    interesting.getX() + 0.5D, interesting.getY(), interesting.getZ() + 0.5D,
                    INVESTIGATION_SPEED);
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "curiosity:investigating:" + interesting.toShortString());
                return 1;
            }
            return 0;
        } catch (Exception e) {
            return -99;
        }
    }

    public Deque<Finding> getFindings() {
        return findings;
    }

    public BlockPos getInvestigationTarget() {
        return investigationTarget;
    }

    public int reportToPlayer(CompanionEntity companion) {
        try {
            if (companion == null || findings.isEmpty()) return 0;
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return -1;

            Finding latest = findings.peekFirst();
            if (latest != null && !latest.reported) {
                owner.sendMessage(Text.literal("[Companion] Found something: " + latest.description), false);
                latest.reported = true;
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "curiosity:reported:" + latest.description);
                return 1;
            }
            return 0;
        } catch (Exception e) {
            return -99;
        }
    }

    private int continueInvestigation(CompanionEntity companion) {
        if (investigationTarget == null) return 0;
        double distSq = companion.getBlockPos().getSquaredDistance(investigationTarget);
        if (distSq <= ARRIVAL_DISTANCE_SQ) {
            String desc = describeBlock(companion.getWorld(), investigationTarget);
            addFinding(investigationTarget, desc);
            companion.getBehaviorSettings().setLastWorkCycleSummary("curiosity:found:" + desc);
            investigationTarget = null;
            reportToPlayer(companion);
            return 2;
        }
        if (companion.getNavigation().isIdle()) {
            companion.getNavigation().startMovingTo(
                investigationTarget.getX() + 0.5D, investigationTarget.getY(),
                investigationTarget.getZ() + 0.5D, INVESTIGATION_SPEED);
        }
        return 1;
    }

    private BlockPos scanForInteresting(CompanionEntity companion) {
        World world = companion.getWorld();
        BlockPos center = companion.getBlockPos();
        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx += 2) {
            for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz += 2) {
                for (int dy = -2; dy <= 2; dy++) {
                    BlockPos check = center.add(dx, dy, dz);
                    if (isInteresting(world, check) && !alreadyFound(check)) {
                        return check;
                    }
                }
            }
        }
        return null;
    }

    private boolean isInteresting(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.isOf(Blocks.SPAWNER) || state.isOf(Blocks.CHEST) || state.isOf(Blocks.BARREL)
            || state.isOf(Blocks.DIAMOND_ORE) || state.isOf(Blocks.DEEPSLATE_DIAMOND_ORE)
            || state.isOf(Blocks.ANCIENT_DEBRIS) || state.isOf(Blocks.END_PORTAL_FRAME)
            || state.isOf(Blocks.NETHER_PORTAL) || state.isOf(Blocks.ENCHANTING_TABLE);
    }

    private boolean alreadyFound(BlockPos pos) {
        return findings.stream().anyMatch(f -> f.pos.equals(pos));
    }

    private void addFinding(BlockPos pos, String description) {
        if (findings.size() >= MAX_FINDINGS) findings.removeLast();
        findings.addFirst(new Finding(pos, description, false));
    }

    private String describeBlock(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.getBlock().getName().getString() + " at " + pos.toShortString();
    }

    public static final class Finding {
        final BlockPos pos;
        final String description;
        boolean reported;

        Finding(BlockPos pos, String description, boolean reported) {
            this.pos = pos;
            this.description = description;
            this.reported = reported;
        }

        public BlockPos getPos() { return pos; }
        public String getDescription() { return description; }
        public boolean isReported() { return reported; }
    }
}
