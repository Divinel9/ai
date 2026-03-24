package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class RegisterAdapterTest {
    @Test
    void testRegisterDetection() {
        assertEquals(RegisterAdapter.SpeechRegister.FORMAL, new RegisterAdapter().detectRegister("부탁드립니다. 도와주세요."));
    }

    @Test
    void testRegisterByTrust() {
        assertEquals(RegisterAdapter.SpeechRegister.CASUAL, new RegisterAdapter().adjustRegisterByRelationship(70.0D));
    }
}
