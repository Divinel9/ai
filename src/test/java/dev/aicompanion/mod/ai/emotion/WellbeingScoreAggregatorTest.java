package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class WellbeingScoreAggregatorTest {
    @Test
    void testWellbeingCalculation() {
        double wellbeing = new WellbeingScoreAggregator().calculateWellbeing(EmotionState.HAPPY, 10.0D, 0.9D, 80.0D);
        assertTrue(wellbeing > 0.5D);
    }

    @Test
    void testBehaviorFromWellbeing() {
        assertEquals("emotion.wellbeing.high", new WellbeingScoreAggregator().getBehaviorFromWellbeing(0.8D));
    }
}
