package dev.aicompanion.mod.dialogue;

public enum DialogueIntentType {
    FOLLOW,
    WAIT,
    OBSERVE_LEARN,
    COMBAT,
    GATHER,
    BUILD,
    DIG,
    TALK,
    STATUS,
    INVENTORY,
    TALKATIVENESS_CHANGE,
    BEHAVIOR_TUNING,
    TEACH_MODE,
    ASK_BEFORE_BUILDING,
    FREEFORM_CONVERSATION,
    RECOVER,
    RENAME

    ;

    public boolean isTaskDirective() {
        return switch (this) {
            case FOLLOW, WAIT, OBSERVE_LEARN, COMBAT, GATHER, BUILD, DIG, INVENTORY, RECOVER, RENAME -> true;
            default -> false;
        };
    }

    public boolean isConversational() {
        return switch (this) {
            case TALK, STATUS, FREEFORM_CONVERSATION -> true;
            default -> false;
        };
    }
}
