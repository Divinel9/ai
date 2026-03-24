package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class VoiceRuntimeConfigV2Test {
    @AfterEach
    void resetState() {
        VoiceRuntimeConfig.setVoiceEnabled(true);
        VoiceRuntimeConfig.setTtsLanguage("ko");
    }

    @Test
    void testVoiceToggle() {
        VoiceRuntimeConfig.setVoiceEnabled(false);
        assertFalse(VoiceRuntimeConfig.isVoiceEnabled());
        VoiceRuntimeConfig.setVoiceEnabled(true);
        assertTrue(VoiceRuntimeConfig.isVoiceEnabled());
    }

    @Test
    void testLanguageSetting() {
        VoiceRuntimeConfig.setTtsLanguage("en");
        assertEquals("en", VoiceRuntimeConfig.getTtsLanguage());
        VoiceRuntimeConfig.setTtsLanguage("bad");
        assertEquals("ko", VoiceRuntimeConfig.getTtsLanguage());
    }
}
