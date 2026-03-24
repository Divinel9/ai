package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class BuildingFeedbackTest {
    @Test
    void flagsMissingMaterials() {
        BuildingFeedback feedback = new BuildingFeedback();
        BuildingFeedback.FeedbackLine line = feedback.evaluate("house", 40, true, true, SocialStyle.ADAPTIVE);
        assertEquals("stable", line.status());
        assertTrue(line.missingMaterials());
    }
}
