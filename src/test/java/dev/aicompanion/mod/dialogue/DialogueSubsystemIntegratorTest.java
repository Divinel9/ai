package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class DialogueSubsystemIntegratorTest {
    @Test
    void processMessageHandlesNullCompanion() {
        assertEquals("", new DialogueSubsystemIntegrator().processMessage(null, "hello"));
    }

    @Test
    void tickHandlesNullCompanion() {
        new DialogueSubsystemIntegrator().tick(null, 0L);
    }
}
