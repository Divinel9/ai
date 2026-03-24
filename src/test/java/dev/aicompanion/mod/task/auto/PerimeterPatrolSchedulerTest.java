package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class PerimeterPatrolSchedulerTest {
    @Test
    void testPatrolScheduleCreated() {
        PerimeterPatrolScheduler.PatrolSchedule schedule = new PerimeterPatrolScheduler().schedulePatrol(BlockPos.ORIGIN, 12, 100L);
        assertEquals(4, schedule.waypoints().size());
    }
}
