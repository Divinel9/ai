package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class PerformanceMetricsCollectorTest {
    @Test
    void testAverageCalculated() {
        PerformanceMetricsCollector collector = new PerformanceMetricsCollector();
        collector.recordMetric("latency", 2.0f, 100L);
        collector.recordMetric("latency", 4.0f, 200L);

        assertEquals(3.0f, collector.getAverages(200).get("latency"), 0.0001f);
    }
}
