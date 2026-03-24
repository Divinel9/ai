package dev.aicompanion.mod.task.delegate;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class TaskDelegator {
    private static final double MIN_CONFIDENCE = 0.25D;

    public boolean shouldDelegate(String taskType, double confidence, boolean hasTools) {
        return !hasTools || confidence < MIN_CONFIDENCE;
    }

    public String emitDelegateCode(String taskType, String reason) {
        String safeTask = taskType == null || taskType.isBlank() ? "task" : taskType.toLowerCase(Locale.ROOT);
        String safeReason = reason == null || reason.isBlank() ? "unknown" : reason.toLowerCase(Locale.ROOT).replace(' ', '_');
        return "task:delegate:" + safeTask + ":reason=" + safeReason;
    }

    public Optional<String> chooseDelegate(List<String> companionIds, Map<String, Double> confidenceByCompanion) {
        if (companionIds == null || companionIds.isEmpty()) {
            return Optional.empty();
        }
        return companionIds.stream()
            .filter(id -> id != null && !id.isBlank())
            .max(java.util.Comparator.comparingDouble(id -> confidenceByCompanion == null ? 0.0D : confidenceByCompanion.getOrDefault(id, 0.0D)));
    }
}
