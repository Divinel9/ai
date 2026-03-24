package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class LearningRateAdapterTest {
    @Test
    void testHighLevelSlowerLearning() {
        LearningRateAdapter adapter = new LearningRateAdapter();

        assertTrue(adapter.adaptRate("mining", 80, 6) < adapter.adaptRate("mining", 20, 1));
    }
}
