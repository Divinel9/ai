package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class SmeltingBatchOptimizer {
    static final int COAL_SMELT_COUNT = 8;
    static final int WOOD_SMELT_COUNT = 1;
    static final int LAVA_BUCKET_SMELT_COUNT = 100;
    private static final Map<String, Integer> ITEM_PRIORITY = Map.ofEntries(
        Map.entry("ancient_debris", 100),
        Map.entry("gold_ore", 80),
        Map.entry("iron_ore", 60),
        Map.entry("raw_gold", 75),
        Map.entry("raw_iron", 55),
        Map.entry("sand", 20),
        Map.entry("cobblestone", 10)
    );

    SmeltingBatch optimizeBatch(Map<String, Integer> smeltableItems, int fuelCount) {
        if (smeltableItems == null || smeltableItems.isEmpty() || fuelCount <= 0) {
            return new SmeltingBatch(List.of(), 0, fuelCount, "smelt:batch:none");
        }
        int capacity = fuelCount * COAL_SMELT_COUNT;
        Map<String, Integer> planned = new LinkedHashMap<>();
        smeltableItems.entrySet().stream()
            .filter(entry -> entry.getValue() > 0)
            .sorted(Comparator
                .comparingInt((Map.Entry<String, Integer> entry) -> -ITEM_PRIORITY.getOrDefault(normalize(entry.getKey()), 1))
                .thenComparing(Map.Entry::getKey))
            .forEach(entry -> {
                if (capacityRemaining(planned) >= capacity) {
                    return;
                }
                int remainingCapacity = Math.max(0, capacity - capacityRemaining(planned));
                int plannedCount = Math.min(Math.max(0, entry.getValue()), remainingCapacity);
                if (plannedCount > 0) {
                    planned.put(normalize(entry.getKey()), plannedCount);
                }
            });
        int total = planned.values().stream().mapToInt(Integer::intValue).sum();
        int usedFuel = (int) Math.ceil(total / (double) COAL_SMELT_COUNT);
        String top = planned.isEmpty() ? "none" : planned.keySet().iterator().next();
        return new SmeltingBatch(List.copyOf(planned.entrySet().stream().map(entry -> entry.getKey() + "=" + entry.getValue()).toList()), usedFuel, fuelCount, "smelt:batch:item=" + top + ":total=" + total + ":fuel=" + usedFuel);
    }

    private static int capacityRemaining(Map<String, Integer> planned) {
        return planned.values().stream().mapToInt(Integer::intValue).sum();
    }

    record SmeltingBatch(List<String> entries, int fuelUsed, int availableFuel, String statusCode) {
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
