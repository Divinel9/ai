package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class VoiceRuntimeDiagnosticsTest {
    @AfterEach
    void tearDown() {
        VoiceRuntimeDiagnostics.INSTANCE.resetForTest();
    }

    @Test
    void summaryReflectsRecordedLatencyValues() {
        VoiceRuntimeDiagnostics diagnostics = VoiceRuntimeDiagnostics.INSTANCE;
        long startedAt = System.currentTimeMillis() - 25L;

        diagnostics.recordAudioReceived(startedAt);
        diagnostics.recordAudioAcknowledged(startedAt);
        diagnostics.recordSttCompleted(startedAt);
        diagnostics.recordTranscriptRouted();
        diagnostics.recordTranscriptSuppressed();
        diagnostics.recordTtsQueued(startedAt);
        diagnostics.recordTtsCompleted(startedAt);

        assertTrue(diagnostics.lastAudioAckLatencyMillis() >= 0L);
        assertTrue(diagnostics.lastSttLatencyMillis() >= 0L);
        assertTrue(diagnostics.lastRouteLatencyMillis() >= 0L);
        assertTrue(diagnostics.lastTtsLatencyMillis() >= 0L);
        assertTrue(diagnostics.lastVoiceEndToEndMillis() >= 0L);
        assertEquals(1L, diagnostics.duplicateTranscriptSuppressions());
        assertTrue(diagnostics.summary().contains("voice_ack_ms="));
        assertTrue(diagnostics.summary().contains("stt_ms="));
        assertTrue(diagnostics.summary().contains("route_ms="));
        assertTrue(diagnostics.summary().contains("tts_ms="));
        assertTrue(diagnostics.summary().contains("voice_total_ms="));
        assertTrue(diagnostics.summary().contains("dup_transcripts=1"));
        assertTrue(diagnostics.timelineSummary().contains("voice last_audio="));
        assertTrue(diagnostics.timelineSummary().contains("last_suppressed="));
        assertTrue(diagnostics.timelineSummary().contains("last_tts_done="));
    }

    @Test
    void resetClearsRecordedState() {
        VoiceRuntimeDiagnostics diagnostics = VoiceRuntimeDiagnostics.INSTANCE;
        long startedAt = System.currentTimeMillis() - 10L;

        diagnostics.recordAudioReceived(startedAt);
        diagnostics.recordAudioAcknowledged(startedAt);
        diagnostics.recordSttCompleted(startedAt);
        diagnostics.recordTranscriptRouted();
        diagnostics.recordTranscriptSuppressed();
        diagnostics.recordTtsQueued(startedAt);
        diagnostics.recordTtsCompleted(startedAt);
        diagnostics.resetForTest();

        assertEquals(0L, diagnostics.lastAudioAckLatencyMillis());
        assertEquals(0L, diagnostics.lastSttLatencyMillis());
        assertEquals(0L, diagnostics.lastRouteLatencyMillis());
        assertEquals(0L, diagnostics.lastTtsLatencyMillis());
        assertEquals(0L, diagnostics.lastVoiceEndToEndMillis());
        assertEquals(0L, diagnostics.duplicateTranscriptSuppressions());
        assertTrue(diagnostics.timelineSummary().contains("none"));
    }
}