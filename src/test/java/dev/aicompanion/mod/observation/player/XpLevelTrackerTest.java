package dev.aicompanion.mod.observation.player;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class XpLevelTrackerTest {
    @Test
    void testLevelUpDetected() {
        XpLevelTracker.XpDelta delta = XpLevelTracker.trackXp(4, 20, 5, 32);
        assertTrue(delta.leveledUp());
        assertTrue(delta.notifyGain());
    }
}
