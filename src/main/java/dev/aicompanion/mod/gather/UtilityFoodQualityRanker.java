package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class UtilityFoodQualityRanker {
    int score(String itemId) {
        String normalized = normalize(itemId);
        return switch (normalized) {
            case "golden_apple" -> 100;
            case "cooked_beef" -> 90;
            case "cooked_porkchop" -> 85;
            case "bread" -> 60;
            case "carrot" -> 40;
            case "potato" -> 35;
            default -> 20;
        };
    }

    String topFood(List<String> foodItems) {
        List<String> items = foodItems == null ? List.of() : foodItems;
        return items.stream()
            .filter(item -> item != null && !item.isBlank())
            .max(Comparator.<String>comparingInt(this::score).thenComparing(String::compareTo))
            .map(this::normalize)
            .orElse("");
    }

    String emitCode(String itemId, int score) {
        return "survival:food_quality:item=" + normalize(itemId) + ":score=" + Math.max(0, score);
    }

    String emitCode(String itemId, int score, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:food_quality:item=" + normalize(itemId)
            + ":score=" + Math.max(0, score)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + qualityMode(normalizedContext)
            + ":focus=" + qualityFocus(normalizedContext);
    }

    private String qualityMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "reserve";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "select";
    }

    private String qualityFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "food", "hunger", "campfire")) {
            return "food";
        }
        return "quality";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String itemId) {
        return itemId == null || itemId.isBlank() ? "food" : itemId.toLowerCase(Locale.ROOT);
    }
}
