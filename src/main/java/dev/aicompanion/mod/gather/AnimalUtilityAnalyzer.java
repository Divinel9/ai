package dev.aicompanion.mod.gather;

import java.util.Locale;

final class AnimalUtilityAnalyzer {
    String soundCode(String animalType, boolean distressed) {
        return "animal:sound:type=" + normalize(animalType) + ":state=" + (distressed ? "distress" : "stable");
    }

    String behaviorCode(String animalType, int movementScore) {
        return "animal:behavior:type=" + normalize(animalType) + ":movement=" + Math.max(0, movementScore);
    }

    String efficiencyCode(String animalType, int penScore) {
        return "animal:pen_efficiency:type=" + normalize(animalType) + ":score=" + Math.max(0, penScore);
    }

    String feedEfficiencyCode(String animalType, int availableFeed, int animals) {
        return "animal:feed_efficiency:type=" + normalize(animalType)
            + ":ratio=" + Math.max(0, animals == 0 ? availableFeed : availableFeed / Math.max(1, animals));
    }

    String productivityCode(String animalType, int products, int animals) {
        return "animal:productivity:type=" + normalize(animalType)
            + ":score=" + Math.max(0, animals == 0 ? products : products / Math.max(1, animals));
    }

    String cleanupCode(int looseItems) {
        return "animal:cleanup:items=" + Math.max(0, looseItems);
    }

    String nametagCode(String animalType, int namedCount) {
        return "animal:nametag:type=" + normalize(animalType) + ":named=" + Math.max(0, namedCount);
    }

    String transportCode(String animalType, int distance) {
        return "animal:transport:type=" + normalize(animalType) + ":distance=" + Math.max(0, distance);
    }

    String stressCode(String animalType, int count, int capacity) {
        int score = capacity <= 0 ? 100 : Math.max(0, (count * 100) / Math.max(1, capacity));
        return "animal:stress:type=" + normalize(animalType) + ":score=" + score;
    }

    String diversityCode(int distinctAnimalTypes) {
        return "animal:diversity:types=" + Math.max(0, distinctAnimalTypes);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "animal" : value.toLowerCase(Locale.ROOT);
    }
}
