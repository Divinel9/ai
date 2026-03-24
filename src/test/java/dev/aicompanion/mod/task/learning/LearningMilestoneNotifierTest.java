package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class LearningMilestoneNotifierTest {
    @Test
    void testLevel50Milestone() {
        String code = new LearningMilestoneNotifier().checkMilestone("mining", 49, 50).orElseThrow();

        assertEquals("learning:milestone:skill=mining:level=50", code);
    }
}
