package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.config.CompanionConfig;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class OpenAiRuntimeConfigTest {
    @AfterEach
    void clearProperties() {
        System.clearProperty("openai.api.key");
        System.clearProperty("openai.model");
        System.clearProperty("openai.base_url");
        System.clearProperty("openai.request_timeout_ms");
    }

    @Test
    void loadsConfiguredRequestTimeoutFromSystemProperties() {
        System.setProperty("openai.request_timeout_ms", "3456");

        OpenAiRuntimeConfig config = OpenAiRuntimeConfig.load();

        assertEquals(Duration.ofMillis(3456), config.requestTimeout());
    }

    @Test
    void fallsBackToDefaultRequestTimeoutWhenConfiguredValueIsInvalid() {
        System.setProperty("openai.request_timeout_ms", "not-a-number");

        OpenAiRuntimeConfig config = OpenAiRuntimeConfig.load();

        assertEquals(Duration.ofMillis(8000), config.requestTimeout());
    }

    @Test
    void fallsBackToSavedCompanionConfigForModelAndBaseUrl() {
        CompanionConfig original = CompanionConfig.get().copy();
        CompanionConfig updated = original.copy();
        updated.setOpenaiModel("gpt-configured");
        updated.setOpenaiBaseUrl("https://example.invalid/v1");
        CompanionConfig.apply(updated);

        try {
            OpenAiRuntimeConfig config = OpenAiRuntimeConfig.load();

            assertEquals(Optional.of("gpt-configured"), config.model());
            assertEquals(Optional.of("https://example.invalid/v1"), config.baseUrl());
        } finally {
            CompanionConfig.apply(original);
        }
    }
}
