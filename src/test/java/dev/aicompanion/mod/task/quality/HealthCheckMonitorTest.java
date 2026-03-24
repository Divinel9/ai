package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class HealthCheckMonitorTest {
    @Test
    void testLowHealthDetected() {
        HealthCheckMonitor.HealthStatus status = new HealthCheckMonitor().checkHealth(null);

        assertEquals("critical", status.label());
    }
}
