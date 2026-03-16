package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class LlmRuntimeDiagnosticsTest {
    @AfterEach
    void tearDown() {
        LlmRuntimeDiagnostics.INSTANCE.resetForTest();
    }

    @Test
    void recordsInFlightRejectTelemetry() {
        LlmRuntimeDiagnostics diagnostics = LlmRuntimeDiagnostics.INSTANCE;

        diagnostics.recordInFlightRejected();
        diagnostics.recordInFlightRejected();

        assertEquals(2L, diagnostics.inFlightRejectCount());
        assertTrue(diagnostics.lastInFlightRejectedText().length() > 0);
    }
}