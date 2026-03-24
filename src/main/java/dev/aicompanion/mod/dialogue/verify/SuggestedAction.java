package dev.aicompanion.mod.dialogue.verify;

public record SuggestedAction(ActionType type, String details, int priority) {
    public SuggestedAction {
        type = type == null ? ActionType.RETRY : type;
        details = details == null ? "" : details;
        priority = Math.max(0, priority);
    }

    public enum ActionType {
        RETRY,
        LEARN_NEW_SKILL,
        UPGRADE_EQUIPMENT,
        CHANGE_STRATEGY,
        GIVE_UP
    }
}
