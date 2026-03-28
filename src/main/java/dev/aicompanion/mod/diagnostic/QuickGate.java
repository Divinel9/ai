package dev.aicompanion.mod.diagnostic;

import dev.aicompanion.mod.AiCompanionMod;

import java.util.ArrayList;
import java.util.List;

/**
 * Quick Gate: 10초 내 판정 가능한 구조/지연/진실성 검증.
 * <p>
 * 확인 항목:
 * - route result (fast/normal/reject)
 * - llm count (<= 1)
 * - plan parse latency
 * - action start latency
 * - speech latency
 * - truth mismatch
 * - intent source 활성 여부
 * - autonomy loop 분리 여부
 */
public final class QuickGate {

    public record GateResult(boolean passed, List<String> failures, List<String> warnings) {
        public String summary() {
            if (passed) return "QUICK_GATE: PASSED (" + warnings.size() + " warnings)";
            return "QUICK_GATE: FAILED — " + String.join("; ", failures);
        }
    }

    /**
     * 마지막 trace 기반으로 Quick Gate 판정을 수행한다.
     */
    public static GateResult evaluate(LatencyTracer tracer) {
        List<String> failures = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        LatencyTracer.TraceRecord last = tracer.lastTrace();
        if (last == null) {
            failures.add("no trace recorded");
            return new GateResult(false, failures, warnings);
        }

        // 1. LLM count <= 1
        if (last.llmCallCount > 1) {
            failures.add("llm_count=" + last.llmCallCount + " (max 1)");
        }

        // 2. Route result exists
        if (last.routeType == null || last.routeType.isEmpty()) {
            warnings.add("route_type missing");
        }

        // 3. Action start latency (fast-path < 1s, normal < 4s)
        if (last.firstActionStartNanos > 0 && last.inputReceivedNanos > 0) {
            double actionLatencyMs = (last.firstActionStartNanos - last.inputReceivedNanos) / 1_000_000.0;
            if ("fast".equals(last.routeType) && actionLatencyMs > 1000) {
                failures.add("fast_path_action_latency=" + String.format("%.0fms", actionLatencyMs) + " (max 1000ms)");
            } else if ("normal".equals(last.routeType) && actionLatencyMs > 4000) {
                failures.add("normal_action_latency=" + String.format("%.0fms", actionLatencyMs) + " (max 4000ms)");
            }
        }

        // 4. Speech latency
        if (last.firstSpeechVisibleNanos > 0 && last.inputReceivedNanos > 0) {
            double speechLatencyMs = (last.firstSpeechVisibleNanos - last.inputReceivedNanos) / 1_000_000.0;
            if (speechLatencyMs > 2000) {
                warnings.add("speech_latency=" + String.format("%.0fms", speechLatencyMs) + " (target <2000ms)");
            }
        }

        // 5. Truth mismatch
        if (last.truthMismatch) {
            failures.add("truth_mismatch: " + last.truthMismatchDetail);
        }

        boolean passed = failures.isEmpty();
        GateResult result = new GateResult(passed, failures, warnings);
        AiCompanionMod.LOGGER.info("[GATE] {}", result.summary());
        return result;
    }

    /**
     * Autonomy 구조 검증 (IntentArena 활성, Autonomy loop 분리 등).
     */
    public static GateResult evaluateAutonomy(
            boolean arenaEnabled, int activeIntentCount, int sourceCount,
            boolean criticEnabled, boolean deliberatorEnabled) {
        List<String> failures = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        if (!arenaEnabled) failures.add("IntentArena disabled");
        if (sourceCount < 4) failures.add("IntentSources=" + sourceCount + " (expected 4)");
        if (!criticEnabled) warnings.add("Critic disabled");
        if (!deliberatorEnabled) warnings.add("GoalDeliberator disabled");
        if (activeIntentCount == 0) warnings.add("no active intents");

        boolean passed = failures.isEmpty();
        return new GateResult(passed, failures, warnings);
    }
}
