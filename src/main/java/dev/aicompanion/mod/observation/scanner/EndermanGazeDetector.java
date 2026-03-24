package dev.aicompanion.mod.observation.scanner;

import java.util.Optional;
import net.minecraft.util.math.BlockPos;

public final class EndermanGazeDetector {
    public static final int ENDERMAN_WARN_RADIUS = 16;
    private static final double GAZE_ALIGNMENT_THRESHOLD = 0.96D;

    public Optional<String> detect(double distance, boolean lookingAtEnderman) {
        if (!lookingAtEnderman || distance > ENDERMAN_WARN_RADIUS) {
            return Optional.empty();
        }
        return Optional.of(emitWarning(true, distance));
    }

    public boolean isLookingAtEnderman(double pitchAngle, double yawAngle, BlockPos endermanPos, BlockPos playerPos) {
        if (endermanPos == null || playerPos == null) {
            return false;
        }
        double dx = endermanPos.getX() - playerPos.getX();
        double dy = endermanPos.getY() - playerPos.getY();
        double dz = endermanPos.getZ() - playerPos.getZ();
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance <= 0.0D) {
            return true;
        }
        double pitchRad = Math.toRadians(pitchAngle);
        double yawRad = Math.toRadians(yawAngle);
        double lookX = -Math.sin(yawRad) * Math.cos(pitchRad);
        double lookY = -Math.sin(pitchRad);
        double lookZ = Math.cos(yawRad) * Math.cos(pitchRad);
        double dot = (lookX * dx + lookY * dy + lookZ * dz) / distance;
        return dot >= GAZE_ALIGNMENT_THRESHOLD;
    }

    public double getAvoidanceAngle(BlockPos endermanPos, BlockPos playerPos) {
        if (endermanPos == null || playerPos == null) {
            return 180.0D;
        }
        double angle = Math.toDegrees(Math.atan2(endermanPos.getZ() - playerPos.getZ(), endermanPos.getX() - playerPos.getX()));
        return Math.floorMod((long) Math.round(angle + 180.0D), 360L);
    }

    public String emitWarning(boolean isGazing, double distance) {
        return "observation:enderman_gaze_warning:distance=" + String.format(java.util.Locale.ROOT, "%.1f", Math.max(0.0D, distance));
    }
}
