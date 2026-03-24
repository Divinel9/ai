package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class SttRetryHandlerV2Test {
    @Test
    void testTtsRetryWithBackoff() {
        SttRetryHandler.RetryPlan plan = new SttRetryHandler().retryTts("voice:test", 1);
        assertEquals(2, plan.nextAttempt());
        assertEquals(1000L, plan.delayMs());
    }

    @Test
    void testTtsFinalFallback() {
        assertEquals("voice.fallback_text", new SttRetryHandler().handleTtsFinalFailure("voice:test"));
    }
}
