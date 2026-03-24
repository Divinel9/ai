package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

public final class InventoryMaterialTracker {
    static final int LOW_MATERIAL_THRESHOLD = 16;
    private static final Map<Item, String> BLOCK_CATEGORIES = Map.ofEntries(
        Map.entry(Items.OAK_PLANKS, "wood"), Map.entry(Items.SPRUCE_PLANKS, "wood"),
        Map.entry(Items.BIRCH_PLANKS, "wood"), Map.entry(Items.JUNGLE_PLANKS, "wood"),
        Map.entry(Items.COBBLESTONE, "stone"), Map.entry(Items.STONE, "stone"),
        Map.entry(Items.STONE_BRICKS, "stone"), Map.entry(Items.DEEPSLATE, "stone"),
        Map.entry(Items.DIRT, "earth"), Map.entry(Items.SAND, "earth"),
        Map.entry(Items.GRAVEL, "earth"), Map.entry(Items.CLAY_BALL, "earth"),
        Map.entry(Items.GLASS, "glass"), Map.entry(Items.GLASS_PANE, "glass"),
        Map.entry(Items.IRON_BLOCK, "metal"), Map.entry(Items.GOLD_BLOCK, "metal"),
        Map.entry(Items.BRICKS, "brick"), Map.entry(Items.NETHER_BRICKS, "brick")
    );

    public record MaterialCount(String category, int totalBlocks, String statusCode) {}
    public record BuildEstimate(int totalBlocks, int estimatedWallBlocks, int estimatedFloorLayers, String statusCode) {}
    public record GatherSuggestion(String material, int currentCount, int suggestedGather, String statusCode) {}

    public Map<String, Integer> countByCategory(Map<Item, Integer> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return Map.of();
        }
        try {
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (Map.Entry<Item, Integer> entry : inventory.entrySet()) {
                String category = BLOCK_CATEGORIES.getOrDefault(entry.getKey(), null);
                if (category != null) {
                    counts.merge(category, Math.max(0, entry.getValue()), Integer::sum);
                }
            }
            return Map.copyOf(counts);
        } catch (Exception e) {
            return Map.of();
        }
    }

    public int countBlocks(Map<Item, Integer> inventory, String category) {
        if (inventory == null || category == null) {
            return 0;
        }
        String normalized = category.toLowerCase(Locale.ROOT);
        return countByCategory(inventory).getOrDefault(normalized, 0);
    }

    public BuildEstimate estimateBuildCapacity(Map<Item, Integer> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return new BuildEstimate(0, 0, 0, "material:build:empty");
        }
        try {
            int totalBlocks = countByCategory(inventory).values().stream().mapToInt(Integer::intValue).sum();
            int wallBlocks = totalBlocks / 4;
            int floorLayers = totalBlocks / 64;
            return new BuildEstimate(totalBlocks, wallBlocks, floorLayers,
                "material:build:total=" + totalBlocks + ":walls=" + wallBlocks + ":floors=" + floorLayers);
        } catch (Exception e) {
            return new BuildEstimate(0, 0, 0, "material:build:error");
        }
    }

    public List<GatherSuggestion> suggestGathering(Map<Item, Integer> inventory) {
        if (inventory == null) {
            return List.of();
        }
        try {
            Map<String, Integer> counts = countByCategory(inventory);
            List<GatherSuggestion> suggestions = new java.util.ArrayList<>();
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                if (entry.getValue() < LOW_MATERIAL_THRESHOLD) {
                    int needed = 64 - entry.getValue();
                    suggestions.add(new GatherSuggestion(entry.getKey(), entry.getValue(), needed,
                        "material:gather:type=" + entry.getKey() + ":need=" + needed));
                }
            }
            return List.copyOf(suggestions);
        } catch (Exception e) {
            return List.of();
        }
    }

    public double usageRate(int previousCount, int currentCount, long elapsedTicks) {
        if (elapsedTicks <= 0) {
            return 0.0D;
        }
        int used = Math.max(0, previousCount - currentCount);
        return (double) used / elapsedTicks;
    }
}
