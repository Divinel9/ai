package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.List;

public final class LearningReporter {
    static final int MAX_REPORT_ACTIONS = 5;

    public List<String> generateReport(TaskSuccessTracker tracker) {
        if (tracker == null) {
            return List.of();
        }
        return tracker.actionIds().stream()
            .sorted(Comparator.comparingInt((String actionId) -> tracker.sampleCount(actionId)).reversed().thenComparing(actionId -> actionId))
            .limit(MAX_REPORT_ACTIONS)
            .map(actionId -> "learning:stat:" + actionId + ":rate=" + String.format(java.util.Locale.ROOT, "%.2f", tracker.getSuccessRate(actionId)) + ":samples=" + tracker.sampleCount(actionId))
            .toList();
    }

    public String generateStatus(TaskSuccessTracker tracker) {
        if (tracker == null || tracker.actionIds().isEmpty()) {
            return "learning:report:tracked_types=0:total_samples=0:avg_success=0";
        }
        int tracked = tracker.actionIds().size();
        int totalSamples = tracker.actionIds().stream().mapToInt(tracker::sampleCount).sum();
        double avgSuccess = tracker.actionIds().stream().mapToDouble(tracker::getSuccessRate).average().orElse(0.0D);
        return "learning:report:tracked_types=" + tracked
            + ":total_samples=" + totalSamples
            + ":avg_success=" + (int) Math.round(avgSuccess * 100.0D);
    }
}
