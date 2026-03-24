package dev.aicompanion.mod.memory;

public final class MemoryPlayerProfileBuilder {
    public ProfileReport build(MemorySystem memorySystem, long currentTick) {
        if (memorySystem == null) {
            return new ProfileReport("unknown", "none", "none", "memory:profile:activity=unknown:action=none:strategy=none");
        }
        String predictedActivity = normalize(memorySystem.profilePredictedActivity(currentTick));
        String suggestedAction = normalize(memorySystem.profileSuggestedAction());
        String selectedStrategy = normalize(memorySystem.profileSelectedStrategy());
        String statusCode = "memory:profile:activity=" + predictedActivity
            + ":action=" + suggestedAction
            + ":strategy=" + selectedStrategy;
        return new ProfileReport(predictedActivity, suggestedAction, selectedStrategy, statusCode);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        return value.toLowerCase(java.util.Locale.ROOT);
    }

    public record ProfileReport(String predictedActivity, String suggestedAction, String selectedStrategy, String statusCode) {
        public ProfileReport {
            predictedActivity = predictedActivity == null || predictedActivity.isBlank() ? "unknown" : predictedActivity;
            suggestedAction = suggestedAction == null || suggestedAction.isBlank() ? "none" : suggestedAction;
            selectedStrategy = selectedStrategy == null || selectedStrategy.isBlank() ? "none" : selectedStrategy;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:profile:activity=unknown:action=none:strategy=none"
                : statusCode;
        }
    }
}
