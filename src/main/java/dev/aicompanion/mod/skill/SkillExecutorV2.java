package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.RuntimeBlackboard;
import dev.aicompanion.mod.entity.CompanionEntity;

import java.util.ArrayDeque;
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

    // ── QueuedExecution ─────────────────────────────────────────────────────

    private record QueuedExecution(Skill skill, SkillContext context, ControlArbiter.Priority priority) {}

    // ── State ───────────────────────────────────────────────────────────────

    private final Map<UUID, SkillExecution> active = new LinkedHashMap<>();
    private final Deque<QueuedExecution> pendingQueue = new ArrayDeque<>();

    private final ControlArbiter arbiter;
    private final ReplanPolicy replanPolicy;
    private final RuntimeBlackboard runtimeBlackboard;
    private final SkillRegistry skillRegistry;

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
            AiCompanionMod.LOGGER.debug("[EXEC-V2] Lane blocked for {}", skill.name());
            return StartDecision.blocked();
        }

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
        AiCompanionMod.LOGGER.info("[EXEC-V2] Started: {} (id={})", skill.name(), executionId);
        return StartDecision.started(executionId);
    }

    // ── acceptPlan ──────────────────────────────────────────────────────────

    /**
     * Queues all plan steps. The first step will be started on the next drainQueue() call.
     */
    public void acceptPlan(CompanionEntity companion, TaskPlanner.Plan plan) {
        long stepIndex = 0;
        for (TaskPlanner.SkillSpec spec : plan.steps()) {
            Skill skill = skillRegistry.create(spec.skillName(), spec.args());
            if (skill == null) {
                AiCompanionMod.LOGGER.warn("[EXEC-V2] Unknown skill in plan: {}", spec.skillName());
                continue;
            }

            SkillContext ctx = buildContextFromPlan(plan, spec, stepIndex++);
            pendingQueue.addLast(new QueuedExecution(skill, ctx, ControlArbiter.Priority.TASK));
        }
        AiCompanionMod.LOGGER.info("[EXEC-V2] Accepted plan {} with {} steps", plan.planId(), plan.steps().size());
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

            // Tick the skill
            SkillResult raw;
            try {
                raw = current.skill().tick(companion, current.context());
            } catch (Throwable t) {
                AiCompanionMod.LOGGER.warn("[EXEC-V2] Exception in {}: {}", current.skill().name(), t.getMessage());
                raw = SkillResult.failed(FailureCode.EXCEPTION, t.getClass().getSimpleName(), true);
            }

            // Update progress and stall detection
            SkillExecution updated = updateProgressAndStall(current, raw, worldTick);
            active.put(executionId, updated);

            // Update blackboard with current skill state
            runtimeBlackboard.setCurrentSkillProgress(updated.lastProgress());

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
            SkillExecution finished = withResult(updated, elapsed, raw);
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

        SkillResult result = execution.result();
        if (result != null) {
            runtimeBlackboard.recordFailure(result.failureCode(), result.summary());

            if (result.status() == SkillResult.Status.SUCCESS) {
                runtimeBlackboard.recordSkillSuccess(companion.getWorld().getTime());
                AiCompanionMod.LOGGER.info("[EXEC-V2] Completed: {} -> {}", execution.skill().name(), result.summary());
            } else {
                AiCompanionMod.LOGGER.info("[EXEC-V2] Finalized: {} status={} code={} summary={}",
                    execution.skill().name(), result.status(), result.failureCode(), result.summary());
            }

            // Trigger replan if applicable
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
                    runtimeBlackboard.recordReplan(
                        dev.aicompanion.mod.ai.ReplanReason.SKILL_FAILED);
                    AiCompanionMod.LOGGER.info("[EXEC-V2] Triggering replan for {} reason={}",
                        execution.skill().name(), reason);
                }
            }
        }

        // Update blackboard skill name
        if (active.isEmpty()) {
            runtimeBlackboard.setCurrentSkillName("");
            runtimeBlackboard.setCurrentSkillProgress(0f);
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
        }

        AiCompanionMod.LOGGER.info("[EXEC-V2] Interrupted: {} reason={} summary={}",
            execution.skill().name(), reason, summary);

        // Update blackboard
        if (active.isEmpty()) {
            runtimeBlackboard.setCurrentSkillName("");
            runtimeBlackboard.setCurrentSkillProgress(0f);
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
        arbiter.clearAll();

        runtimeBlackboard.setCurrentSkillName("");
        runtimeBlackboard.setCurrentSkillProgress(0f);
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
        return active.isEmpty() && pendingQueue.isEmpty();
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
     * Tries to start pending items from the queue.
     * Re-validates preconditions before starting.
     */
    public void drainQueue(CompanionEntity companion) {
        int maxDrain = 5; // prevent infinite loop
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
                // Cannot start yet, stop draining
                break;
            }

            pendingQueue.pollFirst();

            // Preempt if needed
            for (UUID victimId : acquire.preemptedExecutionIds()) {
                interruptExecution(companion, victimId, FailureCode.CANCELLED, "preempted_by_queue");
            }

            SkillExecution execution = new SkillExecution(
                executionId, currentTick, queued.skill(), queued.context(), queued.priority(),
                0L, 0f, 0, null
            );
            active.put(executionId, execution);
            runtimeBlackboard.setCurrentSkillName(queued.skill().name());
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

    private SkillExecution updateProgressAndStall(SkillExecution current, SkillResult result, long worldTick) {
        long elapsed = worldTick - current.startedAtTick();
        float newProgress = result.progress();

        int newStalledTicks;
        if (newProgress < 0f) {
            // Progress unknown, use elapsed-based stall detection
            newStalledTicks = current.stalledTicks() + 1;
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
