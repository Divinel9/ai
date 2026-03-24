package dev.aicompanion.mod.voice;

import java.util.function.Supplier;

public final class SttRetryHandler {
    static final int MAX_STT_RETRIES = 3;
    static final String STATUS_STT_FAILED = "voice:stt:failed";
    static final int TTS_MAX_RETRIES = 3;
    static final long TTS_BASE_RETRY_DELAY_MS = 500L;
    static final String TTS_FALLBACK_CODE = "voice.fallback_text";

    public <T> T retryTranscription(byte[] audio, Supplier<T> attempt) {
        RuntimeException last = null;
        for (int i = 0; i < MAX_STT_RETRIES; i++) {
            try {
                return attempt.get();
            } catch (RuntimeException exception) {
                last = exception;
            }
        }
        throw last == null ? new IllegalStateException(STATUS_STT_FAILED) : last;
    }

    public String onFinalFailure() {
        return STATUS_STT_FAILED;
    }

    public RetryPlan retryTts(String text, int attemptCount) {
        int safeAttemptCount = Math.max(0, attemptCount);
        int nextAttempt = Math.min(TTS_MAX_RETRIES, safeAttemptCount + 1);
        long delayMs = TTS_BASE_RETRY_DELAY_MS * (1L << Math.max(0, safeAttemptCount));
        boolean shouldRetry = safeAttemptCount < TTS_MAX_RETRIES;
        return new RetryPlan(text == null ? "" : text, nextAttempt, delayMs, shouldRetry);
    }

    public String handleTtsFinalFailure(String text) {
        return TTS_FALLBACK_CODE;
    }

    public boolean shouldRetryTts(int attemptCount) {
        return Math.max(0, attemptCount) < TTS_MAX_RETRIES;
    }

    public record RetryPlan(String text, int nextAttempt, long delayMs, boolean shouldRetry) {
    }
}
