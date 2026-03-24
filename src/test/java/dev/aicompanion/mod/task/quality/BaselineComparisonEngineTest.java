package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class BaselineComparisonEngineTest {
    @Test
    void testDeviationDetected() {
        Map<String, Float> deviation = new BaselineComparisonEngine().compareToBaseline(
            Map.of("tick", 8.0f),
            Map.of("tick", 10.0f)
        );

        assertTrue(deviation.get("tick") <= -20.0f);
    }
}
