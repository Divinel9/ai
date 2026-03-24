package dev.aicompanion.mod.gather.safety;

import net.minecraft.util.math.BlockPos;

public final class EndermanAvoidance {
    public static final int ENDERMAN_GAZE_ANGLE = 30;
    private static final int ENDERMAN_ALERT_DISTANCE = 8;

    private EndermanAvoidance() {
    }

    public static AvoidancePlan avoidEndermanGaze(BlockPos endermanPos, BlockPos playerPos) {
        if (endermanPos == null || playerPos == null) {
            return AvoidancePlan.safe();
        }
        int dx = playerPos.getX() - endermanPos.getX();
        int dz = playerPos.getZ() - endermanPos.getZ();
        double distance = Math.hypot(dx, dz);
        if (distance > ENDERMAN_ALERT_DISTANCE) {
            return AvoidancePlan.safe();
        }
        double axisAngle = Math.toDegrees(Math.atan2(Math.min(Math.abs(dx), Math.abs(dz)), Math.max(Math.abs(dx), Math.abs(dz))));
        if (axisAngle > ENDERMAN_GAZE_ANGLE) {
            return AvoidancePlan.safe();
        }
        int sideStepX = dz == 0 ? 1 : Integer.signum(dz);
        int sideStepZ = dx == 0 ? 1 : -Integer.signum(dx);
        BlockPos safePos = playerPos.add(sideStepX * 2, 0, sideStepZ * 2);
        return new AvoidancePlan(true, safePos, 2.0D, "gather:safety:enderman_avoid");
    }

    public record AvoidancePlan(boolean requiresAvoidance, BlockPos safePosition, double scorePenalty, String statusCode) {
        public static AvoidancePlan safe() {
            return new AvoidancePlan(false, null, 0.0D, "");
        }
    }
}
