package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingExperienceTrackerTest {
    @Test
    void testAddExperienceAndLevel() {
        FarmingExperienceTracker tracker = new FarmingExperienceTracker();

        tracker.addExperience("harvest", 40);
        tracker.addExperience("plant", 70);

        assertEquals(110, tracker.getExperience());
        assertEquals(1, tracker.getLevel());
        assertEquals("farm:xp:total=110:level=1", tracker.emitCode());
    }
}
