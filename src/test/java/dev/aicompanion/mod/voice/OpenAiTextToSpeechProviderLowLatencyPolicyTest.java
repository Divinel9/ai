package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class OpenAiTextToSpeechProviderLowLatencyPolicyTest {
    @AfterEach
    void tearDown() {
        VoiceRuntimeDiagnostics.INSTANCE.resetForTest();
    }

    @Test
    void skipsLowLatencyTtsWhenRecentTtsWasSlow() {
        VoiceRuntimeDiagnostics diagnostics = VoiceRuntimeDiagnostics.INSTANCE;
        long startedAt = System.currentTimeMillis() - 3000L;
        diagnostics.recordAudioReceived(startedAt);
        diagnostics.recordTtsQueued(startedAt);
        diagnostics.recordTtsCompleted(startedAt);

        assertTrue(OpenAiTextToSpeechProvider.shouldSkipForLowLatency(lowLatencyRequest(), diagnostics));
    }

    @Test
    void skipsLowLatencyTtsWhenRecentVoiceEndToEndWasSlow() {
        VoiceRuntimeDiagnostics diagnostics = VoiceRuntimeDiagnostics.INSTANCE;
        long startedAt = System.currentTimeMillis() - 4500L;
        diagnostics.recordAudioReceived(startedAt);
        diagnostics.recordTranscriptRouted();
        diagnostics.recordTtsQueued(startedAt);
        diagnostics.recordTtsCompleted(startedAt);

        assertTrue(OpenAiTextToSpeechProvider.shouldSkipForLowLatency(lowLatencyRequest(), diagnostics));
    }

    @Test
    void keepsNormalTtsWhenLatencyIsHealthy() {
        VoiceRuntimeDiagnostics diagnostics = VoiceRuntimeDiagnostics.INSTANCE;
        long startedAt = System.currentTimeMillis() - 200L;
        diagnostics.recordAudioReceived(startedAt);
        diagnostics.recordTtsQueued(startedAt);
        diagnostics.recordTtsCompleted(startedAt);

        assertFalse(OpenAiTextToSpeechProvider.shouldSkipForLowLatency(lowLatencyRequest(), diagnostics));
    }

    @Test
    void ignoresSlowHistoryForNonLowLatencyRequests() {
        VoiceRuntimeDiagnostics diagnostics = VoiceRuntimeDiagnostics.INSTANCE;
        long startedAt = System.currentTimeMillis() - 3000L;
        diagnostics.recordAudioReceived(startedAt);
        diagnostics.recordTtsQueued(startedAt);
        diagnostics.recordTtsCompleted(startedAt);

        assertFalse(OpenAiTextToSpeechProvider.shouldSkipForLowLatency(normalLatencyRequest(), diagnostics));
    }

    private VoiceReplyRequest lowLatencyRequest() {
        return new VoiceReplyRequest(null, null, "알겠어. 바로 갈게.", "ko-KR", true);
    }

    private VoiceReplyRequest normalLatencyRequest() {
        return new VoiceReplyRequest(null, null, "알겠어. 바로 갈게.", "ko-KR", false);
    }
}