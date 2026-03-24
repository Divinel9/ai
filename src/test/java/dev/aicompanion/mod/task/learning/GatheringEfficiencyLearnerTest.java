package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class GatheringEfficiencyLearnerTest {
    @Test
    void testIronGatheringEfficiency() {
        GatheringEfficiencyLearner learner = new GatheringEfficiencyLearner();
        learner.recordGathering("iron", 12, 60);

        assertTrue(learner.getEfficiency("iron") >= 0.2f);
    }
}
