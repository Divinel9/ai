package dev.aicompanion.mod.task.monitoring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

final class ExecutionMonitorTest {
    @Test
    void testRunningTaskTracked() {
        ExecutionMonitor.ExecutionState state = new ExecutionMonitor().monitor(
            new PlanDag(List.of(new PlanDag.PlanNode("1", "BUILD_STRUCTURE", "build")), List.of(), "build"),
            40L);
        assertEquals("running", state.phase());
    }

    @Test
    void spamCommandsAreThrottled() {
        ExecutionMonitor monitor = new ExecutionMonitor();
        UUID playerId = UUID.randomUUID();
        assertTrue(monitor.allowCommand(playerId, 0L));
        assertFalse(monitor.allowCommand(playerId, 1L));
        monitor.allowCommand(playerId, 2L);
        monitor.allowCommand(playerId, 3L);
        monitor.allowCommand(playerId, 4L);
        assertFalse(monitor.allowCommand(playerId, 5L));
        monitor.recordNanos(6_000_000L);
        assertTrue(monitor.isOverBudget());
        assertTrue(monitor.isMemoryCritical(120.0D));
        assertTrue(monitor.shouldAutoThrottle(90.0D));
    }
}
