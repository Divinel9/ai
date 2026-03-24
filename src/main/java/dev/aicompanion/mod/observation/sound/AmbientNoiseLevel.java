package dev.aicompanion.mod.observation.sound;

public final class AmbientNoiseLevel {
    public static final int QUIET_THRESHOLD = 2;
    public static final int LOUD_THRESHOLD = 8;
    private static final int WATER_NOISE = 3;
    private static final int LAVA_NOISE = 5;
    private static final int RAIN_NOISE = 2;
    private static final int CAVE_NOISE = 2;

    public NoiseLevel classify(int eventCount) {
        if (eventCount >= LOUD_THRESHOLD) {
            return NoiseLevel.LOUD;
        }
        if (eventCount > QUIET_THRESHOLD) {
            return NoiseLevel.MODERATE;
        }
        return NoiseLevel.QUIET;
    }

    public int calculateNoise(int nearbyMobs, boolean nearWater, boolean nearLava, boolean isRaining, boolean inCave) {
        int total = Math.max(0, nearbyMobs * 2);
        if (nearWater) {
            total += WATER_NOISE;
        }
        if (nearLava) {
            total += LAVA_NOISE;
        }
        if (isRaining) {
            total += RAIN_NOISE;
        }
        if (inCave) {
            total += CAVE_NOISE;
        }
        return total;
    }

    public boolean isQuiet(int noiseLevel) {
        return noiseLevel < 20;
    }

    public boolean canHearHostile(int noiseLevel, int hostileDistance) {
        if (hostileDistance < 0) {
            return false;
        }
        int hearingBudget = Math.max(0, 30 - Math.max(0, noiseLevel));
        return hostileDistance <= hearingBudget;
    }

    public enum NoiseLevel {
        QUIET,
        MODERATE,
        LOUD
    }
}
