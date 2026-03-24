package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class MobCombatLearnerV2Test {
    @Test
    void testCreeperStrategyLearned() {
        MobCombatLearnerV2 learner = new MobCombatLearnerV2();
        learner.recordCombat("creeper", "bow", true, 0.0f);
        learner.recordCombat("creeper", "bow", true, 1.0f);
        learner.recordCombat("creeper", "bow", true, 0.0f);
        learner.recordCombat("creeper", "sword", false, 7.0f);
        learner.recordCombat("creeper", "sword", false, 6.0f);
        learner.recordCombat("creeper", "sword", true, 5.0f);

        assertEquals("bow", learner.getAdvice("creeper").strategy());
    }
}
