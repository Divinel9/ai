package dev.aicompanion.mod.dialogue;

public final class AlternativeSuggester {
    static final String STATUS_SUGGEST_ALTERNATIVE = "dialogue:suggest:alternative";
    private static final String STATUS_SUGGEST_RECOVER = "dialogue:suggest:recover";
    private static final String STATUS_SUGGEST_RETRY = "dialogue:suggest:retry";

    public String suggestAlternative(String failedAction) {
        String action = failedAction == null || failedAction.isBlank() ? "unknown" : failedAction;
        return STATUS_SUGGEST_ALTERNATIVE + ":" + action;
    }

    public String suggestAlternative(String failedAction, boolean dangerous, boolean resourceBlocked) {
        String normalizedAction = failedAction == null || failedAction.isBlank() ? "unknown" : failedAction;
        if (dangerous) {
            return STATUS_SUGGEST_RECOVER + ":" + normalizedAction;
        }
        if (resourceBlocked) {
            return STATUS_SUGGEST_ALTERNATIVE + ":" + normalizedAction + ":fallback";
        }
        return STATUS_SUGGEST_RETRY + ":" + normalizedAction;
    }
}
