package dev.aicompanion.mod.gather;

final class AnimalHappinessEstimator {
    static final int HAPPINESS_OPTIMAL_DENSITY = 8;
    private static final int HAPPINESS_MAX = 100;
    private static final int HAPPINESS_MIN = 0;

    int estimateHappiness(int penSize, int animalCount, boolean hasFoodNearby, boolean hasLight) {
        int normalizedPenSize = Math.max(0, penSize);
        int normalizedAnimalCount = Math.max(0, animalCount);
        int densityPenalty = normalizedAnimalCount <= 0 ? 0 : Math.max(0, normalizedAnimalCount - Math.max(1, normalizedPenSize / HAPPINESS_OPTIMAL_DENSITY)) * 8;
        int foodBonus = hasFoodNearby ? 15 : -15;
        int lightBonus = hasLight ? 10 : -10;
        int spaceBonus = Math.min(20, normalizedPenSize / 2);
        return clamp(50 + spaceBonus + foodBonus + lightBonus - densityPenalty);
    }

    String emitCode(int happiness) {
        return "animal:happiness:value=" + clamp(happiness);
    }

    private int clamp(int value) {
        return Math.max(HAPPINESS_MIN, Math.min(HAPPINESS_MAX, value));
    }
}
