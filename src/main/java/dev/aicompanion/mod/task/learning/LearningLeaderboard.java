package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.List;

public final class LearningLeaderboard {
    public List<String> getTopLearned(int count, TaskSuccessTracker tracker) {
        if (tracker == null) {
            return List.of();
        }
        return tracker.actionIds().stream()
            .sorted(Comparator.comparingDouble(tracker::getSuccessRate).reversed())
            .limit(Math.max(0, count))
            .toList();
    }

    public String statusCode(int count, TaskSuccessTracker tracker) {
        List<String> top = getTopLearned(count, tracker);
        String best = top.isEmpty() ? "none" : top.get(0);
        return "learning:leaderboard:count=" + top.size() + ":top=" + best;
    }
}
