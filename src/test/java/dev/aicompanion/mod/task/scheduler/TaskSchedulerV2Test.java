package dev.aicompanion.mod.task.scheduler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import java.util.List;
import org.junit.jupiter.api.Test;

final class TaskSchedulerV2Test {
    @Test
    void testNonOverlappingSchedule() {
        CompanionTask first = new CompanionTask("1", "BUILD_STRUCTURE", "build", "test", new JsonObject(), dev.aicompanion.mod.task.TaskStatus.PENDING, 0L, 0L, "", "", "");
        first.setPriority(TaskPriority.HIGH);
        first.setMaxDurationTicks(100L);
        CompanionTask second = new CompanionTask("2", "GATHER_RESOURCE", "gather", "test", new JsonObject(), dev.aicompanion.mod.task.TaskStatus.PENDING, 1L, 1L, "", "", "");
        second.setMaxDurationTicks(100L);

        TaskSchedulerV2.Schedule schedule = new TaskSchedulerV2().createSchedule(List.of(second, first), null, 0L);

        assertEquals(2, schedule.entries().size());
        assertTrue(schedule.entries().get(0).endTick() <= schedule.entries().get(1).startTick());
    }
}
