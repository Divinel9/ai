package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TickPerformanceProfilerTest {
    @Test
    void testProfileRecorded() {
        TickPerformanceProfiler profiler = new TickPerformanceProfiler();
        profiler.startProfile("task");
        profiler.endProfile("task");

        assertTrue(profiler.getAverageNanos().containsKey("task"));
    }
}
