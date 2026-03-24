package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class CooperativeLearningTrackerTest {
    @Test
    void testCoopBonusApplied() {
        float bonus = new CooperativeLearningTracker().trackCoopBonus("mining", true);

        assertEquals(CooperativeLearningTracker.COOP_BONUS_RATE, bonus, 0.0001f);
    }
}
