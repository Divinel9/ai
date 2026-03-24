package dev.aicompanion.mod.memory.learning;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class BehaviorSequenceLearner {
    public static final int MIN_SEQUENCE_LENGTH = 3;
    public static final int MIN_OCCURRENCE = 3;
    private static final int MAX_SEQUENCE_LENGTH = 5;

    private BehaviorSequenceLearner() {
    }

    public static Map<String, Integer> learnSequence(List<String> actions) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        if (actions == null || actions.size() < MIN_SEQUENCE_LENGTH) {
            return counts;
        }
        for (int length = MIN_SEQUENCE_LENGTH; length <= Math.min(MAX_SEQUENCE_LENGTH, actions.size()); length++) {
            for (int i = 0; i + length <= actions.size(); i++) {
                String key = actions.subList(i, i + length).stream()
                    .map(BehaviorSequenceLearner::normalize)
                    .collect(Collectors.joining(">"));
                counts.merge(key, 1, Integer::sum);
            }
        }
        counts.entrySet().removeIf(entry -> entry.getValue() < MIN_OCCURRENCE);
        return counts;
    }

    private static String normalize(String action) {
        return action == null ? "" : action.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
