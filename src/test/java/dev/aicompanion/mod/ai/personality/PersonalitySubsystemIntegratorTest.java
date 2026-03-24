package dev.aicompanion.mod.ai.personality;

import org.junit.jupiter.api.Test;

final class PersonalitySubsystemIntegratorTest {
    @Test
    void tickHandlesNullCompanion() {
        new PersonalitySubsystemIntegrator().tick(null);
    }
}
