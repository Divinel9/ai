package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

final class SttRetryPolicyTest {
    @Test
    void returnsImmediatelyWhenFirstAttemptSucceeds() {
        AtomicInteger attempts = new AtomicInteger();

        Optional<SpeechInput> result = SttRetryPolicy.executeWithRetry(() -> {
            attempts.incrementAndGet();
            return Optional.of(new SpeechInput("가자", "ko-KR", 0.9D));
        }, 2, 0L);

        assertTrue(result.isPresent());
        assertEquals(1, attempts.get());
    }

    @Test
    void retriesUntilSuccessWithinLimit() {
        AtomicInteger attempts = new AtomicInteger();

        Optional<SpeechInput> result = SttRetryPolicy.executeWithRetry(() -> {
            if (attempts.getAndIncrement() == 0) {
                throw new IllegalStateException("retry");
            }
            return Optional.of(new SpeechInput("가자", "ko-KR", 0.9D));
        }, 2, 0L);

        assertTrue(result.isPresent());
        assertEquals(2, attempts.get());
    }

    @Test
    void returnsEmptyAfterSuccessfulRetryPathWithEmptyResult() {
        AtomicInteger attempts = new AtomicInteger();

        Optional<SpeechInput> result = SttRetryPolicy.executeWithRetry(() -> {
            attempts.incrementAndGet();
            return Optional.empty();
        }, 2, 0L);

        assertTrue(result.isEmpty());
        assertEquals(1, attempts.get());
    }
}
