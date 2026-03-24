package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class MoodBasedResponseTest {
    @Test
    void softensBoredMoodResponses() {
        MoodBasedResponse response = new MoodBasedResponse();
        MoodBasedResponse.MoodResponse adapted = response.adapt(
            "status",
            PlayerMoodDetector.PlayerMood.BORED,
            SocialStyle.ADAPTIVE
        );
        assertEquals("gentle", adapted.tone());
        assertTrue(adapted.shouldSoften());
    }
}
