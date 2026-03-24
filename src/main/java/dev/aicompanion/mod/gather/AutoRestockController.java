package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.List;
import net.minecraft.util.math.BlockPos;

final class AutoRestockController {
    static final int RESTOCK_SEARCH_RADIUS = 100;
    static final int MAX_RESTOCK_TRIPS = 3;

    RestockPlan planRestock(String itemType, int neededCount, List<BlockPos> knownChests) {
        BlockPos chest = findNearestChestWithItem(itemType, BlockPos.ORIGIN, knownChests);
        if (chest == null || neededCount <= 0) {
            return new RestockPlan(null, 0, "gather:restock:none");
        }
        int trips = Math.min(MAX_RESTOCK_TRIPS, Math.max(1, (neededCount + 31) / 32));
        return new RestockPlan(chest, trips, "gather:restock:item=" + normalize(itemType) + ":trips=" + trips + ":pos=" + chest.toShortString().replace(", ", ","));
    }

    BlockPos findNearestChestWithItem(String itemType, BlockPos currentPos, List<BlockPos> knownChests) {
        if (currentPos == null || knownChests == null || knownChests.isEmpty()) {
            return null;
        }
        double radiusSq = (double) RESTOCK_SEARCH_RADIUS * RESTOCK_SEARCH_RADIUS;
        return knownChests.stream()
            .filter(pos -> pos != null && pos.getSquaredDistance(currentPos) <= radiusSq)
            .min(Comparator.comparingDouble(pos -> pos.getSquaredDistance(currentPos)))
            .map(BlockPos::toImmutable)
            .orElse(null);
    }

    record RestockPlan(BlockPos chestPos, int trips, String statusCode) {
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
