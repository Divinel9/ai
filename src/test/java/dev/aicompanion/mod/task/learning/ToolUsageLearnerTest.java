package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ToolUsageLearnerTest {
    @Test
    void testBestToolSelected() {
        ToolUsageLearner learner = new ToolUsageLearner();
        for (int i = 0; i < ToolUsageLearner.TOOL_LEARNING_SAMPLES; i++) {
            learner.recordToolUse("pickaxe", "mining", true);
            learner.recordToolUse("axe", "mining", false);
        }

        assertEquals("pickaxe", learner.getBestTool("mining"));
    }
}
