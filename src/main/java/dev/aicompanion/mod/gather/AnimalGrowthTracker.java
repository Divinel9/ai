package dev.aicompanion.mod.gather;

import java.util.Locale;

final class AnimalGrowthTracker {
    static final int BABY_GROWTH_TICKS = 24000;
    static final int JUVENILE_GROWTH_TICKS = 36000;
    private final java.util.Map<String, Long> birthTicks = new java.util.LinkedHashMap<>();

    long getTimeToAdult(boolean baby, long ageTicks) {
        if (!baby) {
            return 0L;
        }
        return Math.max(0L, BABY_GROWTH_TICKS - Math.max(0L, ageTicks));
    }

    void recordBirth(String animalType, long tick) {
        this.birthTicks.put(normalize(animalType), Math.max(0L, tick));
    }

    String getGrowthStage(long birthTick, long currentTick) {
        long age = Math.max(0L, currentTick - Math.max(0L, birthTick));
        if (age < BABY_GROWTH_TICKS) {
            return "baby";
        }
        if (age < JUVENILE_GROWTH_TICKS) {
            return "juvenile";
        }
        return "adult";
    }

    String getGrowthStage(boolean baby, long ageTicks) {
        if (!baby) {
            return "adult";
        }
        if (ageTicks < BABY_GROWTH_TICKS) {
            return "baby";
        }
        if (ageTicks < JUVENILE_GROWTH_TICKS) {
            return "juvenile";
        }
        return "adult";
    }

    long getTimeToAdult(long birthTick, long currentTick) {
        long age = Math.max(0L, currentTick - Math.max(0L, birthTick));
        return Math.max(0L, JUVENILE_GROWTH_TICKS - age);
    }

    double getPopulationGrowthRate(int births, int deaths, long period) {
        long safePeriod = Math.max(1L, period);
        return (Math.max(0, births) - Math.max(0, deaths)) / (double) safePeriod;
    }

    String emitCode(String animalType, long remainingTicks) {
        return "animal:baby:type=" + normalize(animalType) + ":adult_in=" + Math.max(0L, remainingTicks);
    }

    String emitCode(String animal, String stage, int count) {
        return "animal:growth:type=" + normalize(animal) + ":stage=" + (stage == null || stage.isBlank() ? "baby" : stage) + ":count=" + Math.max(0, count);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "animal" : value.toLowerCase(Locale.ROOT);
    }
}
