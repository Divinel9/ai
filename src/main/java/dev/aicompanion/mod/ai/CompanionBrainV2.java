package dev.aicompanion.mod.ai;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.diagnostic.StartupSelfCheck;
import dev.aicompanion.mod.dialogue.DialogueGeneratorV2;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.entity.CompanionLifecycleManager;
import dev.aicompanion.mod.network.CompanionHudPayload;
import dev.aicompanion.mod.observation.ObserverHub;
import dev.aicompanion.mod.skill.CommandIntentRouter;
import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.DefaultSkillRegistry;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.HotState;
import dev.aicompanion.mod.skill.HudData;
import dev.aicompanion.mod.skill.ReplanPolicy;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillExecutorV2;
import dev.aicompanion.mod.skill.SkillRegistry;
import dev.aicompanion.mod.skill.SkillSource;
import dev.aicompanion.mod.skill.TaskPlanner;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Canonical tick-loop orchestrator (V2).
 * <p>
 * This class is ORCHESTRATION ONLY. It never directly ticks individual skills.
 * The sole skill execution owner is {@link SkillExecutorV2}.
 * <p>
 * Tick order:
 * <ol>
 *   <li>Safety pre-check</li>
 *   <li>Lifecycle guard</li>
 *   <li>HotState capture</li>
 *   <li>ObserverHub budgeted tick</li>
 *   <li>SkillExecutorV2.tickAll() — ONLY the executor ticks skills</li>
 *   <li>TaskPlanner.pollCompleted()</li>
 *   <li>LocalBehaviorTree.tickIfDue()</li>
 *   <li>DialogueGenerator.tickPendingSpeech()</li>
 *   <li>LifecycleManager.tickMaintenanceIfDue()</li>
 *   <li>HUD packet (every 5 ticks, internal cadence)</li>
 *   <li>Safety post-tick duration recording</li>
 * </ol>
 */
public final class CompanionBrainV2 {

    // ── Components ──────────────────────────────────────────────────────────

    private final CompanionSafetySystem safetySystem;
    private CompanionLifecycleManager lifecycleManager; // set externally from CompanionEntity
    private final RuntimeBlackboard runtimeBlackboard;
    private final ObserverHub observerHub;
    private final ControlArbiter controlArbiter;
    private final SkillExecutorV2 skillExecutor;
    private final CommandIntentRouter commandRouter;
    private final TaskPlanner taskPlanner;
    private final LocalBehaviorTree localBehaviorTree;
    private final DialogueGeneratorV2 dialogueGenerator;
    private final SkillRegistry skillRegistry;
    private final SafetyPostCheck safetyPostCheck;

    // ── Self-check (run once globally) ─────────────────────────────────────

    private static volatile boolean selfCheckDone = false;

    // ── HUD cadence ─────────────────────────────────────────────────────────

    private static final int HUD_SEND_INTERVAL = 5;
    private long nextHudSendTick = 0L;

    // ── Performance tracking ────────────────────────────────────────────────

    private long lastTickDurationNanos;
    private long tickDurationSum;
    private int tickDurationCount;
    private static final int AVG_WINDOW = 100;

    // ── Constructor ─────────────────────────────────────────────────────────

    public CompanionBrainV2() {
        this.safetySystem = new CompanionSafetySystem();
        this.lifecycleManager = null; // must be set via setLifecycleManager() from CompanionEntity
        this.runtimeBlackboard = new RuntimeBlackboard();
        this.observerHub = new ObserverHub();
        this.controlArbiter = new ControlArbiter();
        this.safetyPostCheck = new SafetyPostCheck();

        this.skillRegistry = new DefaultSkillRegistry();
        this.skillExecutor = new SkillExecutorV2(
            controlArbiter, new ReplanPolicy(), runtimeBlackboard, skillRegistry
        );
        this.commandRouter = new CommandIntentRouter(skillRegistry);
        this.dialogueGenerator = new DialogueGeneratorV2();
        this.taskPlanner = new TaskPlanner(skillRegistry, runtimeBlackboard, new ReplanPolicy());
        this.taskPlanner.setDialogueGenerator(this.dialogueGenerator);
        this.skillExecutor.setDialogueGenerator(this.dialogueGenerator);
        this.skillExecutor.setReplanCallback(
            (companion, execution, reason) -> taskPlanner.submitReplan(companion, execution, reason)
        );
        this.localBehaviorTree = new LocalBehaviorTree();

        this.observerHub.registerDefaults();

        // Run startup self-check once (first companion created triggers it)
        if (!selfCheckDone) {
            selfCheckDone = true;
            try {
                StartupSelfCheck.run(
                    (DefaultSkillRegistry) skillRegistry,
                    commandRouter,
                    taskPlanner,
                    dialogueGenerator,
                    skillExecutor,
                    observerHub
                );
            } catch (Exception e) {
                AiCompanionMod.LOGGER.error("[SELF-CHECK] Self-check failed with exception", e);
            }
        }
    }

    // ── Tick loop ───────────────────────────────────────────────────────────

    /**
     * Main server tick. Called once per tick from CompanionEntity.tick().
     * This is the single entry point for all companion AI processing.
     */
    public void tickServer(CompanionEntity companion) {
        // Lazy bind lifecycle from entity (single authority)
        if (this.lifecycleManager == null) {
            this.lifecycleManager = companion.getLifecycleManager();
        }
        long tickStart = System.nanoTime();
        long worldTick = companion.getWorld().getTime();

        // Phase 0: Safety pre-check
        if (!safetySystem.validatePreTick(companion)) {
            recordTickDuration(tickStart);
            return;
        }

        // Phase 1: Lifecycle guard — if locked, only tick lifecycle + dialogue
        if (!lifecycleManager.canRunSkills()) {
            lifecycleManager.tick(companion);
            dialogueGenerator.tickPendingSpeech(companion);
            recordTickDuration(tickStart);
            return;
        }

        // Phase 2: Refresh hot state cache
        HotState hot = HotState.capture(companion, runtimeBlackboard);

        // Phase 3: Observers (budgeted, ~1.2ms soft budget)
        observerHub.tickBudgeted(companion, worldTick, 1200);

        // Phase 4: Active skill executions — ONLY the executor ticks skills
        safetyPostCheck.beginFrame();
        skillExecutor.tickAll(companion);

        // Phase 5: Planner completion check
        taskPlanner.pollCompleted(companion, skillExecutor);

        // Phase 6: Local behavior tree (idle/reactive)
        localBehaviorTree.tickIfDue(companion, hot, runtimeBlackboard, observerHub, skillExecutor);

        // Phase 7: Dialogue / voice delivery
        dialogueGenerator.refreshTruth(companion);
        dialogueGenerator.tickPendingSpeech(companion);

        // Phase 8: Lifecycle maintenance
        lifecycleManager.tickMaintenanceIfDue(companion);

        // Phase 9: HUD packet to owner (internal cadence, not raw modulo)
        sendHudIfDue(companion, worldTick);

        // Phase 10: Record tick duration
        recordTickDuration(tickStart);
    }

    // ── Player input handling ───────────────────────────────────────────────

    /**
     * Handles a player chat/voice message directed at this companion.
     * Routes through CommandIntentRouter first (fast path), then TaskPlanner (fallback).
     */
    public void handlePlayerInput(CompanionEntity companion, ServerPlayerEntity player, String message) {
        if (!lifecycleManager.canRunSkills()) {
            dialogueGenerator.enqueueAck("lifecycle.locked", companion);
            return;
        }

        runtimeBlackboard.setActiveOwnerPlayerId(player.getUuid());
        runtimeBlackboard.recordPlayerMessage(message);
        try {
            companion.getMemorySystem().record(
                MemoryEventType.COMMAND,
                "player_command:" + message,
                2,
                companion.getWorld().getTime(),
                player.getBlockPos()
            );
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("CompanionBrainV2: failed to record command memory", e);
        }

        // New player command interrupts current player-owned skills
        skillExecutor.interruptPlayerSkills(companion);
        taskPlanner.cancelPending();

        CommandIntentRouter.RouteDecision route = commandRouter.tryRoute(message, companion);

        // [TRACE] Route result logging
        switch (route) {
            case CommandIntentRouter.ImmediateRoute fast2 ->
                AiCompanionMod.LOGGER.info("[TRACE] input=\"{}\" route=FAST_PATH skill={}", message, fast2.skillName());
            case CommandIntentRouter.RejectRoute reject2 ->
                AiCompanionMod.LOGGER.info("[TRACE] input=\"{}\" route=REJECT reason={}", message, reject2.reasonKey());
            case CommandIntentRouter.FallbackRoute ignored2 ->
                AiCompanionMod.LOGGER.info("[TRACE] input=\"{}\" route=PLANNER", message);
        }

        switch (route) {
            case CommandIntentRouter.ImmediateRoute fast -> {
                Skill skill = skillRegistry.create(fast.skillName(), fast.args());
                if (skill == null) {
                    runtimeBlackboard.recordFailure(FailureCode.EXCEPTION, "unknown_skill:" + fast.skillName());
                    dialogueGenerator.enqueueAck("error.unknown_skill", companion);
                    return;
                }

                SkillContext ctx = buildFastPathContext(companion, player, fast);
                SkillExecutorV2.StartDecision decision = skillExecutor.enqueueOrStart(
                    companion, skill, ctx, fast.priority());

                if (decision.started()) {
                    dialogueGenerator.enqueueAck(fast.speechKey(), companion);
                } else {
                    runtimeBlackboard.recordFailure(
                        FailureCode.BUSY, "fast_path_blocked:" + fast.skillName());
                    dialogueGenerator.enqueueAck("busy.ack", companion);
                }
            }

            case CommandIntentRouter.RejectRoute reject -> {
                // Handle stop/cancel: cancel all active executions
                if ("stop.requires_cancel".equals(reject.reasonKey())) {
                    skillExecutor.cancelAll(companion, FailureCode.CANCELLED, "player_stop");
                    taskPlanner.cancelPending();
                    // Suppress idle behaviors for 5 seconds (100 ticks) after stop
                    runtimeBlackboard.suppressBehaviorTree(companion.getWorld().getTime() + 100);
                }
                dialogueGenerator.enqueueAck(reject.reasonKey(), companion);
            }

            case CommandIntentRouter.FallbackRoute ignored -> {
                taskPlanner.submit(companion, player.getUuid(), message, SkillSource.PLAYER_PLAN);
            }
        }
    }

    // ── HUD sending ─────────────────────────────────────────────────────────

    private void sendHudIfDue(CompanionEntity companion, long worldTick) {
        if (worldTick < nextHudSendTick) {
            return;
        }
        nextHudSendTick = worldTick + HUD_SEND_INTERVAL;

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            try {
                UUID activeOwner = runtimeBlackboard.activeOwnerPlayerId();
                if (activeOwner != null && companion.getServer() != null) {
                    owner = companion.getServer().getPlayerManager().getPlayer(activeOwner);
                }
            } catch (Exception ignored) {
            }
        }
        if (owner == null) {
            return;
        }

        try {
            HudData data = buildHudData(companion);
            CompanionHudPayload payload = CompanionHudPayload.fromHudData(companion.getId(), data);
            ServerPlayNetworking.send(owner, payload);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("CompanionBrainV2: HUD send failed", e);
        }
    }

    private HudData buildHudData(CompanionEntity companion) {
        // Skill execution state
        Map<UUID, SkillExecutorV2.SkillExecution> active = skillExecutor.activeExecutions();
        String currentSkill = "idle";
        String skillSubstate = "";
        float skillProgress = 0f;
        int skillElapsedTicks = 0;
        int skillTimeoutTicks = 0;

        if (!active.isEmpty()) {
            SkillExecutorV2.SkillExecution first = active.values().iterator().next();
            currentSkill = first.skill().name();
            skillProgress = first.lastProgress();
            skillElapsedTicks = (int) first.elapsedTicks();
            skillTimeoutTicks = first.skill().manifest().timeoutTicks();
        }

        // Lane occupancy
        Map<String, String> laneOccupancy = new HashMap<>();
        for (var entry : controlArbiter.snapshotClaims().entrySet()) {
            laneOccupancy.put(entry.getKey().name(), entry.getValue().skill().name());
        }

        // Navigation
        String destination = runtimeBlackboard.destination();
        double pathDistance = 0.0;
        int stuckTicks = runtimeBlackboard.stuckTicks();
        String stuckPhase = runtimeBlackboard.stuckPhase();

        // Planner
        int plannerLatencyMs = runtimeBlackboard.plannerLatencyMs();
        boolean plannerInFlight = runtimeBlackboard.isPlannerInFlight();
        String lastFailureCode = runtimeBlackboard.lastFailureCode();
        String lastReplanReason = runtimeBlackboard.lastReplanReason();

        // Safety
        String lastSafetyRejection = runtimeBlackboard.lastSafetyRejection();
        boolean throttled = "THROTTLED".equals(lastFailureCode);

        // Inventory
        int freeSlots = 0;
        try {
            var inv = companion.getInventoryController();
            if (inv != null) freeSlots = inv.estimatedFreeCapacity();
        } catch (Exception ignored) {}
        int reservedSlots = runtimeBlackboard.reservedSlots();

        // Performance
        float tickMs = lastTickDurationNanos / 1_000_000f;
        float avgMs = tickDurationCount > 0 ? (tickDurationSum / (float) tickDurationCount) / 1_000_000f : 0f;

        return new HudData(
            currentSkill, skillSubstate, skillProgress, skillElapsedTicks, skillTimeoutTicks,
            laneOccupancy,
            destination, pathDistance, stuckTicks, stuckPhase,
            plannerLatencyMs, plannerInFlight, lastFailureCode, lastReplanReason,
            lastSafetyRejection, throttled,
            freeSlots, reservedSlots,
            tickMs, avgMs
        );
    }

    // ── Performance tracking ────────────────────────────────────────────────

    private void recordTickDuration(long tickStartNanos) {
        lastTickDurationNanos = System.nanoTime() - tickStartNanos;
        tickDurationSum += lastTickDurationNanos;
        tickDurationCount++;
        if (tickDurationCount > AVG_WINDOW) {
            tickDurationSum = lastTickDurationNanos * (AVG_WINDOW / 2);
            tickDurationCount = AVG_WINDOW / 2;
        }
        safetySystem.recordTickDuration(lastTickDurationNanos);
    }

    // ── Context building ────────────────────────────────────────────────────

    private SkillContext buildFastPathContext(
            CompanionEntity companion,
            ServerPlayerEntity player,
            CommandIntentRouter.ImmediateRoute fast) {

        return new SkillContext(
            -1L,
            runtimeBlackboard.nextCommandSeq(),
            SkillSource.PLAYER_FAST_PATH,
            fast.priority().rank(),
            fast.args(),
            player.getUuid(),
            null,
            null,
            null,
            null,
            0,
            null,
            Map.of("skillName", fast.skillName())
        );
    }

    // ── Component accessors (for other systems) ─────────────────────────────

    public CompanionSafetySystem safetySystem() { return safetySystem; }
    public CompanionLifecycleManager lifecycleManager() { return lifecycleManager; }
    public RuntimeBlackboard runtimeBlackboard() { return runtimeBlackboard; }
    public ObserverHub observerHub() { return observerHub; }
    public ControlArbiter controlArbiter() { return controlArbiter; }
    public SkillExecutorV2 skillExecutor() { return skillExecutor; }
    public CommandIntentRouter commandRouter() { return commandRouter; }
    public TaskPlanner taskPlanner() { return taskPlanner; }
    public LocalBehaviorTree localBehaviorTree() { return localBehaviorTree; }
    public DialogueGeneratorV2 dialogueGenerator() { return dialogueGenerator; }
    public SkillRegistry skillRegistry() { return skillRegistry; }
    public SafetyPostCheck safetyPostCheck() { return safetyPostCheck; }
}
