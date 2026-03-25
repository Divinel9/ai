package dev.aicompanion.mod.ai;

/**
 * Reasons why a plan was discarded and replanning was triggered.
 */
public enum ReplanReason {
    SKILL_FAILED,
    SKILL_TIMEOUT,
    PRECONDITION_FAILED,
    POSTCONDITION_FAILED,
    PLAYER_OVERRIDE,
    SAFETY_REJECTION,
    ENVIRONMENT_CHANGED,
    STALE_PLAN,
    STUCK_RECOVERY,
    MANUAL
}
