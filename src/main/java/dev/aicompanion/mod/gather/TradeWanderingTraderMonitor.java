package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class TradeWanderingTraderMonitor {
    private final TradeWanderingTraderDetector tradeWanderingTraderDetector = new TradeWanderingTraderDetector();

    String emitCode(boolean detected, BlockPos center) {
        return this.tradeWanderingTraderDetector.emitCode(detected, center);
    }
}
