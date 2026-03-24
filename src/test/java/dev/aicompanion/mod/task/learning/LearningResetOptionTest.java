package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class LearningResetOptionTest {
    @Test
    void testSingleSkillReset() {
        LearningEngine engine = new LearningEngine();
        engine.successTracker().recordResult("mining", true);
        engine.successTracker().recordResult("building", true);

        new LearningResetOption().resetSkill("mining", engine);

        assertEquals(0, engine.successTracker().sampleCount("mining"));
        assertEquals(1, engine.successTracker().sampleCount("building"));
    }
}
