package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Map;
import java.util.Locale;

final class TradeSurplusIdentifier {
    static final double SURPLUS_RATIO = 1.5D;
    static final int MIN_KEEP_AMOUNT = 16;
    static final int MAX_SURPLUS_TYPES = 10;

    List<String> identifySurplus(Map<String, Integer> inventory, Map<String, Integer> needs) {
        Map<String, Integer> safeInventory = inventory == null ? Map.of() : inventory;
        Map<String, Integer> safeNeeds = needs == null ? Map.of() : needs;
        return safeInventory.entrySet().stream()
            .filter(entry -> entry.getValue() > Math.max(MIN_KEEP_AMOUNT, (int) Math.ceil(safeNeeds.getOrDefault(entry.getKey(), 0) * SURPLUS_RATIO)))
            .map(Map.Entry::getKey)
            .map(this::normalize)
            .sorted()
            .limit(MAX_SURPLUS_TYPES)
            .toList();
    }

    String emitCode(List<String> items) {
        List<String> safeItems = items == null ? List.of() : items;
        String first = safeItems.isEmpty() ? "none" : safeItems.getFirst();
        return "trade:surplus:count=" + safeItems.size() + ":first=" + first;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "item" : value.toLowerCase(Locale.ROOT);
    }
}
