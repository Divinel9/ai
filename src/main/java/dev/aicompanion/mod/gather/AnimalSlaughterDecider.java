package dev.aicompanion.mod.gather;

import java.util.Locale;

final class AnimalSlaughterDecider {
    static final int SLAUGHTER_KEEP_MIN = 2;

    int selectForSlaughter(String animalType, int currentCount, int targetCount, long feedShortageTicks) {
        int excess = Math.max(0, currentCount - Math.max(targetCount, AnimalTaskController.MIN_KEEP));
        if (feedShortageTicks <= 0L) {
            return Math.max(0, excess / 2);
        }
        return Math.max(0, Math.max(1, excess));
    }

    boolean shouldSlaughter(String animalType, int currentCount, int targetCount) {
        int keepFloor = Math.max(SLAUGHTER_KEEP_MIN, Math.max(0, targetCount));
        return Math.max(0, currentCount) > keepFloor;
    }

    boolean shouldSlaughter(String animalType, int count, int minBreedingPair, int foodNeed) {
        int keepFloor = Math.max(SLAUGHTER_KEEP_MIN, Math.max(0, minBreedingPair) * 2);
        int surplus = Math.max(0, count - keepFloor);
        return surplus > 0 && Math.max(0, foodNeed) > 0;
    }

    int getSlaughterCount(int total, int minKeep, int foodNeed) {
        int surplus = Math.max(0, total - Math.max(0, minKeep));
        return Math.min(surplus, Math.max(0, foodNeed));
    }

    java.util.List<String> getPriority(java.util.Map<String, Integer> counts, int foodNeed) {
        java.util.List<java.util.Map.Entry<String, Integer>> entries = new java.util.ArrayList<>();
        if (counts != null) {
            entries.addAll(counts.entrySet());
        }
        entries.sort(java.util.Map.Entry.<String, Integer>comparingByValue().reversed());
        java.util.List<String> prioritized = new java.util.ArrayList<>();
        for (java.util.Map.Entry<String, Integer> entry : entries) {
            if (shouldSlaughter(entry.getKey(), entry.getValue(), SLAUGHTER_KEEP_MIN, foodNeed)) {
                prioritized.add(normalize(entry.getKey()));
            }
        }
        return prioritized;
    }

    String emitCode(String animalType, int selected) {
        return "animal:slaughter_plan:type=" + normalize(animalType) + ":count=" + Math.max(0, selected);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "animal" : value.toLowerCase(Locale.ROOT);
    }
}
