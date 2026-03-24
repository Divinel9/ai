package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.Locale;
import java.util.Map;

final class UtilityAutoEat {
    static final int AUTO_EAT_HUNGER_THRESHOLD = 14;
    static final int COMBAT_EAT_THRESHOLD = 8;

    boolean shouldEat(int hungerLevel) {
        return hungerLevel < AUTO_EAT_HUNGER_THRESHOLD;
    }

    boolean shouldEmergencyEat(int hungerLevel, double health) {
        return hungerLevel <= COMBAT_EAT_THRESHOLD || health <= 6.0D;
    }

    String selectFood(Map<String, Integer> inventory) {
        Map<String, Integer> items = inventory == null ? Map.of() : inventory;
        return items.entrySet().stream()
            .filter(entry -> entry.getValue() != null && entry.getValue() > 0)
            .max(Comparator.<Map.Entry<String, Integer>>comparingInt(entry -> hungerRestored(entry.getKey()))
                .thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .orElse("");
    }

    int hungerRestored(String itemId) {
        String normalized = normalize(itemId);
        return switch (normalized) {
            case "golden_apple" -> 10;
            case "cooked_beef", "cooked_porkchop" -> 8;
            case "bread" -> 5;
            case "carrot" -> 3;
            case "potato" -> 2;
            default -> 1;
        };
    }

    String emitCode(String itemId, int hungerRestored) {
        return "survival:auto_eat:item=" + normalize(itemId) + ":hunger_restored=" + Math.max(0, hungerRestored);
    }

    String emitCode(String itemId, int hungerRestored, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:auto_eat:item=" + normalize(itemId)
            + ":hunger_restored=" + Math.max(0, hungerRestored)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + autoEatMode(normalizedContext)
            + ":focus=" + autoEatFocus(normalizedContext, itemId);
    }

    private String autoEatMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger", "hostile")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "sustain";
    }

    private String autoEatFocus(String context, String itemId) {
        String normalizedItem = normalize(itemId);
        if (normalizedItem.contains("golden_apple")) {
            return "combat";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        return "food";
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
