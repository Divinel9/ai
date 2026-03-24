package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class TradeGoalManager {
    static final long GOAL_CHECK_INTERVAL = 400L;
    static final boolean COMPLETION_NOTIFY = true;
    static final boolean AUTO_NEXT_GOAL = true;
    private final Map<String, Integer> goals = new HashMap<>();

    int setGoal(String itemType, int targetAmount) {
        String key = normalize(itemType);
        int safeTarget = Math.max(0, targetAmount);
        goals.put(key, safeTarget);
        return safeTarget;
    }

    double getProgress(String itemType, int currentAmount) {
        int target = goals.getOrDefault(normalize(itemType), 0);
        if (target <= 0) {
            return currentAmount > 0 ? 1.0D : 0.0D;
        }
        return Math.min(1.0D, Math.max(0.0D, (double) Math.max(0, currentAmount) / (double) target));
    }

    boolean isGoalMet(String itemType, int current, int target) {
        int resolvedTarget = target > 0 ? target : goals.getOrDefault(normalize(itemType), 0);
        return resolvedTarget > 0 && Math.max(0, current) >= resolvedTarget;
    }

    String emitCode(String goalType, int current, int target) {
        return "trade:goal:type=" + normalize(goalType) + ":progress=" + Math.max(0, current) + "/" + Math.max(0, target);
    }

    String nextAction(String itemType, int currentAmount) {
        double progress = getProgress(itemType, currentAmount);
        if (progress >= 1.0D) {
            return AUTO_NEXT_GOAL ? "advance" : "hold";
        }
        return progress >= 0.5D ? "focus" : "ramp";
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "goal" : value.toLowerCase(Locale.ROOT);
    }
}
