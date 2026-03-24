package dev.aicompanion.mod.task.learning;

import dev.aicompanion.mod.task.TaskPriority;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class LearningPriorityAdjuster {
    public static final double PRIORITY_BOOST_PER_REQUEST = 0.05D;
    public static final double PRIORITY_DECAY_RATE = 0.01D;
    public static final double MAX_PRIORITY = 1.0D;
    public static final double MIN_PRIORITY = 0.1D;
    private final Map<String, Double> requestPriority = new LinkedHashMap<>();

    public TaskPriority adjust(String actionId, TaskSuccessTracker tracker) {
        if (actionId == null || tracker == null) {
            return TaskPriority.NORMAL;
        }
        double success = tracker.getSuccessRate(actionId);
        double requested = this.requestPriority.getOrDefault(actionId, MIN_PRIORITY);
        if (success >= 0.8D || requested >= 0.8D) return TaskPriority.HIGH;
        if (success <= 0.3D && requested <= 0.3D) return TaskPriority.LOW;
        return TaskPriority.NORMAL;
    }

    public TaskPriority adjust(String skill, double currentAccuracy, int importance) {
        if (shouldPrioritize(currentAccuracy, importance)) {
            return importance >= 8 ? TaskPriority.CRITICAL : TaskPriority.HIGH;
        }
        if (currentAccuracy >= 0.8D) {
            return TaskPriority.LOW;
        }
        return TaskPriority.NORMAL;
    }

    public List<String> getTopPriorities(Map<String, Double> accuracies, int count) {
        if (accuracies == null || accuracies.isEmpty() || count <= 0) {
            return List.of();
        }
        return accuracies.entrySet().stream()
            .sorted(Comparator.comparingDouble(Map.Entry<String, Double>::getValue))
            .limit(count)
            .map(Map.Entry::getKey)
            .toList();
    }

    public boolean shouldPrioritize(double accuracy, int importance) {
        return accuracy < 0.6D && importance >= 5;
    }

    public void recordRequest(String actionId) {
        if (actionId == null || actionId.isBlank()) {
            return;
        }
        this.requestPriority.merge(actionId, PRIORITY_BOOST_PER_REQUEST, Double::sum);
        this.requestPriority.replaceAll((ignored, value) -> Math.max(MIN_PRIORITY, Math.min(MAX_PRIORITY, value)));
    }

    public void decay() {
        this.requestPriority.replaceAll((ignored, value) -> Math.max(MIN_PRIORITY, value - PRIORITY_DECAY_RATE));
    }

    public double priorityScore(String actionId) {
        return this.requestPriority.getOrDefault(actionId, MIN_PRIORITY);
    }
}
