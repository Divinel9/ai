package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;

import java.util.UUID;

/**
 * Thin wrapper over TaskPlanner providing a single entry point for all planning requests.
 * <p>
 * Callers use {@link #plan(String, CompanionEntity, UUID, SkillSource)} instead of
 * interacting with TaskPlanner's submit/poll lifecycle directly.
 * This facade does NOT replace TaskPlanner; it delegates to it.
 * <p>
 * Result types are sealed so callers can exhaustively switch on them.
 */
public final class PlannerFacade {

    private final TaskPlanner taskPlanner;

    public PlannerFacade(TaskPlanner taskPlanner) {
        this.taskPlanner = taskPlanner;
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // RESULT TYPES
    // ═══════════════════════════════════════════════════════════════════════════

    /** Sealed result type for planning outcomes. */
    public sealed interface PlanResult
        permits PlanResult.ActionPlan, PlanResult.SpeechOnly, PlanResult.Failed, PlanResult.InFlight {

        /** LLM returned an actionable plan with one or more skill steps. */
        record ActionPlan(TaskPlanner.Plan plan) implements PlanResult {}

        /** LLM returned speech only (conversation response, no skill steps). */
        record SpeechOnly(String speech) implements PlanResult {}

        /** Planning failed (no API key, parse error, etc.). */
        record Failed(String reason) implements PlanResult {}

        /** Plan was submitted and is currently in-flight (async). */
        record InFlight(long seq) implements PlanResult {}
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // ENTRY POINT
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Single entry point for all planning requests.
     * Submits the request to the underlying TaskPlanner (async LLM call).
     * Returns {@link PlanResult.InFlight} immediately; the caller should poll
     * via {@link #pollResult(CompanionEntity, SkillExecutorV2)} each tick.
     *
     * @param playerMessage the raw player message / replan payload
     * @param companion     the companion entity
     * @param playerId      the player UUID (nullable for replans)
     * @param source        the source of the planning request
     * @return an InFlight result, or Failed if submission was rejected
     */
    public PlanResult plan(String playerMessage, CompanionEntity companion,
                           UUID playerId, SkillSource source) {
        try {
            if (taskPlanner.isInFlight() && source != SkillSource.PLAYER_PLAN
                && source != SkillSource.PLAYER_FAST_PATH) {
                return new PlanResult.Failed("planner already in flight");
            }

            taskPlanner.submit(companion, playerId, playerMessage, source);

            return new PlanResult.InFlight(0L);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("[PlannerFacade] plan() failed: {}", e.getMessage());
            return new PlanResult.Failed(e.getMessage());
        }
    }

    /**
     * Polls for completed plan results. Delegates to TaskPlanner.pollCompleted().
     * Should be called once per tick from the brain loop.
     */
    public void pollResult(CompanionEntity companion, SkillExecutorV2 executor) {
        taskPlanner.pollCompleted(companion, executor);
    }

    /**
     * Classifies a completed plan into a PlanResult.
     * Utility for tests or callers that already have a Plan object.
     */
    public static PlanResult classify(TaskPlanner.Plan plan) {
        if (plan == null) {
            return new PlanResult.Failed("null plan");
        }
        if (plan.steps().isEmpty()) {
            String speech = plan.speech();
            if (speech != null && !speech.isBlank()) {
                return new PlanResult.SpeechOnly(speech);
            }
            return new PlanResult.Failed("empty plan (no steps, no speech)");
        }
        return new PlanResult.ActionPlan(plan);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // DELEGATION
    // ═══════════════════════════════════════════════════════════════════════════

    /** Cancels any in-flight plan. */
    public void cancelPending() {
        taskPlanner.cancelPending();
    }

    /** Returns true if a plan request is currently in-flight. */
    public boolean isInFlight() {
        return taskPlanner.isInFlight();
    }

    /** Provides access to the underlying TaskPlanner for advanced usage. */
    public TaskPlanner underlyingPlanner() {
        return taskPlanner;
    }
}
