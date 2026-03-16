package dev.aicompanion.mod.voice;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class VoiceRuntimeDiagnostics {
    public static final VoiceRuntimeDiagnostics INSTANCE = new VoiceRuntimeDiagnostics();
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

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
            + ", dup_transcripts=" + this.duplicateTranscriptSuppressions;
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

    private String format(long epochMillis) {
        return epochMillis <= 0 ? "none" : FORMATTER.format(Instant.ofEpochMilli(epochMillis));
    }
}