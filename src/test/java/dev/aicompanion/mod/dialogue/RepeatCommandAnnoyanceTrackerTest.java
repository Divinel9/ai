package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

final class RepeatCommandAnnoyanceTrackerTest {
    @Test void annoyedAfterThreeRepeats() { RepeatCommandAnnoyanceTracker t = new RepeatCommandAnnoyanceTracker(); UUID id = UUID.randomUUID(); t.recordCommand(id,"mine"); t.recordCommand(id,"mine"); t.recordCommand(id,"mine"); assertTrue(t.isAnnoyed(id)); }
    @Test void notAnnoyedAfterTwo() { RepeatCommandAnnoyanceTracker t = new RepeatCommandAnnoyanceTracker(); UUID id = UUID.randomUUID(); t.recordCommand(id,"mine"); t.recordCommand(id,"mine"); assertFalse(t.isAnnoyed(id)); }
    @Test void resetOnDifferentIntent() { RepeatCommandAnnoyanceTracker t = new RepeatCommandAnnoyanceTracker(); UUID id = UUID.randomUUID(); t.recordCommand(id,"mine"); t.recordCommand(id,"mine"); t.recordCommand(id,"mine"); t.recordCommand(id,"build"); assertFalse(t.isAnnoyed(id)); }
}
