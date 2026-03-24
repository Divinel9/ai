package dev.aicompanion.mod.gather;

import java.util.Locale;

final class AnimalPopulationModel {
    static final long BREEDING_CYCLE_TICKS = 6000L;
    static final double NATURAL_DEATH_RATE = 0.001D;

    int predictPopulation(String animalType, int currentCount, int ticks) {
        int normalizedCurrent = Math.max(0, currentCount);
        int cycles = Math.max(0, ticks) / (int) BREEDING_CYCLE_TICKS;
        int breedingPairs = normalizedCurrent / 2;
        int births = breedingPairs == 0 ? 0 : Math.max(1, breedingPairs) * cycles;
        int losses = (int) Math.floor(normalizedCurrent * NATURAL_DEATH_RATE * Math.max(1, cycles));
        return Math.max(0, normalizedCurrent + births - losses);
    }

    int predictPopulation(int currentCount, int breedingPairs, int deathRate, int ticks) {
        int normalizedCurrent = Math.max(0, currentCount);
        int normalizedPairs = Math.max(0, breedingPairs);
        int normalizedDeathRate = Math.max(0, deathRate);
        int cycles = Math.max(0, ticks) / (int) BREEDING_CYCLE_TICKS;
        int births = normalizedPairs * cycles;
        int naturalLosses = (int) Math.floor(normalizedCurrent * NATURAL_DEATH_RATE * cycles);
        return Math.max(0, normalizedCurrent + births - normalizedDeathRate - naturalLosses);
    }

    String emitCode(String animalType, int predictedCount, int ticks) {
        return "animal:population_predict:type=" + normalize(animalType)
            + ":ticks=" + Math.max(0, ticks)
            + ":count=" + Math.max(0, predictedCount);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "animal" : value.toLowerCase(Locale.ROOT);
    }
}
