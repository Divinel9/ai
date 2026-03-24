package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class OptimalStrategySelectorTest {
    @Test
    void testBestStrategySelected() {
        String strategy = new OptimalStrategySelector().selectStrategy("mining", Map.of("safe", 0.6f, "fast", 0.8f));

        assertEquals("fast", strategy);
    }
}
