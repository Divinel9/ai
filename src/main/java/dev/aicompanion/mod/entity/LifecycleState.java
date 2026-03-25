package dev.aicompanion.mod.entity;

/**
 * Companion lifecycle states. Only NORMAL and RECOVERING allow skill execution.
 */
public enum LifecycleState {
    NORMAL,
    DOWNED,
    RESPAWNING,
    RECOVERING
}
