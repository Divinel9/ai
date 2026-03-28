package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.RuntimeBlackboard;
import dev.aicompanion.mod.diagnostic.RuntimeStats;
import dev.aicompanion.mod.diagnostic.SessionRecorder;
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
        String lastSummary,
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
    private dev.aicompanion.mod.diagnostic.LatencyTracer latencyTracer;
    private dev.aicompanion.mod.ai.SafetyPostCheck safetyPostCheck;
    private final FailureRecoveryPolicy failureRecoveryPolicy = new FailureRecoveryPolicy();
    private final List<ExecutionReceipt> recentReceipts = new ArrayList<>();
    private static final int MAX_RECENT_RECEIPTS = 50;
    private SessionRecorder sessionRecorder;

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
     * Sets the LatencyTracer for planner-path firstAction recording.
     */
    public void setLatencyTracer(dev.aicompanion.mod.diagnostic.LatencyTracer tracer) {
        this.latencyTracer = tracer;
    }

    /**
     * Sets the SafetyPostCheck for post-tick safety validation.
     * Must be called from CompanionBrainV2 during init.
     */
    public void setSafetyPostCheck(dev.aicompanion.mod.ai.SafetyPostCheck safetyPostCheck) {
        this.safetyPostCheck = safetyPostCheck;
    }

    /**
     * Sets the SessionRecorder so finalizeExecution can update finalStatus from "DISPATCHED"
     * to the actual outcome status.
     */
    public void setSessionRecorder(SessionRecorder sessionRecorder) {
        this.sessionRecorder = sessionRecorder;
    }

    /**
     * Sets the callback invoked when a completed/failed skill triggers a replan.
     */
    public void setReplanCallback(ReplanCallback callback) {
        this.replanCallback = callback;
    }

    /**
     * Returns recent execution receipts (up to 50, newest last).
     */
    public List<ExecutionReceipt> recentReceipts() {
        return List.copyOf(recentReceipts);
    }

    private void storeReceipt(ExecutionReceipt receipt) {
        recentReceipts.add(receipt);
        while (recentReceipts.size() > MAX_RECENT_RECEIPTS) {
            recentReceipts.remove(0);
        }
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
            0L, 0f, 0, null, null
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
            if (current.elapsedTicks() == 0) {
                if (runtimeStats != null) {
                    runtimeStats.recordFirstAction(worldTick);
                }
                if (latencyTracer != null) {
                    latencyTracer.recordFirstActionStart();
                }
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
                    String.format(java.util.Locale.ROOT, "%.2f", updated.lastProgress()),
                    updated.elapsedTicks());
            }

            if (raw.status() == SkillResult.Status.RUNNING) {
                // Stall detection: if progress unchanged for STALL_THRESHOLD_TICKS ticks
                if (updated.stalledTicks() >= STALL_THRESHOLD_TICKS) {
                    AiCompanionMod.LOGGER.warn("[EXEC-V2] Stalled: {} for {} ticks",
                        current.skill().name(), updated.stalledTicks());

                    // Notify AutonomyLoop of stuck detection (for Critic evaluation)
                    try {
                        var brain = companion.getBrainV2();
                        if (brain != null && brain.autonomyLoop() != null) {
                            brain.autonomyLoop().onStuckDetected(
                                current.skill().name(), updated.stalledTicks(),
                                companion.getWorld().getTime());
                        }
                    } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }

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
            // Update SessionRecorder entry with actual outcome (replaces "DISPATCHED" placeholder)
            if (sessionRecorder != null) {
                try {
                    sessionRecorder.updateLastEntryStatus(result.status().name());
                } catch (Exception e) {
                    AiCompanionMod.LOGGER.debug("[SkillExecutorV2] SessionRecorder update failed: {}", e.getMessage());
                }
            }

            if (result.status() != SkillResult.Status.SUCCESS) {
                runtimeBlackboard.recordFailure(result.failureCode(), result.summary());
            }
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
            } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }

            if (result.status() == SkillResult.Status.SUCCESS) {
                runtimeBlackboard.recordSkillSuccess(companion.getWorld().getTime());
                if (runtimeStats != null) {
                    runtimeStats.recordCompletion(companion.getWorld().getTime(), true);
                }
                AiCompanionMod.LOGGER.info("[EXEC-V2] Completed: {} -> {}", execution.skill().name(), result.summary());
                AiCompanionMod.LOGGER.info("[TRACE] final skill={} status=SUCCESS category=EXECUTION",
                    execution.skill().name());

                // Generate ExecutionReceipt for success path
                try {
                    Map<String, String> meta = execution.context() != null ? execution.context().metadata() : Map.of();
                    String intentId = meta != null ? meta.get("intentId") : null;
                    String intentType = meta != null ? meta.get("intentType") : null;
                    ExecutionReceipt receipt = ExecutionReceipt.from(
                        execution.executionId(), execution.skill().name(),
                        execution.context().source() != null ? execution.context().source() : SkillSource.PLAYER_PLAN,
                        result, execution.startedAtTick(), companion.getWorld().getTime(),
                        companion.getBlockPos(), companion.getBlockPos(),
                        intentId, intentType, null);
                    AiCompanionMod.LOGGER.info(receipt.toLogLine());
                    storeReceipt(receipt);
                } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }

                // Clear failure recovery counters on success
                failureRecoveryPolicy.clearRetries(execution.skill().name());

                // Mark unfinished task as complete
                try {
                    var brain = companion.getBrainV2();
                    if (brain != null && brain.memoryFacade() != null) {
                        brain.memoryFacade().completeUnfinishedTask(execution.skill().name());
                    }
                } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }

                // Invalidate capability cache on inventory-changing skills
                try {
                    String skillName = execution.skill().name();
                    if (isInventoryChangingSkill(skillName)) {
                        var brain = companion.getBrainV2();
                        if (brain != null) {
                            brain.capabilityCompiler().invalidateCache();
                        }
                    }
                } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }

                // Notify AutonomyLoop of skill completion
                try {
                    var brain = companion.getBrainV2();
                    if (brain != null && brain.autonomyLoop() != null) {
                        brain.autonomyLoop().onSkillCompleted(execution.skill().name(), companion.getWorld().getTime());
                    }
                } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }

                // Wire inactive systems: update confidence, relationship, preferences on success
                try {
                    var confidence = companion.getConfidenceTracker();
                    if (confidence != null) confidence.recordSuccess();
                } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }
                try {
                    var rel = companion.getRelationshipState();
                    if (rel != null) rel.addCooperationFromTask(execution.skill().name(), true);
                } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }
                try {
                    var prefs = companion.getPlayerPreferenceModel();
                    if (prefs != null) prefs.recordSkillOutcome(execution.skill().name(), true);
                } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }
                // Notify LongTermGoalManager of skill completion for goal progress tracking
                try {
                    var goalManager = companion.getLongTermGoalManager();
                    if (goalManager != null) {
                        goalManager.tick(companion);
                    }
                } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }
                // Notify LearningEngine of successful skill execution
                try {
                    var learning = companion.getLearningSystemManager();
                    if (learning != null) {
                        learning.engine().recordTaskResult(execution.skill().name(), true);
                    }
                } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }
                // Learning layer: record player approval if player-initiated
                if (execution.context().planId() >= 0) {
                    try {
                        var brain = companion.getBrainV2();
                        if (brain != null && brain.memoryFacade() != null) {
                            brain.memoryFacade().recordPlayerApproval(
                                execution.skill().name(), result.summary());
                        }
                    } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }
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

                // Determine recovery action
                FailureRecoveryPolicy.RecoveryAction recoveryAction =
                        failureRecoveryPolicy.decide(execution.skill().name(), result.failureCode());
                AiCompanionMod.LOGGER.info("[EXEC-V2] Recovery action for {} ({}): {}",
                        execution.skill().name(), result.failureCode(), recoveryAction);

                switch (recoveryAction) {
                    case RETRY -> {
                        // Re-enqueue the same skill for retry
                        try {
                            Skill retrySkill = skillRegistry.create(
                                execution.skill().name(),
                                execution.context().args());
                            if (retrySkill != null) {
                                enqueueOrStart(companion, retrySkill, execution.context(), execution.priority());
                                AiCompanionMod.LOGGER.info("[EXEC-V2] Retrying skill: {}", execution.skill().name());
                            }
                        } catch (Exception e) {
                            AiCompanionMod.LOGGER.debug("[EXEC-V2] Retry failed for {}", execution.skill().name(), e);
                        }
                    }
                    case ABORT -> {
                        // Clear any remaining plan steps
                        AiCompanionMod.LOGGER.info("[EXEC-V2] Aborting plan after {} failure", execution.skill().name());
                        activePlan = null;
                    }
                    default -> {} // SKIP, REPLAN handled by replanPolicy below
                }

                // Generate ExecutionReceipt for failure path
                try {
                    Map<String, String> meta = execution.context() != null ? execution.context().metadata() : Map.of();
                    String intentId = meta != null ? meta.get("intentId") : null;
                    String intentType = meta != null ? meta.get("intentType") : null;
                    ExecutionReceipt receipt = ExecutionReceipt.from(
                        execution.executionId(), execution.skill().name(),
                        execution.context().source() != null ? execution.context().source() : SkillSource.PLAYER_PLAN,
                        result, execution.startedAtTick(), companion.getWorld().getTime(),
                        companion.getBlockPos(), companion.getBlockPos(),
                        intentId, intentType, recoveryAction);
                    AiCompanionMod.LOGGER.info(receipt.toLogLine());
                    storeReceipt(receipt);
                } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }

                // Record failure confidence in MemoryFacade
                try {
                    var brain = companion.getBrainV2();
                    if (brain != null && brain.memoryFacade() != null) {
                        brain.memoryFacade().recordFailureConfidence(
                                execution.skill().name(),
                                companion.getBlockPos(),
                                companion.getWorld().getTime());
                    }
                } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }

                // Notify AutonomyLoop of skill failure
                try {
                    var brain = companion.getBrainV2();
                    if (brain != null && brain.autonomyLoop() != null) {
                        brain.autonomyLoop().onSkillFailed(
                            execution.skill().name(), result.failureCode(), companion.getWorld().getTime());
                    }
                } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }

                // Wire inactive systems: update confidence, relationship, preferences on failure
                try {
                    var confidence = companion.getConfidenceTracker();
                    if (confidence != null) confidence.recordFailure();
                } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }
                try {
                    var rel = companion.getRelationshipState();
                    if (rel != null) rel.addCooperationFromTask(execution.skill().name(), false);
                } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }
                try {
                    var prefs = companion.getPlayerPreferenceModel();
                    if (prefs != null) prefs.recordSkillOutcome(execution.skill().name(), false);
                } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }
                // Notify LearningEngine of failed skill execution
                try {
                    var learning = companion.getLearningSystemManager();
                    if (learning != null) {
                        learning.engine().recordTaskResult(execution.skill().name(), false);
                    }
                } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }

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
                } else {
                    // Replan suppressed (rate-limit / repeat-suppression) — counts as unnecessary churn
                    if (runtimeStats != null) {
                        runtimeStats.recordUnnecessaryReplan();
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
            execution.lastSummary(),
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
            } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }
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

        long worldTick = companion.getWorld().getTime();
        for (UUID executionId : List.copyOf(active.keySet())) {
            SkillExecution execution = active.get(executionId);
            if (execution != null) {
                execution.skill().cancel(companion, execution.context(), reason);
                // Record completion stats so RuntimeStats / SessionRecorder stay consistent
                if (runtimeStats != null) {
                    runtimeStats.recordCompletion(worldTick, false);
                }
                if (sessionRecorder != null) {
                    try { sessionRecorder.updateLastEntryStatus("CANCELLED"); }
                    catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] sessionRecorder: {}", e.getMessage()); }
                }
                arbiter.release(executionId);
                // Record as unfinished task if it had meaningful progress
                if (execution.lastProgress() > 0.05f && reason != FailureCode.EXCEPTION) {
                    try {
                        var brain = companion.getBrainV2();
                        if (brain != null) {
                            var mem = brain.memoryFacade();
                            if (mem != null) {
                                mem.recordUnfinishedTask(
                                        execution.skill().name(),
                                        execution.skill().name() + " (cancelled: " + reason + ")",
                                        execution.context().args() != null ? execution.context().args().toString() : null,
                                        execution.startedAtTick(),
                                        worldTick,
                                        execution.lastProgress());
                            }
                        }
                    } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage()); }
                }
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
                        AiCompanionMod.LOGGER.warn("[EXEC-V2] Plan step precondition failed for {}: {}",
                            queued.skill().name(), preconditionFailure);
                        if (dialogueGenerator != null) {
                            try {
                                String speech = buildFailureSpeech(queued.skill().name(), preconditionFailure, "precondition_failed");
                                if (speech != null && !speech.isBlank()) {
                                    dialogueGenerator.enqueueSpeech(speech, companion);
                                }
                            } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SkillExecutorV2] precondition speech: {}", e.getMessage()); }
                        }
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
                                0L, 0f, 0, null, null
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
                0L, 0f, 0, null, null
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
        String newCurrentSummary = current.lastSummary();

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
                    // Probe also unknown — use summary string comparison for stall detection
                    String currentSummary = result.summary();
                    newCurrentSummary = currentSummary;
                    if (currentSummary != null && currentSummary.equals(current.lastSummary())) {
                        newStalledTicks = current.stalledTicks() + 1;
                    } else {
                        newStalledTicks = 0;
                    }
                }
            } else {
                // No probe — use summary string comparison for stall detection
                String currentSummary = result.summary();
                newCurrentSummary = currentSummary;
                if (currentSummary != null && currentSummary.equals(current.lastSummary())) {
                    newStalledTicks = current.stalledTicks() + 1;
                } else {
                    newStalledTicks = 0;
                }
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
            newCurrentSummary,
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
            current.lastSummary(),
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

    // ── Inventory-changing skill detection (for capability cache invalidation) ──

    private static final java.util.Set<String> INVENTORY_CHANGING_SKILLS = java.util.Set.of(
            "craft", "smelt", "cook", "brew", "enchant", "repair",
            "store", "take", "give_item", "return_item", "drop_item", "accept_item",
            "pickup_items", "mine_block", "harvest_crops", "fish",
            "collect_eggs", "harvest_honey", "shear", "milk",
            "sort_inventory", "eat"
    );

    private static boolean isInventoryChangingSkill(String skillName) {
        return skillName != null && INVENTORY_CHANGING_SKILLS.contains(skillName);
    }

    // ── 스킬 이름 한국어 변환 (실패 speech용) ────────────────────────────
    private static String skillNameToKorean(String name) {
        if (name == null) return "작업";
        return switch (name) {
            case "mine_block" -> "채굴";
            case "place_block" -> "설치";
            case "build_structure" -> "건축";
            case "craft" -> "제작";
            case "smelt" -> "제련";
            case "cook" -> "요리";
            case "eat" -> "먹기";
            case "attack" -> "공격";
            case "defend" -> "방어";
            case "flee" -> "도주";
            case "follow" -> "따라가기";
            case "goto" -> "이동";
            case "stay" -> "대기";
            case "explore" -> "탐색";
            case "store" -> "보관";
            case "take" -> "꺼내기";
            case "give_item" -> "전달";
            case "scan_area" -> "스캔";
            case "harvest_crops" -> "수확";
            case "dig_area" -> "채굴 영역";
            case "repair" -> "수리";
            case "sleep" -> "수면";
            case "breed" -> "번식";
            case "brew" -> "양조";
            case "build_bridge" -> "다리 건설";
            case "collect_eggs" -> "달걀 수집";
            case "drop_item" -> "아이템 버리기";
            case "emote" -> "표현";
            case "enchant" -> "인챈트";
            case "equip_best_weapon" -> "무장";
            case "equip_item" -> "장착";
            case "feed" -> "먹이주기";
            case "find_villager" -> "주민 찾기";
            case "fish" -> "낚시";
            case "guard_area" -> "경비";
            case "harvest_honey" -> "꿀 수확";
            case "light_area" -> "조명 설치";
            case "milk" -> "우유 짜기";
            case "patrol" -> "순찰";
            case "pickup_items" -> "아이템 줍기";
            case "plant_seed" -> "씨앗 심기";
            case "retreat" -> "후퇴";
            case "return_item" -> "아이템 반환";
            case "ride" -> "탑승";
            case "shear" -> "양털 깎기";
            case "sort_inventory" -> "인벤토리 정리";
            case "tame" -> "길들이기";
            case "till_soil" -> "밭 갈기";
            case "trade" -> "거래";
            case "use_item" -> "아이템 사용";
            case "use_portal" -> "포탈 사용";
            case "accept_item" -> "아이템 수령";
            default -> name;
        };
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
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[SkillExecutorV2] {}", e.getMessage());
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
        String skillLabel = (skillName != null && !skillName.isBlank()) ? skillNameToKorean(skillName) : "작업";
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
        // summary에서 영문 내부 코드를 한국어로 변환
        String detail = "";
        if (summary != null && !summary.isBlank()) {
            detail = summary
                    // ── 인벤토리/아이템 관련 ──
                    .replace("no_matching_items_in_inventory", "인벤토리에 해당 아이템 없음")
                    .replace("no_block_in_inventory", "인벤토리에 블록이 없어요")
                    .replace("no_seeds_in_inventory", "인벤토리에 씨앗이 없어요")
                    .replace("no torches in inventory", "횃불이 없어요")
                    .replace("no_smeltable_item_in_inventory", "제련할 아이템이 없어요")
                    .replace("inventory_full", "인벤토리 가득 참")
                    .replace("no_inventory", "인벤토리 없음")
                    .replace("empty_inventory", "인벤토리가 비어있어요")
                    .replace("item_not_found_in_chest", "상자에서 아이템 못 찾음")
                    .replace("Item not found", "아이템 못 찾음")
                    .replace("No inventory", "인벤토리 없음")
                    .replace("unknown_item", "알 수 없는 아이템")
                    // ── 상자/보관 관련 ──
                    .replace("no_chest_nearby", "근처에 상자가 없어요")
                    .replace("cannot_open_chest", "상자를 열 수 없어요")
                    .replace("chest_full", "상자 가득 참")
                    .replace("nothing_to_store", "보관할 것이 없어요")
                    .replace("store_verification_failed", "저장 확인 실패")
                    .replace("take_verification_failed", "꺼내기 확인 실패")
                    // ── 블록/설치 관련 ──
                    .replace("block_not_found", "블록 못 찾음")
                    .replace("unknown_block", "알 수 없는 블록")
                    .replace("pos_occupied", "위치가 이미 점유됨")
                    .replace("placed but verification failed", "설치했지만 확인 실패")
                    .replace("block still present after break at", "캐기 후에도 블록이 남아있음:")
                    .replace("no_blocks_to_mine", "캘 블록이 없어요")
                    .replace("no_tillable_soil", "경작할 땅이 없어요")
                    .replace("no_farmland_available", "농지가 없어요")
                    // ── 대상/탐색 관련 ──
                    .replace("target_not_found", "대상 못 찾음")
                    .replace("no_target_nearby", "근처에 대상이 없어요")
                    .replace("goto_missing_target", "이동 대상 없음")
                    .replace("no_feedable_animal", "먹이를 줄 동물이 없어요")
                    .replace("no_tameable_animal", "길들일 동물이 없어요")
                    .replace("need_2_animals", "동물 2마리가 필요해요")
                    .replace("no_cow_found", "소를 찾을 수 없어요")
                    .replace("no rideable mount nearby", "근처에 탈 것이 없어요")
                    .replace("no_merchant_found", "상인을 찾을 수 없어요")
                    .replace("merchant_gone", "상인이 사라졌어요")
                    .replace("search_timeout", "탐색 시간 초과")
                    .replace("no_ready_beehive", "꿀이 찬 벌통이 없어요")
                    // ── 도구/장비 관련 ──
                    .replace("no_suitable_tool", "적합한 도구가 없어요")
                    .replace("no suitable tool for", "적합한 도구가 없어요:")
                    .replace("tool_low_durability", "도구 내구도 부족")
                    .replace("no_weapon_available", "무기가 없어요")
                    .replace("no_tool_available", "도구가 없어요")
                    .replace("extract_failed", "장착 실패")
                    .replace("no_item_equipped", "장착된 아이템이 없어요")
                    .replace("item_not_damageable_or_undamaged", "수리 불가능하거나 손상되지 않은 아이템")
                    .replace("no_bottle_or_shears", "병이나 가위가 없어요")
                    .replace("no_bucket", "양동이가 없어요")
                    // ── 음식/사료 관련 ──
                    .replace("no_food", "먹을 것이 없어요")
                    .replace("no_cookable_food", "요리할 음식이 없어요")
                    .replace("not_enough_food", "사료가 부족해요")
                    // ── 작물/농사 관련 ──
                    .replace("no_mature_crops", "다 자란 작물이 없어요")
                    .replace("unsupported_seed_type", "지원하지 않는 씨앗 종류")
                    // ── 이동/경로 관련 ──
                    .replace("no_path", "길을 찾을 수 없어요")
                    .replace("stuck_no_walkable_path", "걸을 수 있는 길 없음")
                    .replace("stuck after retries", "재시도 후에도 막힘")
                    .replace("timeout reaching target", "대상까지 이동 시간 초과")
                    .replace("timeout after", "시간 초과:")
                    .replace("stalled for", "정지됨:")
                    // ── 제작/레시피 관련 ──
                    .replace("crafting_table_required", "작업대 필요")
                    .replace("no_recipe_found", "레시피를 찾을 수 없음")
                    .replace("material_resolve_failed", "재료 확인 실패")
                    .replace("fallback_recipe_parse_failed", "대체 레시피 분석 실패")
                    // ── 제련/양조/인챈트 관련 ──
                    .replace("no_furnace_nearby", "근처에 화로가 없어요")
                    .replace("furnace_not_accessible", "화로에 접근 불가")
                    .replace("no_brewing_stand_found", "양조기를 찾을 수 없어요")
                    .replace("brewing_stand_not_accessible", "양조기에 접근 불가")
                    .replace("brewing_stand_disappeared", "양조기가 사라졌어요")
                    .replace("no_ingredient", "재료 없음")
                    .replace("no_bottles", "병이 없어요")
                    .replace("no_enchanting_table_found", "인챈트 테이블을 찾을 수 없어요")
                    .replace("no_lapis_lazuli", "청금석이 없어요")
                    .replace("enchant_timeout", "인챈트 시간 초과")
                    .replace("no_anvil_found", "모루를 찾을 수 없어요")
                    .replace("repair_timeout", "수리 시간 초과")
                    .replace("insufficient_xp", "경험치 부족")
                    // ── 잠자기 관련 ──
                    .replace("no_bed_found", "침대를 찾을 수 없어요")
                    .replace("bed_destroyed", "침대가 파괴됐어요")
                    .replace("bed_occupied", "침대가 사용 중이에요")
                    .replace("not_nighttime", "밤이 아니에요")
                    .replace("hostiles_nearby", "근처에 적이 있어요")
                    .replace("sleep_timeout", "잠자기 시간 초과")
                    // ── 거래 관련 ──
                    .replace("trade_timeout", "거래 시간 초과")
                    .replace("no_trade_offers", "거래 목록이 없어요")
                    .replace("no_matching_offer_or_insufficient_currency", "맞는 거래가 없거나 화폐 부족")
                    .replace("trade_offer_disabled", "거래가 비활성화됨")
                    .replace("cannot_afford_first_buy", "구매 비용 부족")
                    .replace("cannot_afford_second_buy", "두 번째 구매 비용 부족")
                    // ── 탑승/요리/건설 관련 ──
                    .replace("ride timeout", "탑승 시간 초과")
                    .replace("no saddle for horse", "말 안장이 없어요")
                    .replace("no saddle for pig", "돼지 안장이 없어요")
                    .replace("mount failed", "탑승 실패")
                    .replace("cook_timeout", "요리 시간 초과")
                    .replace("no_campfire_found", "캠프파이어를 찾을 수 없어요")
                    .replace("campfire_destroyed", "캠프파이어가 파괴됐어요")
                    .replace("campfire_not_lit", "캠프파이어가 꺼져있어요")
                    .replace("consume_failed", "소비 실패")
                    .replace("no_bridge_material", "다리 재료가 없어요")
                    .replace("invalid_material", "유효하지 않은 재료")
                    .replace("area_already_lit", "이미 충분히 밝아요")
                    .replace("no_materials", "재료 부족")
                    // ── 기타 ──
                    .replace("no_owner", "주인을 찾을 수 없어요")
                    .replace("no_bone", "뼈가 없어요")
                    .replace("no_fish", "물고기가 없어요")
                    .replace("no_seeds", "씨앗이 없어요")
                    .replace("horse_tame_failed", "말 길들이기 실패")
                    .replace("tame_failed", "길들이기 실패")
                    .replace("drop_failed", "버리기 실패")
                    .replace("Owner not found", "주인을 찾을 수 없어요")
                    .replace("exploration timeout", "탐험 시간 초과")
                    .replace("no reachable frontier left", "도달 가능한 지역 없음")
                    .replace("unreachable targets", "도달 불가 지점")
                    .replace("need", "필요:")
                    .replace("lapis but have", "청금석 보유:")
                    .replace("level", "레벨")
                    .replace("but have", "보유:")
                    .replace("ticks", "틱")
                    .replace("not_server_world", "서버 월드 아님");
        }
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
