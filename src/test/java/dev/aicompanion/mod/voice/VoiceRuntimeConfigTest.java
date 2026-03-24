package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.config.CompanionConfig;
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
        assertEquals(Duration.ofMillis(30000), config.ttsRequestTimeout());
    }

    @Test
    void fallsBackToSavedCompanionConfigForVoiceModelSettings() {
        CompanionConfig original = CompanionConfig.get().copy();
        CompanionConfig updated = original.copy();
        updated.setVoiceEnabled(false);
        updated.setVoiceLanguage("en");
        updated.setOpenaiBaseUrl("https://voice.example.invalid/v1");
        updated.setTtsModel("gpt-configured-tts");
        updated.setTtsVoice("nova");
        updated.setTtsSpeed(1.75D);
        CompanionConfig.apply(updated);

        try {
            VoiceRuntimeConfig config = VoiceRuntimeConfig.load();

            assertEquals("https://voice.example.invalid/v1", config.baseUrl());
            assertEquals("en", config.sttLanguage());
            assertEquals("gpt-configured-tts", config.ttsModel());
            assertEquals("nova", config.ttsVoice());
            assertEquals(1.75D, config.ttsSpeed());
            assertEquals(false, VoiceRuntimeConfig.isVoiceEnabled());
            assertEquals("en", VoiceRuntimeConfig.getTtsLanguage());
        } finally {
            CompanionConfig.apply(original);
        }
    }
}
