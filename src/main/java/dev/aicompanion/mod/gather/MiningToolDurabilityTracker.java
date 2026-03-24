package dev.aicompanion.mod.gather;

import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

public final class MiningToolDurabilityTracker {
    public ToolPlan plan(ItemStack tool, String query) {
        return plan(tool, query, 0);
    }

    public ToolPlan plan(ItemStack tool, String query, int reservePickaxes) {
        if (tool == null || tool.isEmpty()) {
            return new ToolPlan("none", 0, true, Math.max(0, reservePickaxes), "gather:mining:tool:item=none:remaining=0:replace=true:reserve=" + Math.max(0, reservePickaxes));
        }
        String itemId = Registries.ITEM.getId(tool.getItem()).getPath();
        int remaining = tool.isDamageable() ? Math.max(0, tool.getMaxDamage() - tool.getDamage()) : Integer.MAX_VALUE;
        boolean replace = tool.isDamageable() && remaining <= Math.max(8, tool.getMaxDamage() / 10);
        String statusCode = "gather:mining:tool:item=" + itemId
            + ":remaining=" + (remaining == Integer.MAX_VALUE ? 9999 : remaining)
            + ":replace=" + replace
            + ":reserve=" + Math.max(0, reservePickaxes)
            + ":query=" + (query == null || query.isBlank() ? "none" : query);
        return new ToolPlan(itemId, remaining == Integer.MAX_VALUE ? 9999 : remaining, replace, Math.max(0, reservePickaxes), statusCode);
    }

    public record ToolPlan(String itemId, int remaining, boolean shouldReplace, int reservePickaxes, String statusCode) {
        public ToolPlan {
            itemId = itemId == null || itemId.isBlank() ? "none" : itemId;
            remaining = Math.max(0, remaining);
            reservePickaxes = Math.max(0, reservePickaxes);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:tool:item=none:remaining=0:replace=true:reserve=0"
                : statusCode;
        }
    }
}
