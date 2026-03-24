package dev.aicompanion.mod.task;

import java.util.Locale;

public enum FailureReason {
    TIMEOUT,
    BLOCKED,
    RESOURCE_MISSING,
    PATH_BLOCKED,
    ENEMY_INTERRUPT,
    INVENTORY_FULL,
    TOOL_BROKEN,
    DANGER_DETECTED,
    CANCELLED,
    NO_TARGET,
    UNKNOWN;

    public static FailureReason fromString(String s) {
        if (s == null || s.isBlank()) {
            return UNKNOWN;
        }
        try {
            return FailureReason.valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return UNKNOWN;
        }
    }

    public static FailureReason categorize(Exception exception) {
        if (exception == null || exception.getMessage() == null) {
            return UNKNOWN;
        }
        String message = exception.getMessage().toLowerCase(Locale.ROOT);
        if (message.contains("timeout")) {
            return TIMEOUT;
        }
        if (message.contains("resource") || message.contains("missing")) {
            return RESOURCE_MISSING;
        }
        if (message.contains("path") || message.contains("blocked")) {
            return PATH_BLOCKED;
        }
        if (message.contains("enemy") || message.contains("hostile")) {
            return ENEMY_INTERRUPT;
        }
        if (message.contains("inventory")) {
            return INVENTORY_FULL;
        }
        if (message.contains("tool") || message.contains("durability")) {
            return TOOL_BROKEN;
        }
        return UNKNOWN;
    }
}
