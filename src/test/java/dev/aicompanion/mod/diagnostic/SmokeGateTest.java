package dev.aicompanion.mod.diagnostic;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pure-logic tests for SmokeGate.
 * No Minecraft bootstrap required.
 */
final class SmokeGateTest {

    // ── Empty traces → all scenarios fail ─────────────────────────────────

    @Test
    void emptyTraces_allScenariosFail() {
        Deque<LatencyTracer.TraceRecord> traces = new ArrayDeque<>();

        SmokeGate.SmokeResult result = SmokeGate.evaluate(traces);

        assertFalse(result.passed(), "Empty traces should fail");
        assertEquals(0, result.scenariosPassed());
        assertTrue(result.scenariosTotal() > 0, "Should have scenarios defined");
        assertTrue(result.failedScenarios().contains("follow"));
        assertTrue(result.failedScenarios().contains("autonomy_intent"));
        assertTrue(result.failedScenarios().contains("memory_impact"));
    }

    // ── Traces with follow success → follow passes ────────────────────────

    @Test
    void tracesWithFollowSuccess_followPasses() {
        Deque<LatencyTracer.TraceRecord> traces = new ArrayDeque<>();

        LatencyTracer.TraceRecord followTrace = new LatencyTracer.TraceRecord();
        followTrace.inputText = "follow me";
        followTrace.routeType = "fast";
        followTrace.success = true;
        traces.add(followTrace);

        SmokeGate.SmokeResult result = SmokeGate.evaluate(traces);

        assertTrue(result.passedScenarios().contains("follow"),
                "Follow scenario should pass when trace contains 'follow' input with success");
    }

    // ── Traces with autonomy intent → autonomy_intent passes ──────────────

    @Test
    void tracesWithAutonomyIntent_autonomyIntentPasses() {
        Deque<LatencyTracer.TraceRecord> traces = new ArrayDeque<>();

        LatencyTracer.TraceRecord autonomyTrace = new LatencyTracer.TraceRecord();
        autonomyTrace.inputText = "autonomy:explore";
        autonomyTrace.intentSource = "AUTONOMOUS";
        autonomyTrace.routeType = "normal";
        autonomyTrace.success = true;
        traces.add(autonomyTrace);

        SmokeGate.SmokeResult result = SmokeGate.evaluate(traces);

        assertTrue(result.passedScenarios().contains("autonomy_intent"),
                "Autonomy intent should pass when non-PLAYER_COMMAND intentSource exists");
        assertFalse(result.failedScenarios().contains("autonomy_intent"));
    }

    // ── Traces with PLAYER_COMMAND only → autonomy_intent fails ───────────

    @Test
    void tracesWithOnlyPlayerCommand_autonomyIntentFails() {
        Deque<LatencyTracer.TraceRecord> traces = new ArrayDeque<>();

        LatencyTracer.TraceRecord playerTrace = new LatencyTracer.TraceRecord();
        playerTrace.inputText = "mine stone";
        playerTrace.intentSource = "PLAYER_COMMAND";
        playerTrace.routeType = "fast";
        playerTrace.success = true;
        traces.add(playerTrace);

        SmokeGate.SmokeResult result = SmokeGate.evaluate(traces);

        assertTrue(result.failedScenarios().contains("autonomy_intent"),
                "Autonomy intent should fail when only PLAYER_COMMAND intentSource exists");
    }

    // ── Traces with memory impact → memory_impact passes ──────────────────

    @Test
    void tracesWithMemoryImpact_memoryImpactPasses() {
        Deque<LatencyTracer.TraceRecord> traces = new ArrayDeque<>();

        LatencyTracer.TraceRecord memoryTrace = new LatencyTracer.TraceRecord();
        memoryTrace.inputText = "go to base";
        memoryTrace.memoryUsed = true;
        memoryTrace.memoryType = "location";
        memoryTrace.memoryImpact = "recalled saved location";
        memoryTrace.routeType = "normal";
        memoryTrace.success = true;
        traces.add(memoryTrace);

        SmokeGate.SmokeResult result = SmokeGate.evaluate(traces);

        assertTrue(result.passedScenarios().contains("memory_impact"),
                "Memory impact should pass when memoryUsed=true exists in traces");
        assertFalse(result.failedScenarios().contains("memory_impact"));
    }

    // ── No memory usage → memory_impact fails ─────────────────────────────

    @Test
    void tracesWithoutMemoryUsage_memoryImpactFails() {
        Deque<LatencyTracer.TraceRecord> traces = new ArrayDeque<>();

        LatencyTracer.TraceRecord simpleTrace = new LatencyTracer.TraceRecord();
        simpleTrace.inputText = "hello";
        simpleTrace.routeType = "fast";
        simpleTrace.success = true;
        simpleTrace.memoryUsed = false;
        traces.add(simpleTrace);

        SmokeGate.SmokeResult result = SmokeGate.evaluate(traces);

        assertTrue(result.failedScenarios().contains("memory_impact"),
                "Memory impact should fail when no trace has memoryUsed=true");
    }

    // ── Multiple scenarios passing together ───────────────────────────────

    @Test
    void multipleScenariosPassing() {
        Deque<LatencyTracer.TraceRecord> traces = new ArrayDeque<>();

        // Follow trace
        LatencyTracer.TraceRecord followTrace = new LatencyTracer.TraceRecord();
        followTrace.inputText = "follow me";
        followTrace.routeType = "fast";
        followTrace.success = true;
        traces.add(followTrace);

        // Autonomy trace
        LatencyTracer.TraceRecord autonomyTrace = new LatencyTracer.TraceRecord();
        autonomyTrace.inputText = "autonomy:patrol";
        autonomyTrace.intentSource = "REACTIVE";
        autonomyTrace.routeType = "normal";
        autonomyTrace.success = true;
        traces.add(autonomyTrace);

        // Memory trace
        LatencyTracer.TraceRecord memoryTrace = new LatencyTracer.TraceRecord();
        memoryTrace.inputText = "go home";
        memoryTrace.memoryUsed = true;
        memoryTrace.routeType = "normal";
        memoryTrace.success = true;
        traces.add(memoryTrace);

        SmokeGate.SmokeResult result = SmokeGate.evaluate(traces);

        assertTrue(result.passedScenarios().contains("follow"));
        assertTrue(result.passedScenarios().contains("autonomy_intent"));
        assertTrue(result.passedScenarios().contains("memory_impact"));
        assertTrue(result.scenariosPassed() >= 3,
                "At least 3 scenarios should pass, got: " + result.scenariosPassed());
    }
}
