package dev.aicompanion.mod.voice;

public final class SttFailureHandler {
    static final String STATUS_PREFIX = "voice:stt_failure:";
    static final String STATUS_SUGGEST_TEXT_INPUT = "voice:stt_failure:suggest_text_input";
    static final int MAX_CONSECUTIVE_FAILURES = 3;
    private int consecutiveFailures;

    public String handleFailure(SttFailureReason reason) {
        int failures = recordFailure();
        String code = statusForReason(reason);
        if (failures >= MAX_CONSECUTIVE_FAILURES) {
            return code + "|" + STATUS_SUGGEST_TEXT_INPUT;
        }
        return code;
    }

    public int recordFailure() {
        return ++this.consecutiveFailures;
    }

    public void resetFailureCount() {
        this.consecutiveFailures = 0;
    }

    public boolean shouldSuggestTextInput() {
        return this.consecutiveFailures >= MAX_CONSECUTIVE_FAILURES;
    }

    public String statusForReason(SttFailureReason reason) {
        SttFailureReason safeReason = reason == null ? SttFailureReason.ERROR : reason;
        return STATUS_PREFIX + safeReason.name().toLowerCase();
    }

    public enum SttFailureReason {
        LOW_CONFIDENCE, EMPTY_RESULT, TIMEOUT, ERROR
    }
}
