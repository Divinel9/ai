package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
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
}