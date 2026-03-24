package dev.aicompanion.mod.gather;

import java.util.Optional;

final class AnimalFestival {
    static final int HERD_MILESTONE = 50;
    static final int PRODUCTION_MILESTONE = 100;
    static final int FESTIVAL_MIN_ANIMALS = 20;
    static final long FESTIVAL_COOLDOWN_DAYS = 30L;

    Optional<String> checkFestival(int totalAnimals, int totalProducts) {
        if (totalAnimals >= HERD_MILESTONE) {
            return Optional.of("herd_milestone");
        }
        if (totalProducts >= PRODUCTION_MILESTONE) {
            return Optional.of("production_milestone");
        }
        return Optional.empty();
    }

    boolean shouldHoldFestival(int totalAnimals, long daysSinceLastFestival) {
        return Math.max(0, totalAnimals) >= FESTIVAL_MIN_ANIMALS && Math.max(0L, daysSinceLastFestival) >= FESTIVAL_COOLDOWN_DAYS;
    }

    String getFestivalType(java.util.Map<String, Integer> animalCounts) {
        if (animalCounts == null || animalCounts.isEmpty()) {
            return "animal_festival";
        }
        return animalCounts.entrySet().stream()
            .max(java.util.Map.Entry.comparingByValue())
            .map(entry -> entry.getKey().toLowerCase(java.util.Locale.ROOT) + "_festival")
            .orElse("animal_festival");
    }

    int getCelebrationScore(int animals, int varieties) {
        int score = Math.max(0, animals) * 2 + Math.max(0, varieties) * 10;
        return Math.min(100, score);
    }

    String emitFestivalCode(String type, int count) {
        return "animal:festival:type=" + (type == null || type.isBlank() ? "milestone" : type) + ":count=" + Math.max(0, count);
    }

    String emitCode(String festivalType, int animals) {
        return emitFestivalCode(festivalType, animals);
    }
}
