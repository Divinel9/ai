package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class VoiceIdleMumbleTest {

    @Test
    void boredMumbleHasBoredPrefix() {
        String mumble = VoiceIdleMumble.randomMumble(EmotionState.BORED);
        assertNotNull(mumble);
        assertTrue(mumble.startsWith("voice:mumble:bored:"));
    }

    @Test
    void calmMumbleHasCalmPrefix() {
        String mumble = VoiceIdleMumble.randomMumble(EmotionState.CALM);
        assertNotNull(mumble);
        assertTrue(mumble.startsWith("voice:mumble:calm:"));
    }

    @Test
    void happyMumbleHasHappyPrefix() {
        String mumble = VoiceIdleMumble.randomMumble(EmotionState.HAPPY);
        assertNotNull(mumble);
        assertTrue(mumble.startsWith("voice:mumble:happy:"));
    }

    @Test
    void sadMumbleHasSadPrefix() {
        String mumble = VoiceIdleMumble.randomMumble(EmotionState.SAD);
        assertNotNull(mumble);
        assertTrue(mumble.startsWith("voice:mumble:sad:"));
    }

    @Test
    void tiredMumbleHasTiredPrefix() {
        String mumble = VoiceIdleMumble.randomMumble(EmotionState.TIRED);
        assertNotNull(mumble);
        assertTrue(mumble.startsWith("voice:mumble:tired:"));
    }

    @Test
    void nullDefaultsToBored() {
        String mumble = VoiceIdleMumble.randomMumble(null);
        assertNotNull(mumble);
        assertTrue(mumble.startsWith("voice:mumble:bored:"));
    }

    @Test
    void unmappedEmotionFallsToBored() {
        String mumble = VoiceIdleMumble.randomMumble(EmotionState.ALERT);
        assertNotNull(mumble);
        assertTrue(mumble.startsWith("voice:mumble:bored:"));
    }
}
