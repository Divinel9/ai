package dev.aicompanion.mod.memory.prediction;

import java.util.List;
import java.util.Map;

public final class NextActionPredictor {
    private NextActionPredictor() {
    }

    public static String predictNextAction(Map<String, Integer> learnedSequences, List<String> recentActions) {
        if (learnedSequences == null || learnedSequences.isEmpty() || recentActions == null || recentActions.isEmpty()) {
            return "";
        }
        String bestAction = "";
        int bestScore = -1;
        for (Map.Entry<String, Integer> entry : learnedSequences.entrySet()) {
            String[] sequence = entry.getKey().split(">");
            if (sequence.length < 2 || recentActions.size() < sequence.length - 1) {
                continue;
            }
            boolean matches = true;
            for (int i = 0; i < sequence.length - 1; i++) {
                String actual = normalize(recentActions.get(recentActions.size() - (sequence.length - 1) + i));
                if (!sequence[i].equals(actual)) {
                    matches = false;
                    break;
                }
            }
            if (matches && entry.getValue() > bestScore) {
                bestScore = entry.getValue();
                bestAction = sequence[sequence.length - 1];
            }
        }
        return bestAction;
    }

    private static String normalize(String action) {
        return action == null ? "" : action.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
