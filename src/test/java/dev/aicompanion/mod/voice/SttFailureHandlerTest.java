package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class SttFailureHandlerTest {
    @Test void lowConfidenceCode() { assertEquals("voice:stt_failure:low_confidence", new SttFailureHandler().handleFailure(SttFailureHandler.SttFailureReason.LOW_CONFIDENCE)); }
    @Test void thirdFailureSuggestsTextInput() { SttFailureHandler h = new SttFailureHandler(); h.handleFailure(SttFailureHandler.SttFailureReason.ERROR); h.handleFailure(SttFailureHandler.SttFailureReason.ERROR); assertTrue(h.handleFailure(SttFailureHandler.SttFailureReason.ERROR).contains("suggest_text_input")); }
    @Test void resetClearsCounter() { SttFailureHandler h = new SttFailureHandler(); h.recordFailure(); h.resetFailureCount(); assertEquals(1, h.recordFailure()); }
}
