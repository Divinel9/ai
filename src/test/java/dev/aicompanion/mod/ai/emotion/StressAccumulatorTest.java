package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class StressAccumulatorTest {
    @Test
    void testStressAccumulation() {
        StressAccumulator accumulator = new StressAccumulator();
        accumulator.addStress(10.0D, "combat");
        assertTrue(accumulator.getStress() > 0.0D);
    }

    @Test
    void testStressDecay() {
        StressAccumulator accumulator = new StressAccumulator();
        accumulator.addStress(50.0D, "combat");
        accumulator.decayStress(1000L);
        assertTrue(accumulator.getStress() < 50.0D);
    }
}
