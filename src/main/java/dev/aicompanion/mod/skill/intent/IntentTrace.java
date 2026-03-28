package dev.aicompanion.mod.skill.intent;

import java.util.List;
import java.util.Map;

/**
 * IntentArena의 한 번의 평가 사이클에 대한 trace 기록.
 * 디버그, 로깅, replay에 사용.
 */
public record IntentTrace(
        long tick,
        List<IntentCandidate> candidates,
        Intent selected,
        String selectionReason,
        Map<Intent, String> droppedWithReasons,
        List<String> memoryUsed,
        List<String> observerFacts,
        long evaluationDurationNanos
) {
    public String toLogLine() {
        String selectedStr = selected != null
                ? String.format("%s/%s(%.2f)", selected.type(), selected.skillName(), selected.score().aggregate())
                : "NONE";
        return String.format("[IntentTrace] tick=%d candidates=%d selected=%s reason=%s duration=%.1fms",
                tick, candidates.size(), selectedStr, selectionReason,
                evaluationDurationNanos / 1_000_000.0);
    }
}
