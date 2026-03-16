package dev.aicompanion.mod.dialogue;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class LlmRuntimeDiagnostics {
    public static final LlmRuntimeDiagnostics INSTANCE = new LlmRuntimeDiagnostics();
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private boolean apiKeyVisible;
    private String apiKeySource = "none";
    private String lastInterpreterUsed = "none";
    private String lastFallbackReason = "none";
    private String lastParsedIntent = "none";
    private long lastRequestStartedAt;
    private long lastResponseReceivedAt;
    private long lastAsyncDispatchAt;
    private long lastAsyncCompletionAt;
    private long lastImmediateAckAt;
    private long lastInFlightRejectedAt;
    private long lastModelLatencyMillis;
    private long lastEndToEndLatencyMillis;
    private long lastImmediateAckLatencyMillis;
    private long lastProcessingOverheadMillis;
    private long inFlightRejectCount;

    private LlmRuntimeDiagnostics() {
    }

    public synchronized void recordApiKeyVisibility(boolean visible, String source) {
        this.apiKeyVisible = visible;
        this.apiKeySource = source == null || source.isBlank() ? "none" : source;
    }

    public synchronized void recordRequestStarted() {
        this.lastRequestStartedAt = System.currentTimeMillis();
    }

    public synchronized void recordResponseReceived() {
        this.lastResponseReceivedAt = System.currentTimeMillis();
        if (this.lastRequestStartedAt > 0L && this.lastResponseReceivedAt >= this.lastRequestStartedAt) {
            this.lastModelLatencyMillis = this.lastResponseReceivedAt - this.lastRequestStartedAt;
        }
    }

    public synchronized void recordAsyncDispatch(long startedAt) {
        this.lastAsyncDispatchAt = startedAt;
    }

    public synchronized void recordImmediateAcknowledgement(long dispatchStartedAt) {
        this.lastImmediateAckAt = System.currentTimeMillis();
        if (dispatchStartedAt > 0L && this.lastImmediateAckAt >= dispatchStartedAt) {
            this.lastImmediateAckLatencyMillis = this.lastImmediateAckAt - dispatchStartedAt;
        }
    }

    public synchronized void recordInFlightRejected() {
        this.lastInFlightRejectedAt = System.currentTimeMillis();
        this.inFlightRejectCount++;
    }

    public synchronized void recordAsyncCompletion(long startedAt) {
        this.lastAsyncCompletionAt = System.currentTimeMillis();
        if (startedAt > 0L && this.lastAsyncCompletionAt >= startedAt) {
            this.lastEndToEndLatencyMillis = this.lastAsyncCompletionAt - startedAt;
        }
        this.lastProcessingOverheadMillis = this.lastModelLatencyMillis <= 0L
            ? 0L
            : Math.max(0L, this.lastEndToEndLatencyMillis - this.lastModelLatencyMillis);
    }

    public synchronized void recordFallback(String reason) {
        this.lastFallbackReason = reason == null || reason.isBlank() ? "unknown" : reason;
    }

    public synchronized void recordInterpreterUsed(String interpreter) {
        this.lastInterpreterUsed = interpreter == null || interpreter.isBlank() ? "none" : interpreter;
    }

    public synchronized void recordParsedIntent(DialogueIntent intent) {
        this.lastParsedIntent = intent == null
            ? "none"
            : intent.type().name()
                + " target=" + intent.gatherTarget().or(() -> intent.buildTarget()).orElse("-")
                + " rationale=" + intent.rationale()
                + " plan=" + intent.planSummary();
    }

    public synchronized boolean isApiKeyVisible() {
        return this.apiKeyVisible;
    }

    public synchronized String apiKeySource() {
        return this.apiKeySource;
    }

    public synchronized String lastInterpreterUsed() {
        return this.lastInterpreterUsed;
    }

    public synchronized String lastFallbackReason() {
        return this.lastFallbackReason;
    }

    public synchronized String lastParsedIntent() {
        return this.lastParsedIntent;
    }

    public synchronized String lastRequestStartedText() {
        return format(this.lastRequestStartedAt);
    }

    public synchronized String lastResponseReceivedText() {
        return format(this.lastResponseReceivedAt);
    }

    public synchronized long lastModelLatencyMillis() {
        return this.lastModelLatencyMillis;
    }

    public synchronized long lastEndToEndLatencyMillis() {
        return this.lastEndToEndLatencyMillis;
    }

    public synchronized long lastImmediateAckLatencyMillis() {
        return this.lastImmediateAckLatencyMillis;
    }

    public synchronized long lastProcessingOverheadMillis() {
        return this.lastProcessingOverheadMillis;
    }

    public synchronized String lastAsyncDispatchText() {
        return format(this.lastAsyncDispatchAt);
    }

    public synchronized String lastAsyncCompletionText() {
        return format(this.lastAsyncCompletionAt);
    }

    public synchronized String lastImmediateAckText() {
        return format(this.lastImmediateAckAt);
    }

    public synchronized String lastInFlightRejectedText() {
        return format(this.lastInFlightRejectedAt);
    }

    public synchronized long inFlightRejectCount() {
        return this.inFlightRejectCount;
    }

    synchronized void resetForTest() {
        this.apiKeyVisible = false;
        this.apiKeySource = "none";
        this.lastInterpreterUsed = "none";
        this.lastFallbackReason = "none";
        this.lastParsedIntent = "none";
        this.lastRequestStartedAt = 0L;
        this.lastResponseReceivedAt = 0L;
        this.lastAsyncDispatchAt = 0L;
        this.lastAsyncCompletionAt = 0L;
        this.lastImmediateAckAt = 0L;
        this.lastInFlightRejectedAt = 0L;
        this.lastModelLatencyMillis = 0L;
        this.lastEndToEndLatencyMillis = 0L;
        this.lastImmediateAckLatencyMillis = 0L;
        this.lastProcessingOverheadMillis = 0L;
        this.inFlightRejectCount = 0L;
    }

    private String format(long epochMillis) {
        return epochMillis <= 0 ? "none" : FORMATTER.format(Instant.ofEpochMilli(epochMillis));
    }
}