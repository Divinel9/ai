package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class AutoPlayerSeeker {
    public static final int LONELY_THRESHOLD_TICKS = 3600;
    private static final long IDLE_THRESHOLD_TICKS = 6000L;
    private static final long SEEK_TIMEOUT_TICKS = 1200L;
    private static final double MIN_Y = -64.0D;
    private static final double MAX_Y = 320.0D;
    private static final long STUCK_CHECK_INTERVAL = 100L;
    private static final double TELEPORT_SAFETY_RADIUS = 5.0D;
    private static final int WAIT_MODE_AUTONOMY = 1;
    private static final double SEEK_DISTANCE_THRESHOLD = 12.0D;

    public boolean shouldSeekPlayer(CompanionEntity companion, long ticksAlone, float distanceToPlayer) {
        return shouldSeekPlayer(companion, ticksAlone, (double) distanceToPlayer, true);
    }

    public boolean shouldSeekPlayer(CompanionEntity companion, long ticksSinceInteraction, double distanceToPlayer, boolean ownerTrackable) {
        if (companion == null || companion.isInCombat()) {
            return false;
        }
        long safeTicks = Math.max(0L, ticksSinceInteraction);
        double safeDistance = Math.max(0.0D, distanceToPlayer);
        return ownerTrackable && safeTicks >= IDLE_THRESHOLD_TICKS && safeDistance >= SEEK_DISTANCE_THRESHOLD;
    }

    public String nextMode(long ticksSinceInteraction, long seekDuration, boolean ownerTrackable) {
        long safeTicks = Math.max(0L, ticksSinceInteraction);
        long safeSeek = Math.max(0L, seekDuration);
        if (!ownerTrackable || safeSeek >= SEEK_TIMEOUT_TICKS) {
            return "wait:autonomy=" + WAIT_MODE_AUTONOMY;
        }
        if (safeTicks >= IDLE_THRESHOLD_TICKS) {
            return "seek_owner";
        }
        return safeTicks >= LONELY_THRESHOLD_TICKS ? "approach_owner" : "idle";
    }

    public boolean isOutOfWorld(double y) {
        return y < MIN_Y || y > MAX_Y;
    }

    public boolean shouldRecoverPosition(double y, boolean insideBlock, boolean inVoid, long currentTick) {
        return Math.max(0L, currentTick) % STUCK_CHECK_INTERVAL == 0L
            && (isOutOfWorld(y) || insideBlock || inVoid);
    }

    public net.minecraft.util.math.BlockPos recoveryAnchor(net.minecraft.util.math.BlockPos ownerPos) {
        if (ownerPos == null) {
            return net.minecraft.util.math.BlockPos.ORIGIN;
        }
        return ownerPos.add(0, 1, 0).toImmutable();
    }

    public double recoveryRadius() {
        return TELEPORT_SAFETY_RADIUS;
    }
}
