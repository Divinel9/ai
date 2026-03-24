package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UtilityLearningTrackerTest {
    @Test
    void testAddExperienceAndLevel() {
        UtilityLearningTracker tracker = new UtilityLearningTracker();
        tracker.addExperience("organize", 180);
        assertEquals(2, tracker.getLevel());
        assertEquals("utility:learning_level:xp=180:level=2", tracker.emitLevelCode());
    }
}
