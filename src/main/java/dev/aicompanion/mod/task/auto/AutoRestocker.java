package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public final class AutoRestocker {
    public static final int RESTOCK_MIN_TORCH = 16;
    private static final Map<String, Integer> MINIMUM_ITEM_COUNTS = Map.ofEntries(
        Map.entry("torch", RESTOCK_MIN_TORCH),
        Map.entry("bread", 8),
        Map.entry("food", 8),
        Map.entry("pickaxe", 1),
        Map.entry("shovel", 1),
        Map.entry("cobblestone", 32)
    );

    public RestockPlan planRestock(CompanionEntity companion, BlockPos storagePos, List<String> essentialItems) {
        BlockPos targetStorage = storagePos == null ? BlockPos.ORIGIN : storagePos.toImmutable();
        if (companion == null || companion.getInventoryController() == null || essentialItems == null || essentialItems.isEmpty()) {
            return new RestockPlan(targetStorage, Map.of(), 0);
        }
        Map<String, Integer> requests = new LinkedHashMap<>();
        for (String item : essentialItems) {
            String normalized = normalizeItem(item);
            if (normalized.isBlank()) {
                continue;
            }
            int targetMinimum = MINIMUM_ITEM_COUNTS.getOrDefault(normalized, 1);
            int currentCount = companion.getInventoryController().countMatchingTarget(normalized);
            int needed = Math.max(0, targetMinimum - currentCount);
            if (needed > 0) {
                requests.put(normalized, needed);
            }
        }
        int totalRequested = requests.values().stream().mapToInt(Integer::intValue).sum();
        return new RestockPlan(targetStorage, Map.copyOf(requests), totalRequested);
    }

    private static String normalizeItem(String item) {
        return item == null ? "" : item.trim().toLowerCase(Locale.ROOT);
    }

    public record RestockPlan(BlockPos storagePos, Map<String, Integer> requests, int totalRequested) {
        public RestockPlan {
            storagePos = storagePos == null ? BlockPos.ORIGIN : storagePos.toImmutable();
            requests = requests == null ? Map.of() : Map.copyOf(requests);
            totalRequested = Math.max(0, totalRequested);
        }
    }
}
