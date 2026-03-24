package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class MoodCycleSimulatorTest {
    @Test
    void testTimeBasedMood() {
        MoodCycleSimulator simulator = new MoodCycleSimulator();
        assertEquals(EmotionState.HAPPY, simulator.getBaselineMood(7000L));
    }

    @Test
    void testMoodTransitionBlending() {
        MoodCycleSimulator simulator = new MoodCycleSimulator();
        assertEquals(EmotionState.CALM, simulator.blendMoodTransition(EmotionState.CALM, EmotionState.HAPPY, 0.4D));
    }
}
