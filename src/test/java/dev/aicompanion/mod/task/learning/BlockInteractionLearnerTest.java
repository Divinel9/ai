package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class BlockInteractionLearnerTest {
    @Test
    void testObsidianMiningRate() {
        BlockInteractionLearner learner = new BlockInteractionLearner();
        learner.recordBlockInteraction("obsidian", "mine", true);
        learner.recordBlockInteraction("obsidian", "mine", true);
        learner.recordBlockInteraction("obsidian", "mine", false);

        assertTrue(learner.getSuccessRate("obsidian", "mine") > 0.6f);
    }
}
