package dev.aicompanion.mod.gather;

import java.util.Set;
import net.minecraft.util.math.BlockPos;

final class FarmingIrrigationChecker {
    static final int WATER_RANGE = 4;
    static final int IRRIGATION_CHANNEL_SCAN_RADIUS = 16;
    static final double DRY_FARMLAND_PENALTY = 0.5D;
    static final double FULL_HYDRATION_BONUS = 0.2D;

    record IrrigationReport(int dryBlocks, int waterNeeded) {}

    Set<BlockPos> detectIrrigationChannels(BlockPos center, int radius, net.minecraft.server.world.ServerWorld world) {
        if (center == null || world == null) {
            return Set.of();
        }
        int scanRadius = Math.max(0, Math.min(IRRIGATION_CHANNEL_SCAN_RADIUS, radius));
        java.util.Set<BlockPos> channels = new java.util.LinkedHashSet<>();
        for (BlockPos pos : BlockPos.iterate(center.add(-scanRadius, -1, -scanRadius), center.add(scanRadius, 1, scanRadius))) {
            if (!world.getFluidState(pos).isEmpty() && !world.getFluidState(pos).isStill()) {
                channels.add(pos.toImmutable());
            }
        }
        return Set.copyOf(channels);
    }

    Set<BlockPos> detectIrrigationChannels(BlockPos center, int radius, Set<BlockPos> flowingWaterBlocks) {
        if (center == null || flowingWaterBlocks == null || flowingWaterBlocks.isEmpty()) {
            return Set.of();
        }
        int scanRadius = Math.max(0, Math.min(IRRIGATION_CHANNEL_SCAN_RADIUS, radius));
        return flowingWaterBlocks.stream()
            .filter(pos -> Math.abs(pos.getX() - center.getX()) <= scanRadius)
            .filter(pos -> Math.abs(pos.getZ() - center.getZ()) <= scanRadius)
            .filter(pos -> Math.abs(pos.getY() - center.getY()) <= 1)
            .map(BlockPos::toImmutable)
            .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    IrrigationReport inspect(Set<BlockPos> farmland, Set<BlockPos> waterSources) {
        if (farmland == null || farmland.isEmpty()) {
            return new IrrigationReport(0, 0);
        }
        int dryBlocks = (int) farmland.stream().filter(pos -> !isIrrigated(pos, waterSources)).count();
        return new IrrigationReport(dryBlocks, dryBlocks == 0 ? 0 : Math.max(1, (int) Math.ceil(dryBlocks / 9.0D)));
    }

    boolean isIrrigated(BlockPos farmland, Set<BlockPos> waterSources) {
        if (farmland == null || waterSources == null || waterSources.isEmpty()) {
            return false;
        }
        return waterSources.stream().anyMatch(water ->
            Math.abs(water.getX() - farmland.getX()) <= WATER_RANGE
                && Math.abs(water.getZ() - farmland.getZ()) <= WATER_RANGE
                && Math.abs(water.getY() - farmland.getY()) <= 1
        );
    }

    String emitCode(IrrigationReport report) {
        IrrigationReport normalized = report == null ? new IrrigationReport(0, 0) : report;
        return "farm:irrigation:dry_blocks=" + Math.max(0, normalized.dryBlocks())
            + ":water_needed=" + Math.max(0, normalized.waterNeeded());
    }

    double hydrationRatio(Set<BlockPos> farmland, Set<BlockPos> waterSources) {
        if (farmland == null || farmland.isEmpty()) {
            return 0.0D;
        }
        long irrigated = farmland.stream().filter(pos -> isIrrigated(pos, waterSources)).count();
        return irrigated / (double) farmland.size();
    }

    double irrigationScore(Set<BlockPos> farmland, Set<BlockPos> waterSources) {
        double ratio = hydrationRatio(farmland, waterSources);
        if (ratio >= 1.0D) {
            return Math.min(1.0D, ratio + FULL_HYDRATION_BONUS);
        }
        return Math.max(0.0D, ratio - ((1.0D - ratio) * DRY_FARMLAND_PENALTY));
    }
}
