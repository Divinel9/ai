package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

final class GatherGoalManager {
    static final int MAX_ACTIVE_GOALS = 5;
    static final String GOAL_COMPLETE_CODE = "gather.goal_complete";

    private final Map<String, Integer> goals = new LinkedHashMap<>();

    boolean setGatherGoal(String itemType, int targetAmount) {
        String normalized = normalize(itemType);
        if (normalized.isBlank() || targetAmount <= 0) {
            return false;
        }
        if (!this.goals.containsKey(normalized) && this.goals.size() >= MAX_ACTIVE_GOALS) {
            String oldest = this.goals.keySet().stream().findFirst().orElse("");
            if (!oldest.isBlank()) {
                this.goals.remove(oldest);
            }
        }
        this.goals.put(normalized, targetAmount);
        return true;
    }

    String checkGoalProgress(String itemType, int currentAmount) {
        String normalized = normalize(itemType);
        int target = this.goals.getOrDefault(normalized, 0);
        return "gather:goal_progress:item=" + normalized
            + ":current=" + Math.max(0, currentAmount)
            + ":target=" + Math.max(0, target)
            + ":done=" + (target > 0 && currentAmount >= target);
    }

    String onGoalComplete(String itemType, int amount) {
        return GOAL_COMPLETE_CODE
            + ":item=" + normalize(itemType)
            + ":count=" + Math.max(0, amount);
    }

    int targetAmount(String itemType) {
        return this.goals.getOrDefault(normalize(itemType), 0);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
