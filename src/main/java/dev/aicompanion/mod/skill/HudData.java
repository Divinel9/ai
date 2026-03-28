package dev.aicompanion.mod.skill;

import java.util.Map;

/**
 * Snapshot of runtime state sent from server to client for the developer HUD.
 * Built from SkillExecutorV2.activeExecutions(), ControlArbiter.snapshotClaims(),
 * RuntimeBlackboard, and SafetySystem metrics.
 */
public record HudData(
    // ── Skill execution ──────────────────────────────────────────────────
    String currentSkill,
    String skillSubstate,
    float skillProgress,
    int skillElapsedTicks,
    int skillTimeoutTicks,

    // ── Lane occupancy ───────────────────────────────────────────────────
    Map<String, String> laneOccupancy,

    // ── Navigation ───────────────────────────────────────────────────────
    String destination,
    double pathDistance,
    int stuckTicks,
    String stuckPhase,

    // ── Planner ──────────────────────────────────────────────────────────
    int plannerLatencyMs,
    boolean plannerInFlight,
    String lastFailureCode,
    String lastReplanReason,

    // ── Safety ──────────────────────────────────────────────────────────
    String lastSafetyRejection,
    boolean throttled,

    // ── Inventory ────────────────────────────────────────────────────────
    int freeSlots,
    int reservedSlots,

    // ── Performance ──────────────────────────────────────────────────────
    float tickDurationMs,
    float avgTickDurationMs,

    // ── Autonomy (V37-V39 통합) ────────────────────────────────────────
    String autonomyGoal,
    String autonomyIntentSource,
    int autonomyActiveIntents,
    String autonomyCriticStatus,
    float autonomyLoopDurationMs
) {
    /**
     * Creates a HudData with all fields set to safe defaults.
     */
    public static HudData empty() {
        return new HudData(
            "idle", "", 0f, 0, 0,
            Map.of(),
            "", 0.0, 0, "NONE",
            0, false, "NONE", "NONE",
            "NONE", false,
            0, 0,
            0f, 0f,
            "", "", 0, "", 0f
        );
    }
}
