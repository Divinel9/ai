package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class PlayerMoodDetectorTest {
    @Test
    void buildsMoodProfile() {
        PlayerMoodDetector detector = new PlayerMoodDetector();
        PlayerMoodDetector.MoodProfile profile = detector.detectMoodProfile("What now?", 20L);
        assertEquals(PlayerMoodDetector.PlayerMood.CURIOUS, profile.mood());
    }
}
