package dev.aicompanion.mod.task;

public enum TaskStatus {
    PENDING,
    ACTIVE,
    COMPLETED,
    FAILED,
    CANCELLED,
    BLOCKED;
    private static final TaskStatus DEFAULT_STATUS_ON_ERROR = PENDING;
    private static final boolean CASE_INSENSITIVE_PARSE = true;

    public static boolean canTransition(TaskStatus from, TaskStatus to) {
        if (from == null || to == null) {
            return false;
        }
        return switch (from) {
            case PENDING -> to == ACTIVE || to == CANCELLED || to == BLOCKED;
            case ACTIVE -> to == COMPLETED || to == FAILED || to == CANCELLED || to == BLOCKED;
            case BLOCKED -> to == PENDING || to == CANCELLED || to == FAILED;
            case COMPLETED, FAILED, CANCELLED -> false;
        };
    }

    public static TaskStatus parse(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            return DEFAULT_STATUS_ON_ERROR;
        }
        String normalized = CASE_INSENSITIVE_PARSE ? rawStatus.trim().toUpperCase(java.util.Locale.ROOT) : rawStatus.trim();
        try {
            return TaskStatus.valueOf(normalized);
        } catch (IllegalArgumentException exception) {
            return DEFAULT_STATUS_ON_ERROR;
        }
    }
}
