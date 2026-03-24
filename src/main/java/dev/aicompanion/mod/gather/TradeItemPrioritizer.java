package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

final class TradeItemPrioritizer {
    static final double WEAPON_PRIORITY = 0.9D;
    static final double ARMOR_PRIORITY = 0.8D;
    static final double FOOD_PRIORITY = 0.7D;
    static final double ENCHANT_PRIORITY = 0.85D;

    List<String> getPurchasePriority(Map<String, Integer> requests) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }
        return requests.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .toList();
    }

    String emitCode(String item, int priority) {
        return "trade:priority:item=" + normalize(item) + ":rank=" + Math.max(0, priority);
    }

    double priorityScore(String itemId) {
        String normalized = normalize(itemId);
        if (normalized.contains("sword") || normalized.contains("bow") || normalized.contains("axe")) {
            return WEAPON_PRIORITY;
        }
        if (normalized.contains("helmet") || normalized.contains("chestplate") || normalized.contains("leggings") || normalized.contains("boots")) {
            return ARMOR_PRIORITY;
        }
        if (normalized.contains("enchanted_book")) {
            return ENCHANT_PRIORITY;
        }
        if (normalized.contains("bread") || normalized.contains("beef") || normalized.contains("carrot")) {
            return FOOD_PRIORITY;
        }
        return 0.4D;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
