package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class FailurePatternExtractorV2 {
    public static final int FAILURE_PATTERN_MIN = 2;

    public List<FailurePattern> extractPatterns(List<ActionOutcome> failures, int minOccurrences) {
        return extract(failures, Math.max(1, minOccurrences)).entrySet().stream()
            .map(entry -> new FailurePattern(entry.getKey().actionFamily(), entry.getKey().contextKey(), entry.getValue()))
            .toList();
    }

    private static Map<PatternKey, Integer> extract(List<ActionOutcome> outcomes, int minOccurrences) {
        Map<PatternKey, Integer> counts = new HashMap<>();
        if (outcomes == null) {
            return Map.of();
        }
        for (ActionOutcome outcome : outcomes) {
            if (outcome == null || outcome.success()) {
                continue;
            }
            PatternKey key = new PatternKey(actionFamily(outcome.actionId()), outcome.contextKey());
            counts.merge(key, 1, Integer::sum);
        }
        return counts.entrySet().stream()
            .filter(entry -> entry.getValue() >= minOccurrences)
            .collect(java.util.stream.Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    private static String actionFamily(String actionId) {
        if (actionId == null || actionId.isBlank()) {
            return "";
        }
        int underscore = actionId.indexOf('_');
        return underscore < 0 ? actionId : actionId.substring(0, underscore);
    }

    private record PatternKey(String actionFamily, String contextKey) {}
}
