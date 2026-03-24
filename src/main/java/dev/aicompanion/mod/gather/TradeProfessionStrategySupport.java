package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;

final class TradeProfessionStrategySupport {
    private TradeProfessionStrategySupport() {}

    static String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }

    static String chooseFocus(List<String> offerItems, List<String> preferredItems, String fallback) {
        if (offerItems != null) {
            for (String preferred : preferredItems) {
                if (offerItems.contains(preferred)) {
                    return normalize(preferred);
                }
            }
        }
        return normalize(fallback);
    }

    static String emit(String profession, String focus, int budget) {
        return "trade:strategy:" + normalize(profession)
            + ":focus=" + normalize(focus)
            + ":budget=" + Math.max(0, budget);
    }

    static String materialFromItem(String itemId) {
        String normalized = normalize(itemId);
        if (normalized.contains("netherite")) {
            return "netherite";
        }
        if (normalized.contains("diamond")) {
            return "diamond";
        }
        if (normalized.contains("iron")) {
            return "iron";
        }
        if (normalized.contains("stone")) {
            return "stone";
        }
        if (normalized.contains("wood")) {
            return "wood";
        }
        return "";
    }

    static double materialTier(String material) {
        return switch (normalize(material)) {
            case "netherite" -> 4.0D;
            case "diamond" -> 3.0D;
            case "iron" -> 2.0D;
            case "stone" -> 1.0D;
            case "wood" -> 0.5D;
            default -> 0.0D;
        };
    }
}
