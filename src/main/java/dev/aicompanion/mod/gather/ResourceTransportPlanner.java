package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

final class ResourceTransportPlanner {
    static final int INVENTORY_CAPACITY = 36;
    static final float TRANSPORT_EFFICIENCY_THRESHOLD = 0.7F;
    static final int MAX_PICKUP_POINTS = 5;

    TransportPlan planTransport(BlockPos from, BlockPos to, Map<String, Integer> items) {
        if (from == null || to == null || items == null || items.isEmpty()) {
            return new TransportPlan(List.of(), 0, "gather:transport:none");
        }
        int itemCount = items.values().stream().mapToInt(Integer::intValue).sum();
        int trips = Math.max(1, (int) Math.ceil(itemCount / (double) INVENTORY_CAPACITY));
        double efficiency = itemCount == 0 ? 0.0D : Math.min(1.0D, INVENTORY_CAPACITY / (double) itemCount);
        return new TransportPlan(
            List.of(from.toImmutable(), to.toImmutable()),
            trips,
            "gather:transport:trips=" + trips + ":efficiency=" + String.format(java.util.Locale.ROOT, "%.2f", efficiency)
        );
    }

    List<BlockPos> optimizeTransportRoute(List<BlockPos> pickupPoints, BlockPos destination) {
        if (destination == null) {
            return List.of();
        }
        List<BlockPos> safePickup = pickupPoints == null ? List.of() : pickupPoints.stream().filter(java.util.Objects::nonNull).limit(MAX_PICKUP_POINTS).toList();
        List<BlockPos> route = new ArrayList<>(safePickup.stream()
            .sorted(Comparator.comparingDouble(pos -> pos.getSquaredDistance(destination)))
            .map(BlockPos::toImmutable)
            .toList());
        route.add(destination.toImmutable());
        return List.copyOf(route);
    }

    record TransportPlan(List<BlockPos> route, int trips, String statusCode) {
    }
}
