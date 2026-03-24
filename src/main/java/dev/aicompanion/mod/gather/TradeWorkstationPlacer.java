package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class TradeWorkstationPlacer {
    private final TradeWorkstationAdvisor tradeWorkstationAdvisor = new TradeWorkstationAdvisor();

    String emitCode(String profession, BlockPos villagerPos) {
        return this.tradeWorkstationAdvisor.emitCode(this.tradeWorkstationAdvisor.adviseWorkstationPlacement(profession, villagerPos));
    }
}
