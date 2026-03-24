package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class VoiceGreetingSelectorTest {

    @Test
    void longAbsenceLowFamiliarityReturnsReunion() {
        String greeting = VoiceGreetingSelector.selectGreeting(6000L, EmotionState.CALM, 10, 30000L);
        assertEquals("voice:greeting:reunion", greeting);
    }

    @Test
    void longAbsenceHighFamiliarityReturnsReunionClose() {
        String greeting = VoiceGreetingSelector.selectGreeting(6000L, EmotionState.CALM, 60, 30000L);
        assertEquals("voice:greeting:reunion_close", greeting);
    }

    @Test
    void alertStateReturnsPostCombat() {
        String greeting = VoiceGreetingSelector.selectGreeting(6000L, EmotionState.ALERT, 10, 100L);
        assertEquals("voice:greeting:post_combat", greeting);
    }

    @Test
    void afraidStateReturnsPostCombat() {
        String greeting = VoiceGreetingSelector.selectGreeting(6000L, EmotionState.AFRAID, 10, 100L);
        assertEquals("voice:greeting:post_combat", greeting);
    }

    @Test
    void morningTimeReturnsMorning() {
        String greeting = VoiceGreetingSelector.selectGreeting(3000L, EmotionState.CALM, 10, 100L);
        assertEquals("voice:greeting:morning", greeting);
    }

    @Test
    void eveningTimeReturnsEvening() {
        String greeting = VoiceGreetingSelector.selectGreeting(15000L, EmotionState.CALM, 10, 100L);
        assertEquals("voice:greeting:evening", greeting);
    }

    @Test
    void happyHighFamiliarityReturnsHappyFriend() {
        String greeting = VoiceGreetingSelector.selectGreeting(8000L, EmotionState.HAPPY, 60, 100L);
        assertEquals("voice:greeting:happy_friend", greeting);
    }

    @Test
    void defaultReturnsGeneral() {
        String greeting = VoiceGreetingSelector.selectGreeting(8000L, EmotionState.CALM, 10, 100L);
        assertEquals("voice:greeting:general", greeting);
    }
}
