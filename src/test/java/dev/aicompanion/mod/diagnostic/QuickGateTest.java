package dev.aicompanion.mod.diagnostic;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pure-logic tests for QuickGate.
 * No Minecraft bootstrap required.
 */
final class QuickGateTest {

    private LatencyTracer tracer;

    @BeforeEach
    void setUp() {
        tracer = new LatencyTracer();
    }

    // ── No trace → fails ──────────────────────────────────────────────────

    @Test
    void noTrace_fails() {
        QuickGate.GateResult result = QuickGate.evaluate(tracer);

        assertFalse(result.passed());
        assertTrue(result.failures().contains("no trace recorded"));
    }

    // ── Normal fast-path trace → passes ───────────────────────────────────

    @Test
    void normalFastPathTrace_passes() {
        tracer.beginTrace("follow me", 100);
        tracer.recordRouteResult("fast", System.nanoTime());
        // single LLM call is OK
        tracer.recordLlmStart();
        tracer.recordLlmEnd("test-model", 50);
        tracer.recordFirstActionStart();
        tracer.recordCompletion(true, null);
        tracer.endTrace();

        QuickGate.GateResult result = QuickGate.evaluate(tracer);

        assertTrue(result.passed(), "Fast path with 1 LLM call should pass: " + result.summary());
    }

    // ── LLM count > 1 → fails ────────────────────────────────────────────

    @Test
    void llmCountGreaterThanOne_fails() {
        tracer.beginTrace("complex request", 200);
        tracer.recordRouteResult("normal", System.nanoTime());
        tracer.recordLlmStart();
        tracer.recordLlmEnd("model-a", 100);
        tracer.recordLlmStart(); // second LLM call
        tracer.recordLlmEnd("model-b", 200);
        tracer.recordCompletion(true, null);
        tracer.endTrace();

        QuickGate.GateResult result = QuickGate.evaluate(tracer);

        assertFalse(result.passed(), "LLM count > 1 should fail");
        assertTrue(result.failures().stream().anyMatch(f -> f.contains("llm_count")),
                "Should report llm_count failure");
    }

    // ── Fast-path latency > 1s → fails ───────────────────────────────────

    @Test
    void fastPathLatencyExceedsThreshold_fails() {
        tracer.beginTrace("slow fast path", 300);
        tracer.recordRouteResult("fast", System.nanoTime());
        tracer.recordLlmStart();
        tracer.recordLlmEnd("model", 50);

        // Manually set the trace record to simulate > 1s latency
        // We access the current trace by ending and checking the result
        LatencyTracer.TraceRecord current = accessCurrentTrace(tracer);
        if (current != null) {
            // Set firstActionStartNanos to be > 1000ms after inputReceivedNanos
            current.firstActionStartNanos = current.inputReceivedNanos + 1_500_000_000L; // 1.5s
        }
        tracer.recordCompletion(true, null);
        tracer.endTrace();

        QuickGate.GateResult result = QuickGate.evaluate(tracer);

        assertFalse(result.passed(), "Fast path > 1s latency should fail");
        assertTrue(result.failures().stream().anyMatch(f -> f.contains("fast_path_action_latency")),
                "Should report fast_path_action_latency failure");
    }

    // ── Truth mismatch → fails ────────────────────────────────────────────

    @Test
    void truthMismatch_fails() {
        tracer.beginTrace("truth check", 400);
        tracer.recordRouteResult("fast", System.nanoTime());
        tracer.recordTruthMismatch("position drift detected");
        tracer.recordFirstActionStart();
        tracer.recordCompletion(true, null);
        tracer.endTrace();

        QuickGate.GateResult result = QuickGate.evaluate(tracer);

        assertFalse(result.passed(), "Truth mismatch should fail");
        assertTrue(result.failures().stream().anyMatch(f -> f.contains("truth_mismatch")),
                "Should report truth_mismatch failure");
    }

    // ── All fields valid → passes with no warnings ────────────────────────

    @Test
    void allFieldsValid_passesWithNoWarnings() {
        tracer.beginTrace("perfect input", 500);
        tracer.recordRouteResult("fast", System.nanoTime());
        tracer.recordLlmStart();
        tracer.recordLlmEnd("model", 30);
        tracer.recordFirstActionStart();
        tracer.recordFirstSpeechVisible("template");
        tracer.recordCompletion(true, null);
        tracer.endTrace();

        QuickGate.GateResult result = QuickGate.evaluate(tracer);

        assertTrue(result.passed(), "All valid fields should pass: " + result.summary());
        assertTrue(result.warnings().isEmpty(),
                "Should have no warnings but got: " + result.warnings());
    }

    // ── evaluateAutonomy ──────────────────────────────────────────────────

    @Test
    void evaluateAutonomy_allEnabled_passes() {
        QuickGate.GateResult result = QuickGate.evaluateAutonomy(
                true, 3, 4, true, true);

        assertTrue(result.passed());
        assertTrue(result.failures().isEmpty());
    }

    @Test
    void evaluateAutonomy_arenaDisabled_fails() {
        QuickGate.GateResult result = QuickGate.evaluateAutonomy(
                false, 0, 4, true, true);

        assertFalse(result.passed());
        assertTrue(result.failures().stream().anyMatch(f -> f.contains("IntentArena disabled")));
    }

    @Test
    void evaluateAutonomy_insufficientSources_fails() {
        QuickGate.GateResult result = QuickGate.evaluateAutonomy(
                true, 2, 2, true, true);

        assertFalse(result.passed());
        assertTrue(result.failures().stream().anyMatch(f -> f.contains("IntentSources=")));
    }

    // ── Helper: access current trace record for direct field manipulation ─

    private static LatencyTracer.TraceRecord accessCurrentTrace(LatencyTracer tracer) {
        try {
            var field = LatencyTracer.class.getDeclaredField("current");
            field.setAccessible(true);
            return (LatencyTracer.TraceRecord) field.get(tracer);
        } catch (Exception e) {
            return null;
        }
    }
}
