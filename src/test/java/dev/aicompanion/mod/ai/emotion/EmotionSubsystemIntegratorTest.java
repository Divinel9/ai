package dev.aicompanion.mod.ai.emotion;

import org.junit.jupiter.api.Test;

final class EmotionSubsystemIntegratorTest {
    @Test
    void tickHandlesNullCompanion() {
        new EmotionSubsystemIntegrator().tick(null);
    }
}
