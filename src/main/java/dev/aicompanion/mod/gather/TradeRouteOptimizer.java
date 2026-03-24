package dev.aicompanion.mod.gather;

import java.util.List;
import net.minecraft.util.math.BlockPos;

final class TradeRouteOptimizer {
    private final TradeRoutePlanner tradeRoutePlanner = new TradeRoutePlanner();

    String emitCode(List<BlockPos> villages, BlockPos start) {
        List<BlockPos> route = this.tradeRoutePlanner.planRoute(villages, start);
        return "trade:route_optimize:stops=" + route.size()
            + ":travel=" + this.tradeRoutePlanner.estimateTravelTime(route);
    }
}
