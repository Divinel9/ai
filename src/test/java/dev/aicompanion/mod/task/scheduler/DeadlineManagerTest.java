package dev.aicompanion.mod.task.scheduler;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class DeadlineManagerTest {
    @Test
    void testOverdueTaskDetected() {
        DeadlineManager manager = new DeadlineManager();
        manager.setDeadline("task-1", 100L);

        assertEquals("task-1", manager.getOverdueTasks(101L).getFirst());
    }
}
