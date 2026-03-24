package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingLightManager {
    static final int LIGHT_PLACEMENT_INTERVAL = 6;
    static final int MIN_LIGHT_FOR_GROWTH = 8;
    static final int TORCH_SPACING = 4;
    static final int MAX_TORCHES_PER_FIELD = 12;

    record LightingReport(int darkSpots, int torchesNeeded) {}

    LightingReport inspect(FarmingTaskController.FieldBounds field, ServerWorld world) {
        if (field == null || world == null || field.area() <= 0) {
            return new LightingReport(0, 0);
        }
        int darkSpots = 0;
        for (BlockPos pos : BlockPos.iterate(field.min().up(), field.max().up())) {
            if (world.getLightLevel(pos) < MIN_LIGHT_FOR_GROWTH) {
                darkSpots++;
            }
        }
        return new LightingReport(darkSpots, (int) Math.ceil(darkSpots / 8.0D));
    }

    List<BlockPos> planLighting(BlockPos fieldMin, BlockPos fieldMax, int interval) {
        if (fieldMin == null || fieldMax == null) {
            return List.of();
        }
        int spacing = Math.max(1, interval <= 0 ? TORCH_SPACING : interval);
        List<BlockPos> placements = new ArrayList<>();
        for (int x = fieldMin.getX(); x <= fieldMax.getX(); x += spacing) {
            for (int z = fieldMin.getZ(); z <= fieldMax.getZ(); z += spacing) {
                placements.add(new BlockPos(x, fieldMin.getY() + 1, z));
            }
        }
        if (placements.isEmpty()) {
            placements.add(fieldMin.up());
        }
        if (placements.size() > MAX_TORCHES_PER_FIELD) {
            return List.copyOf(placements.subList(0, MAX_TORCHES_PER_FIELD));
        }
        return List.copyOf(placements);
    }

    String emitCode(LightingReport report) {
        LightingReport normalized = report == null ? new LightingReport(0, 0) : report;
        return "farm:lighting:dark_spots=" + Math.max(0, normalized.darkSpots())
            + ":torches_needed=" + Math.max(0, normalized.torchesNeeded());
    }
}
