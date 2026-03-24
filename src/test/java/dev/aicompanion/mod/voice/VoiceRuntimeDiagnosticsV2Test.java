package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class VoiceRuntimeDiagnosticsV2Test {
    @AfterEach
    void reset() {
        VoiceRuntimeDiagnostics.INSTANCE.resetForTest();
    }

    @Test
    void testSystemHealthCheck() {
        VoiceRuntimeDiagnostics diagnostics = VoiceRuntimeDiagnostics.INSTANCE;
        diagnostics.recordLatency(System.currentTimeMillis() - 50L, System.currentTimeMillis());
        assertTrue(diagnostics.getSystemHealth() >= 0.0D);
    }

    @Test
    void testErrorRateTracking() {
        VoiceRuntimeDiagnostics diagnostics = VoiceRuntimeDiagnostics.INSTANCE;
        diagnostics.recordError("stt", "timeout");
        assertTrue(diagnostics.getErrorRate("stt", 6000L) > 0.0D);
    }

    @Test
    void testLatencyTracking() {
        VoiceRuntimeDiagnostics diagnostics = VoiceRuntimeDiagnostics.INSTANCE;
        diagnostics.recordLatency(100L, 200L);
        diagnostics.recordLatency(200L, 350L);
        assertTrue(diagnostics.getAverageLatency() >= 100L);
    }

    @Test
    void testQualityReport() {
        VoiceRuntimeDiagnostics diagnostics = VoiceRuntimeDiagnostics.INSTANCE;
        diagnostics.recordError("stt", "timeout");
        diagnostics.recordLatency(100L, 200L);
        assertTrue(diagnostics.generateQualityReport().contains("voice.health."));
    }
}
