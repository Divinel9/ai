package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.Map;

final class TradeDiversificationPlanner {
    static final double MAX_SINGLE_ITEM_RATIO = 0.4D;

    String planDiversification(Map<String, Double> currentAllocation) {
        Map<String, Double> safeAllocation = currentAllocation == null ? Map.of() : currentAllocation;
        String dominant = safeAllocation.entrySet().stream()
            .max(Comparator.comparingDouble(entry -> Math.max(0.0D, entry.getValue())))
            .map(Map.Entry::getKey)
            .orElse("none");
        double ratio = Math.max(0.0D, safeAllocation.getOrDefault(dominant, 0.0D));
        String action = ratio > MAX_SINGLE_ITEM_RATIO ? "rebalance" : "keep";
        return "trade:diversification:item="
            + normalize(dominant)
            + ":ratio="
            + String.format(java.util.Locale.ROOT, "%.2f", ratio)
            + ":action="
            + action;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "none" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
