package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;

public final class CraftingMaterialGatherer {
    static final int GATHER_SEARCH_RADIUS = 64;

    public record MissingMaterial(String name, int needed, String source, String statusCode) {}
    public record GatherPlan(List<MissingMaterial> materials, BlockPos returnStation,
                             int totalNeeded, String statusCode) {}
    public record GatherProgress(int gathered, int total, boolean complete, String statusCode) {}

    private static final Map<String, String> MATERIAL_SOURCES = Map.ofEntries(
            Map.entry("oak_log", "trees"),
            Map.entry("oak_planks", "craft from oak_log"),
            Map.entry("cobblestone", "mine stone"),
            Map.entry("iron_ingot", "smelt raw_iron"),
            Map.entry("gold_ingot", "smelt raw_gold"),
            Map.entry("diamond", "mine diamond_ore"),
            Map.entry("coal", "mine coal_ore"),
            Map.entry("stick", "craft from oak_planks"),
            Map.entry("iron_ore", "mine underground"),
            Map.entry("raw_iron", "mine iron_ore"),
            Map.entry("raw_gold", "mine gold_ore"),
            Map.entry("wheat", "harvest wheat farm"),
            Map.entry("sand", "dig near water"),
            Map.entry("gravel", "dig underground")
    );

    private int totalNeeded;
    private int totalGathered;
    private BlockPos returnStation;

    public GatherPlan identifyMissing(Map<Item, Integer> inventory, String targetItem) {
        if (inventory == null || targetItem == null || targetItem.isBlank()) {
            return new GatherPlan(List.of(), null, 0, "gather:plan:invalid");
        }
        try {
            CraftingRecipeResolver resolver = new CraftingRecipeResolver();
            CraftingRecipeResolver.ResolveResult resolved = resolver.findRecipe(targetItem);
            if (!resolved.found() || resolved.recipe() == null) {
                return new GatherPlan(List.of(), null, 0,
                        "gather:plan:unknown_recipe=" + targetItem);
            }
            List<MissingMaterial> missing = new ArrayList<>();
            int total = 0;
            for (Map.Entry<Item, Integer> ing : resolved.recipe().ingredients().entrySet()) {
                String ingName = itemName(ing.getKey());
                int have = inventory.getOrDefault(ing.getKey(), 0);
                int need = ing.getValue() - have;
                if (need > 0) {
                    String source = MATERIAL_SOURCES.getOrDefault(ingName, "unknown");
                    missing.add(new MissingMaterial(ingName, need, source,
                            "gather:missing:item=" + ingName + ":need=" + need));
                    total += need;
                }
            }
            this.totalNeeded = total;
            this.totalGathered = 0;
            return new GatherPlan(List.copyOf(missing), returnStation, total,
                    "gather:plan:missing=" + missing.size() + ":total=" + total);
        } catch (Exception e) {
            return new GatherPlan(List.of(), null, 0, "gather:plan:error");
        }
    }

    public GatherPlan identifyMissingForCount(Map<Item, Integer> inventory, String targetItem, int count) {
        if (count <= 0) {
            return identifyMissing(inventory, targetItem);
        }
        try {
            CraftingRecipeResolver resolver = new CraftingRecipeResolver();
            CraftingRecipeResolver.ResolveResult resolved = resolver.findRecipe(targetItem);
            if (!resolved.found() || resolved.recipe() == null) {
                return new GatherPlan(List.of(), null, 0,
                        "gather:plan:unknown_recipe=" + targetItem);
            }
            List<MissingMaterial> missing = new ArrayList<>();
            int total = 0;
            for (Map.Entry<Item, Integer> ing : resolved.recipe().ingredients().entrySet()) {
                String ingName = itemName(ing.getKey());
                int have = inventory.getOrDefault(ing.getKey(), 0);
                int need = ing.getValue() * count - have;
                if (need > 0) {
                    String source = MATERIAL_SOURCES.getOrDefault(ingName, "unknown");
                    missing.add(new MissingMaterial(ingName, need, source,
                            "gather:missing:item=" + ingName + ":need=" + need));
                    total += need;
                }
            }
            this.totalNeeded = total;
            this.totalGathered = 0;
            return new GatherPlan(List.copyOf(missing), returnStation, total,
                    "gather:plan:missing=" + missing.size() + ":total=" + total);
        } catch (Exception e) {
            return new GatherPlan(List.of(), null, 0, "gather:plan:error");
        }
    }

    public void setReturnStation(BlockPos pos) {
        this.returnStation = pos == null ? null : pos.toImmutable();
    }

    public BlockPos getReturnStation() {
        return returnStation;
    }

    public GatherProgress reportGathered(int count) {
        try {
            totalGathered = Math.min(totalNeeded, totalGathered + Math.max(0, count));
            boolean complete = totalGathered >= totalNeeded;
            return new GatherProgress(totalGathered, totalNeeded, complete,
                    "gather:progress:done=" + totalGathered + ":total=" + totalNeeded
                            + ":complete=" + complete);
        } catch (Exception e) {
            return new GatherProgress(totalGathered, totalNeeded, false, "gather:progress:error");
        }
    }

    public boolean isComplete() {
        return totalGathered >= totalNeeded && totalNeeded > 0;
    }

    public String sourceFor(String material) {
        if (material == null) {
            return "unknown";
        }
        return MATERIAL_SOURCES.getOrDefault(material.toLowerCase(Locale.ROOT), "unknown");
    }

    private static String itemName(Item item) {
        try {
            return net.minecraft.registry.Registries.ITEM.getId(item).getPath();
        } catch (Exception e) {
            return "";
        }
    }
}
