package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Map;

final class CropSelectionAI {
    static final int FOOD_SHORTAGE_THRESHOLD = 20;
    private static final List<String> FOOD_CROPS = List.of("wheat", "potato");
    private static final List<String> TRADE_CROPS = List.of("carrot", "beetroot");

    String recommend(Map<String, Integer> foodInventory, boolean forTrade) {
        if (forTrade && !isFoodShortage(foodInventory)) {
            return TRADE_CROPS.getFirst();
        }
        return FOOD_CROPS.getFirst();
    }

    boolean isFoodShortage(Map<String, Integer> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return true;
        }
        return inventory.values().stream().mapToInt(Integer::intValue).sum() < FOOD_SHORTAGE_THRESHOLD;
    }

    List<String> getTradeCrops() {
        return TRADE_CROPS;
    }

    String statusCode(String crop) {
        return "farming:selection:crop=" + (crop == null || crop.isBlank() ? "crop" : crop);
    }
}
