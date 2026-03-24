package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;
import java.util.Comparator;
import java.util.List;

final class TradeProfitCalculator {
    static final double MIN_PROFIT_MARGIN = 0.2D;
    static final Map<String, Double> ITEM_VALUES = Map.of(
        "emerald", 10.0D,
        "diamond", 16.1D,
        "diamond_sword", 8.0D,
        "iron_ingot", 1.0D,
        "wheat", 0.5D,
        "bread", 3.2D
    );

    private static final Map<String, Double> EMERALD_EQUIVALENTS = Map.of(
        "emerald", 1.0D,
        "diamond", 8.0D,
        "diamond_sword", 8.0D,
        "iron_ingot", 1.0D,
        "wheat", 0.5D,
        "bread", 1.5D
    );

    double calculateProfit(String input, int inputCount, String output, int outputCount) {
        double inputValue = getItemValue(input) * Math.max(0, inputCount);
        double outputValue = getItemValue(output) * Math.max(0, outputCount);
        if (inputValue <= 0.0D) {
            return 0.0D;
        }
        return (outputValue - inputValue) / inputValue;
    }

    double getItemValue(String item) {
        if (item == null || item.isBlank()) {
            return 1.0D;
        }
        return ITEM_VALUES.getOrDefault(item.toLowerCase(Locale.ROOT), 1.0D);
    }

    double emeraldEquivalent(String item) {
        if (item == null || item.isBlank()) {
            return 1.0D;
        }
        return EMERALD_EQUIVALENTS.getOrDefault(item.toLowerCase(Locale.ROOT), 1.0D);
    }

    List<String> identifyProfitableTrades(List<String> availableOffers) {
        if (availableOffers == null) {
            return List.of();
        }
        return availableOffers.stream()
            .filter(offer -> profitMargin(offer) >= MIN_PROFIT_MARGIN)
            .sorted(Comparator.comparingDouble(this::profitMargin).reversed())
            .toList();
    }

    String emitCode(String trade, double profit) {
        return "trade:profit:route=" + (trade == null || trade.isBlank() ? "route" : trade)
            + ":ratio=" + String.format(Locale.ROOT, "%.2f", profit);
    }

    private double profitMargin(String offer) {
        if (offer == null || offer.isBlank()) {
            return 0.0D;
        }
        String[] parts = offer.split(":");
        if (parts.length < 2) {
            return 0.0D;
        }
        try {
            return Double.parseDouble(parts[1]);
        } catch (NumberFormatException ignored) {
            return 0.0D;
        }
    }
}
