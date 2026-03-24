package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

final class SttRetryHandlerTest {
    @Test void testMaxRetries() {
        SttRetryHandler handler = new SttRetryHandler();
        AtomicInteger attempts = new AtomicInteger();
        assertThrows(RuntimeException.class, () -> handler.retryTranscription(new byte[0], () -> {
            attempts.incrementAndGet();
            throw new RuntimeException("fail");
        }));
        assertEquals(3, attempts.get());
    }

    @Test void testFailureStatusCode() {
        assertEquals("voice:stt:failed", new SttRetryHandler().onFinalFailure());
    }
}
