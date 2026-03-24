package dev.aicompanion.mod.task.learning;

public record SuccessPattern(String actionFamily, String contextKey, int occurrences) {
    public SuccessPattern {
        actionFamily = actionFamily == null ? "" : actionFamily;
        contextKey = contextKey == null ? "" : contextKey;
        occurrences = Math.max(0, occurrences);
    }
}
