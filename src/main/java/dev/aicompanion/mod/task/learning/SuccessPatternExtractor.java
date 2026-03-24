package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

public final class SuccessPatternExtractor {
    public static final int PATTERN_MIN_OCCURRENCES = 3;
    public static final int SUCCESS_HISTORY_SIZE = 50;
    public static final int MIN_COMMON_FACTORS = 2;
    public static final double PATTERN_CONFIDENCE_THRESHOLD = 0.7D;

    public List<SuccessPattern> extractPatterns(List<ActionOutcome> successes, int minOccurrences) {
        List<ActionOutcome> recent = recentSuccesses(successes);
        return extract(recent, Math.max(1, minOccurrences)).entrySet().stream()
            .sorted(Map.Entry.<PatternKey, Integer>comparingByValue(java.util.Comparator.reverseOrder()))
            .map(entry -> new SuccessPattern(entry.getKey().actionFamily(), entry.getKey().contextKey(), entry.getValue()))
            .toList();
    }

    private static Map<PatternKey, Integer> extract(List<ActionOutcome> outcomes, int minOccurrences) {
        Map<PatternKey, Integer> counts = new HashMap<>();
        if (outcomes == null) {
            return Map.of();
        }
        for (ActionOutcome outcome : outcomes) {
            if (outcome == null || !outcome.success()) {
                continue;
            }
            String actionFamily = actionFamily(outcome.actionId());
            String contextKey = normalize(outcome.contextKey());
            if (commonFactors(actionFamily, contextKey) < MIN_COMMON_FACTORS) {
                continue;
            }
            PatternKey key = new PatternKey(actionFamily, contextKey);
            counts.merge(key, 1, Integer::sum);
        }
        Map<String, Integer> familyTotals = new HashMap<>();
        counts.forEach((key, count) -> familyTotals.merge(key.actionFamily(), count, Integer::sum));
        return counts.entrySet().stream()
            .filter(entry -> entry.getValue() >= minOccurrences)
            .filter(entry -> confidence(entry.getValue(), familyTotals.getOrDefault(entry.getKey().actionFamily(), entry.getValue())) >= PATTERN_CONFIDENCE_THRESHOLD
                || entry.getValue() > minOccurrences)
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                Map.Entry::getValue,
                Integer::sum,
                LinkedHashMap::new
            ));
    }

    public Map<String, List<SuccessPattern>> extractByActionFamily(List<ActionOutcome> successes) {
        return extractPatterns(successes, PATTERN_MIN_OCCURRENCES).stream()
            .collect(Collectors.groupingBy(
                SuccessPattern::actionFamily,
                LinkedHashMap::new,
                Collectors.toUnmodifiableList()
            ));
    }

    private static String actionFamily(String actionId) {
        if (actionId == null || actionId.isBlank()) {
            return "";
        }
        int underscore = actionId.indexOf('_');
        return normalize(underscore < 0 ? actionId : actionId.substring(0, underscore));
    }

    private static List<ActionOutcome> recentSuccesses(List<ActionOutcome> outcomes) {
        if (outcomes == null || outcomes.isEmpty()) {
            return List.of();
        }
        int fromIndex = Math.max(0, outcomes.size() - SUCCESS_HISTORY_SIZE);
        return outcomes.subList(fromIndex, outcomes.size());
    }

    private static int commonFactors(String actionFamily, String contextKey) {
        int count = 0;
        if (actionFamily != null && !actionFamily.isBlank()) {
            count++;
        }
        if (contextKey != null && !contextKey.isBlank()) {
            count++;
        }
        return count;
    }

    private static double confidence(int occurrences, int familyTotal) {
        if (familyTotal <= 0) {
            return 0.0D;
        }
        return occurrences / (double) familyTotal;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private record PatternKey(String actionFamily, String contextKey) {}
}
