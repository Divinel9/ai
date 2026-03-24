package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class InstructionLearnerTest {
    @Test
    void testDirectTeachingBonus() {
        float gain = new InstructionLearner().learnFromInstruction("building", "direct_teach");

        assertTrue(gain > 0.08f);
    }
}
