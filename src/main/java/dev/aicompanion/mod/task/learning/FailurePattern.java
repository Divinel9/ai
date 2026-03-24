package dev.aicompanion.mod.task.learning;

public record FailurePattern(String actionFamily, String contextKey, int occurrences) {
    public FailurePattern {
        actionFamily = actionFamily == null ? "" : actionFamily;
        contextKey = contextKey == null ? "" : contextKey;
        occurrences = Math.max(0, occurrences);
    }
}
