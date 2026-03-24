package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeSkillTrackerTest {
    @Test
    void testAddExperienceAndLevel() {
        TradeSkillTracker tracker = new TradeSkillTracker();

        tracker.addExperience("sell", 120);
        tracker.addExperience("buy", 40);

        assertEquals(2, tracker.getLevel());
        assertEquals("trade:skill:xp=160:level=2", tracker.emitCode());
    }
}
