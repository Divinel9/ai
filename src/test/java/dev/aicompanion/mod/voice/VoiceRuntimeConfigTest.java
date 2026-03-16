package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class VoiceRuntimeConfigTest {
    @AfterEach
    void clearProperties() {
        System.clearProperty("openai.api.key");
        System.clearProperty("openai.base_url");
        System.clearProperty("openai.stt.model");
        System.clearProperty("openai.stt.language");
        System.clearProperty("openai.tts.model");
        System.clearProperty("openai.tts.voice");
        System.clearProperty("openai.tts.response_format");
        System.clearProperty("openai.tts.speed");
        System.clearProperty("openai.stt.timeout_ms");
        System.clearProperty("openai.tts.timeout_ms");
    }

    @Test
    void loadsVoiceTimeoutsFromSystemProperties() {
        System.setProperty("openai.stt.timeout_ms", "4321");
        System.setProperty("openai.tts.timeout_ms", "5432");

        VoiceRuntimeConfig config = VoiceRuntimeConfig.load();

        assertEquals(Duration.ofMillis(4321), config.sttRequestTimeout());
        assertEquals(Duration.ofMillis(5432), config.ttsRequestTimeout());
    }

    @Test
    void fallsBackToDefaultVoiceTimeoutsWhenConfiguredValuesAreInvalid() {
        System.setProperty("openai.stt.timeout_ms", "bad");
        System.setProperty("openai.tts.timeout_ms", "bad");

        VoiceRuntimeConfig config = VoiceRuntimeConfig.load();

        assertEquals(Duration.ofMillis(12000), config.sttRequestTimeout());
        assertEquals(Duration.ofMillis(12000), config.ttsRequestTimeout());
    }
}