package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class BuildingStyleLearnerTest {
    @Test
    void testCabinStylePreferred() {
        BuildingStyleLearner learner = new BuildingStyleLearner();
        learner.recordBuildFeedback("cabin", 0.9f);
        learner.recordBuildFeedback("fort", 0.4f);

        assertEquals("cabin", learner.getPreferredStyle());
    }
}
