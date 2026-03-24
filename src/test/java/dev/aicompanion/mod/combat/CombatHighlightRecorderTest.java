package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

final class CombatHighlightRecorderTest {
    @Test
    void testHighlightRecording() {
        CombatHighlightRecorder recorder = new CombatHighlightRecorder();
        recorder.recordHighlight("highlight.kill_streak", "combat.streak.good", 20L);
        assertEquals(1, recorder.getHighlights().size());
    }

    @Test
    void testHighlightRecall() {
        CombatHighlightRecorder recorder = new CombatHighlightRecorder();
        recorder.recordHighlight("highlight.kill_streak", "combat.streak.good", 20L);
        assertNotNull(recorder.getRandomHighlight());
    }
}
