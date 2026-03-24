package dev.aicompanion.mod.gather;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;

final class ResourceDashboard {
    static final String DASHBOARD_CODE = "resource.dashboard";

    String generateDashboardData(List<ItemStack> inventory, List<BlockPos> knownChests) {
        List<ItemStack> safeInventory = inventory == null ? List.of() : inventory.stream()
            .filter(stack -> stack != null && !stack.isEmpty())
            .toList();
        List<BlockPos> safeChests = knownChests == null ? List.of() : knownChests.stream()
            .filter(pos -> pos != null)
            .map(BlockPos::toImmutable)
            .distinct()
            .toList();
        int totalItems = safeInventory.stream().mapToInt(ItemStack::getCount).sum();
        String topItem = safeInventory.stream()
            .max(java.util.Comparator.comparingInt(ItemStack::getCount))
            .map(stack -> net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath())
            .orElse("none");
        return DASHBOARD_CODE
            + ":stacks=" + safeInventory.size()
            + ":items=" + totalItems
            + ":chests=" + safeChests.size()
            + ":top=" + topItem;
    }
}
