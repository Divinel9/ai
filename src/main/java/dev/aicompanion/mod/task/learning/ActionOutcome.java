package dev.aicompanion.mod.task.learning;

import java.util.Locale;

public record ActionOutcome(String actionId, String contextKey, boolean success) {
    public ActionOutcome {
        actionId = normalize(actionId);
        contextKey = normalize(contextKey);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
