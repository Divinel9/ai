package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.Map;
import java.util.Optional;

final class ResourceValueAssessor {
    static final int VALUE_DIAMOND = 10;
    static final int VALUE_IRON = 2;
    static final int VALUE_GOLD = 4;
    static final int VALUE_EMERALD = 1;
    static final int VALUE_DEFAULT = 1;
    static final String TRADE_SUGGEST_CODE = "resource.trade_suggest";

    int assessValue(String itemType, int quantity) {
        int unit = switch (normalize(itemType)) {
            case "diamond" -> VALUE_DIAMOND;
            case "iron_ingot", "iron_ore" -> VALUE_IRON;
            case "gold_ingot", "gold_ore" -> VALUE_GOLD;
            case "emerald" -> VALUE_EMERALD;
            default -> VALUE_DEFAULT;
        };
        return unit * Math.max(0, quantity);
    }

    String suggestTrade(Map<String, Integer> surplus, Map<String, Integer> shortage) {
        if (surplus == null || surplus.isEmpty() || shortage == null || shortage.isEmpty()) {
            return "";
        }
        Optional<String> give = surplus.entrySet().stream()
            .max(Comparator.comparingInt(entry -> assessValue(entry.getKey(), 1)))
            .map(Map.Entry::getKey);
        Optional<String> need = shortage.entrySet().stream()
            .max(Comparator.comparingInt(entry -> assessValue(entry.getKey(), 1)))
            .map(Map.Entry::getKey);
        if (give.isEmpty() || need.isEmpty()) {
            return "";
        }
        return TRADE_SUGGEST_CODE + ":give=" + normalize(give.get()) + ":need=" + normalize(need.get());
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
