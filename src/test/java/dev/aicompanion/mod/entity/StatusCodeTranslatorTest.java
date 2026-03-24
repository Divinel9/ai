package dev.aicompanion.mod.entity;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class StatusCodeTranslatorTest {
    @Test void emotionCodeTranslates() {
        String key = StatusCodeTranslator.emotionKey("emotion:happy");
        assertTrue(key.startsWith("companion.status.emotion."));
    }

    @Test void personalityCodeTranslates() {
        String key = StatusCodeTranslator.personalityKey("personality:brave");
        assertTrue(key.contains("personality."));
    }

    @Test void nullReturnsUnknown() {
        assertTrue(StatusCodeTranslator.toTranslationKey(null).endsWith("unknown"));
    }

    @Test void fullStatusCodeConverts() {
        String key = StatusCodeTranslator.toTranslationKey("emotion:happy|personality:brave|health:100%");
        assertFalse(key.contains(":"));
    }

    @Test void chatMessageWraps() {
        assertTrue(StatusCodeTranslator.toChatMessage("test").startsWith("[Companion]"));
    }
}
