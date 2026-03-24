package dev.aicompanion.mod.entity;

public final class CompanionTeleportHelper {
    private static final double DEFAULT_MAX_DISTANCE = 48.0D;
    private static final double EMERGENCY_DISTANCE = 192.0D;

    private CompanionTeleportHelper() {}

    public static boolean shouldTeleport(double distance) {
        return distance > DEFAULT_MAX_DISTANCE;
    }

    public static boolean shouldEmergencyTeleport(double distance) {
        return distance > EMERGENCY_DISTANCE;
    }

    public static double clampDistance(double distance, double max) {
        return Math.min(distance, max);
    }

    public static double defaultMaxDistance() {
        return DEFAULT_MAX_DISTANCE;
    }

    public static double emergencyDistance() {
        return EMERGENCY_DISTANCE;
    }
}
