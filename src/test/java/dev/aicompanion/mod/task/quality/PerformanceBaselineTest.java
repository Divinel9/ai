package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class PerformanceBaselineTest {
    @Test
    void testBaselineEstablished() {
        PerformanceBaseline baseline = new PerformanceBaseline();
        baseline.establishBaseline(Map.of("tick", 12.0f, "path", 8.0f));

        assertTrue(baseline.getBaseline().containsKey("tick"));
    }
}
