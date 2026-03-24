package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public final class InventoryOrganizer {
    static final int SORT_CATEGORY_TOOLS = 0;
    static final int SORT_CATEGORY_WEAPONS = 1;
    static final int SORT_CATEGORY_BLOCKS = 2;
    static final int SORT_CATEGORY_FOOD = 3;
    static final int SORT_CATEGORY_OTHER = 4;
    static final int CONSOLIDATION_MIN_PARTIAL_STACKS = 2;
    static final int AUTO_ORGANIZE_EMPTY_THRESHOLD = 3;
    static final long AUTO_ORGANIZE_COOLDOWN_TICKS = 2400L;

    enum ItemCategory { TOOL, WEAPON, BLOCK, FOOD, OTHER, JUNK }

    List<ItemStack> optimizeSlots(List<ItemStack> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return List.of();
        }
        return consolidateStacks(inventory).stream()
            .sorted(Comparator
                .comparingInt((ItemStack stack) -> categoryOrder(categorize(itemId(stack))))
                .thenComparing((ItemStack stack) -> itemId(stack))
                .thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed()))
            .map(ItemStack::copy)
            .toList();
    }

    List<ItemStack> consolidateStacks(List<ItemStack> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return List.of();
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        Map<String, Item> items = new LinkedHashMap<>();
        Map<String, Integer> partialStacks = new LinkedHashMap<>();
        for (ItemStack stack : inventory) {
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            String itemId = itemId(stack);
            counts.merge(itemId, stack.getCount(), Integer::sum);
            items.putIfAbsent(itemId, stack.getItem());
            if (stack.getCount() < stack.getMaxCount()) {
                partialStacks.merge(itemId, 1, Integer::sum);
            }
        }
        List<ItemStack> consolidated = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            Item item = items.get(entry.getKey());
            if (item == null) {
                continue;
            }
            int total = Math.max(0, entry.getValue());
            int partialCount = partialStacks.getOrDefault(entry.getKey(), 0);
            if (item.getMaxCount() <= 1 || partialCount < CONSOLIDATION_MIN_PARTIAL_STACKS) {
                int remaining = total;
                while (remaining > 0) {
                    int moved = Math.min(item.getMaxCount(), remaining);
                    consolidated.add(new ItemStack(item, moved));
                    remaining -= moved;
                }
                continue;
            }
            int remaining = total;
            while (remaining > 0) {
                int moved = Math.min(item.getMaxCount(), remaining);
                consolidated.add(new ItemStack(item, moved));
                remaining -= moved;
            }
        }
        return List.copyOf(consolidated);
    }

    ItemCategory categorize(String itemId) {
        String normalized = itemId == null ? "" : itemId.toLowerCase(Locale.ROOT);
        if (normalized.contains("pickaxe") || normalized.contains("axe") || normalized.contains("shovel") || normalized.contains("hoe")) {
            return ItemCategory.TOOL;
        }
        if (normalized.contains("sword") || normalized.contains("bow") || normalized.contains("crossbow")) {
            return ItemCategory.WEAPON;
        }
        if (normalized.endsWith("_planks")
            || normalized.endsWith("_log")
            || normalized.endsWith("_wood")
            || normalized.endsWith("_stone")
            || normalized.endsWith("_bricks")
            || normalized.endsWith("_ore")
            || normalized.contains("cobblestone")
            || normalized.contains("sand")
            || normalized.contains("dirt")) {
            return ItemCategory.BLOCK;
        }
        if (normalized.contains("bread") || normalized.contains("cooked_") || normalized.contains("apple") || normalized.contains("carrot") || normalized.contains("potato")) {
            return ItemCategory.FOOD;
        }
        if (normalized.equals("glass_bottle") || normalized.equals("bowl") || normalized.equals("rotten_flesh") || normalized.equals("poisonous_potato")) {
            return ItemCategory.JUNK;
        }
        return ItemCategory.OTHER;
    }

    List<String> getJunkItems(List<String> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return List.of();
        }
        return inventory.stream().filter(item -> categorize(item) == ItemCategory.JUNK).distinct().sorted().toList();
    }

    String emitCode(int junkCount) {
        return "utility:inventory:junk=" + Math.max(0, junkCount);
    }

    boolean shouldAutoOrganize(int emptySlots, long lastOrganizeTick, long currentTick) {
        return emptySlots <= AUTO_ORGANIZE_EMPTY_THRESHOLD
            && Math.max(0L, currentTick - Math.max(0L, lastOrganizeTick)) >= AUTO_ORGANIZE_COOLDOWN_TICKS;
    }

    private static int categoryOrder(ItemCategory category) {
        return switch (category == null ? ItemCategory.OTHER : category) {
            case TOOL -> SORT_CATEGORY_TOOLS;
            case WEAPON -> SORT_CATEGORY_WEAPONS;
            case BLOCK -> SORT_CATEGORY_BLOCKS;
            case FOOD -> SORT_CATEGORY_FOOD;
            case JUNK, OTHER -> SORT_CATEGORY_OTHER;
        };
    }

    private static String itemId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "";
        }
        return net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
    }
}
