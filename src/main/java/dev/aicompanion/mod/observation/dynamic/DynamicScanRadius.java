package dev.aicompanion.mod.observation.dynamic;

import java.util.Locale;

public final class DynamicScanRadius {
    public static final double COMBAT_RADIUS_FACTOR = 0.5D;
    public static final double EXPLORE_RADIUS_FACTOR = 1.5D;
    public static final double IDLE_RADIUS_MULTIPLIER = 0.7D;
    private static final double CLOSE_RANGE = 16.0D;
    private static final double MID_RANGE = 32.0D;
    private static final double FAR_RANGE = 64.0D;
    private static final double FAR_DETAIL_REDUCTION = 0.3D;
    public static final int MIN_RADIUS = 8;
    public static final int MAX_RADIUS = 48;
    public static final int COMBAT_RADIUS = 24;
    public static final int BUILD_RADIUS = 8;
    public static final int DEFAULT_RADIUS = 16;
    public static final int EXPLORE_RADIUS = 20;

    public int getRadius(String currentActivity) {
        String normalized = currentActivity == null ? "" : currentActivity.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "combat" -> COMBAT_RADIUS;
            case "build" -> BUILD_RADIUS;
            case "explore" -> EXPLORE_RADIUS;
            default -> DEFAULT_RADIUS;
        };
    }

    public int calculateRadius(String behaviorState, int baseRadius) {
        int safeBase = Math.max(MIN_RADIUS, baseRadius);
        String normalized = behaviorState == null ? "" : behaviorState.trim().toLowerCase(Locale.ROOT);
        double factor = switch (normalized) {
            case "combat" -> COMBAT_RADIUS_FACTOR;
            case "explore", "exploration" -> EXPLORE_RADIUS_FACTOR;
            case "idle" -> IDLE_RADIUS_MULTIPLIER;
            default -> 1.0D;
        };
        return (int) Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, Math.round(safeBase * factor)));
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - 5L, 30L) == 0L;
    }

    public double detailFactorForOwnerDistance(double ownerDistance) {
        if (ownerDistance <= CLOSE_RANGE) {
            return 1.0D;
        }
        if (ownerDistance <= MID_RANGE) {
            return 0.7D;
        }
        if (ownerDistance <= FAR_RANGE) {
            return FAR_DETAIL_REDUCTION;
        }
        return 0.0D;
    }

    public int calculateRadiusForOwnerDistance(String behaviorState, int baseRadius, double ownerDistance) {
        int activityRadius = calculateRadius(behaviorState, baseRadius);
        return (int) Math.max(MIN_RADIUS, Math.round(activityRadius * detailFactorForOwnerDistance(ownerDistance)));
    }
}
