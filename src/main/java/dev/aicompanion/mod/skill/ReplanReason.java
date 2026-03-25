package dev.aicompanion.mod.skill;

public enum ReplanReason {
    COMPLETED_STEP,
    STUCK,
    RESOURCE_MISSING,
    PLAYER_INTERRUPTED,
    THREAT_ESCALATED,
    TARGET_INVALIDATED,
    TIMEOUT,
    POSTCONDITION_FAILED
}
