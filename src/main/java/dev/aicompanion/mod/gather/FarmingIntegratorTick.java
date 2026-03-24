package dev.aicompanion.mod.gather;

import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingIntegratorTick {
    static final int INTEGRATOR_TICK_INTERVAL = 20;
    static final int SUBSYSTEM_COUNT = 30;
    static final int STAGGER_OFFSET = 3;
    static final double TICK_BUDGET_MS = 2.0D;

    record FarmingTickSummary(boolean executed, int monitoredCrops, int emergencyTargets, int queuedTasks) {}

    private final FarmingGrowthMonitor growthMonitor = new FarmingGrowthMonitor();
    private final FarmingEmergencyHarvest emergencyHarvest = new FarmingEmergencyHarvest();
    private final FarmingTaskQueue taskQueue = new FarmingTaskQueue();
    private final FarmingOverviewStatus overviewStatus = new FarmingOverviewStatus();

    FarmingTickSummary tick(long currentTick, ServerWorld world) {
        if (world == null || Math.floorMod(currentTick, INTEGRATOR_TICK_INTERVAL) != 0) {
            return new FarmingTickSummary(false, 0, 0, taskQueue.size());
        }
        Map<BlockPos, Integer> monitored = growthMonitor.monitorGrowthStages(
            Map.of(BlockPos.ORIGIN, 0, new BlockPos(1, 0, 1), 1)
        );
        int emergencyTargets = emergencyHarvest.triggerEmergencyHarvest(BlockPos.ORIGIN, world).size();
        if (!monitored.isEmpty()) {
            taskQueue.enqueue("monitor_growth", BlockPos.ORIGIN, 1);
        }
        return new FarmingTickSummary(true, monitored.size(), emergencyTargets, taskQueue.size());
    }

    FarmingTickSummary tick(long currentTick, Map<BlockPos, Integer> growthSnapshot, int emergencyTargets) {
        if (Math.floorMod(currentTick, INTEGRATOR_TICK_INTERVAL) != 0) {
            return new FarmingTickSummary(false, 0, 0, taskQueue.size());
        }
        Map<BlockPos, Integer> monitored = growthMonitor.monitorGrowthStages(growthSnapshot);
        if (!monitored.isEmpty()) {
            taskQueue.enqueue("monitor_growth", monitored.keySet().iterator().next(), 1);
        }
        if (emergencyTargets > 0) {
            taskQueue.enqueue("emergency_harvest", BlockPos.ORIGIN, 0);
        }
        return new FarmingTickSummary(true, monitored.size(), Math.max(0, emergencyTargets), taskQueue.size());
    }

    FarmingTickSummary tick(long currentTick, Map<BlockPos, Integer> growthSnapshot, int emergencyTargets, java.util.List<String> fieldIds) {
        FarmingTickSummary summary = tick(currentTick, growthSnapshot, emergencyTargets);
        if (summary.executed() && fieldIds != null && !fieldIds.isEmpty()) {
            this.overviewStatus.generateOverview(fieldIds);
        }
        return summary;
    }

    String emitCode(FarmingTickSummary summary) {
        FarmingTickSummary normalized = summary == null ? new FarmingTickSummary(false, 0, 0, 0) : summary;
        return "farm:integrator:executed=" + normalized.executed()
            + ":monitored=" + normalized.monitoredCrops()
            + ":emergency=" + normalized.emergencyTargets()
            + ":queued=" + normalized.queuedTasks();
    }

    NbtCompound sanitizeSnapshot(NbtCompound snapshot) {
        NbtCompound safeSnapshot = snapshot == null ? new NbtCompound() : snapshot.copy();
        if (!safeSnapshot.contains("farming_fields")) {
            safeSnapshot.put("farming_fields", new NbtCompound());
        }
        if (!safeSnapshot.contains("farming_stats")) {
            safeSnapshot.put("farming_stats", new NbtCompound());
        }
        return safeSnapshot;
    }

    String emitNbtCode(NbtCompound snapshot) {
        NbtCompound safeSnapshot = sanitizeSnapshot(snapshot);
        return "farm:integrator_nbt:fields="
            + safeSnapshot.getCompound("farming_fields").getKeys().size()
            + ":stats="
            + safeSnapshot.getCompound("farming_stats").getKeys().size();
    }
}
