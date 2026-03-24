package dev.aicompanion.mod.voice;

import java.util.Optional;
import java.util.function.Supplier;

public final class SttRetryPolicy {
    private SttRetryPolicy() {
    }

    public static Optional<SpeechInput> executeWithRetry(Supplier<Optional<SpeechInput>> supplier, int maxRetries, long delayMs) {
        int attempts = 0;
        int maxAttempts = Math.max(1, maxRetries + 1);
        RuntimeException lastFailure = null;
        while (attempts < maxAttempts) {
            try {
                return supplier.get();
            } catch (RuntimeException exception) {
                lastFailure = exception;
                attempts++;
                if (attempts >= maxAttempts) {
                    throw exception;
                }
                sleep(delayMs);
            }
        }
        throw lastFailure == null ? new IllegalStateException("stt:retry_exhausted") : lastFailure;
    }

    private static void sleep(long delayMs) {
        if (delayMs <= 0L) {
            return;
        }
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(exception);
        }
    }
}
