package dev.aicompanion.mod.observation.autonomy;

public final class WaterEscapePlanner {
    public static final int WATER_ESCAPE_SCAN_RADIUS = 12;
    private static final int URGENCY_AIR_THRESHOLD = 90;
    private static final int EMERGENCY_AIR_THRESHOLD = 45;

    public boolean isSubmerged(boolean inWater, boolean headUnderwater) {
        return inWater && headUnderwater;
    }

    public String emitCode() {
        return emitCode("up", 1);
    }

    public String emitCode(String direction, int distance) {
        String safeDirection = direction == null || direction.isBlank() ? "up" : direction;
        return "observation:underwater:escape_direction=" + safeDirection + ":distance=" + Math.max(0, distance);
    }

    public String planEscape(int airRemaining, int depthBlocks, boolean hasAquaAffinity) {
        String urgency = getUrgency(airRemaining, depthBlocks);
        int estimated = estimateSurfaceTime(depthBlocks);
        String direction = shouldSurface(airRemaining, depthBlocks) ? "up" : "angled_up";
        return "observation:water_escape:urgency=" + urgency + ":direction=" + direction + ":eta=" + Math.max(0, estimated - (hasAquaAffinity ? 1 : 0));
    }

    public boolean shouldSurface(int airRemaining, int depth) {
        return airRemaining < Math.max(EMERGENCY_AIR_THRESHOLD, depth * 6);
    }

    public String getUrgency(int air, int depth) {
        if (air <= EMERGENCY_AIR_THRESHOLD || depth >= 16) {
            return "emergency";
        }
        if (air <= URGENCY_AIR_THRESHOLD || depth >= 8) {
            return "hurry";
        }
        return "calm";
    }

    public int estimateSurfaceTime(int depth) {
        return Math.max(1, depth);
    }
}
