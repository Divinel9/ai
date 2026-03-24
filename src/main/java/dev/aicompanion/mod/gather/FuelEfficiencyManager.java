package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Map;

final class FuelEfficiencyManager {
    static final int FUEL_COAL_ITEMS = 8;
    static final int FUEL_CHARCOAL_ITEMS = 8;
    static final int FUEL_WOOD_ITEMS = 1;
    static final int FUEL_BLAZE_ROD_ITEMS = 12;
    private static final String FUEL_STATUS_CODE = "gather:fuel";
    private static final Map<String, Integer> FUEL_VALUES = Map.of(
        "coal", FUEL_COAL_ITEMS,
        "charcoal", FUEL_CHARCOAL_ITEMS,
        "oak_planks", FUEL_WOOD_ITEMS,
        "spruce_planks", FUEL_WOOD_ITEMS,
        "birch_planks", FUEL_WOOD_ITEMS,
        "blaze_rod", FUEL_BLAZE_ROD_ITEMS
    );

    String selectOptimalFuel(Map<String, Integer> availableFuels, int smeltCount) {
        Map<String, Integer> safeFuels = availableFuels == null ? Map.of() : new LinkedHashMap<>(availableFuels);
        int requiredSmelts = Math.max(0, smeltCount);
        if (safeFuels.isEmpty() || requiredSmelts <= 0) {
            return "";
        }
        String bestFuel = "";
        int bestWaste = Integer.MAX_VALUE;
        int bestAvailable = 0;
        for (Map.Entry<String, Integer> entry : safeFuels.entrySet()) {
            int perUnit = FUEL_VALUES.getOrDefault(entry.getKey(), 0);
            if (perUnit <= 0 || entry.getValue() <= 0) {
                continue;
            }
            int capacity = perUnit * entry.getValue();
            if (capacity < requiredSmelts) {
                continue;
            }
            int waste = capacity - requiredSmelts;
            if (waste < bestWaste || (waste == bestWaste && capacity < bestAvailable)) {
                bestFuel = entry.getKey();
                bestWaste = waste;
                bestAvailable = capacity;
            }
        }
        if (bestFuel.isBlank()) {
            bestFuel = safeFuels.entrySet().stream()
                .filter(entry -> FUEL_VALUES.containsKey(entry.getKey()) && entry.getValue() > 0)
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("");
            if (bestFuel.isBlank()) {
                return "";
            }
            bestWaste = Math.max(0, FUEL_VALUES.getOrDefault(bestFuel, 0) * safeFuels.getOrDefault(bestFuel, 0) - requiredSmelts);
        }
        return FUEL_STATUS_CODE
            + ":item=" + bestFuel
            + ":smelt=" + requiredSmelts
            + ":waste=" + Math.max(0, bestWaste);
    }
}
