package dev.aicompanion.mod.gather;

import java.util.Locale;

final class AnimalPipelinePlanner {
    String feedBreedCode(String animalType, int feedDelivered, int targetCount) {
        return "animal:pipeline:feed_breed:type=" + normalize(animalType)
            + ":feed=" + Math.max(0, feedDelivered)
            + ":target=" + Math.max(0, targetCount);
    }

    String woolCode(int wool, int dyeStock) {
        return "animal:pipeline:wool:wool=" + Math.max(0, wool) + ":dye=" + Math.max(0, dyeStock);
    }

    String milkCode(int milk, int buckets) {
        return "animal:pipeline:milk:milk=" + Math.max(0, milk) + ":bucket=" + Math.max(0, buckets);
    }

    String eggCode(int eggs, int seeds) {
        return "animal:pipeline:egg:eggs=" + Math.max(0, eggs) + ":seeds=" + Math.max(0, seeds);
    }

    String meatCode(String animalType, int count) {
        return "animal:pipeline:meat:type=" + normalize(animalType) + ":count=" + Math.max(0, count);
    }

    String leatherCode(int leather, int armorPieces) {
        return "animal:pipeline:leather:leather=" + Math.max(0, leather) + ":armor=" + Math.max(0, armorPieces);
    }

    String beeCode(int honey, int sugar) {
        return "animal:pipeline:bee:honey=" + Math.max(0, honey) + ":sugar=" + Math.max(0, sugar);
    }

    String horseCode(int saddles, int armor) {
        return "animal:pipeline:horse:saddles=" + Math.max(0, saddles) + ":armor=" + Math.max(0, armor);
    }

    String wolfCode(int wolves, int combatScore) {
        return "animal:pipeline:wolf:wolves=" + Math.max(0, wolves) + ":combat=" + Math.max(0, combatScore);
    }

    String tradeCode(String animalType, int products) {
        return "animal:pipeline:trade:type=" + normalize(animalType) + ":products=" + Math.max(0, products);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "animal" : value.toLowerCase(Locale.ROOT);
    }
}
