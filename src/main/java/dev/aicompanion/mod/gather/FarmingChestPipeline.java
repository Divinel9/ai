package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class FarmingChestPipeline {
    static final int PIPELINE_MAX_DISTANCE = 32;

    record PipelinePlan(int distance, boolean feasible, int travelSteps) {}

    PipelinePlan buildPipeline(BlockPos field, BlockPos chest) {
        if (field == null || chest == null) {
            return new PipelinePlan(0, false, 0);
        }
        int distance = field.getManhattanDistance(chest);
        boolean feasible = distance <= PIPELINE_MAX_DISTANCE;
        int steps = feasible ? Math.max(1, distance / 4) : distance;
        return new PipelinePlan(distance, feasible, steps);
    }

    String emitCode(PipelinePlan plan) {
        PipelinePlan normalized = plan == null ? new PipelinePlan(0, false, 0) : plan;
        return "farm:chest_pipeline:distance=" + normalized.distance()
            + ":feasible=" + normalized.feasible()
            + ":steps=" + normalized.travelSteps();
    }
}
