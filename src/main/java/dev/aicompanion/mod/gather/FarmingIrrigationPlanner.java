package dev.aicompanion.mod.gather;

import java.util.Set;
import net.minecraft.util.math.BlockPos;

final class FarmingIrrigationPlanner {
    record IrrigationPlan(int dryBlocks, int waterSources, int placements, int hydratedCoverage) {}

    private final FarmingIrrigationChecker farmingIrrigationChecker = new FarmingIrrigationChecker();
    private final FarmingWaterSourceOptimizer farmingWaterSourceOptimizer = new FarmingWaterSourceOptimizer();

    IrrigationPlan plan(Set<BlockPos> farmland, Set<BlockPos> water) {
        Set<BlockPos> safeFarmland = farmland == null ? Set.of() : farmland;
        Set<BlockPos> safeWater = water == null ? Set.of() : water;
        FarmingWaterSourceOptimizer.WaterPlan waterPlan = this.farmingWaterSourceOptimizer.plan(safeFarmland, safeWater);
        int dryBlocks = Math.max(0, safeFarmland.size() - waterPlan.coveredFarmland());
        return new IrrigationPlan(dryBlocks, safeWater.size(), waterPlan.sources().size(), waterPlan.coveredFarmland());
    }

    String emitCode(IrrigationPlan plan) {
        IrrigationPlan resolved = plan == null ? new IrrigationPlan(0, 0, 0, 0) : plan;
        return "farm:irrigation_plan:dry=" + resolved.dryBlocks()
            + ":water=" + resolved.waterSources()
            + ":placements=" + resolved.placements()
            + ":hydrated=" + resolved.hydratedCoverage();
    }

    String fallbackCode(FarmingIrrigationChecker.IrrigationReport report) {
        return this.farmingIrrigationChecker.emitCode(report);
    }
}
