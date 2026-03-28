package dev.aicompanion.mod.diagnostic;

import dev.aicompanion.mod.AiCompanionMod;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Smoke Gate: 30~90초 핵심 사용감 검증.
 * <p>
 * 시나리오:
 * - follow → 30초 추종
 * - goto (home or target)
 * - speech-only reply
 * - mine/dig simple task
 * - give_item or scan_area
 * - 자율 의도 1건 이상 발생
 * - 기억 기반 행동 변화 1건
 */
public final class SmokeGate {

    public record SmokeResult(
            boolean passed,
            int scenariosPassed,
            int scenariosTotal,
            List<String> passedScenarios,
            List<String> failedScenarios
    ) {
        public String summary() {
            return String.format("SMOKE_GATE: %s (%d/%d scenarios)",
                    passed ? "PASSED" : "FAILED", scenariosPassed, scenariosTotal);
        }
    }

    /**
     * 최근 trace 이력을 분석하여 Smoke Gate를 판정한다.
     * 각 시나리오는 trace의 skill/route 기록으로 판단.
     */
    public static SmokeResult evaluate(Collection<LatencyTracer.TraceRecord> traces) {
        List<String> passed = new ArrayList<>();
        List<String> failed = new ArrayList<>();

        // 시나리오별 확인
        checkScenario(traces, "follow", "follow", passed, failed);
        checkScenario(traces, "stay", "stay", passed, failed);
        checkScenario(traces, "goto", "goto", passed, failed);
        checkScenario(traces, "mine_block", "mine_block", passed, failed);
        checkScenario(traces, "speech_only", null, passed, failed); // route=fast, skill 없음
        checkScenario(traces, "give_item_or_scan", "give_item", passed, failed);

        // 자율 의도 발생 확인
        boolean hasAutonomyTrace = false;
        for (LatencyTracer.TraceRecord t : traces) {
            if (t.intentSource != null && !t.intentSource.isEmpty()
                    && !"PLAYER_COMMAND".equals(t.intentSource)) {
                hasAutonomyTrace = true;
                break;
            }
        }
        if (hasAutonomyTrace) passed.add("autonomy_intent");
        else failed.add("autonomy_intent");

        // 기억 기반 행동 변화 확인
        boolean hasMemoryImpact = false;
        for (LatencyTracer.TraceRecord t : traces) {
            if (t.memoryUsed) {
                hasMemoryImpact = true;
                break;
            }
        }
        if (hasMemoryImpact) passed.add("memory_impact");
        else failed.add("memory_impact");

        int total = passed.size() + failed.size();
        boolean allPassed = failed.isEmpty();
        SmokeResult result = new SmokeResult(allPassed, passed.size(), total, passed, failed);
        AiCompanionMod.LOGGER.info("[GATE] {}", result.summary());
        return result;
    }

    private static void checkScenario(Collection<LatencyTracer.TraceRecord> traces,
                                       String scenarioName, String skillName,
                                       List<String> passed, List<String> failed) {
        boolean found = false;
        for (LatencyTracer.TraceRecord t : traces) {
            if (skillName == null) {
                // speech-only: fast route, no skill action
                if ("fast".equals(t.routeType) && t.success) {
                    found = true;
                    break;
                }
            } else if (t.inputText != null && t.success) {
                // Check if any trace shows this skill executed successfully
                if (t.inputText.contains(skillName) || scenarioName.equals(t.routeType)) {
                    found = true;
                    break;
                }
            }
        }
        if (found) passed.add(scenarioName);
        else failed.add(scenarioName);
    }
}
