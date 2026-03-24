package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class TradeLogisticsPlanner {
    static final int LOGISTICS_CARRY_CAPACITY = 64;

    record LogisticsPlan(int trips, int distance) {}

    LogisticsPlan planLogistics(BlockPos storage, BlockPos tradePoint, int itemCount) {
        BlockPos origin = storage == null ? BlockPos.ORIGIN : storage;
        BlockPos destination = tradePoint == null ? BlockPos.ORIGIN : tradePoint;
        int trips = Math.max(1, (int) Math.ceil(Math.max(0, itemCount) / (double) LOGISTICS_CARRY_CAPACITY));
        return new LogisticsPlan(trips, origin.getManhattanDistance(destination));
    }

    String emitCode(LogisticsPlan plan) {
        LogisticsPlan safePlan = plan == null ? new LogisticsPlan(1, 0) : plan;
        return "trade:logistics:trips=" + safePlan.trips() + ":distance=" + safePlan.distance();
    }
}
