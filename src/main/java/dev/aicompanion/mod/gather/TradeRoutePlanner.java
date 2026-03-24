package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.math.BlockPos;

final class TradeRoutePlanner {
    String emitCode(List<String> merchantIds) {
        int stops = merchantIds == null ? 0 : merchantIds.size();
        String entry = stops == 0 ? "none" : merchantIds.getFirst();
        return "trade:route:stops=" + stops + ":entry=" + entry;
    }

    static final int TRADE_ROUTE_MAX_STOPS = 10;
    static final double TICKS_PER_BLOCK = 4.0D;

    List<BlockPos> planTradeRoute(List<BlockPos> villagerLocations, BlockPos start) {
        List<BlockPos> remaining = new ArrayList<>(villagerLocations == null ? List.of() : villagerLocations);
        List<BlockPos> route = new ArrayList<>();
        BlockPos current = start == null ? BlockPos.ORIGIN : start;
        while (!remaining.isEmpty() && route.size() < TRADE_ROUTE_MAX_STOPS) {
            final BlockPos currentRef = current;
            BlockPos next = remaining.stream()
                .min(Comparator.comparingDouble(pos -> pos.getSquaredDistance(currentRef)))
                .orElse(null);
            if (next == null) {
                break;
            }
            route.add(next);
            remaining.remove(next);
            current = next;
        }
        return route;
    }

    List<BlockPos> planRoute(List<BlockPos> villagerPositions, BlockPos start) {
        return planTradeRoute(villagerPositions, start);
    }

    int estimateTravelTime(List<BlockPos> route) {
        if (route == null || route.size() <= 1) {
            return 0;
        }
        double totalDistance = 0.0D;
        for (int i = 1; i < route.size(); i++) {
            totalDistance += Math.sqrt(route.get(i - 1).getSquaredDistance(route.get(i)));
        }
        return (int) Math.round(totalDistance * TICKS_PER_BLOCK);
    }

    BlockPos getNextStop(BlockPos current, List<BlockPos> remaining) {
        if (remaining == null || remaining.isEmpty()) {
            return current == null ? BlockPos.ORIGIN : current;
        }
        BlockPos currentPos = current == null ? BlockPos.ORIGIN : current;
        return remaining.stream()
            .min(Comparator.comparingDouble(pos -> pos.getSquaredDistance(currentPos)))
            .orElse(currentPos);
    }

    String emitCode(int stops, int distance) {
        return "trade:route:stops=" + Math.max(0, stops) + ":distance=" + Math.max(0, distance);
    }

    String emitRouteCode(List<BlockPos> route) {
        int stops = route == null ? 0 : route.size();
        BlockPos first = stops == 0 ? BlockPos.ORIGIN : route.getFirst();
        return "trade:route_plan:stops=" + stops + ":first=" + first.getX() + "," + first.getY() + "," + first.getZ();
    }
}
