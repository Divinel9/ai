package dev.aicompanion.mod.gather;

import java.util.Locale;

final class TradeValueAssessor {
    static final int BARGAIN_THRESHOLD = 120;
    static final int FAIR_THRESHOLD = 80;

    String assessValue(String itemType, int price, int quantity) {
        int marketValue = getMarketValue(itemType) * Math.max(1, quantity);
        int efficiency = getPriceEfficiency(price, marketValue);
        if (efficiency >= BARGAIN_THRESHOLD) {
            return "bargain";
        }
        if (efficiency >= FAIR_THRESHOLD) {
            return "fair";
        }
        return "overpriced";
    }

    int getMarketValue(String item) {
        String normalized = normalize(item);
        return switch (normalized) {
            case "diamond_sword", "enchanted_book" -> 8;
            case "diamond_pickaxe", "ender_pearl", "saddle" -> 7;
            case "bow", "crossbow", "iron_sword", "shield" -> 5;
            case "bread", "arrow", "redstone", "wheat", "carrot", "potato" -> 3;
            case "emerald" -> 4;
            default -> 2;
        };
    }

    int getPriceEfficiency(int price, int marketValue) {
        if (price <= 0) {
            return marketValue > 0 ? 200 : 0;
        }
        return (int) Math.round(((double) Math.max(0, marketValue) / (double) price) * 100.0D);
    }

    String emitCode(String item, String assessment, int price) {
        return "trade:value:item=" + normalize(item) + ":assessment=" + normalize(assessment) + ":price=" + Math.max(0, price);
    }

    double assess(String itemId, int count, TradeProfitCalculator calculator) {
        return Math.max(0.0D, (calculator == null ? 1.0D : calculator.getItemValue(itemId)) * Math.max(0, count));
    }

    String emitCode(String itemId, double value) {
        return "trade:value:item=" + normalize(itemId) + ":score=" + String.format(java.util.Locale.ROOT, "%.1f", Math.max(0.0D, value));
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "item" : value.toLowerCase(Locale.ROOT);
    }
}
