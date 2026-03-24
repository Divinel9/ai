package dev.aicompanion.mod.task.learning;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

public final class MovingAverageTracker {
    static final int WINDOW_SIZE = 10;
    private final Map<String, Deque<Boolean>> recentResults = new HashMap<>();

    public void recordResult(String actionId, boolean success) {
        if (actionId == null || actionId.isBlank()) {
            return;
        }
        Deque<Boolean> results = this.recentResults.computeIfAbsent(actionId, ignored -> new ArrayDeque<>());
        results.addLast(success);
        while (results.size() > WINDOW_SIZE) {
            results.removeFirst();
        }
    }

    public double getMovingAverage(String actionId) {
        Deque<Boolean> results = this.recentResults.get(actionId);
        if (results == null || results.isEmpty()) {
            return TaskSuccessTracker.DEFAULT_SUCCESS_RATE;
        }
        return results.stream().filter(Boolean::booleanValue).count() / (double) results.size();
    }
}
