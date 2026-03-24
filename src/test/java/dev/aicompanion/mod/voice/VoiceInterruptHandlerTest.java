package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class VoiceInterruptHandlerTest {
    @Test
    void flagsInterruptWhenBothPartiesSpeak() {
        VoiceInterruptHandler handler = new VoiceInterruptHandler();
        VoiceInterruptHandler.InterruptDecision decision = handler.handle(true, true, true);
        assertTrue(decision.interrupted());
    }
}
