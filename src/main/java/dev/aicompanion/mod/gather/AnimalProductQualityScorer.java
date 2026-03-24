package dev.aicompanion.mod.gather;

import java.util.Locale;

final class AnimalProductQualityScorer {
    static final int QUALITY_SCORE_MAX = 100;

    int scoreProductQuality(String productType, int healthScore, int happinessScore) {
        int base = switch (normalize(productType)) {
            case "milk", "milk_bucket" -> 10;
            case "wool" -> 12;
            case "honey", "honey_bottle" -> 14;
            case "egg" -> 8;
            default -> 6;
        };
        int score = base + (Math.max(0, healthScore) + Math.max(0, happinessScore)) / 2;
        return Math.min(QUALITY_SCORE_MAX, score);
    }

    String emitCode(String productType, int score) {
        return "animal:product_quality:type=" + normalize(productType) + ":score=" + Math.max(0, Math.min(QUALITY_SCORE_MAX, score));
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "product" : value.toLowerCase(Locale.ROOT);
    }
}
