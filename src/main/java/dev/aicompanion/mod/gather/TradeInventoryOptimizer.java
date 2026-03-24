package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class TradeInventoryOptimizer {
    record InventoryPlan(int junkCount, int keepSlots, boolean needsCleanup) {}

    InventoryPlan plan(Map<String, Integer> inventory, Set<String> junkItems) {
        int junkCount = TradeTaskController.countJunkItems(inventory == null ? Map.of() : inventory, junkItems == null ? Set.of() : junkItems);
        int keepSlots = inventory == null ? 0 : inventory.size();
        return new InventoryPlan(junkCount, keepSlots, junkCount > 0);
    }

    InventoryPlan optimize(Map<String, Integer> inventory, List<String> tradePlan) {
        Map<String, Integer> safeInventory = inventory == null ? Map.of() : inventory;
        List<String> safePlan = tradePlan == null ? List.of() : tradePlan;
        int sold = getItemsToSell(safeInventory, safePlan.size() * 4).size();
        int kept = getItemsToKeep(safeInventory, safePlan).size();
        return new InventoryPlan(sold, kept, sold > 0);
    }

    List<String> getItemsToSell(Map<String, Integer> inventory, int emeraldTarget) {
        if (inventory == null || inventory.isEmpty()) {
            return List.of();
        }
        List<String> sellable = new ArrayList<>();
        int remainingTarget = Math.max(0, emeraldTarget);
        for (Map.Entry<String, Integer> entry : inventory.entrySet()) {
            if (remainingTarget <= 0) {
                break;
            }
            if (entry.getValue() != null && entry.getValue() > 0 && !TradeTaskController.TRADE_JUNK_ITEMS.contains(entry.getKey())) {
                sellable.add(entry.getKey());
                remainingTarget -= Math.max(1, entry.getValue());
            }
        }
        return List.copyOf(sellable);
    }

    List<String> getItemsToKeep(Map<String, Integer> inventory, List<String> needs) {
        if (inventory == null || inventory.isEmpty()) {
            return List.of();
        }
        Set<String> needed = Set.copyOf(needs == null ? List.of() : needs);
        return inventory.keySet().stream()
            .filter(needed::contains)
            .toList();
    }

    int getSpaceNeeded(List<String> expectedPurchases) {
        return expectedPurchases == null ? 0 : expectedPurchases.size();
    }

    String emitCode(int sold, int kept) {
        return "trade:inventory:sold=" + Math.max(0, sold) + ":kept=" + Math.max(0, kept);
    }

    String emitCode(InventoryPlan plan) {
        InventoryPlan normalized = plan == null ? new InventoryPlan(0, 0, false) : plan;
        return "trade:inventory:junk=" + normalized.junkCount()
            + ":keep_slots=" + normalized.keepSlots()
            + ":cleanup=" + normalized.needsCleanup();
    }
}
