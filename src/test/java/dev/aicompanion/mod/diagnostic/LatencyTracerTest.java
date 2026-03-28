package dev.aicompanion.mod.diagnostic;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pure-logic tests for LatencyTracer.
 * No Minecraft bootstrap required.
 */
final class LatencyTracerTest {

    private LatencyTracer tracer;

    @BeforeEach
    void setUp() {
        tracer = new LatencyTracer();
    }

    // ── beginTrace + endTrace ────────────────────────────────────────────

    @Test
    void beginAndEndTraceCreatesRecord() {
        assertNull(tracer.lastTrace(), "No traces should exist initially");

        tracer.beginTrace("hello", 100);
        tracer.endTrace();

        LatencyTracer.TraceRecord record = tracer.lastTrace();
        assertNotNull(record);
        assertEquals("hello", record.inputText);
        assertEquals(100, record.tick);
        assertTrue(record.inputReceivedNanos > 0);
    }

    // ── lastTrace returns most recent ────────────────────────────────────

    @Test
    void lastTraceReturnsMostRecent() {
        tracer.beginTrace("first", 1);
        tracer.endTrace();

        tracer.beginTrace("second", 2);
        tracer.endTrace();

        assertEquals("second", tracer.lastTrace().inputText);
    }

    // ── recordRouteResult ────────────────────────────────────────────────

    @Test
    void recordRouteResultStoresRouteType() {
        tracer.beginTrace("test", 10);
        tracer.recordRouteResult("fast", System.nanoTime());
        tracer.endTrace();

        assertEquals("fast", tracer.lastTrace().routeType);
    }

    // ── recordLlmStart ───────────────────────────────────────────────────

    @Test
    void recordLlmStartIncrementsLlmCount() {
        tracer.beginTrace("test", 10);
        tracer.recordLlmStart();
        tracer.recordLlmStart();
        tracer.endTrace();

        assertEquals(2, tracer.lastTrace().llmCallCount);
    }

    // ── lastLlmCallCount ─────────────────────────────────────────────────

    @Test
    void lastLlmCallCountReturnsCorrectCount() {
        assertEquals(-1, tracer.lastLlmCallCount(), "Should return -1 when no traces exist");

        tracer.beginTrace("test", 10);
        tracer.recordLlmStart();
        tracer.recordLlmStart();
        tracer.recordLlmStart();
        tracer.endTrace();

        assertEquals(3, tracer.lastLlmCallCount());
    }

    // ── lastActionStartLatencyMs ─────────────────────────────────────────

    @Test
    void lastActionStartLatencyMsReturnsPositiveValue() {
        tracer.beginTrace("test", 10);
        // Simulate some processing time
        tracer.recordFirstActionStart();
        tracer.endTrace();

        double latency = tracer.lastActionStartLatencyMs();
        // firstActionStartNanos - inputReceivedNanos should be >= 0
        assertTrue(latency >= 0, "Action start latency should be non-negative, was: " + latency);
    }

    @Test
    void lastActionStartLatencyMsReturnsNegativeOneWhenNoAction() {
        tracer.beginTrace("test", 10);
        tracer.endTrace();

        assertEquals(-1.0, tracer.lastActionStartLatencyMs(), 0.001);
    }

    // ── Max traces bounded ───────────────────────────────────────────────

    @Test
    void maxTracesBounded() {
        for (int i = 0; i < 250; i++) {
            tracer.beginTrace("trace_" + i, i);
            tracer.endTrace();
        }

        assertTrue(tracer.recentTraces().size() <= 200,
                "Traces should be bounded to MAX_TRACES (200), but was: " + tracer.recentTraces().size());
        assertEquals("trace_249", tracer.lastTrace().inputText, "Last trace should be the most recent one");
    }
}
