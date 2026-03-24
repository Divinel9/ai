package dev.aicompanion.mod.task.learning;

public record RootCause(Category category, String evidence, int confidence) {
    public RootCause {
        category = category == null ? Category.UNKNOWN : category;
        evidence = evidence == null ? "" : evidence;
        confidence = Math.max(0, Math.min(100, confidence));
    }

    public enum Category {
        RESOURCE,
        LOCATION,
        TIME,
        CAPABILITY,
        THREAT,
        UNKNOWN
    }
}
