package dev.aicompanion.mod.gather;

final class AnimalComfortScorer {
    static final int COMFORT_PERFECT_SCORE = 100;
    private static final int MIN_COMFORT_LIGHT = 8;

    int calculateComfort(int penSize, int lightLevel, boolean hasWater, boolean hasShelter) {
        int spaceScore = Math.min(40, Math.max(0, penSize) * 2);
        int lightScore = Math.min(20, Math.max(0, lightLevel) >= MIN_COMFORT_LIGHT ? 20 : Math.max(0, lightLevel) * 5);
        int waterScore = hasWater ? 20 : 0;
        int shelterScore = hasShelter ? 20 : 0;
        return Math.min(COMFORT_PERFECT_SCORE, spaceScore + lightScore + waterScore + shelterScore);
    }

    String emitCode(int comfort) {
        return "animal:comfort:score=" + Math.max(0, Math.min(COMFORT_PERFECT_SCORE, comfort));
    }
}
