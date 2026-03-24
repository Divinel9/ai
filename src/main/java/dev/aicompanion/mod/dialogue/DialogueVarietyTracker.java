package dev.aicompanion.mod.dialogue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class DialogueVarietyTracker {
    private static final int HISTORY_LIMIT = 5;

    private final Map<String, Deque<String>> recentByContext = new HashMap<>();

    public VarietyChoice selectVariant(String contextKey, List<String> candidates) {
        String key = contextKey == null || contextKey.isBlank() ? "general" : contextKey;
        if (candidates == null || candidates.isEmpty()) {
            return new VarietyChoice("", false, 0.0D);
        }
        Deque<String> history = this.recentByContext.computeIfAbsent(key, unused -> new ArrayDeque<>());
        String selected = candidates.get(0);
        for (String candidate : candidates) {
            if (!history.contains(candidate)) {
                selected = candidate;
                break;
            }
        }
        boolean repeated = history.contains(selected);
        history.addLast(selected);
        while (history.size() > HISTORY_LIMIT) {
            history.removeFirst();
        }
        double varietyScore = 1.0D - ((double) distinctCount(history) / (double) history.size());
        return new VarietyChoice(selected, repeated, Math.max(0.0D, 1.0D - varietyScore));
    }

    public int recentCount(String contextKey) {
        Deque<String> history = this.recentByContext.get(contextKey);
        return history == null ? 0 : history.size();
    }

    private int distinctCount(Deque<String> history) {
        return (int) history.stream().distinct().count();
    }

    public record VarietyChoice(String selected, boolean repeated, double varietyScore) {
    }
}
