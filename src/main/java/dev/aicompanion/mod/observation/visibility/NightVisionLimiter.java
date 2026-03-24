package dev.aicompanion.mod.observation.visibility;

public final class NightVisionLimiter {
    public static final float NIGHT_RADIUS_MULTIPLIER = 0.5f;
    public static final int TORCH_RADIUS_BONUS = 4;
    public static final int MAX_TORCH_BONUS = 9;
    private static final long NIGHT_START = 13000L;
    private static final long NIGHT_END = 23000L;

    public int getEffectiveRadius(int baseRadius, long timeOfDay, boolean hasTorch) {
        return getEffectiveRadius(baseRadius, isNight(timeOfDay), hasTorch ? 1 : 0);
    }

    public int getEffectiveRadius(int baseRadius, boolean isNight, int nearbyTorches) {
        int effective = Math.max(1, baseRadius);
        if (isNight) {
            effective = (int) Math.floor(effective * NIGHT_RADIUS_MULTIPLIER);
            effective += Math.min(MAX_TORCH_BONUS, Math.max(0, nearbyTorches) * TORCH_RADIUS_BONUS);
        }
        return effective;
    }

    public boolean isNight(long timeOfDay) {
        long normalized = Math.floorMod(timeOfDay, 24000L);
        return normalized >= NIGHT_START && normalized < NIGHT_END;
    }
}
