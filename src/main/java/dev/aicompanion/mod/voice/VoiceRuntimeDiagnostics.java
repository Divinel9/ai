package dev.aicompanion.mod.voice;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public final class VoiceRuntimeDiagnostics {
    public static final VoiceRuntimeDiagnostics INSTANCE = new VoiceRuntimeDiagnostics();
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
    static final double HEALTH_GOOD_THRESHOLD = 0.8D;
    static final double HEALTH_DEGRADED_THRESHOLD = 0.5D;
    static final long ERROR_RATE_WINDOW_TICKS = 6000L;
    static final int MAX_ERROR_RECORDS = 100;
    static final int MAX_LATENCY_RECORDS = 50;
    static final long LATENCY_WARNING_MS = 3000L;
    static final long REPORT_INTERVAL_TICKS = 12000L;

    private long lastAudioReceivedAt;
    private long lastAudioAcknowledgedAt;
    private long lastSttCompletedAt;
    private long lastTranscriptRoutedAt;
    private long lastTranscriptSuppressedAt;
    private long lastTtsQueuedAt;
    private long lastTtsCompletedAt;
    private long lastAudioAckLatencyMillis;
    private long lastSttLatencyMillis;
    private long lastRouteLatencyMillis;
    private long lastTtsLatencyMillis;
    private long lastVoiceEndToEndMillis;
    private long duplicateTranscriptSuppressions;
    private long cacheHits;
    private long cacheMisses;
    private final Map<String, Deque<ErrorRecord>> errorsByComponent = new HashMap<>();
    private final Deque<Long> latencies = new ArrayDeque<>();

    private VoiceRuntimeDiagnostics() {
    }

    public synchronized void recordAudioReceived(long startedAt) {
        this.lastAudioReceivedAt = startedAt;
    }

    public synchronized void recordAudioAcknowledged(long startedAt) {
        this.lastAudioAcknowledgedAt = System.currentTimeMillis();
        if (startedAt > 0L && this.lastAudioAcknowledgedAt >= startedAt) {
            this.lastAudioAckLatencyMillis = this.lastAudioAcknowledgedAt - startedAt;
        }
    }

    public synchronized void recordSttCompleted(long startedAt) {
        this.lastSttCompletedAt = System.currentTimeMillis();
        if (startedAt > 0L && this.lastSttCompletedAt >= startedAt) {
            this.lastSttLatencyMillis = this.lastSttCompletedAt - startedAt;
        }
    }

    public synchronized void recordTranscriptRouted() {
        this.lastTranscriptRoutedAt = System.currentTimeMillis();
        if (this.lastAudioReceivedAt > 0L && this.lastTranscriptRoutedAt >= this.lastAudioReceivedAt) {
            this.lastRouteLatencyMillis = this.lastTranscriptRoutedAt - this.lastAudioReceivedAt;
        }
    }

    public synchronized void recordTranscriptSuppressed() {
        this.lastTranscriptSuppressedAt = System.currentTimeMillis();
        this.duplicateTranscriptSuppressions++;
    }

    public synchronized void recordTtsQueued(long startedAt) {
        this.lastTtsQueuedAt = startedAt;
    }

    public synchronized void recordTtsCompleted(long startedAt) {
        this.lastTtsCompletedAt = System.currentTimeMillis();
        if (startedAt > 0L && this.lastTtsCompletedAt >= startedAt) {
            this.lastTtsLatencyMillis = this.lastTtsCompletedAt - startedAt;
        }
        if (this.lastAudioReceivedAt > 0L && this.lastTtsCompletedAt >= this.lastAudioReceivedAt) {
            this.lastVoiceEndToEndMillis = this.lastTtsCompletedAt - this.lastAudioReceivedAt;
        }
    }

    public synchronized String summary() {
        return "voice_ack_ms=" + this.lastAudioAckLatencyMillis
            + ", stt_ms=" + this.lastSttLatencyMillis
            + ", route_ms=" + this.lastRouteLatencyMillis
            + ", tts_ms=" + this.lastTtsLatencyMillis
            + ", voice_total_ms=" + this.lastVoiceEndToEndMillis
            + ", dup_transcripts=" + this.duplicateTranscriptSuppressions
            + ", cache_hits=" + this.cacheHits
            + ", cache_misses=" + this.cacheMisses;
    }

    public synchronized String timelineSummary() {
        return "voice last_audio=" + format(this.lastAudioReceivedAt)
            + ", last_ack=" + format(this.lastAudioAcknowledgedAt)
            + ", last_stt=" + format(this.lastSttCompletedAt)
            + ", last_routed=" + format(this.lastTranscriptRoutedAt)
            + ", last_suppressed=" + format(this.lastTranscriptSuppressedAt)
            + ", last_tts_queued=" + format(this.lastTtsQueuedAt)
            + ", last_tts_done=" + format(this.lastTtsCompletedAt);
    }

    synchronized void resetForTest() {
        this.lastAudioReceivedAt = 0L;
        this.lastAudioAcknowledgedAt = 0L;
        this.lastSttCompletedAt = 0L;
        this.lastTranscriptRoutedAt = 0L;
        this.lastTranscriptSuppressedAt = 0L;
        this.lastTtsQueuedAt = 0L;
        this.lastTtsCompletedAt = 0L;
        this.lastAudioAckLatencyMillis = 0L;
        this.lastSttLatencyMillis = 0L;
        this.lastRouteLatencyMillis = 0L;
        this.lastTtsLatencyMillis = 0L;
        this.lastVoiceEndToEndMillis = 0L;
        this.duplicateTranscriptSuppressions = 0L;
        this.cacheHits = 0L;
        this.cacheMisses = 0L;
        this.errorsByComponent.clear();
        this.latencies.clear();
    }

    public synchronized String lastAudioReceivedText() {
        return format(this.lastAudioReceivedAt);
    }

    public synchronized String lastAudioAcknowledgedText() {
        return format(this.lastAudioAcknowledgedAt);
    }

    public synchronized String lastSttCompletedText() {
        return format(this.lastSttCompletedAt);
    }

    public synchronized String lastTranscriptRoutedText() {
        return format(this.lastTranscriptRoutedAt);
    }

    public synchronized String lastTranscriptSuppressedText() {
        return format(this.lastTranscriptSuppressedAt);
    }

    public synchronized String lastTtsQueuedText() {
        return format(this.lastTtsQueuedAt);
    }

    public synchronized String lastTtsCompletedText() {
        return format(this.lastTtsCompletedAt);
    }

    public synchronized long lastAudioAckLatencyMillis() {
        return this.lastAudioAckLatencyMillis;
    }

    public synchronized long lastSttLatencyMillis() {
        return this.lastSttLatencyMillis;
    }

    public synchronized long lastRouteLatencyMillis() {
        return this.lastRouteLatencyMillis;
    }

    public synchronized long lastTtsLatencyMillis() {
        return this.lastTtsLatencyMillis;
    }

    public synchronized long lastVoiceEndToEndMillis() {
        return this.lastVoiceEndToEndMillis;
    }

    public synchronized long duplicateTranscriptSuppressions() {
        return this.duplicateTranscriptSuppressions;
    }

    public synchronized double getSystemHealth() {
        double errorPenalty = Math.min(1.0D, getTotalRecentErrors(ERROR_RATE_WINDOW_TICKS) / 10.0D);
        double latencyPenalty = Math.min(1.0D, getAverageLatency() / (double) Math.max(1L, LATENCY_WARNING_MS * 2L));
        double score = 1.0D - (errorPenalty * 0.5D) - (latencyPenalty * 0.5D);
        return Math.max(0.0D, Math.min(1.0D, score));
    }

    public synchronized void recordError(String component, String errorType) {
        String resolvedComponent = component == null || component.isBlank() ? "unknown" : component;
        Deque<ErrorRecord> records = this.errorsByComponent.computeIfAbsent(resolvedComponent, ignored -> new ArrayDeque<>());
        records.addLast(new ErrorRecord(errorType == null ? "unknown" : errorType, System.currentTimeMillis() / 50L));
        while (records.size() > MAX_ERROR_RECORDS) {
            records.removeFirst();
        }
    }

    public synchronized double getErrorRate(String component, long windowTicks) {
        Deque<ErrorRecord> records = this.errorsByComponent.get(component == null ? "unknown" : component);
        if (records == null || records.isEmpty()) {
            return 0.0D;
        }
        long nowTick = System.currentTimeMillis() / 50L;
        long count = records.stream().filter(record -> nowTick - record.tick() <= windowTicks).count();
        return count / (double) Math.max(1L, windowTicks);
    }

    public synchronized void recordLatency(long startMs, long endMs) {
        if (startMs <= 0L || endMs < startMs) {
            return;
        }
        this.latencies.addLast(endMs - startMs);
        while (this.latencies.size() > MAX_LATENCY_RECORDS) {
            this.latencies.removeFirst();
        }
    }

    public synchronized long getAverageLatency() {
        return this.latencies.isEmpty()
            ? 0L
            : Math.round(this.latencies.stream().mapToLong(Long::longValue).average().orElse(0.0D));
    }

    public synchronized void recordCacheHit() {
        this.cacheHits++;
    }

    public synchronized void recordCacheMiss() {
        this.cacheMisses++;
    }

    public synchronized String generateQualityReport() {
        String healthCode = getSystemHealth() >= HEALTH_GOOD_THRESHOLD
            ? "voice.health.good"
            : getSystemHealth() >= HEALTH_DEGRADED_THRESHOLD
                ? "voice.health.degraded"
                : "voice.health.critical";
        return healthCode
            + "|avg_latency_ms=" + getAverageLatency()
            + "|error_rate_stt=" + getErrorRate("stt", ERROR_RATE_WINDOW_TICKS)
            + "|cache_hit_rate=" + calculateCacheHitRate();
    }

    private double calculateCacheHitRate() {
        long total = this.cacheHits + this.cacheMisses;
        return total == 0L ? 0.0D : this.cacheHits / (double) total;
    }

    private long getTotalRecentErrors(long windowTicks) {
        long nowTick = System.currentTimeMillis() / 50L;
        return this.errorsByComponent.values().stream()
            .flatMap(Deque::stream)
            .filter(record -> nowTick - record.tick() <= windowTicks)
            .count();
    }

    private String format(long epochMillis) {
        return epochMillis <= 0 ? "none" : FORMATTER.format(Instant.ofEpochMilli(epochMillis));
    }

    private record ErrorRecord(String errorType, long tick) {
    }
}
