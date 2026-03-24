package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TaskCompletionRateMonitorTest {
    @Test
    void testHighCompletionRate() {
        TaskCompletionRateMonitor monitor = new TaskCompletionRateMonitor();
        monitor.recordCompletion(true, 100L);
        monitor.recordCompletion(true, 150L);
        monitor.recordCompletion(true, 200L);
        monitor.recordCompletion(false, 250L);

        assertTrue(monitor.getCompletionRate(200) >= TaskCompletionRateMonitor.COMPLETION_RATE_TARGET);
    }
}
