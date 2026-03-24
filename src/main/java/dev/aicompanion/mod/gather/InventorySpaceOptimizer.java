package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

public final class InventorySpaceOptimizer {
    static final int INVENTORY_SLOTS = 36;
    static final int COBBLESTONE_DROP_THRESHOLD = 128;
    static final int DIRT_DROP_THRESHOLD = 64;
    static final int GRAVEL_DROP_THRESHOLD = 64;
    private static final Set<Item> LOW_VALUE_BULK = Set.of(
        Items.COBBLESTONE, Items.DIRT, Items.GRAVEL, Items.NETHERRACK, Items.ANDESITE, Items.DIORITE, Items.GRANITE
    );

    public record SpaceReport(int usedSlots, int freeSlots, int totalItems, String statusCode) {}
    public record DropSuggestion(Item item, int dropCount, String reason, String statusCode) {}
    public record ChestStoreSuggestion(List<Item> itemsToStore, int estimatedSlotsFreed, String statusCode) {}

    public SpaceReport analyzeSpace(Map<Item, Integer> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return new SpaceReport(0, INVENTORY_SLOTS, 0, "inventory:space:empty");
        }
        try {
            int usedSlots = 0;
            int totalItems = 0;
            for (Map.Entry<Item, Integer> entry : inventory.entrySet()) {
                int count = Math.max(0, entry.getValue());
                int maxStack = Math.max(1, entry.getKey().getMaxCount());
                usedSlots += (int) Math.ceil((double) count / maxStack);
                totalItems += count;
            }
            int freeSlots = Math.max(0, INVENTORY_SLOTS - usedSlots);
            return new SpaceReport(usedSlots, freeSlots, totalItems,
                "inventory:space:used=" + usedSlots + ":free=" + freeSlots);
        } catch (Exception e) {
            return new SpaceReport(0, INVENTORY_SLOTS, 0, "inventory:space:error");
        }
    }

    public List<DropSuggestion> suggestDrops(Map<Item, Integer> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return List.of();
        }
        try {
            List<DropSuggestion> suggestions = new ArrayList<>();
            for (Map.Entry<Item, Integer> entry : inventory.entrySet()) {
                Item item = entry.getKey();
                int count = Math.max(0, entry.getValue());
                if (item == Items.COBBLESTONE && count > COBBLESTONE_DROP_THRESHOLD) {
                    int drop = count - COBBLESTONE_DROP_THRESHOLD;
                    suggestions.add(new DropSuggestion(item, drop, "excess cobblestone",
                        "inventory:drop:item=cobblestone:count=" + drop));
                } else if (item == Items.DIRT && count > DIRT_DROP_THRESHOLD) {
                    int drop = count - DIRT_DROP_THRESHOLD;
                    suggestions.add(new DropSuggestion(item, drop, "excess dirt",
                        "inventory:drop:item=dirt:count=" + drop));
                } else if (item == Items.GRAVEL && count > GRAVEL_DROP_THRESHOLD) {
                    int drop = count - GRAVEL_DROP_THRESHOLD;
                    suggestions.add(new DropSuggestion(item, drop, "excess gravel",
                        "inventory:drop:item=gravel:count=" + drop));
                }
            }
            return List.copyOf(suggestions);
        } catch (Exception e) {
            return List.of();
        }
    }

    public ChestStoreSuggestion suggestChestStorage(Map<Item, Integer> inventory, int freeSlots) {
        if (inventory == null || inventory.isEmpty() || freeSlots > 8) {
            return new ChestStoreSuggestion(List.of(), 0, "inventory:chest_store:not_needed");
        }
        try {
            InventoryValueEstimator estimator = new InventoryValueEstimator();
            List<Item> toStore = inventory.keySet().stream()
                .filter(LOW_VALUE_BULK::contains)
                .sorted(Comparator.comparingInt(estimator::estimateValue))
                .toList();
            int slotsFreed = 0;
            for (Item item : toStore) {
                int count = Math.max(0, inventory.getOrDefault(item, 0));
                slotsFreed += (int) Math.ceil((double) count / Math.max(1, item.getMaxCount()));
            }
            return new ChestStoreSuggestion(toStore, slotsFreed,
                "inventory:chest_store:items=" + toStore.size() + ":freed=" + slotsFreed);
        } catch (Exception e) {
            return new ChestStoreSuggestion(List.of(), 0, "inventory:chest_store:error");
        }
    }

    public boolean isInventoryFull(Map<Item, Integer> inventory) {
        SpaceReport report = analyzeSpace(inventory);
        return report.freeSlots() <= 0;
    }

    public boolean shouldDropLowValue(Map<Item, Integer> inventory) {
        return !suggestDrops(inventory).isEmpty();
    }
}
