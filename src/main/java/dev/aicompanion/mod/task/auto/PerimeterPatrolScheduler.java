package dev.aicompanion.mod.task.auto;

import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class PerimeterPatrolScheduler {
    public static final long PATROL_INTERVAL_TICKS = 6000L;

    public PatrolSchedule schedulePatrol(BlockPos baseCenter, int perimeterRadius, long currentTick) {
        BlockPos safeCenter = baseCenter == null ? BlockPos.ORIGIN : baseCenter.toImmutable();
        int safeRadius = Math.max(4, perimeterRadius);
        List<BlockPos> waypoints = List.of(
            safeCenter.add(safeRadius, 0, 0),
            safeCenter.add(0, 0, safeRadius),
            safeCenter.add(-safeRadius, 0, 0),
            safeCenter.add(0, 0, -safeRadius)
        );
        long nextTick = Math.max(0L, currentTick) + PATROL_INTERVAL_TICKS;
        return new PatrolSchedule(waypoints, Math.max(0L, currentTick), nextTick);
    }

    public record PatrolSchedule(List<BlockPos> waypoints, long createdAtTick, long nextPatrolTick) {
        public PatrolSchedule {
            waypoints = waypoints == null ? List.of() : List.copyOf(waypoints);
            createdAtTick = Math.max(0L, createdAtTick);
            nextPatrolTick = Math.max(createdAtTick, nextPatrolTick);
        }
    }
}
