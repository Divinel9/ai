package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.memory.MemorySystem;
import java.util.List;
import java.util.Locale;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;

final class ChestCategorizer {
    static final String CATEGORY_TOOLS = "chest.tools";
    static final String CATEGORY_BLOCKS = "chest.blocks";
    static final String CATEGORY_FOOD = "chest.food";
    static final String CATEGORY_VALUABLES = "chest.valuables";
    static final String CATEGORY_MIXED = "chest.mixed";
    static final int MAX_REMEMBERED_CHESTS = 50;
    private static final int VALUABLE_SCORE_THRESHOLD = 40;

    private final InventoryOrganizer inventoryOrganizer = new InventoryOrganizer();

    String categorizeChest(BlockPos chestPos, List<ItemStack> contents) {
        if (contents == null || contents.isEmpty()) {
            return CATEGORY_MIXED;
        }
        int toolScore = 0;
        int blockScore = 0;
        int foodScore = 0;
        int valuableScore = 0;
        for (ItemStack stack : contents) {
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            String itemId = normalize(itemId(stack));
            int count = Math.max(1, stack.getCount());
            if (isValuable(itemId)) {
                valuableScore += count;
                continue;
            }
            switch (this.inventoryOrganizer.categorize(itemId)) {
                case TOOL, WEAPON -> toolScore += count;
                case BLOCK -> blockScore += count;
                case FOOD -> foodScore += count;
                default -> {
                    blockScore += Math.max(1, count / 2);
                    foodScore += 0;
                }
            }
        }
        if (valuableScore >= VALUABLE_SCORE_THRESHOLD || (valuableScore > 0 && valuableScore >= toolScore && valuableScore >= blockScore && valuableScore >= foodScore)) {
            return CATEGORY_VALUABLES;
        }
        if (toolScore > 0 && toolScore >= blockScore && toolScore >= foodScore) {
            return CATEGORY_TOOLS;
        }
        if (foodScore > 0 && foodScore >= blockScore) {
            return CATEGORY_FOOD;
        }
        if (blockScore > 0) {
            return CATEGORY_BLOCKS;
        }
        return CATEGORY_MIXED;
    }

    void rememberChestCategory(BlockPos chestPos, String category, MemorySystem memory) {
        if (chestPos == null || memory == null) {
            return;
        }
        memory.rememberChestCategory(chestPos, normalizeCategory(category), 0L);
    }

    static String normalizeCategory(String category) {
        String normalized = normalize(category);
        if (normalized.isBlank()) {
            return CATEGORY_MIXED;
        }
        if (!normalized.startsWith("chest.")) {
            return "chest." + normalized;
        }
        return normalized;
    }

    static String categoryForItem(String itemId) {
        String normalized = normalize(itemId);
        if (normalized.isBlank()) {
            return CATEGORY_MIXED;
        }
        if (isValuable(normalized)) {
            return CATEGORY_VALUABLES;
        }
        InventoryOrganizer organizer = new InventoryOrganizer();
        return switch (organizer.categorize(normalized)) {
            case TOOL, WEAPON -> CATEGORY_TOOLS;
            case FOOD -> CATEGORY_FOOD;
            case BLOCK -> CATEGORY_BLOCKS;
            default -> CATEGORY_MIXED;
        };
    }

    private static boolean isValuable(String itemId) {
        return itemId.equals("diamond")
            || itemId.equals("emerald")
            || itemId.equals("netherite_ingot")
            || itemId.equals("netherite_scrap")
            || itemId.equals("ancient_debris");
    }

    private static String itemId(ItemStack stack) {
        return net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
