package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.skill.FailureCode;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Mutable runtime state that lives for a single companion lifecycle (spawn -> death/unload).
 * <p>
 * Separates transient execution state from long-term memory.
 * Reset on death, respawn, or dimension change via {@link #resetTransient()}.
 */
public final class RuntimeBlackboard {

    // ── Plan tracking ───────────────────────────────────────────────────────

    private long activePlanId = -1L;
    private long latestCommandSeq = 0L;

    // ── Resource reservations ───────────────────────────────────────────────

    /**
     * A resource reservation held by a skill execution.
     * Prevents other skills from claiming the same resource concurrently.
     */
    public record Reservation(String resourceKey, UUID executionId, long reservedAtTick) {}

    private final Map<String, Reservation> reservations = new HashMap<>();

    // ── Cooldowns ───────────────────────────────────────────────────────────

    private final Map<String, Long> cooldownUntilTick = new HashMap<>();

    // ── Observations ────────────────────────────────────────────────────────

    /**
     * Bundled observation data from ObserverHub, keyed by observer name.
     */
    public record ObservationBundle(String observerName, String summary, long capturedAtTick) {}

    private final Map<String, ObservationBundle> observations = new HashMap<>();

    // ── Failure / replan tracking ───────────────────────────────────────────

    private String lastFailureCode = "NONE";
    private String lastFailureSummary = "";
    private String lastReplanReason = "NONE";
    private String lastSafetyRejection = "NONE";

    // ── Planner flight tracking ─────────────────────────────────────────────

    private boolean plannerInFlight;
    private long plannerStartedAtTick;
    private int plannerLatencyMs;

    // ── Owner & lifecycle tracking ──────────────────────────────────────────

    private UUID activeOwnerPlayerId;
    private long lastSkillSuccessTick = -1L;
    private long lastIdleTransitionTick = -1L;

    // ── Plan tracking accessors ─────────────────────────────────────────────

    public long activePlanId() { return activePlanId; }
    public void setActivePlanId(long planId) { this.activePlanId = planId; }

    public long latestCommandSeq() { return latestCommandSeq; }

    public long nextCommandSeq() { return ++latestCommandSeq; }

    // ── Reservation methods ─────────────────────────────────────────────────

    public boolean reserve(String resourceKey, UUID executionId, long currentTick) {
        Reservation existing = reservations.get(resourceKey);
        if (existing != null && !existing.executionId().equals(executionId)) {
            return false;
        }
        reservations.put(resourceKey, new Reservation(resourceKey, executionId, currentTick));
        return true;
    }

    public void releaseReservation(String resourceKey, UUID executionId) {
        Reservation existing = reservations.get(resourceKey);
        if (existing != null && existing.executionId().equals(executionId)) {
            reservations.remove(resourceKey);
        }
    }

    public void releaseAllReservations(UUID executionId) {
        reservations.entrySet().removeIf(e -> e.getValue().executionId().equals(executionId));
    }

    public boolean isReserved(String resourceKey) {
        return reservations.containsKey(resourceKey);
    }

    public Map<String, Reservation> snapshotReservations() {
        return Map.copyOf(reservations);
    }

    // ── Cooldown methods ────────────────────────────────────────────────────

    public void setCooldown(String key, long untilTick) {
        cooldownUntilTick.put(key, untilTick);
    }

    public boolean isOnCooldown(String key, long currentTick) {
        Long until = cooldownUntilTick.get(key);
        return until != null && currentTick < until;
    }

    public void clearCooldown(String key) {
        cooldownUntilTick.remove(key);
    }

    // ── Observation methods ─────────────────────────────────────────────────

    public void putObservation(String observerName, String summary, long capturedAtTick) {
        observations.put(observerName, new ObservationBundle(observerName, summary, capturedAtTick));
    }

    public ObservationBundle getObservation(String observerName) {
        return observations.get(observerName);
    }

    public Map<String, ObservationBundle> snapshotObservations() {
        return Map.copyOf(observations);
    }

    // ── Failure tracking ────────────────────────────────────────────────────

    public String lastFailureCode() { return lastFailureCode; }
    public String lastFailureSummary() { return lastFailureSummary; }
    public String lastReplanReason() { return lastReplanReason; }
    public String lastSafetyRejection() { return lastSafetyRejection; }

    public void recordFailure(FailureCode code, String summary) {
        this.lastFailureCode = code != null ? code.name() : "NONE";
        this.lastFailureSummary = summary != null ? summary : "";
    }

    public void recordReplan(dev.aicompanion.mod.skill.ReplanReason reason) {
        this.lastReplanReason = reason != null ? reason.name() : "NONE";
    }

    public void recordSafetyRejection(String rejection) {
        this.lastSafetyRejection = rejection != null ? rejection : "NONE";
    }

    // ── Planner flight tracking ─────────────────────────────────────────────

    public boolean isPlannerInFlight() { return plannerInFlight; }
    public long plannerStartedAtTick() { return plannerStartedAtTick; }
    public int plannerLatencyMs() { return plannerLatencyMs; }

    public void onPlannerStart(long tick) {
        this.plannerInFlight = true;
        this.plannerStartedAtTick = tick;
        this.plannerLatencyMs = 0;
    }

    public void onPlannerFinish(long tick, int latencyMs) {
        this.plannerInFlight = false;
        this.plannerLatencyMs = latencyMs;
    }

    // ── Owner & lifecycle ───────────────────────────────────────────────────

    public UUID activeOwnerPlayerId() { return activeOwnerPlayerId; }
    public void setActiveOwnerPlayerId(UUID playerId) { this.activeOwnerPlayerId = playerId; }

    public long lastSkillSuccessTick() { return lastSkillSuccessTick; }
    public void recordSkillSuccess(long tick) { this.lastSkillSuccessTick = tick; }

    public long lastIdleTransitionTick() { return lastIdleTransitionTick; }
    public void recordIdleTransition(long tick) { this.lastIdleTransitionTick = tick; }

    // ── Behavior tree suppression ─────────────────────────────────────────────

    private long suppressBehaviorTreeUntil = 0L;

    public long suppressBehaviorTreeUntil() { return suppressBehaviorTreeUntil; }

    public void suppressBehaviorTree(long untilTick) {
        this.suppressBehaviorTreeUntil = untilTick;
    }

    public boolean isBehaviorTreeSuppressed(long currentTick) {
        return currentTick < suppressBehaviorTreeUntil;
    }

    // ── Skill execution snapshot (for HotState) ──────────────────────────────

    private String currentSkillName = "";
    private float currentSkillProgress = 0f;
    private int reservedSlots = 0;
    private String destination = "";
    private String stuckPhase = "NONE";
    private int stuckTicks = 0;
    private String lastPlayerMessage = "";
    private String lastSpeechText = "";
    private String lastSpeechSource = "NONE";
    private String lastCompletedSkill = "";
    private String lastCompletedSummary = "";

    public String currentSkillName() { return currentSkillName; }
    public void setCurrentSkillName(String name) { this.currentSkillName = name != null ? name : ""; }

    public float currentSkillProgress() { return currentSkillProgress; }
    public void setCurrentSkillProgress(float progress) { this.currentSkillProgress = progress; }

    public int reservedSlots() { return reservedSlots; }
    public void setReservedSlots(int slots) { this.reservedSlots = slots; }

    public String destination() { return destination; }
    public void setDestination(String dest) { this.destination = dest != null ? dest : ""; }

    public String stuckPhase() { return stuckPhase; }
    public void setStuckPhase(String phase) { this.stuckPhase = phase != null ? phase : "NONE"; }

    public int stuckTicks() { return stuckTicks; }
    public void setStuckTicks(int ticks) { this.stuckTicks = ticks; }

    public String lastPlayerMessage() { return lastPlayerMessage; }
    public void recordPlayerMessage(String message) { this.lastPlayerMessage = message != null ? message : ""; }

    public String lastSpeechText() { return lastSpeechText; }
    public String lastSpeechSource() { return lastSpeechSource; }
    public void recordSpeech(String text, String source) {
        this.lastSpeechText = text != null ? text : "";
        this.lastSpeechSource = source != null ? source : "NONE";
    }

    public String lastCompletedSkill() { return lastCompletedSkill; }
    public String lastCompletedSummary() { return lastCompletedSummary; }
    public void recordCompletion(String skillName, String summary) {
        this.lastCompletedSkill = skillName != null ? skillName : "";
        this.lastCompletedSummary = summary != null ? summary : "";
    }

    // ── Give item result tracking ────────────────────────────────────────────
    private String lastGiveResult = "";

    public String lastGiveResult() { return lastGiveResult; }
    public void recordLastGiveResult(String result) {
        this.lastGiveResult = result != null ? result : "";
    }

    // ── Day behavior mode ────────────────────────────────────────────────────

    /**
     * Time-of-day behavior mode: "active" (morning), "normal" (afternoon), "cautious" (night/dusk).
     * Set each tick by CompanionBrainV2 based on world time.
     * Skills can read this to adjust exploration range, flee thresholds, etc.
     */
    private String dayBehaviorMode = "normal";

    public String dayBehaviorMode() { return dayBehaviorMode; }

    public void updateDayBehaviorMode(String dayPhase) {
        this.dayBehaviorMode = switch (dayPhase) {
            case "morning", "dawn" -> "active";
            case "afternoon" -> "normal";
            case "sunset", "night" -> "cautious";
            default -> "normal";
        };
    }

    // ── Stale entry cleanup ────────────────────────────────────────────────

    private static final int MAX_RESERVATIONS = 50;
    private static final int MAX_OBSERVATIONS = 100;
    private static final long RESERVATION_STALE_TICKS = 1200L; // 60 seconds
    private static final long OBSERVATION_STALE_TICKS = 6000L; // 5 minutes

    /**
     * Removes expired cooldowns, stale reservations, and old observations.
     * Should be called periodically (e.g., every 200 ticks) from the brain tick loop.
     */
    public void cleanStaleEntries(long currentTick) {
        // Remove expired cooldowns
        cooldownUntilTick.entrySet().removeIf(e -> currentTick >= e.getValue());

        // Remove reservations older than threshold
        reservations.entrySet().removeIf(e ->
            currentTick - e.getValue().reservedAtTick() > RESERVATION_STALE_TICKS);

        // Remove stale observations and enforce size bound
        observations.entrySet().removeIf(e ->
            currentTick - e.getValue().capturedAtTick() > OBSERVATION_STALE_TICKS);

        // Hard size cap: if still over limit, remove oldest entries
        if (reservations.size() > MAX_RESERVATIONS) {
            reservations.entrySet().stream()
                .sorted(Comparator.comparingLong(e -> e.getValue().reservedAtTick()))
                .limit(reservations.size() - MAX_RESERVATIONS)
                .map(Map.Entry::getKey)
                .toList()
                .forEach(reservations::remove);
        }
        if (observations.size() > MAX_OBSERVATIONS) {
            observations.entrySet().stream()
                .sorted(Comparator.comparingLong(e -> e.getValue().capturedAtTick()))
                .limit(observations.size() - MAX_OBSERVATIONS)
                .map(Map.Entry::getKey)
                .toList()
                .forEach(observations::remove);
        }
    }

    // ── Lifecycle reset ─────────────────────────────────────────────────────

    /**
     * Resets all transient state. Called on death, respawn, or dimension change.
     * Does NOT clear activeOwnerPlayerId (that persists across respawns).
     */
    public void resetTransient() {
        this.activePlanId = -1L;
        this.latestCommandSeq = 0L;

        this.reservations.clear();
        this.cooldownUntilTick.clear();
        this.observations.clear();

        this.lastFailureCode = "NONE";
        this.lastFailureSummary = "";
        this.lastReplanReason = "NONE";
        this.lastSafetyRejection = "NONE";

        this.plannerInFlight = false;
        this.plannerStartedAtTick = 0L;
        this.plannerLatencyMs = 0;

        this.lastSkillSuccessTick = -1L;
        this.lastIdleTransitionTick = -1L;

        this.suppressBehaviorTreeUntil = 0L;

        this.currentSkillName = "";
        this.currentSkillProgress = 0f;
        this.reservedSlots = 0;
        this.destination = "";
        this.stuckPhase = "NONE";
        this.stuckTicks = 0;
        this.lastPlayerMessage = "";
        this.lastSpeechText = "";
        this.lastSpeechSource = "NONE";
        this.lastCompletedSkill = "";
        this.lastCompletedSummary = "";

        this.dayBehaviorMode = "normal";
    }
}
