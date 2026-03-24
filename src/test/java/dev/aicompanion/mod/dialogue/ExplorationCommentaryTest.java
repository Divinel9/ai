package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class ExplorationCommentaryTest {
    @Test
    void highlightsStructureFocusWhenFound() {
        ExplorationCommentary commentary = new ExplorationCommentary();
        ExplorationCommentary.ExplorationLine line = commentary.comment(
            "plains",
            true,
            true,
            200,
            SocialStyle.ADAPTIVE
        );
        assertEquals("structure", line.focus());
        assertTrue(line.caution());
    }
}
