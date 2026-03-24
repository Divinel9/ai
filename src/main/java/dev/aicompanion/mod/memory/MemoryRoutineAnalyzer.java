package dev.aicompanion.mod.memory;

public final class MemoryRoutineAnalyzer {
    public RoutineReport build(MemorySystem memorySystem, long currentTick) {
        if (memorySystem == null) {
            return new RoutineReport("unknown", "none", "memory:routine:activity=unknown:action=none:inventory=empty");
        }
        String activity = normalize(memorySystem.profilePredictedActivity(currentTick));
        String action = normalize(memorySystem.predictNextMemoryAction());
        String inventory = normalize(memorySystem.buildMemoryPlayerProfileReport(currentTick));
        String statusCode = "memory:routine:activity=" + activity
            + ":action=" + action
            + ":inventory=" + inventory;
        return new RoutineReport(activity, action, statusCode);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        return value.replace(':', '_');
    }

    public record RoutineReport(String activity, String action, String statusCode) {
        public RoutineReport {
            activity = activity == null || activity.isBlank() ? "unknown" : activity;
            action = action == null || action.isBlank() ? "none" : action;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:routine:activity=unknown:action=none:inventory=empty"
                : statusCode;
        }
    }
}
