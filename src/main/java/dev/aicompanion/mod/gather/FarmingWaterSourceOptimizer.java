package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.util.math.BlockPos;

final class FarmingWaterSourceOptimizer {
    static final int MAX_PLANNED_SOURCES = 4;

    record WaterPlan(List<BlockPos> sources, int coveredFarmland, int totalFarmland) {}

    WaterPlan plan(int width, int depth, BlockPos origin) {
        if (width <= 0 || depth <= 0 || origin == null) {
            return new WaterPlan(List.of(), 0, 0);
        }
        Set<BlockPos> farmland = new LinkedHashSet<>();
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                farmland.add(origin.add(x, 0, z).toImmutable());
            }
        }
        return plan(farmland, Set.of());
    }

    WaterPlan plan(Set<BlockPos> farmland, Set<BlockPos> existingWater) {
        if (farmland == null || farmland.isEmpty()) {
            return new WaterPlan(List.of(), 0, 0);
        }
        Set<BlockPos> normalizedFarmland = new LinkedHashSet<>();
        farmland.forEach(pos -> normalizedFarmland.add(pos.toImmutable()));
        Set<BlockPos> allWaterSources = new LinkedHashSet<>();
        if (existingWater != null) {
            existingWater.forEach(pos -> allWaterSources.add(pos.toImmutable()));
        }
        List<BlockPos> plannedSources = new ArrayList<>();
        Set<BlockPos> uncovered = uncoveredFarmland(normalizedFarmland, allWaterSources);
        while (!uncovered.isEmpty() && plannedSources.size() < MAX_PLANNED_SOURCES) {
            BlockPos candidate = bestSourceCandidate(uncovered, normalizedFarmland);
            if (candidate == null || allWaterSources.contains(candidate)) {
                break;
            }
            plannedSources.add(candidate);
            allWaterSources.add(candidate);
            uncovered = uncoveredFarmland(normalizedFarmland, allWaterSources);
        }
        return new WaterPlan(List.copyOf(plannedSources), coverageCount(allWaterSources, normalizedFarmland), normalizedFarmland.size());
    }

    int coverageCount(Set<BlockPos> waterSources, Set<BlockPos> farmland) {
        if (waterSources == null || waterSources.isEmpty() || farmland == null || farmland.isEmpty()) {
            return 0;
        }
        int covered = 0;
        for (BlockPos farmlandPos : farmland) {
            if (coversAny(waterSources, farmlandPos)) {
                covered++;
            }
        }
        return covered;
    }

    String emitCode(WaterPlan plan) {
        WaterPlan normalizedPlan = plan == null ? new WaterPlan(List.of(), 0, 0) : plan;
        return "farm:water_plan:sources=" + normalizedPlan.sources().size()
            + ":covered=" + Math.max(0, normalizedPlan.coveredFarmland())
            + ":total=" + Math.max(0, normalizedPlan.totalFarmland());
    }

    private Set<BlockPos> uncoveredFarmland(Set<BlockPos> farmland, Set<BlockPos> waterSources) {
        Set<BlockPos> uncovered = new LinkedHashSet<>();
        for (BlockPos farmlandPos : farmland) {
            if (!coversAny(waterSources, farmlandPos)) {
                uncovered.add(farmlandPos);
            }
        }
        return uncovered;
    }

    private BlockPos bestSourceCandidate(Set<BlockPos> uncovered, Set<BlockPos> farmland) {
        BlockPos bestCandidate = null;
        int bestCoverage = -1;
        for (BlockPos farmlandPos : uncovered) {
            for (BlockPos candidate : candidateAnchors(farmlandPos)) {
                int coverage = coverageCount(Set.of(candidate), farmland);
                if (coverage > bestCoverage) {
                    bestCoverage = coverage;
                    bestCandidate = candidate.toImmutable();
                }
            }
        }
        return bestCandidate;
    }

    private List<BlockPos> candidateAnchors(BlockPos farmlandPos) {
        if (farmlandPos == null) {
            return List.of();
        }
        return List.of(
            farmlandPos.toImmutable(),
            farmlandPos.add(FarmingIrrigationChecker.WATER_RANGE, 0, 0).toImmutable(),
            farmlandPos.add(-FarmingIrrigationChecker.WATER_RANGE, 0, 0).toImmutable(),
            farmlandPos.add(0, 0, FarmingIrrigationChecker.WATER_RANGE).toImmutable(),
            farmlandPos.add(0, 0, -FarmingIrrigationChecker.WATER_RANGE).toImmutable()
        );
    }

    private boolean coversAny(Set<BlockPos> waterSources, BlockPos farmlandPos) {
        if (farmlandPos == null || waterSources == null || waterSources.isEmpty()) {
            return false;
        }
        for (BlockPos waterPos : waterSources) {
            if (Math.abs(waterPos.getX() - farmlandPos.getX()) <= FarmingIrrigationChecker.WATER_RANGE
                && Math.abs(waterPos.getZ() - farmlandPos.getZ()) <= FarmingIrrigationChecker.WATER_RANGE
                && Math.abs(waterPos.getY() - farmlandPos.getY()) <= 1) {
                return true;
            }
        }
        return false;
    }
}
