package dev.aicompanion.mod.voice;

import org.junit.jupiter.api.Test;

final class VoiceSubsystemIntegratorTest {
    @Test
    void tickHandlesNullCompanion() {
        new VoiceSubsystemIntegrator().tick(null);
    }
}
