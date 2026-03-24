package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.gather.InventoryController;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class AutoChestOrganizer {
    public static final int ORGANIZE_CATEGORY_COUNT = 6;

    public OrganizationPlan planOrganization(ServerWorld world, BlockPos chestPos) {
        if (world == null || chestPos == null) {
            return new OrganizationPlan(Map.of(), 0);
        }
        BlockEntity blockEntity = world.getBlockEntity(chestPos);
        if (!(blockEntity instanceof Inventory inventory)) {
            return new OrganizationPlan(Map.of(), 0);
        }
        Map<String, Integer> items = new LinkedHashMap<>();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            String itemId = Registries.ITEM.getId(stack.getItem()).getPath();
            items.merge(itemId, stack.getCount(), Integer::sum);
        }
        return planOrganization(items);
    }

    OrganizationPlan planOrganization(Map<String, Integer> items) {
        Map<String, Integer> categories = new LinkedHashMap<>();
        if (items != null) {
            items.forEach((item, count) -> categories.merge(classify(item), Math.max(0, count), Integer::sum));
        }
        return new OrganizationPlan(Map.copyOf(categories), categories.size());
    }

    private static String classify(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return "misc";
        }
        if (itemId.contains("pickaxe") || itemId.contains("axe") || itemId.contains("shovel")) {
            return "tools";
        }
        if (itemId.contains("bread") || itemId.contains("beef") || itemId.contains("carrot")) {
            return "food";
        }
        if (itemId.contains("ore") || itemId.contains("ingot") || itemId.contains("coal")) {
            return "resource";
        }
        if (itemId.contains("torch") || itemId.contains("plank") || itemId.contains("cobblestone")) {
            return "building";
        }
        return "misc";
    }

    public record OrganizationPlan(Map<String, Integer> categoryTotals, int categoryCount) {
        public OrganizationPlan {
            categoryTotals = categoryTotals == null ? Map.of() : Map.copyOf(categoryTotals);
            categoryCount = Math.max(0, categoryCount);
        }
    }
}
