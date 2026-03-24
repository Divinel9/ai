package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

public final class InventoryFoodManager {
    static final int LOW_FOOD_THRESHOLD = 5;
    static final int CRITICAL_FOOD_THRESHOLD = 2;
    static final int HUNGER_AUTO_EAT_THRESHOLD = 14;
    private static final Map<Item, Integer> FOOD_SATURATION = Map.ofEntries(
        Map.entry(Items.GOLDEN_CARROT, 95),
        Map.entry(Items.COOKED_BEEF, 90),
        Map.entry(Items.COOKED_PORKCHOP, 88),
        Map.entry(Items.COOKED_MUTTON, 82),
        Map.entry(Items.COOKED_SALMON, 78),
        Map.entry(Items.COOKED_CHICKEN, 75),
        Map.entry(Items.COOKED_COD, 70),
        Map.entry(Items.BREAD, 60),
        Map.entry(Items.BAKED_POTATO, 55),
        Map.entry(Items.BEETROOT_SOUP, 50),
        Map.entry(Items.MUSHROOM_STEW, 50),
        Map.entry(Items.CARROT, 35),
        Map.entry(Items.APPLE, 30),
        Map.entry(Items.MELON_SLICE, 20),
        Map.entry(Items.SWEET_BERRIES, 15),
        Map.entry(Items.DRIED_KELP, 10),
        Map.entry(Items.ROTTEN_FLESH, 5)
    );

    public record FoodReport(int totalFood, int uniqueTypes, Item bestFood, String statusCode) {}
    public record EatSuggestion(Item food, int saturation, String statusCode) {}

    public FoodReport analyzeFoodSupply(Map<Item, Integer> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return new FoodReport(0, 0, null, "food:supply:empty");
        }
        try {
            int totalFood = 0;
            int uniqueTypes = 0;
            Item bestFood = null;
            int bestSaturation = 0;
            for (Map.Entry<Item, Integer> entry : inventory.entrySet()) {
                int sat = FOOD_SATURATION.getOrDefault(entry.getKey(), 0);
                if (sat > 0) {
                    totalFood += Math.max(0, entry.getValue());
                    uniqueTypes++;
                    if (sat > bestSaturation) {
                        bestSaturation = sat;
                        bestFood = entry.getKey();
                    }
                }
            }
            String level = totalFood <= CRITICAL_FOOD_THRESHOLD ? "critical"
                : totalFood <= LOW_FOOD_THRESHOLD ? "low" : "ok";
            return new FoodReport(totalFood, uniqueTypes, bestFood,
                "food:supply:total=" + totalFood + ":level=" + level);
        } catch (Exception e) {
            return new FoodReport(0, 0, null, "food:supply:error");
        }
    }

    public EatSuggestion suggestBestFood(Map<Item, Integer> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return new EatSuggestion(null, 0, "food:eat:none");
        }
        try {
            return inventory.entrySet().stream()
                .filter(e -> FOOD_SATURATION.containsKey(e.getKey()) && e.getValue() > 0)
                .max(Comparator.comparingInt(e -> FOOD_SATURATION.getOrDefault(e.getKey(), 0)))
                .map(e -> new EatSuggestion(e.getKey(), FOOD_SATURATION.get(e.getKey()),
                    "food:eat:item=" + itemName(e.getKey())))
                .orElse(new EatSuggestion(null, 0, "food:eat:none"));
        } catch (Exception e) {
            return new EatSuggestion(null, 0, "food:eat:error");
        }
    }

    public boolean isLowFood(Map<Item, Integer> inventory) {
        FoodReport report = analyzeFoodSupply(inventory);
        return report.totalFood() <= LOW_FOOD_THRESHOLD;
    }

    public boolean isCriticalFood(Map<Item, Integer> inventory) {
        FoodReport report = analyzeFoodSupply(inventory);
        return report.totalFood() <= CRITICAL_FOOD_THRESHOLD;
    }

    public boolean shouldAutoEat(int hungerLevel) {
        return hungerLevel >= HUNGER_AUTO_EAT_THRESHOLD;
    }

    public List<Item> getFoodsByPriority(Map<Item, Integer> inventory) {
        if (inventory == null) {
            return List.of();
        }
        return inventory.keySet().stream()
            .filter(FOOD_SATURATION::containsKey)
            .sorted(Comparator.comparingInt((Item i) -> -FOOD_SATURATION.getOrDefault(i, 0)))
            .toList();
    }

    public int getSaturation(Item item) {
        return FOOD_SATURATION.getOrDefault(item, 0);
    }

    private static String itemName(Item item) {
        try {
            return net.minecraft.registry.Registries.ITEM.getId(item).getPath();
        } catch (Exception e) {
            return "";
        }
    }
}
