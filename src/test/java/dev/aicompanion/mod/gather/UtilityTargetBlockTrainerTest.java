package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UtilityTargetBlockTrainerTest {
    @Test
    void testEvaluateAccuracy() {
        UtilityTargetBlockTrainer trainer = new UtilityTargetBlockTrainer();

        assertEquals("utility:target:accuracy=75:attempts=4", trainer.evaluateAccuracy(3, 4));
        assertEquals("utility:target_practice:score=30:attempts=2", trainer.planPracticeSession(30));
    }
}
