package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class Round2DialoguePhase5Test {
    @Test
    void longJourneyCommentaryMarksEnduranceAfterLongDistance() {
        LongJourneyCommentary commentary = new LongJourneyCommentary();
        assertEquals("endurance", commentary.comment(1500.0D, false, false).focus());
    }

    @Test
    void oceanCommentaryPrefersTreasureFocusWithMap() {
        OceanCommentary commentary = new OceanCommentary();
        assertEquals("treasure", commentary.comment(false, true, true).focus());
    }
}
