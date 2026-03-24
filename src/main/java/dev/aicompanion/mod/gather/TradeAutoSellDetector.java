package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;
import java.util.Map;

final class TradeAutoSellDetector {
    static final int AUTO_SELL_THRESHOLD = 128;

    List<String> detectAutoSellCandidates(Map<String, Integer> inventory, int threshold) {
        Map<String, Integer> safeInventory = inventory == null ? Map.of() : inventory;
        int targetThreshold = Math.max(0, threshold);
        return safeInventory.entrySet().stream()
            .filter(entry -> Math.max(0, entry.getValue()) >= targetThreshold)
            .map(Map.Entry::getKey)
            .map(this::normalize)
            .sorted()
            .toList();
    }

    String emitCode(List<String> items) {
        List<String> safeItems = items == null ? List.of() : items;
        String first = safeItems.isEmpty() ? "none" : safeItems.getFirst();
        return "trade:auto_sell:candidates=" + safeItems.size() + ":first=" + first;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "item" : value.toLowerCase(Locale.ROOT);
    }
}
