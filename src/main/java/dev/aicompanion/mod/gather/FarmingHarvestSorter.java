package dev.aicompanion.mod.gather;

import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

final class FarmingHarvestSorter {
    enum HarvestCategory { SEED, FOOD, TRADE, CRAFT_MATERIAL }

    HarvestCategory sort(ItemStack harvest) {
        if (harvest == null || harvest.isEmpty()) {
            return HarvestCategory.CRAFT_MATERIAL;
        }
        String itemId = Registries.ITEM.getId(harvest.getItem()).getPath();
        if (itemId.contains("seed")) {
            return HarvestCategory.SEED;
        }
        if (itemId.equals("wheat") || itemId.equals("carrot") || itemId.equals("potato") || itemId.equals("beetroot")) {
            return HarvestCategory.TRADE;
        }
        if (itemId.startsWith("cooked_") || itemId.equals("bread")) {
            return HarvestCategory.FOOD;
        }
        return HarvestCategory.CRAFT_MATERIAL;
    }

    String emitCode(HarvestCategory category) {
        HarvestCategory normalized = category == null ? HarvestCategory.CRAFT_MATERIAL : category;
        return "farm:harvest_sort:category=" + normalized.name().toLowerCase(java.util.Locale.ROOT);
    }
}
