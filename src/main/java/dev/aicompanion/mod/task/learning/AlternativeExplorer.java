package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.Optional;

public final class AlternativeExplorer {
    public Optional<String> findAlternative(String failedActionId, TaskSuccessTracker tracker) {
        if (failedActionId == null || failedActionId.isBlank() || tracker == null) {
            return Optional.empty();
        }
        String category = extractCategory(failedActionId);
        return tracker.actionIds().stream()
            .filter(actionId -> !actionId.equals(failedActionId))
            .filter(actionId -> extractCategory(actionId).equals(category))
            .filter(actionId -> tracker.getSuccessRate(actionId) > 0.0D)
            .max(Comparator.comparingDouble(tracker::getSuccessRate));
    }

    public String extractCategory(String actionId) {
        if (actionId == null || actionId.isBlank()) {
            return "";
        }
        int index = actionId.indexOf('_');
        return index < 0 ? actionId : actionId.substring(0, index);
    }
}
