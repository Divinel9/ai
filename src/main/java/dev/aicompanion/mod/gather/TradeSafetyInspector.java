package dev.aicompanion.mod.gather;

import java.util.List;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

final class TradeSafetyInspector {
    static final int SAFETY_CHECK_RADIUS = 16;

    record SafetyReport(String risk, double profitRatio, boolean disabled) {}

    SafetyReport inspect(String inputItem, int inputCount, String outputItem, int outputCount, boolean disabled, TradeProfitCalculator calculator) {
        double ratio = calculator == null ? 0.0D : calculator.calculateProfit(inputItem, inputCount, outputItem, outputCount);
        String risk = disabled
            ? "disabled"
            : ratio < -0.25D
                ? "suspicious"
                : ratio < 0.0D
                    ? "poor"
                    : "clear";
        return new SafetyReport(risk, ratio, disabled);
    }

    String emitCode(SafetyReport report) {
        SafetyReport normalized = report == null ? new SafetyReport("clear", 0.0D, false) : report;
        return "trade:safety:risk=" + normalized.risk()
            + ":ratio=" + String.format(java.util.Locale.ROOT, "%.2f", normalized.profitRatio())
            + ":disabled=" + normalized.disabled();
    }

    String inspectTradeSafety(BlockPos tradeLocation, ServerWorld world) {
        if (world == null) {
            return "trade:safety_check:risk=unknown:hostiles=0";
        }
        BlockPos origin = tradeLocation == null ? world.getSpawnPos() : tradeLocation;
        List<HostileEntity> hostiles = world.getEntitiesByClass(
            HostileEntity.class,
            new Box(origin).expand(SAFETY_CHECK_RADIUS),
            hostile -> hostile != null && hostile.isAlive()
        );
        String risk = hostiles.isEmpty() ? "clear" : "hostile";
        return "trade:safety_check:risk=" + risk + ":hostiles=" + hostiles.size();
    }
}
