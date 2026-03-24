package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class WeatherEmotionTriggerTest {
    @Test
    void testWeatherEmotionReaction() {
        assertEquals(EmotionState.AFRAID, new WeatherEmotionTrigger().onWeatherChange("thunder"));
    }
}
