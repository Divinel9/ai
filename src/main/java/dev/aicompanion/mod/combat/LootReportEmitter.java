package dev.aicompanion.mod.combat;

import java.util.Map;
import java.util.stream.Collectors;

public final class LootReportEmitter {
    static final int MAX_REPORT_ITEMS = 5;
    static final String LOOT_REPORT_CODE = "combat.loot_report";
    static final String LOOT_RARE_CODE = "combat.loot_rare";
    static final int RARE_ITEM_THRESHOLD = 1;
    private static final String LOOT_BEST_CODE = "combat.loot_best";

    public String emitLootReport(Map<String, Integer> lootMap) {
        if (lootMap == null || lootMap.isEmpty()) {
            return "combat:loot_report:none";
        }
        return "combat:loot_report:" + lootMap.entrySet().stream()
            .limit(MAX_REPORT_ITEMS)
            .map(entry -> formatLootEntry(entry.getKey(), entry.getValue()))
            .collect(Collectors.joining(","));
    }

    public String formatLootEntry(String itemId, int count) {
        return itemId + ":" + count;
    }

    public String emitLootReport(int itemCount, boolean hasRareItem) {
        return (hasRareItem && itemCount >= RARE_ITEM_THRESHOLD ? LOOT_RARE_CODE : LOOT_REPORT_CODE) + ":count=" + itemCount;
    }

    public String emitLootReport(int itemCount, boolean hasRareItem, String bestItemType) {
        String normalizedBestItem = bestItemType == null || bestItemType.isBlank() ? "unknown" : bestItemType;
        if (hasRareItem) {
            return LOOT_RARE_CODE + ":count=" + itemCount + ":best=" + normalizedBestItem;
        }
        if (!"unknown".equals(normalizedBestItem)) {
            return LOOT_BEST_CODE + ":count=" + itemCount + ":best=" + normalizedBestItem;
        }
        return LOOT_REPORT_CODE + ":count=" + itemCount;
    }
}
