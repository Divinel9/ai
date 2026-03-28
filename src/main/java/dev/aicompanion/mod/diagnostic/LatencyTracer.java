package dev.aicompanion.mod.diagnostic;

import dev.aicompanion.mod.AiCompanionMod;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Player input → action start 지연을 추적하는 trace 인프라.
 * <p>
 * 모든 player turn에 대해 구조화된 trace를 기록한다.
 * Quick Gate, Smoke Gate, 회귀 테스트의 기반.
 */
public final class LatencyTracer {

    private static final int MAX_TRACES = 200;
    private final Deque<TraceRecord> traces = new ArrayDeque<>();

    private TraceRecord current;

    // ── Trace 시작/종료 ──────────────────────────────────────────────────

    public synchronized void beginTrace(String inputText, long tick) {
        current = new TraceRecord();
        current.inputText = inputText;
        current.tick = tick;
        current.inputReceivedNanos = System.nanoTime();
    }

    public synchronized void recordRouteResult(String routeType, long nanos) {
        if (current != null) {
            current.routeType = routeType;
            current.routeEndNanos = nanos;
        }
    }

    public synchronized void recordLlmStart() {
        if (current != null) {
            current.llmCallCount++;
            current.llmStartNanos = System.nanoTime();
        }
    }

    public synchronized void recordLlmEnd(String model, int tokenCount) {
        if (current != null) {
            current.llmEndNanos = System.nanoTime();
            current.llmModel = model;
            current.llmTokenCount = tokenCount;
        }
    }

    public synchronized void recordPlanParsed(int stepCount) {
        if (current != null) {
            current.planStepCount = stepCount;
            current.planParseEndNanos = System.nanoTime();
        }
    }

    public synchronized void recordExecuteSubmit() {
        if (current != null) {
            current.executeSubmitNanos = System.nanoTime();
        }
    }

    public synchronized void recordFirstActionStart() {
        if (current != null && current.firstActionStartNanos == 0) {
            current.firstActionStartNanos = System.nanoTime();
        }
    }

    public synchronized void recordFirstSpeechVisible(String speechSource) {
        if (current != null && current.firstSpeechVisibleNanos == 0) {
            current.firstSpeechVisibleNanos = System.nanoTime();
            current.speechSource = speechSource;
        }
    }

    public synchronized void recordCompletion(boolean success, String failureCode) {
        if (current != null) {
            current.completionNanos = System.nanoTime();
            current.success = success;
            current.failureCode = failureCode;
        }
    }

    public synchronized void recordTruthMismatch(String detail) {
        if (current != null) {
            current.truthMismatch = true;
            current.truthMismatchDetail = detail;
        }
    }

    public synchronized void recordReplanReason(String reason) {
        if (current != null) {
            current.replanReason = reason;
            current.replanCount++;
        }
    }

    public synchronized void recordIntentInfo(String intentSource, int candidateCount,
                                  String selectedIntent, String selectionReason) {
        if (current != null) {
            current.intentSource = intentSource;
            current.intentCandidateCount = candidateCount;
            current.selectedIntent = selectedIntent;
            current.selectionReason = selectionReason;
        }
    }

    public synchronized void recordMemoryUsed(String memoryType, String memoryImpact) {
        if (current != null) {
            current.memoryUsed = true;
            current.memoryType = memoryType;
            current.memoryImpact = memoryImpact;
        }
    }

    public synchronized void endTrace() {
        if (current != null) {
            traces.addLast(current);
            while (traces.size() > MAX_TRACES) {
                traces.removeFirst();
            }
            logTrace(current);
            current = null;
        }
    }

    // ── 조회 ─────────────────────────────────────────────────────────────

    public synchronized TraceRecord lastTrace() {
        return traces.peekLast();
    }

    public synchronized java.util.List<TraceRecord> recentTraces() {
        return java.util.List.copyOf(traces);
    }

    /** Quick Gate용: 마지막 trace의 LLM 호출 수 */
    public synchronized int lastLlmCallCount() {
        TraceRecord last = traces.peekLast();
        return last != null ? last.llmCallCount : -1;
    }

    /** Quick Gate용: 마지막 fast-path action start 지연 (ms) */
    public synchronized double lastActionStartLatencyMs() {
        TraceRecord last = traces.peekLast();
        if (last == null || last.firstActionStartNanos == 0) return -1;
        return (last.firstActionStartNanos - last.inputReceivedNanos) / 1_000_000.0;
    }

    // ── 로깅 ─────────────────────────────────────────────────────────────

    private void logTrace(TraceRecord t) {
        double actionLatency = t.firstActionStartNanos > 0
                ? (t.firstActionStartNanos - t.inputReceivedNanos) / 1_000_000.0 : -1;
        double speechLatency = t.firstSpeechVisibleNanos > 0
                ? (t.firstSpeechVisibleNanos - t.inputReceivedNanos) / 1_000_000.0 : -1;

        String actionStr = actionLatency >= 0
                ? String.format(java.util.Locale.ROOT, "%.1f", actionLatency) : "N/A";
        String speechStr = speechLatency >= 0
                ? String.format(java.util.Locale.ROOT, "%.1f", speechLatency) : "N/A";

        AiCompanionMod.LOGGER.info(
                "[TRACE] route={} llm={} actionStart={}ms speech={}ms success={} truth_ok={} input=\"{}\"",
                t.routeType, t.llmCallCount, actionStr, speechStr,
                t.success ? "true" : "false",
                t.truthMismatch ? "false" : "true",
                truncate(t.inputText, 40));
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }

    // ── Trace Record ─────────────────────────────────────────────────────

    public static final class TraceRecord {
        public String inputText;
        public long tick;
        public long inputReceivedNanos;

        // Routing
        public String routeType; // "fast", "normal", "reject"
        public long routeEndNanos;

        // LLM
        public int llmCallCount;
        public long llmStartNanos;
        public long llmEndNanos;
        public String llmModel;
        public int llmTokenCount;

        // Plan
        public int planStepCount;
        public long planParseEndNanos;

        // Execution
        public long executeSubmitNanos;
        public long firstActionStartNanos;

        // Speech
        public long firstSpeechVisibleNanos;
        public String speechSource; // "template" or "llm"

        // Completion
        public long completionNanos;
        public boolean success;
        public String failureCode;

        // Truth
        public boolean truthMismatch;
        public String truthMismatchDetail;

        // Replan
        public String replanReason;
        public int replanCount;

        // Intent
        public String intentSource;
        public int intentCandidateCount;
        public String selectedIntent;
        public String selectionReason;

        // Memory
        public boolean memoryUsed;
        public String memoryType;
        public String memoryImpact;
    }
}
