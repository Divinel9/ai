package dev.aicompanion.mod.task.monitoring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

final class TaskExecutionMonitorTest {
    private final TaskExecutionMonitor monitor = new TaskExecutionMonitor();

    @Test
    void timeoutTriggersAfterLimit() {
        monitor.startMonitoring("build", 0L);
        assertTrue(monitor.checkTimeout("build", 6001L));
    }

    @Test
    void timeoutDoesNotTriggerTooEarly() {
        monitor.startMonitoring("build", 0L);
        assertFalse(monitor.checkTimeout("build", 3000L));
    }

    @Test
    void elapsedIsCalculated() {
        monitor.startMonitoring("build", 0L);
        assertEquals(5000L, monitor.getElapsed("build", 5000L));
    }

    @Test
    void commandLogsStayBoundedAndPlayerScoped() {
        UUID firstPlayer = UUID.randomUUID();
        UUID secondPlayer = UUID.randomUUID();
        for (int i = 0; i < 101; i++) {
            monitor.recordCommand(i % 2 == 0 ? firstPlayer : secondPlayer, "command-" + i, "ok", i);
        }

        assertEquals(100, monitor.recentCommands(200).size());
        assertEquals("command-100", monitor.recentCommands(1).get(0).command());
        assertTrue(monitor.recentCommandsForPlayer(firstPlayer, 100).stream().allMatch(entry -> firstPlayer.equals(entry.playerId())));
        assertTrue(monitor.shouldCleanupLogs(6000L));

        for (int i = 0; i < 6; i++) {
            monitor.recordError("task", "illegal_state", 100L + i);
        }
        assertEquals(6, monitor.errorCount("task"));
        assertTrue(monitor.isErrorSpike("task", 500L));
        assertTrue(monitor.shouldReportStats(6000L));
        assertTrue(monitor.errorDashboard(500L).contains("task=6"));
    }
}
