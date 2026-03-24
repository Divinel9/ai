package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TaskSuccessRateMonitorTest {
    @Test
    void testMiningSuccessRate() {
        TaskSuccessRateMonitor monitor = new TaskSuccessRateMonitor();
        for (int i = 0; i < 5; i++) {
            monitor.recordResult("mining", true);
        }

        assertTrue(monitor.getSuccessRates(5).get("mining") >= 1.0f);
    }
}
