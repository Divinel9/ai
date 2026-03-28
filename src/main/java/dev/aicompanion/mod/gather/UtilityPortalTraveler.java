package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Locale;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/**
 * Portal travel controller with actual Minecraft API calls.
 * Detects nether/end portals, navigates companion, and handles dimension transitions.
 */
public final class UtilityPortalTraveler {
    private static final int PORTAL_SEARCH_RADIUS = 32;
    private static final int PORTAL_SEARCH_HEIGHT = 16;
    private static final int PORTAL_COOLDOWN_TICKS = 300;
    private static final double PORTAL_ENTER_DISTANCE_SQ = 4.0;
    private static final double APPROACH_SPEED = 0.95;

    private BlockPos targetPortalPos;
    private long lastPortalUseTick;
    private String targetDimension = "";
    private int ticksSinceNavStart;

    public String tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return "portal:error:null_entity";
        }
        try {
            if (!(companion.getWorld() instanceof ServerWorld world)) {
                return "portal:error:not_server";
            }
            long currentTick = world.getTime();

            if (currentTick - lastPortalUseTick < PORTAL_COOLDOWN_TICKS) {
                long remaining = PORTAL_COOLDOWN_TICKS - (currentTick - lastPortalUseTick);
                return "portal:cooldown:remaining=" + remaining;
            }

            if (targetDimension.isEmpty()) {
                targetDimension = resolveTargetDimension(companion);
            }

            String currentDim = world.getRegistryKey().getValue().getPath();
            if (targetDimension.equals(currentDim)) {
                String result = "portal:arrived:dimension=" + currentDim;
                reset();
                return result;
            }

            if (targetPortalPos == null) {
                targetPortalPos = findPortal(companion, targetDimension);
                if (targetPortalPos == null) {
                    String result = "portal:not_found:target=" + targetDimension;
                    reset();
                    return result;
                }
            }

            double distSq = companion.getBlockPos().getSquaredDistance(targetPortalPos);
            if (distSq > PORTAL_ENTER_DISTANCE_SQ) {
                ticksSinceNavStart++;
                if (ticksSinceNavStart > 600) {
                    String result = "portal:timeout:target=" + formatPos(targetPortalPos);
                    reset();
                    return result;
                }
                companion.getNavigation().startMovingTo(
                    targetPortalPos.getX() + 0.5,
                    targetPortalPos.getY(),
                    targetPortalPos.getZ() + 0.5,
                    APPROACH_SPEED
                );
                return "portal:approaching:pos=" + formatPos(targetPortalPos) + ":dist=" + (int) Math.sqrt(distSq);
            }

            companion.getNavigation().startMovingTo(
                targetPortalPos.getX() + 0.5,
                targetPortalPos.getY(),
                targetPortalPos.getZ() + 0.5,
                APPROACH_SPEED
            );
            companion.swingHand(Hand.MAIN_HAND);
            lastPortalUseTick = currentTick;
            String result = "portal:entering:target=" + targetDimension + ":pos=" + formatPos(targetPortalPos);
            targetPortalPos = null;
            ticksSinceNavStart = 0;
            return result;
        } catch (Exception e) {
            reset();
            return "portal:error:exception=" + e.getClass().getSimpleName();
        }
    }

    public boolean isOnCooldown(long currentTick) {
        return currentTick - lastPortalUseTick < PORTAL_COOLDOWN_TICKS;
    }

    public long getCooldownRemaining(long currentTick) {
        return Math.max(0, PORTAL_COOLDOWN_TICKS - (currentTick - lastPortalUseTick));
    }

    public void setTargetDimension(String dimension) {
        this.targetDimension = normalize(dimension);
    }

    public void reset() {
        targetPortalPos = null;
        targetDimension = "";
        ticksSinceNavStart = 0;
    }

    public BlockPos findPortal(CompanionEntity companion, String dimension) {
        if (companion == null || companion.getWorld() == null) {
            return null;
        }
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;

        for (BlockPos pos : BlockPos.iterate(
                center.add(-PORTAL_SEARCH_RADIUS, -PORTAL_SEARCH_HEIGHT, -PORTAL_SEARCH_RADIUS),
                center.add(PORTAL_SEARCH_RADIUS, PORTAL_SEARCH_HEIGHT, PORTAL_SEARCH_RADIUS))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (state == null) {
                continue;
            }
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

    public boolean isNearPortal(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return false;
        }
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-2, -1, -2), center.add(2, 2, 2))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (state != null && (state.isOf(Blocks.NETHER_PORTAL) || state.isOf(Blocks.END_PORTAL) || state.isOf(Blocks.END_GATEWAY))) {
                return true;
            }
        }
        return false;
    }

    public String emitCode(String dimension, BlockPos pos, String status) {
        return "portal:travel:target=" + normalize(dimension)
            + ":pos=" + formatPos(pos)
            + ":status=" + normalize(status);
    }

    private String resolveTargetDimension(CompanionEntity companion) {
        String current = companion.getWorld().getRegistryKey().getValue().getPath();
        if ("the_nether".equals(current) || "the_end".equals(current)) {
            return "overworld";
        }
        return "the_nether";
    }

    private static String formatPos(BlockPos pos) {
        if (pos == null) {
            return "0,0,0";
        }
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
