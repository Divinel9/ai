package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.RuntimeBlackboard;
import dev.aicompanion.mod.diagnostic.RuntimeStats;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Optional;
import java.util.UUID;

/**
 * Sole execution owner for all skill lifecycle.
 * <p>
 * Only SkillExecutorV2 calls skill.tick(). CompanionBrainV2 calls executorV2.tickAll(),
 * NOT individual skills. ControlArbiter handles lane grant/release only; all cancel/finalize
 * logic lives here.
 */
public final class SkillExecutorV2 {

    private static final int STALL_THRESHOLD_TICKS = 200;

    // ── SkillExecution record ───────────────────────────────────────────────

    public record SkillExecution(
        UUID executionId,
        long startedAtTick,
        Skill skill,
        SkillContext context,
        ControlArbiter.Priority priority,
        long elapsedTicks,
        float lastProgress,
        int stalledTicks,
        SkillResult result
    ) {
        public OptionalLong originPlanId() {
            return context.planId() >= 0 ? OptionalLong.of(context.planId()) : OptionalLong.empty();
        }

        public Optional<UUID> initiatorPlayerId() {
            return Optional.ofNullable(context.initiatorPlayerId());
        }
    }

    // ── StartDecision record ────────────────────────────────────────────────

    public record StartDecision(boolean started, UUID executionId, FailureCode rejectionReason) {
        public static StartDecision started(UUID executionId) {
            return new StartDecision(true, executionId, null);
        }

        public static StartDecision rejected(FailureCode reason) {
            return new StartDecision(false, null, reason);
        }

        public static StartDecision blocked() {
            return new StartDecision(false, null, FailureCode.BUSY);
        }
    }

    // ── ReplanCallback ──────────────────────────────────────────────────────

    @FunctionalInterface
    public interface ReplanCallback {
        void onReplanNeeded(CompanionEntity companion, SkillExecution execution, ReplanReason reason);
    }

    // ── QueuedExecution ─────────────────────────────────────────────────────

    private record QueuedExecution(Skill skill, SkillContext context, ControlArbiter.Priority priority) {}

    // ── PlanCursor for sequential plan execution ─────────────────────────────

    private record PlanCursor(long planId, List<QueuedExecution> steps, int currentIndex) {
        PlanCursor advance() {
            return new PlanCursor(planId, steps, currentIndex + 1);
        }

        boolean isDone() {
            return currentIndex >= steps.size();
        }

        QueuedExecution currentStep() {
            if (isDone()) return null;
            return steps.get(currentIndex);
        }
    }

    // ── State ───────────────────────────────────────────────────────────────

    private final Map<UUID, SkillExecution> active = new LinkedHashMap<>();
    private final Deque<QueuedExecution> pendingQueue = new ArrayDeque<>();
    private PlanCursor activePlan;

    private final ControlArbiter arbiter;
    private final ReplanPolicy replanPolicy;
    private final RuntimeBlackboard runtimeBlackboard;
    private final SkillRegistry skillRegistry;
    private ReplanCallback replanCallback;
    private dev.aicompanion.mod.dialogue.DialogueGeneratorV2 dialogueGenerator;
    private RuntimeStats runtimeStats;
    private dev.aicompanion.mod.ai.SafetyPostCheck safetyPostCheck;

    public SkillExecutorV2(
            ControlArbiter arbiter,
            ReplanPolicy replanPolicy,
            RuntimeBlackboard runtimeBlackboard,
            SkillRegistry skillRegistry) {
        this.arbiter = arbiter;
        this.replanPolicy = replanPolicy;
        this.runtimeBlackboard = runtimeBlackboard;
        this.skillRegistry = skillRegistry;
    }

    /**
     * Sets the dialogue generator for failure speech delivery.
     * Must be called from CompanionBrainV2 during init.
     */
    public void setDialogueGenerator(dev.aicompanion.mod.dialogue.DialogueGeneratorV2 dialogueGenerator) {
        this.dialogueGenerator = dialogueGenerator;
    }

    /**
     * Sets the RuntimeStats for diagnostic recording.
     */
    public void setRuntimeStats(RuntimeStats stats) {
        this.runtimeStats = stats;
    }

    /**
     * Sets the SafetyPostCheck for post-tick safety validation.
     * Must be called from CompanionBrainV2 during init.
     */
    public void setSafetyPostCheck(dev.aicompanion.mod.ai.SafetyPostCheck safetyPostCheck) {
        this.safetyPostCheck = safetyPostCheck;
    }

    /**
     * Sets the callback invoked when a completed/failed skill triggers a replan.
     */
    public void setReplanCallback(ReplanCallback callback) {
        this.replanCallback = callback;
    }

    // ── enqueueOrStart ──────────────────────────────────────────────────────

    /**
     * Attempts to start a skill immediately. If lanes are blocked, returns a blocked decision.
     * If preconditions fail, returns a rejected decision.
     */
    public StartDecision enqueueOrStart(
            CompanionEntity companion,
            Skill skill,
            SkillContext ctx,
            ControlArbiter.Priority priority) {

        FailureCode preconditionFailure = checkPreconditions(companion, skill, ctx);
        if (preconditionFailure != null) {
            AiCompanionMod.LOGGER.info("[EXEC-V2] Precondition failed for {}: {}", skill.name(), preconditionFailure);
            return StartDecision.rejected(preconditionFailure);
        }

        UUID executionId = UUID.randomUUID();
        long currentTick = companion.getWorld().getTime();
        ControlArbiter.AcquireResult acquire = arbiter.tryAcquire(executionId, skill, priority, currentTick);
        if (!acquire.success()) {
            AiCompanionMod.LOGGER.info("[TRACE] lane_acquire skill={} lanes={} result=BLOCKED",
                skill.name(), skill.manifest().controls());
            AiCompanionMod.LOGGER.debug("[EXEC-V2] Lane blocked for {}", skill.name());
            return StartDecision.blocked();
        }

        AiCompanionMod.LOGGER.info("[TRACE] lane_acquire skill={} lanes={} result=GRANTED",
            skill.name(), skill.manifest().controls());

        // Preempted executions are cancelled here, not in arbiter
        for (UUID victimId : acquire.preemptedExecutionIds()) {
            interruptExecution(companion, victimId, FailureCode.CANCELLED, "preempted");
        }

        SkillExecution execution = new SkillExecution(
            executionId, currentTick, skill, ctx, priority,
            0L, 0f, 0, null
        );
        active.put(executionId, execution);
        runtimeBlackboard.setCurrentSkillName(skill.name());
        runtimeBlackboard.setDestination(describeDestination(skill, ctx));
        AiCompanionMod.LOGGER.info("[EXEC-V2] Started: {} (id={})", skill.name(), executionId);
        return StartDecision.started(executionId);
    }

    // ── acceptPlan ──────────────────────────────────────────────────────────

    /**
     * Stores plan steps in a PlanCursor for sequential execution.
     * Only the current step is started; the next step starts after the current one completes.
     */
    public void acceptPlan(CompanionEntity companion, TaskPlanner.Plan plan) {
        List<QueuedExecution> planSteps = new ArrayList<>();
        long stepIndex = 0;
        for (TaskPlanner.SkillSpec spec : plan.steps()) {
            Skill skill = skillRegistry.create(spec.skillName(), spec.args());
            if (skill == null) {
                AiCompanionMod.LOGGER.warn("[EXEC-V2] Unknown skill in plan: {}", spec.skillName());
                continue;
            }

            SkillContext ctx = buildContextFromPlan(plan, spec, stepIndex++);
            // Player commands get PLAYER_CMD priority to preempt idle behaviors
            ControlArbiter.Priority priority = (plan.token().source() == SkillSource.PLAYER_PLAN
                || plan.token().source() == SkillSource.PLAYER_FAST_PATH)
                ? ControlArbiter.Priority.PLAYER_CMD
                : ControlArbiter.Priority.TASK;
            planSteps.add(new QueuedExecution(skill, ctx, priority));
        }
        this.activePlan = new PlanCursor(plan.planId(), List.copyOf(planSteps), 0);
        if (!planSteps.isEmpty()) {
            runtimeBlackboard.setDestination(describeDestination(planSteps.getFirst().skill(), planSteps.getFirst().context()));
        }
        AiCompanionMod.LOGGER.info("[EXEC-V2] Accepted plan {} with {} steps", plan.planId(), planSteps.size());
    }

    // ── tickAll ─────────────────────────────────────────────────────────────

    /**
     * Called once per server tick by CompanionBrainV2.
     * Ticks all active executions, applies safety post-check, handles completion/failure.
     * Then drains the pending queue.
     */
    public void tickAll(CompanionEntity companion) {
        long worldTick = companion.getWorld().getTime();

        // 1. Tick active executions
        for (UUID executionId : List.copyOf(active.keySet())) {
            SkillExecution current = active.get(executionId);
            if (current == null) continue;

            // Timeout detection
            long elapsed = worldTick - current.startedAtTick();
            int manifestTimeout = current.skill().manifest().timeoutTicks();
            if (elapsed > manifestTimeout && manifestTimeout != Integer.MAX_VALUE) {
                AiCompanionMod.LOGGER.warn("[EXEC-V2] Timeout: {} after {} ticks", current.skill().name(), elapsed);
                SkillResult timeoutResult = SkillResult.failed(FailureCode.TIMEOUT,
                    "timeout after " + elapsed + " ticks", true);
                SkillExecution timedOut = withResult(current, elapsed, timeoutResult);
                active.put(executionId, timedOut);
                current.skill().cancel(companion, current.context(), FailureCode.TIMEOUT);
                finalizeExecution(companion, timedOut);
                continue;
            }

            // Record first action for latency tracking
            if (current.elapsedTicks() == 0 && runtimeStats != null) {
                runtimeStats.recordFirstAction(worldTick);
            }

            // Tick the skill
            SkillResult raw;
            try {
                raw = current.skill().tick(companion, current.context());
            } catch (Throwable t) {
                AiCompanionMod.LOGGER.warn("[EXEC-V2] Exception in {}: {}", current.skill().name(), t.getMessage());
                raw = SkillResult.failed(FailureCode.EXCEPTION, t.getClass().getSimpleName(), true);
            }

            // Safety post-check: validate the action after tick
            if (raw.status() == SkillResult.Status.RUNNING && safetyPostCheck != null) {
                raw = safetyPostCheck.validatePostAction(companion, current.skill(), current.context(), raw);
            }

            // Update progress and stall detection
            SkillExecution updated = updateProgressAndStall(companion, current, raw, worldTick);
            active.put(executionId, updated);

            // Update blackboard with current skill state
            runtimeBlackboard.setCurrentSkillProgress(updated.lastProgress());

            // [TRACE] Progress logging every 40 ticks
            if (updated.elapsedTicks() > 0 && updated.elapsedTicks() % 40 == 0) {
                AiCompanionMod.LOGGER.info("[TRACE] tick skill={} progress={} elapsed={}",
                    current.skill().name(),
                    String.format("%.2f", updated.lastProgress()),
                    updated.elapsedTicks());
            }

            if (raw.status() == SkillResult.Status.RUNNING) {
                // Stall detection: if progress unchanged for STALL_THRESHOLD_TICKS ticks
                if (updated.stalledTicks() >= STALL_THRESHOLD_TICKS) {
                    AiCompanionMod.LOGGER.warn("[EXEC-V2] Stalled: {} for {} ticks",
                        current.skill().name(), updated.stalledTicks());
                    SkillResult stalledResult = SkillResult.failed(FailureCode.STUCK,
                        "stalled for " + updated.stalledTicks() + " ticks", true);
                    SkillExecution stalledExec = withResult(updated, elapsed, stalledResult);
                    active.put(executionId, stalledExec);
                    current.skill().cancel(companion, current.context(), FailureCode.STUCK);
                    finalizeExecution(companion, stalledExec);
                }
                continue;
            }

            // Skill completed (SUCCESS, FAILED, or INTERRUPTED)
            // Postcondition verification on SUCCESS
            SkillResult finalResult = raw;
            if (raw.status() == SkillResult.Status.SUCCESS) {
                // 1. Manifest-declared postconditions
                for (Postcondition post : current.skill().manifest().postconditions()) {
                    FailureCode postFail = post.verify(companion, current.context());
                    if (postFail != null) {
                        AiCompanionMod.LOGGER.warn("[EXEC-V2] Postcondition failed for {}: {}",
                            current.skill().name(), postFail);
                        finalResult = SkillResult.failed(FailureCode.POSTCONDITION_FAILED,
                            "postcondition: " + postFail, true);
                        break;
                    }
                }
                // 2. World-state verification (did the action actually change the world?)
                if (finalResult.status() == SkillResult.Status.SUCCESS) {
                    FailureCode verifyFail = verifyCompletion(
                        current.skill(), finalResult, companion, current.context());
                    if (verifyFail != null) {
                        AiCompanionMod.LOGGER.warn("[EXEC-V2] Verification failed for {}: {}",
                            current.skill().name(), verifyFail);
                        finalResult = SkillResult.failed(FailureCode.VERIFICATION_FAILED,
                            "verification: world state mismatch for " + current.skill().name(), true);
                    }
                }
            }
            SkillExecution finished = withResult(updated, elapsed, finalResult);
            active.put(executionId, finished);
            finalizeExecution(companion, finished);
        }

        // 2. Try pending queue
        drainQueue(companion);
    }

    // ── finalizeExecution ───────────────────────────────────────────────────

    private void finalizeExecution(CompanionEntity companion, SkillExecution execution) {
        active.remove(execution.executionId());
        arbiter.release(execution.executionId());
        runtimeBlackboard.releaseAllReservations(execution.executionId());

        // Safety post-check finalization: record outcome to memory, handle rollback
        if (safetyPostCheck != null && execution.result() != null) {
            try {
                safetyPostCheck.finalizeResult(companion, execution.skill(), execution.context(), execution.result());
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[EXEC-V2] SafetyPostCheck finalization error: {}", e.getMessage());
            }
        }

        SkillResult result = execution.result();
        if (result != null) {
            runtimeBlackboard.recordFailure(result.failureCode(), result.summary());
            runtimeBlackboard.recordCompletion(execution.skill().name(), result.summary());
            recordOutcomeMemory(companion, execution, result);

            // Record to MemoryFacade skill stats + failure atlas
            try {
                var brain = companion.getBrainV2();
                if (brain != null && brain.memoryFacade() != null) {
                    var facade = brain.memoryFacade();
                    boolean success = result.status() == SkillResult.Status.SUCCESS;
                    facade.recordSkillOutcome(execution.skill().name(), success, (int) execution.elapsedTicks());
                    if (!success && result.summary() != null) {
                        facade.recordFailure(execution.skill().name(), result.summary(),
                            companion.getBlockPos(), companion.getWorld().getTime());
                    }
                }
            } catch (Exception ignored) {}

            if (result.status() == SkillResult.Status.SUCCESS) {
                runtimeBlackboard.recordSkillSuccess(companion.getWorld().getTime());
                if (runtimeStats != null) {
                    runtimeStats.recordCompletion(companion.getWorld().getTime(), true);
                }
                AiCompanionMod.LOGGER.info("[EXEC-V2] Completed: {} -> {}", execution.skill().name(), result.summary());
                AiCompanionMod.LOGGER.info("[TRACE] final skill={} status=SUCCESS category=EXECUTION",
                    execution.skill().name());

                // Wire inactive systems: update confidence, relationship, preferences on success
                try {
                    var confidence = companion.getConfidenceTracker();
                    if (confidence != null) confidence.recordSuccess();
                } catch (Exception ignored) {}
                try {
                    var rel = companion.getRelationshipState();
                    if (rel != null) rel.addCooperationFromTask(execution.skill().name(), true);
                } catch (Exception ignored) {}
                try {
                    var prefs = companion.getPlayerPreferenceModel();
                    if (prefs != null) prefs.recordSkillOutcome(execution.skill().name(), true);
                } catch (Exception ignored) {}
                // Notify LongTermGoalManager of skill completion for goal progress tracking
                try {
                    var goalManager = companion.getLongTermGoalManager();
                    if (goalManager != null) {
                        goalManager.tick(companion);
                    }
                } catch (Exception ignored) {}
                // Notify LearningEngine of successful skill execution
                try {
                    var learning = companion.getLearningSystemManager();
                    if (learning != null) {
                        learning.engine().recordTaskResult(execution.skill().name(), true);
                    }
                } catch (Exception ignored) {}
                // Learning layer: record player approval if player-initiated
                if (execution.context().planId() >= 0) {
                    try {
                        var brain = companion.getBrainV2();
                        if (brain != null && brain.memoryFacade() != null) {
                            brain.memoryFacade().recordPlayerApproval(
                                execution.skill().name(), result.summary());
                        }
                    } catch (Exception ignored) {}
                }
            } else {
                if (runtimeStats != null) {
                    runtimeStats.recordCompletion(companion.getWorld().getTime(), false);
                    if (result.failureCode() == FailureCode.STUCK) {
                        runtimeStats.recordStuck();
                    }
                }
                AiCompanionMod.LOGGER.info("[EXEC-V2] Finalized: {} status={} code={} summary={}",
                    execution.skill().name(), result.status(), result.failureCode(), result.summary());
                String category = classifyFailureCategory(result.failureCode());
                AiCompanionMod.LOGGER.info("[TRACE] final skill={} status={} code={} category={}",
                    execution.skill().name(), result.status(), result.failureCode(), category);

                // Wire inactive systems: update confidence, relationship, preferences on failure
                try {
                    var confidence = companion.getConfidenceTracker();
                    if (confidence != null) confidence.recordFailure();
                } catch (Exception ignored) {}
                try {
                    var rel = companion.getRelationshipState();
                    if (rel != null) rel.addCooperationFromTask(execution.skill().name(), false);
                } catch (Exception ignored) {}
                try {
                    var prefs = companion.getPlayerPreferenceModel();
                    if (prefs != null) prefs.recordSkillOutcome(execution.skill().name(), false);
                } catch (Exception ignored) {}
                // Notify LearningEngine of failed skill execution
                try {
                    var learning = companion.getLearningSystemManager();
                    if (learning != null) {
                        learning.engine().recordTaskResult(execution.skill().name(), false);
                    }
                } catch (Exception ignored) {}

                // Deliver failure speech to the player for player-initiated skills
                // Skip CANCELLED (intentional interruption) and idle/reactive behaviors
                if (result.failureCode() != FailureCode.CANCELLED && execution.context().planId() >= 0) {
                    enqueueFailureSpeech(companion, execution, result);
                }
            }

            // Trigger replan only for plan-originated skills (not idle/reactive behaviors)
            if (execution.context().planId() < 0) {
                // Idle/reactive behavior — no replan needed
            } else {
            ReplanReason reason = replanPolicy.classify(result, execution.context().planId(), execution.skill().name());
            if (reason != null) {
                String normalizedArgs = execution.context().args() != null
                    ? execution.context().args().toString() : "";
                boolean shouldReplan = replanPolicy.shouldReplan(
                    result,
                    companion.getWorld().getTime(),
                    execution.context().planId(),
                    execution.skill().name(),
                    normalizedArgs
                );
                if (shouldReplan) {
                    runtimeBlackboard.recordReplan(reason);
                    AiCompanionMod.LOGGER.info("[EXEC-V2] Triggering replan for {} reason={}",
                        execution.skill().name(), reason);
                    if (replanCallback != null) {
                        replanCallback.onReplanNeeded(companion, execution, reason);
                    }
                }
            }
            } // end planId >= 0 replan block
        }

        // Update blackboard skill name
        if (active.isEmpty()) {
            runtimeBlackboard.setCurrentSkillName("");
            runtimeBlackboard.setCurrentSkillProgress(0f);
            if (pendingQueue.isEmpty() && (activePlan == null || activePlan.isDone())) {
                runtimeBlackboard.setDestination("");
            }
            if (pendingQueue.isEmpty()) {
                runtimeBlackboard.recordIdleTransition(companion.getWorld().getTime());
            }
        } else {
            // Update to the next active skill name
            SkillExecution next = active.values().iterator().next();
            runtimeBlackboard.setCurrentSkillName(next.skill().name());
        }
    }

    // ── interruptExecution ──────────────────────────────────────────────────

    /**
     * Cancels a specific execution by ID, releases arbiter lanes, and finalizes.
     */
    public void interruptExecution(
            CompanionEntity companion,
            UUID executionId,
            FailureCode reason,
            String summary) {
        SkillExecution execution = active.get(executionId);
        if (execution == null) return;

        execution.skill().cancel(companion, execution.context(), reason);
        SkillResult interrupted = SkillResult.interrupted(reason, summary);
        SkillExecution withInterrupt = new SkillExecution(
            execution.executionId(),
            execution.startedAtTick(),
            execution.skill(),
            execution.context(),
            execution.priority(),
            execution.elapsedTicks(),
            execution.lastProgress(),
            execution.stalledTicks(),
            interrupted
        );
        // Remove from active before finalizeExecution (which also removes)
        active.remove(executionId);
        arbiter.release(executionId);
        runtimeBlackboard.releaseAllReservations(executionId);

        SkillResult result = withInterrupt.result();
        if (result != null) {
            runtimeBlackboard.recordFailure(result.failureCode(), result.summary());
            runtimeBlackboard.recordCompletion(execution.skill().name(), result.summary());
            recordOutcomeMemory(companion, withInterrupt, result);
        }

        AiCompanionMod.LOGGER.info("[EXEC-V2] Interrupted: {} reason={} summary={}",
            execution.skill().name(), reason, summary);

        // Learning layer: if a player-initiated preemption interrupted this skill,
        // record as a preference correction (player didn't want this behavior)
        if ("preempted".equals(summary) && execution.context().planId() >= 0) {
            try {
                var brain = companion.getBrainV2();
                if (brain != null && brain.memoryFacade() != null) {
                    brain.memoryFacade().recordPlayerCorrection(
                        execution.skill().name(), "preempted by new command");
                }
            } catch (Exception ignored) {}
        }

        // Update blackboard
        if (active.isEmpty()) {
            runtimeBlackboard.setCurrentSkillName("");
            runtimeBlackboard.setCurrentSkillProgress(0f);
            if (pendingQueue.isEmpty() && (activePlan == null || activePlan.isDone())) {
                runtimeBlackboard.setDestination("");
            }
        }
    }

    // ── interruptPlayerSkills ──────────────────────────────────────────

    /**
     * Interrupts all active skills that were initiated by the player (PLAYER_CMD or PLAYER_PLAN).
     * Called when a new player command arrives to clear the way.
     */
    public void interruptPlayerSkills(CompanionEntity companion) {
        for (UUID executionId : List.copyOf(active.keySet())) {
            SkillExecution exec = active.get(executionId);
            if (exec == null) continue;
            SkillSource source = exec.context().source();
            if (source == SkillSource.PLAYER_FAST_PATH || source == SkillSource.PLAYER_PLAN) {
                interruptExecution(companion, executionId, FailureCode.CANCELLED, "new_player_command");
            }
        }
        // Also clear active plan (it was player-initiated)
        if (activePlan != null) {
            activePlan = null;
        }
    }

    // ── cancelAll ───────────────────────────────────────────────────────────

    /**
     * Cancels all active and pending executions. Used for lifecycle reset (death, respawn, dimension change).
     */
    public void cancelAll(CompanionEntity companion, FailureCode reason, String summary) {
        AiCompanionMod.LOGGER.info("[EXEC-V2] cancelAll: reason={} summary={}", reason, summary);

        for (UUID executionId : List.copyOf(active.keySet())) {
            SkillExecution execution = active.get(executionId);
            if (execution != null) {
                execution.skill().cancel(companion, execution.context(), reason);
            }
        }
        active.clear();
        pendingQueue.clear();
        activePlan = null;
        arbiter.clearAll();

        // Full runtime state reset for lifecycle transitions
        runtimeBlackboard.setCurrentSkillName("");
        runtimeBlackboard.setCurrentSkillProgress(0f);
        runtimeBlackboard.resetTransient();
    }

    // ── activeExecutions ────────────────────────────────────────────────────

    /**
     * Returns an immutable snapshot of active executions for HUD / diagnostics.
     */
    public Map<UUID, SkillExecution> activeExecutions() {
        return Map.copyOf(active);
    }

    // ── hasPlayerOwnedTask ──────────────────────────────────────────────────

    /**
     * Returns true if any active execution was initiated by a player command.
     * Used by behavior tree to suppress idle behaviors.
     */
    public boolean hasPlayerOwnedTask() {
        for (SkillExecution exec : active.values()) {
            SkillSource source = exec.context().source();
            if (source == SkillSource.PLAYER_FAST_PATH || source == SkillSource.PLAYER_PLAN) {
                return true;
            }
        }
        return false;
    }

    // ── isIdle ──────────────────────────────────────────────────────────────

    /**
     * Returns true if no skills are active and no skills are pending.
     */
    public boolean isIdle() {
        return active.isEmpty() && pendingQueue.isEmpty() && (activePlan == null || activePlan.isDone());
    }

    // ── currentSkillName ────────────────────────────────────────────────────

    /**
     * Returns the name of the primary active skill, or "idle" if nothing is running.
     */
    public String currentSkillName() {
        if (active.isEmpty()) return "idle";
        return active.values().iterator().next().skill().name();
    }

    // ── drainQueue ──────────────────────────────────────────────────────────

    /**
     * Tries to start pending items from the queue and plan cursor.
     * Plan steps are executed sequentially: only one plan step at a time.
     * Re-validates preconditions before starting.
     */
    public void drainQueue(CompanionEntity companion) {
        // 1. Try to advance the plan cursor (sequential: only if no active plan step)
        if (activePlan != null && !activePlan.isDone()) {
            boolean hasPlanStepActive = false;
            for (SkillExecution exec : active.values()) {
                if (exec.context().planId() == activePlan.planId()) {
                    hasPlanStepActive = true;
                    break;
                }
            }
            if (!hasPlanStepActive) {
                QueuedExecution queued = activePlan.currentStep();
                if (queued != null) {
                    FailureCode preconditionFailure = checkPreconditions(companion, queued.skill(), queued.context());
                    if (preconditionFailure != null) {
                        AiCompanionMod.LOGGER.info("[EXEC-V2] Plan step precondition failed for {}: {}",
                            queued.skill().name(), preconditionFailure);
                        activePlan = activePlan.advance();
                    } else {
                        UUID executionId = UUID.randomUUID();
                        long currentTick = companion.getWorld().getTime();
                        ControlArbiter.AcquireResult acquire = arbiter.tryAcquire(
                            executionId, queued.skill(), queued.priority(), currentTick);
                        if (acquire.success()) {
                            for (UUID victimId : acquire.preemptedExecutionIds()) {
                                interruptExecution(companion, victimId, FailureCode.CANCELLED, "preempted_by_plan");
                            }
                            SkillExecution execution = new SkillExecution(
                                executionId, currentTick, queued.skill(), queued.context(), queued.priority(),
                                0L, 0f, 0, null
                            );
                            active.put(executionId, execution);
                            runtimeBlackboard.setCurrentSkillName(queued.skill().name());
                            runtimeBlackboard.setDestination(describeDestination(queued.skill(), queued.context()));
                            AiCompanionMod.LOGGER.info("[EXEC-V2] Started plan step: {} (id={})", queued.skill().name(), executionId);
                            activePlan = activePlan.advance();
                        }
                    }
                }
            }
        } else if (activePlan != null && activePlan.isDone()) {
            activePlan = null;
        }

        // 2. Try non-plan pending queue items
        int maxDrain = 5;
        int drained = 0;
        while (!pendingQueue.isEmpty() && drained < maxDrain) {
            QueuedExecution queued = pendingQueue.peekFirst();

            FailureCode preconditionFailure = checkPreconditions(companion, queued.skill(), queued.context());
            if (preconditionFailure != null) {
                pendingQueue.pollFirst();
                AiCompanionMod.LOGGER.info("[EXEC-V2] Pending precondition failed for {}: {}",
                    queued.skill().name(), preconditionFailure);
                drained++;
                continue;
            }

            UUID executionId = UUID.randomUUID();
            long currentTick = companion.getWorld().getTime();
            ControlArbiter.AcquireResult acquire = arbiter.tryAcquire(
                executionId, queued.skill(), queued.priority(), currentTick);

            if (!acquire.success()) {
                break;
            }

            pendingQueue.pollFirst();

            for (UUID victimId : acquire.preemptedExecutionIds()) {
                interruptExecution(companion, victimId, FailureCode.CANCELLED, "preempted_by_queue");
            }

            SkillExecution execution = new SkillExecution(
                executionId, currentTick, queued.skill(), queued.context(), queued.priority(),
                0L, 0f, 0, null
            );
            active.put(executionId, execution);
            runtimeBlackboard.setCurrentSkillName(queued.skill().name());
            runtimeBlackboard.setDestination(describeDestination(queued.skill(), queued.context()));
            AiCompanionMod.LOGGER.info("[EXEC-V2] Started from queue: {} (id={})", queued.skill().name(), executionId);
            drained++;
        }
    }

    // ── Precondition check ──────────────────────────────────────────────────

    private FailureCode checkPreconditions(CompanionEntity companion, Skill skill, SkillContext ctx) {
        SkillManifest manifest = skill.manifest();
        for (Precondition precondition : manifest.preconditions()) {
            FailureCode failure = precondition.check(companion, ctx);
            if (failure != null) {
                return failure;
            }
        }
        return null;
    }

    // ── Progress / stall tracking ───────────────────────────────────────────

    private SkillExecution updateProgressAndStall(CompanionEntity companion, SkillExecution current, SkillResult result, long worldTick) {
        long elapsed = worldTick - current.startedAtTick();
        float newProgress = result.progress();

        int newStalledTicks;
        if (newProgress < 0f) {
            // Legacy skill with unknown progress — use ProgressProbe from manifest
            ProgressProbe probe = current.skill().manifest().progressProbe();
            if (probe != ProgressProbe.NONE) {
                float probed = probe.measure(companion, current.context());
                if (probed >= 0f) {
                    // Probe gave real progress
                    if (Math.abs(probed - current.lastProgress()) < 0.001f) {
                        newStalledTicks = current.stalledTicks() + 1;
                    } else {
                        newStalledTicks = 0;
                    }
                    newProgress = probed;
                } else {
                    // Probe also unknown — DON'T increment stall
                    newStalledTicks = current.stalledTicks(); // hold, don't increment
                }
            } else {
                // No probe, unknown progress — DON'T auto-stall legacy skills
                // Only stall if elapsed > timeout (handled separately)
                newStalledTicks = current.stalledTicks(); // hold, don't increment
            }
        } else if (Math.abs(newProgress - current.lastProgress()) < 0.001f) {
            // Progress hasn't changed
            newStalledTicks = current.stalledTicks() + 1;
        } else {
            // Progress changed
            newStalledTicks = 0;
        }

        return new SkillExecution(
            current.executionId(),
            current.startedAtTick(),
            current.skill(),
            current.context(),
            current.priority(),
            elapsed,
            newProgress >= 0f ? newProgress : current.lastProgress(),
            newStalledTicks,
            current.result()
        );
    }

    private SkillExecution withResult(SkillExecution current, long elapsed, SkillResult result) {
        return new SkillExecution(
            current.executionId(),
            current.startedAtTick(),
            current.skill(),
            current.context(),
            current.priority(),
            elapsed,
            current.lastProgress(),
            current.stalledTicks(),
            result
        );
    }

    // ── World-state verification after skill success ──────────────────────

    /**
     * Verifies that the world state actually matches the expected outcome
     * after a skill reports SUCCESS. Catches cases where the skill thinks it
     * succeeded but the world didn't change (e.g., block still there after mine,
     * block missing after place, entity still alive after attack).
     *
     * Returns null if verification passes, or a FailureCode if it fails.
     */
    private FailureCode verifyCompletion(Skill skill, SkillResult result, CompanionEntity companion, SkillContext ctx) {
        try {
            if (!(companion.getWorld() instanceof net.minecraft.server.world.ServerWorld world)) {
                return null; // Can't verify, assume success
            }
            String skillName = skill.name();
            return switch (skillName) {
                case "mine_block" -> verifyMineBlock(world, ctx);
                case "place_block" -> verifyPlaceBlock(world, ctx);
                case "goto" -> verifyGoto(companion, ctx);
                default -> null; // No specific verification for this skill
            };
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[EXEC-V2] Verification exception for {}: {}",
                skill.name(), e.getMessage());
            return null; // Verification error should not block success
        }
    }

    private FailureCode verifyMineBlock(net.minecraft.server.world.ServerWorld world, SkillContext ctx) {
        if (ctx == null || ctx.targetPos() == null) return null;
        net.minecraft.util.math.BlockPos pos = ctx.targetPos();
        net.minecraft.block.BlockState state = world.getBlockState(pos);
        // Block should be air (or non-solid) after mining
        if (state.isAir() || !state.blocksMovement()) {
            return null; // Verified: block is gone
        }
        // Also accept if args specify a block type and the current block is different
        if (ctx.args() != null && ctx.args().has("block")) {
            String expected = ctx.args().get("block").getAsString().toLowerCase(java.util.Locale.ROOT);
            String actual = net.minecraft.registry.Registries.BLOCK.getId(state.getBlock()).getPath();
            if (!actual.contains(expected)) {
                return null; // Different block now, the target was probably mined
            }
        }
        AiCompanionMod.LOGGER.info("[VERIFY] mine_block at {} still has block: {}",
            pos.toShortString(), state.getBlock());
        return FailureCode.VERIFICATION_FAILED;
    }

    private FailureCode verifyPlaceBlock(net.minecraft.server.world.ServerWorld world, SkillContext ctx) {
        if (ctx == null || ctx.targetPos() == null) return null;
        net.minecraft.util.math.BlockPos pos = ctx.targetPos();
        net.minecraft.block.BlockState state = world.getBlockState(pos);
        // Block should NOT be air after placing
        if (!state.isAir()) {
            return null; // Verified: block exists
        }
        AiCompanionMod.LOGGER.info("[VERIFY] place_block at {} still air", pos.toShortString());
        return FailureCode.VERIFICATION_FAILED;
    }

    private FailureCode verifyGoto(CompanionEntity companion, SkillContext ctx) {
        if (ctx == null || ctx.targetPos() == null) return null;
        net.minecraft.util.math.BlockPos pos = ctx.targetPos();
        double dx = companion.getX() - (pos.getX() + 0.5);
        double dz = companion.getZ() - (pos.getZ() + 0.5);
        double horizontalDistSq = dx * dx + dz * dz;
        double verticalDist = Math.abs(companion.getY() - pos.getY());
        // Allow generous threshold (4 blocks horizontal, 2 vertical)
        if (horizontalDistSq <= 16.0 && verticalDist <= 2.0) {
            return null; // Close enough
        }
        AiCompanionMod.LOGGER.info("[VERIFY] goto target {} but companion at {}, dist={}",
            pos.toShortString(), companion.getBlockPos().toShortString(),
            String.format("%.1f", Math.sqrt(horizontalDistSq)));
        return FailureCode.VERIFICATION_FAILED;
    }

    // ── Failure category classification for trace logging ─────────────────

    private static String classifyFailureCategory(FailureCode code) {
        if (code == null) return "EXECUTION";
        return switch (code) {
            // CONTRACT: args, manifest, precondition failures
            case NO_ITEM, NO_RECIPE, PRECONDITION_FAILED, POSTCONDITION_FAILED,
                 INVENTORY_FULL, TOOL_BROKEN, DIMENSION_MISMATCH -> "CONTRACT";
            // EXECUTION: runtime failures during tick
            case STUCK, NO_PATH, OUT_OF_RANGE, TARGET_GONE, TARGET_TOO_FAR,
                 NO_LINE_OF_SIGHT, PROTECTED_BLOCK, TIMEOUT, EXCEPTION -> "EXECUTION";
            // ROUTING: not directly observable here, but BUSY/STALE_PLAN hint at it
            case BUSY, STALE_PLAN, THROTTLED, LIFECYCLE_LOCKED, RECEIVER_NOT_CONFIRMED -> "ROUTING";
            // CANCELLED is a special case
            case CANCELLED -> "EXECUTION";
            case VERIFICATION_FAILED -> "CONTRACT";
        };
    }

    // ── Outcome memory recording ─────────────────────────────────────────

    private void recordOutcomeMemory(CompanionEntity companion, SkillExecution execution, SkillResult result) {
        try {
            String outcome = result.status() == SkillResult.Status.SUCCESS ? "success" : "failure";
            String code = result.failureCode() != null ? result.failureCode().name() : "NONE";
            String summary = result.summary() != null ? result.summary() : "";
            String event = "skill:" + execution.skill().name()
                + ":outcome=" + outcome
                + ":code=" + code
                + ":summary=" + summary;
            companion.getMemorySystem().record(
                MemoryEventType.ACTION_OUTCOME,
                event,
                result.status() == SkillResult.Status.SUCCESS ? 2 : 3,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[EXEC-V2] Failed to record action outcome memory", e);
        }
    }

    // ── Destination description ──────────────────────────────────────────

    private String describeDestination(Skill skill, SkillContext ctx) {
        if (skill == null) {
            return "";
        }
        if (ctx != null) {
            if (ctx.targetPos() != null) {
                return ctx.targetPos().toShortString();
            }
            if (ctx.args() != null) {
                if (ctx.args().has("target")) {
                    return safeJsonString(ctx.args(), "target");
                }
                if (ctx.args().has("destination")) {
                    return safeJsonString(ctx.args(), "destination");
                }
                if (ctx.args().has("block")) {
                    return safeJsonString(ctx.args(), "block");
                }
                if (ctx.args().has("item")) {
                    return safeJsonString(ctx.args(), "item");
                }
                if (ctx.args().has("type")) {
                    return safeJsonString(ctx.args(), "type");
                }
                if (ctx.args().has("x") && ctx.args().has("y") && ctx.args().has("z")) {
                    return ctx.args().get("x").getAsInt() + "," + ctx.args().get("y").getAsInt() + "," + ctx.args().get("z").getAsInt();
                }
            }
        }
        return skill.name();
    }

    private String safeJsonString(com.google.gson.JsonObject args, String key) {
        try {
            return args.get(key).getAsString();
        } catch (Exception ignored) {
            return "";
        }
    }

    // ── Failure speech ────────────────────────────────────────────────────

    /**
     * Enqueues a player-facing speech message when a skill fails,
     * so the companion explains what went wrong instead of silently failing.
     */
    private void enqueueFailureSpeech(CompanionEntity companion, SkillExecution execution, SkillResult result) {
        if (dialogueGenerator == null) return;
        try {
            String speech = buildFailureSpeech(execution.skill().name(), result.failureCode(), result.summary());
            if (speech != null && !speech.isBlank()) {
                dialogueGenerator.enqueueSpeech(speech, companion);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[EXEC-V2] Failed to enqueue failure speech: {}", e.getMessage());
        }
    }

    /**
     * Builds failure speech from actual skill data: skill name + failure code + summary.
     * Grounded in real failure data instead of hardcoded canned responses.
     */
    private String buildFailureSpeech(String skillName, FailureCode code, String summary) {
        // Compose from actual failure data: what skill + why it failed + details
        String skillLabel = (skillName != null && !skillName.isBlank()) ? skillName : "작업";
        String reason = "";
        if (code != null) {
            reason = switch (code) {
                case NO_PATH -> "길 없음";
                case NO_ITEM -> "아이템 없음";
                case NO_RECIPE -> "레시피 없음";
                case INVENTORY_FULL -> "인벤토리 가득";
                case TARGET_GONE -> "대상 사라짐";
                case TARGET_TOO_FAR, OUT_OF_RANGE -> "범위 밖";
                case STUCK -> "막힘";
                case TIMEOUT -> "시간 초과";
                case TOOL_BROKEN -> "도구 파손";
                case NO_LINE_OF_SIGHT -> "시야 확보 불가";
                case PROTECTED_BLOCK -> "보호된 블록";
                case PRECONDITION_FAILED, POSTCONDITION_FAILED -> "조건 불충족";
                case VERIFICATION_FAILED -> "검증 실패";
                case DIMENSION_MISMATCH -> "차원 불일치";
                case EXCEPTION -> "오류 발생";
                default -> code.name();
            };
        }
        // Include the actual summary from the skill result if available
        String detail = (summary != null && !summary.isBlank()) ? summary : "";
        StringBuilder sb = new StringBuilder();
        sb.append(skillLabel).append(" 실패");
        if (!reason.isEmpty()) {
            sb.append(" - ").append(reason);
        }
        if (!detail.isEmpty() && !detail.equals(reason)) {
            sb.append(": ").append(detail);
        }
        return sb.toString();
    }

    // ── Context builder from plan ───────────────────────────────────────────

    private SkillContext buildContextFromPlan(TaskPlanner.Plan plan, TaskPlanner.SkillSpec spec, long stepIndex) {
        return new SkillContext(
            plan.planId(),
            stepIndex,
            plan.token().source(),
            ControlArbiter.Priority.TASK.rank(),
            spec.args() != null ? spec.args() : new com.google.gson.JsonObject(),
            plan.token().playerId(),
            null, null, null,
            null, 0,
            null, java.util.Map.of()
        );
    }
}
