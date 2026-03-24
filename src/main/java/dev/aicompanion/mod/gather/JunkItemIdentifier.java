package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.item.ItemStack;

final class JunkItemIdentifier {
    static final int JUNK_VALUE_THRESHOLD = 5;
    static final String JUNK_ITEMS_CODE = "junk.common_items";
    static final String DISPOSAL_DROP = "disposal.drop";
    static final String DISPOSAL_CHEST = "disposal.chest";

    Map<String, Integer> identifyJunk(List<ItemStack> inventory, Map<String, Integer> reservedItems) {
        if (inventory == null || inventory.isEmpty()) {
            return Map.of();
        }
        Map<String, Integer> junk = new LinkedHashMap<>();
        for (ItemStack stack : inventory) {
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            String itemId = itemId(stack);
            int reserved = reservedItems == null ? 0 : reservedItems.getOrDefault(itemId, 0);
            if (reserved > 0) {
                continue;
            }
            if (value(itemId) <= JUNK_VALUE_THRESHOLD) {
                junk.merge(itemId, stack.getCount(), Integer::sum);
            }
        }
        return Map.copyOf(junk);
    }

    String getDisposalAction(String itemType, boolean hasNearbyChest) {
        if (itemType == null || itemType.isBlank()) {
            return "";
        }
        return hasNearbyChest ? DISPOSAL_CHEST : DISPOSAL_DROP;
    }

    private static int value(String itemId) {
        return switch (itemId) {
            case "diamond", "emerald", "netherite_scrap", "gold_ingot" -> 100;
            case "iron_ingot", "coal", "oak_log", "spruce_log", "bread", "cooked_beef" -> 10;
            case "rotten_flesh", "poisonous_potato", "dirt", "cobblestone", "sand", "gravel" -> 1;
            default -> 5;
        };
    }

    private static String itemId(ItemStack stack) {
        return net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
    }
}
