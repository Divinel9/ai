package dev.aicompanion.mod.task.learning;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class LearningDataCompressorV2 {
    public static final double COMPRESSION_TARGET_RATIO = 0.5D;
    public static final double MERGE_SIMILARITY = 0.9D;
    public static final double MIN_CONFIDENCE_KEEP = 0.1D;
    public static final int MAX_ENTRIES_PER_SKILL = 50;

    public CompressedData compress(Map<String, List<ActionOutcome>> data, int maxEntriesPerSkill) {
        if (data == null || data.isEmpty()) {
            return new CompressedData(Map.of(), 0);
        }
        int limit = Math.max(1, maxEntriesPerSkill);
        Map<String, List<ActionOutcome>> compacted = new LinkedHashMap<>();
        int removed = 0;
        for (Map.Entry<String, List<ActionOutcome>> entry : data.entrySet()) {
            List<ActionOutcome> outcomes = entry.getValue() == null ? List.of() : List.copyOf(entry.getValue());
            List<ActionOutcome> merged;
            if (outcomes.size() <= limit) {
                merged = outcomes;
            } else {
                removed += outcomes.size() - limit;
                merged = outcomes.subList(outcomes.size() - limit, outcomes.size());
            }
            compacted.put(entry.getKey(), List.copyOf(merged));
        }
        return new CompressedData(Map.copyOf(compacted), removed);
    }

    private List<ActionOutcome> mergeSimilar(List<ActionOutcome> outcomes) {
        if (outcomes == null || outcomes.isEmpty()) {
            return List.of();
        }
        Map<String, ActionOutcome> merged = new LinkedHashMap<>();
        for (ActionOutcome outcome : outcomes) {
            if (outcome == null) {
                continue;
            }
            String key = outcome.actionId() + "|" + outcome.contextKey() + "|" + outcome.success();
            merged.putIfAbsent(key, outcome);
        }
        return merged.values().stream()
            .filter(outcome -> confidence(outcome, outcomes) >= MIN_CONFIDENCE_KEEP || outcome.success())
            .collect(Collectors.toList());
    }

    private double confidence(ActionOutcome candidate, List<ActionOutcome> outcomes) {
        long similar = outcomes.stream()
            .filter(outcome -> outcome != null && similarity(candidate, outcome) >= MERGE_SIMILARITY)
            .count();
        return outcomes.isEmpty() ? 0.0D : similar / (double) outcomes.size();
    }

    private double similarity(ActionOutcome left, ActionOutcome right) {
        if (left == null || right == null) {
            return 0.0D;
        }
        double actionScore = left.actionId().equals(right.actionId()) ? 0.6D : 0.0D;
        double contextScore = left.contextKey().equals(right.contextKey()) ? 0.3D : 0.0D;
        double successScore = left.success() == right.success() ? 0.1D : 0.0D;
        return actionScore + contextScore + successScore;
    }

    public record CompressedData(Map<String, List<ActionOutcome>> data, int removedEntries) {
        public CompressedData {
            data = data == null ? Map.of() : Map.copyOf(data);
            removedEntries = Math.max(0, removedEntries);
        }
    }
}
