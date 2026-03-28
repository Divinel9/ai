package dev.aicompanion.mod.voice;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * STT retry policy.
 * <p>
 * executeWithRetry was dead code (no callers outside of tests).
 * Replaced with a simple pass-through. The class is kept because
 * {@link RoutedVoiceSystem#STT_RETRY_POLICY_TYPE} holds a type reference.
 */
public final class SttRetryPolicy {
    private SttRetryPolicy() {
    }

    /**
     * Invokes {@code supplier} once and returns its result.
     * No retry is performed — retries are handled at the network/HTTP level
     * by the underlying STT provider.
     */
    public static Optional<SpeechInput> executeWithRetry(Supplier<Optional<SpeechInput>> supplier, int maxRetries, long delayMs) {
        return supplier.get();
    }
}
