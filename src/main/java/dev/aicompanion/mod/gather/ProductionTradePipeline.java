package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class ProductionTradePipeline {
    record TradeConversion(String input, String output, String method) {}

    List<TradeConversion> planPipeline(List<String> products, List<String> availableTrades) {
        if (products == null || products.isEmpty() || availableTrades == null || availableTrades.isEmpty()) {
            return List.of();
        }
        List<String> normalizedProducts = products.stream().map(this::normalize).toList();
        List<String> normalizedTrades = availableTrades.stream().map(this::normalize).toList();
        List<TradeConversion> conversions = new ArrayList<>();
        if (normalizedProducts.contains("wheat") && (normalizedTrades.contains("emerald") || normalizedTrades.contains("bread"))) {
            conversions.add(new TradeConversion("wheat", "bread", "craft"));
            conversions.add(new TradeConversion("bread", "emerald", "trade"));
        }
        if (normalizedProducts.contains("iron_ingot") && normalizedTrades.contains("emerald")) {
            conversions.add(new TradeConversion("iron_ingot", "emerald", "trade"));
        }
        return conversions;
    }

    String emitCode(TradeConversion conversion) {
        if (conversion == null) {
            return "trade:pipeline:none";
        }
        return "trade:pipeline:input=" + normalize(conversion.input())
            + ":output=" + normalize(conversion.output())
            + ":method=" + normalize(conversion.method());
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "item" : value.toLowerCase(Locale.ROOT);
    }
}
