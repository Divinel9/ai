package dev.aicompanion.mod.task.learning;

import dev.aicompanion.mod.task.FailureReason;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public final class FailurePatternAnalyzer {
    static final int STRATEGY_CHANGE_THRESHOLD = 3;
    static final int FAILURE_HISTORY_SIZE = 50;
    static final int PATTERN_MIN_OCCURRENCES = 3;
    static final double ROOT_CAUSE_CONFIDENCE_THRESHOLD = 0.6D;
    private final Map<String, Map<String, Integer>> failureCounts = new HashMap<>();
    private final ArrayDeque<ActionOutcome> failureHistory = new ArrayDeque<>();
    private final FailureRootCauseAnalyzer rootCauseAnalyzer = new FailureRootCauseAnalyzer();

    public Optional<String> recordFailure(String actionId, String reason) {
        if (actionId == null || actionId.isBlank() || reason == null || reason.isBlank()) {
            return Optional.empty();
        }
        int count = this.failureCounts
            .computeIfAbsent(actionId, ignored -> new HashMap<>())
            .merge(reason, 1, Integer::sum);
        rememberFailure(new ActionOutcome(actionId, reason, false));
        return count >= STRATEGY_CHANGE_THRESHOLD
            ? Optional.of("learning:strategy_change_needed:" + reason)
            : Optional.empty();
    }

    public int getFailureCount(String actionId, String reason) {
        return this.failureCounts.getOrDefault(actionId, Map.of()).getOrDefault(reason, 0);
    }

    public Map<FailureReason, Float> analyzePatterns(List<FailureReason> history) {
        Map<FailureReason, Integer> counts = new HashMap<>();
        if (history == null || history.isEmpty()) {
            return Map.of();
        }
        for (FailureReason reason : history) {
            if (reason != null) {
                counts.merge(reason, 1, Integer::sum);
            }
        }
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        Map<FailureReason, Float> normalized = new HashMap<>();
        counts.forEach((reason, count) -> normalized.put(reason, total <= 0 ? 0.0F : count / (float) total));
        return Map.copyOf(normalized);
    }

    public void recordOutcome(ActionOutcome outcome) {
        if (outcome == null || outcome.success()) {
            return;
        }
        recordFailure(outcome.actionId(), outcome.contextKey().isBlank() ? "unknown" : outcome.contextKey());
    }

    public List<FailurePattern> extractPatterns() {
        Map<String, Integer> counts = new HashMap<>();
        for (ActionOutcome outcome : this.failureHistory) {
            if (outcome == null || outcome.success()) {
                continue;
            }
            counts.merge(actionFamily(outcome.actionId()) + "|" + outcome.contextKey(), 1, Integer::sum);
        }
        return counts.entrySet().stream()
            .filter(entry -> entry.getValue() >= PATTERN_MIN_OCCURRENCES)
            .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()))
            .map(entry -> {
                String[] parts = entry.getKey().split("\\|", 2);
                return new FailurePattern(parts[0], parts.length > 1 ? parts[1] : "", entry.getValue());
            })
            .collect(Collectors.toUnmodifiableList());
    }

    public Optional<RootCause> identifyDominantRootCause(String actionId) {
        Map<String, Integer> reasons = this.failureCounts.get(actionId);
        if (reasons == null || reasons.isEmpty()) {
            return Optional.empty();
        }
        int total = reasons.values().stream().mapToInt(Integer::intValue).sum();
        Map.Entry<String, Integer> dominant = reasons.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .orElse(null);
        if (dominant == null || total <= 0) {
            return Optional.empty();
        }
        double confidence = dominant.getValue() / (double) total;
        if (confidence < ROOT_CAUSE_CONFIDENCE_THRESHOLD) {
            return Optional.empty();
        }
        FailureReason reason = FailureReason.fromString(dominant.getKey());
        RootCause rootCause = this.rootCauseAnalyzer.analyze(null, reason, Map.of("detail", dominant.getKey()));
        return Optional.of(rootCause);
    }

    private void rememberFailure(ActionOutcome outcome) {
        this.failureHistory.addLast(outcome);
        while (this.failureHistory.size() > FAILURE_HISTORY_SIZE) {
            this.failureHistory.removeFirst();
        }
    }

    private static String actionFamily(String actionId) {
        if (actionId == null || actionId.isBlank()) {
            return "";
        }
        int split = actionId.indexOf('_');
        return split < 0 ? actionId : actionId.substring(0, split);
    }
}
