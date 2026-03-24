package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class ImprovementRateCalculatorTest {
    @Test
    void testSteadyImprovement() {
        float rate = new ImprovementRateCalculator().calculateRate("mining", List.of(10, 12, 14, 16, 18));

        assertTrue(rate > 0.0f);
    }
}
