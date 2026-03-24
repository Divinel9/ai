package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class PartialSkillLearnerTest {
    @Test
    void testHalfCompletedLearning() {
        float gain = new PartialSkillLearner().learnPartial("building", 0.5f);

        assertEquals(0.25f, gain, 0.0001f);
    }
}
