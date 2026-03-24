package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class VoiceSystemIntegratorV2Test {
    @AfterEach
    void resetConfig() {
        VoiceRuntimeConfig.setVoiceEnabled(true);
    }

    @Test
    void testInitializationSequence() {
        VoiceSystemIntegrator integrator = new VoiceSystemIntegrator();
        assertTrue(integrator.initializeVoiceSystem());
        assertTrue(integrator.isInitialized());
    }

    @Test
    void testInitFailureFallback() {
        VoiceSystemIntegrator integrator = new VoiceSystemIntegrator();
        assertEquals("voice.init_failed", integrator.handleInitFailure("tts", new IllegalStateException("fail")));
    }

    @Test
    void testVoiceSystemTick() {
        VoiceSystemIntegrator integrator = new VoiceSystemIntegrator();
        integrator.initializeVoiceSystem();
        assertTrue(integrator.tickVoiceSystem(null, 2L).contains("voice"));
    }
}
