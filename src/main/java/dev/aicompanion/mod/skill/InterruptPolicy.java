package dev.aicompanion.mod.skill;

public enum InterruptPolicy {
    /** Cancel at sub-step boundaries. */
    SAFE_CANCEL,
    /** Immediate abort. */
    FORCE_CANCEL,
    /** Cannot be preempted until completion. */
    NO_INTERRUPT
}
