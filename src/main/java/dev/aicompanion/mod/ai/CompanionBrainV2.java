package dev.aicompanion.mod.ai;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.diagnostic.FeelScoreCalculator;
import dev.aicompanion.mod.diagnostic.RuntimeStats;
import dev.aicompanion.mod.diagnostic.SessionRecorder;
import dev.aicompanion.mod.diagnostic.StartupSelfCheck;
import dev.aicompanion.mod.diagnostic.TruthChecker;
import dev.aicompanion.mod.dialogue.DialogueGeneratorV2;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.runtime.MemoryFacade;
import dev.aicompanion.mod.entity.CompanionLifecycleManager;
import dev.aicompanion.mod.worldmodel.ManipulationEngine;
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
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.SkillSource;
import dev.aicompanion.mod.skill.SharedTruth;
import dev.aicompanion.mod.skill.TaskPlanner;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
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
    private final DayNightReactionController dayNightController;
    private final HungerReactionController hungerController;
    private final dev.aicompanion.mod.capability.CapabilityCompiler capabilityCompiler;
    private final ManipulationEngine manipulationEngine;
    private volatile MemoryFacade memoryFacade; // lazy-init: needs companion's MemorySystem

    // ── Diagnostic systems ──────────────────────────────────────────────────

    private final RuntimeStats runtimeStats;
    private final FeelScoreCalculator feelScoreCalculator;
    private final TruthChecker truthChecker;
    private final SessionRecorder sessionRecorder;

    // ── Self-check and data init (run once globally) ──────────────────────

    private static volatile boolean selfCheckDone = false;
    private static volatile boolean dataSystemsInitialized = false;

    private static final Gson RECORDER_GSON = new Gson();

    // ── HUD cadence ─────────────────────────────────────────────────────────

    private static final int HUD_SEND_INTERVAL = 5;
    private long nextHudSendTick = 0L;

    // ── FeelScore periodic logging (every 6000 ticks = ~5 minutes) ─────────

    private static final int FEEL_SCORE_INTERVAL = 6000;
    private long nextFeelScoreTick = FEEL_SCORE_INTERVAL;

    // ── SessionRecorder flush (every 12000 ticks = ~10 minutes) ─────────

    private static final int RECORDER_FLUSH_INTERVAL = 12000;
    private long nextRecorderFlushTick = RECORDER_FLUSH_INTERVAL;

    // ── LongTermGoalManager tick (every 2400 ticks = ~2 minutes) ─────────

    private static final int GOAL_MANAGER_INTERVAL = 2400;
    private long nextGoalManagerTick = GOAL_MANAGER_INTERVAL;

    // ── LearningSystemManager tick (every 600 ticks = ~30 seconds) ───────

    private static final int LEARNING_SYSTEM_INTERVAL = 600;
    private long nextLearningSystemTick = LEARNING_SYSTEM_INTERVAL;

    // ── PlayerHabitAnalyzer tick (every 2400 ticks = ~2 minutes) ─────────

    private static final int HABIT_ANALYZER_INTERVAL = 2400;
    private long nextHabitAnalyzerTick = HABIT_ANALYZER_INTERVAL;

    // ── Reflection summarizer (every 6000 ticks = ~5 minutes) ─────────────

    private static final int REFLECTION_INTERVAL = 6000;
    private long nextReflectionTick = REFLECTION_INTERVAL;

    // ── Capability refresh (every 200 ticks = ~10 seconds) ─────────────────

    private static final int CAPABILITY_REFRESH_INTERVAL = 200;
    private long nextCapabilityRefreshTick = CAPABILITY_REFRESH_INTERVAL;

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
        this.dayNightController = new DayNightReactionController();
        this.hungerController = new HungerReactionController();

        this.runtimeStats = new RuntimeStats();
        this.feelScoreCalculator = new FeelScoreCalculator();
        this.truthChecker = new TruthChecker();
        this.sessionRecorder = new SessionRecorder();

        this.skillRegistry = new DefaultSkillRegistry();
        this.capabilityCompiler = new dev.aicompanion.mod.capability.CapabilityCompiler(
            (DefaultSkillRegistry) this.skillRegistry
        );
        this.skillExecutor = new SkillExecutorV2(
            controlArbiter, new ReplanPolicy(), runtimeBlackboard, skillRegistry
        );
        this.skillExecutor.setRuntimeStats(this.runtimeStats);
        this.skillExecutor.setSafetyPostCheck(this.safetyPostCheck);
        this.commandRouter = new CommandIntentRouter(skillRegistry);
        this.dialogueGenerator = new DialogueGeneratorV2();
        this.dialogueGenerator.setDiagnostics(this.truthChecker, this.runtimeStats);
        this.taskPlanner = new TaskPlanner(skillRegistry, runtimeBlackboard, new ReplanPolicy());
        this.taskPlanner.setDialogueGenerator(this.dialogueGenerator);
        this.taskPlanner.setCapabilityCompiler(this.capabilityCompiler);
        this.skillExecutor.setDialogueGenerator(this.dialogueGenerator);
        this.skillExecutor.setReplanCallback(
            (companion, execution, reason) -> taskPlanner.submitReplan(companion, execution, reason)
        );
        this.localBehaviorTree = new LocalBehaviorTree();
        this.manipulationEngine = new ManipulationEngine();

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

        // One-time data system initialization (needs server to be available)
        if (!dataSystemsInitialized && companion.getServer() != null) {
            dataSystemsInitialized = true;
            try {
                var serverRecipeManager = companion.getServer().getRecipeManager();
                dev.aicompanion.mod.data.RecipeGraphBuilder.build(serverRecipeManager);
                dev.aicompanion.mod.data.TranslationAliasBuilder.build();
                dev.aicompanion.mod.capability.ItemAffordanceIndex.build();
                dev.aicompanion.mod.capability.EntityInteractionIndex.build();
            } catch (Exception e) {
                AiCompanionMod.LOGGER.warn("[BrainV2] Data systems init failed: {}", e.getMessage());
            }
        }

        // Lazy-init MemoryFacade once MemorySystem is available
        if (this.memoryFacade == null) {
            try {
                var mem = companion.getMemorySystem();
                if (mem != null) {
                    this.memoryFacade = new MemoryFacade(mem);
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CompanionBrainV2: MemoryFacade init deferred", e);
            }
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

        // Phase 2b: Update day behavior mode from world time
        runtimeBlackboard.updateDayBehaviorMode(hot.dayPhase());

        // Phase 3: Observers (budgeted, ~1.2ms soft budget)
        observerHub.tickBudgeted(companion, worldTick, 1200);

        // Phase 4: Active skill executions — ONLY the executor ticks skills
        safetyPostCheck.beginFrame();
        skillExecutor.tickAll(companion);

        // Phase 5: Planner completion check
        taskPlanner.pollCompleted(companion, skillExecutor);

        // Phase 5b: Day/night and hunger reaction controllers
        // These set work cycle summaries (time:dusk, time:dawn, status:companion_hungry)
        // which the ProactiveSpeech/IdleBanter nodes pick up for contextual commentary
        dayNightController.tick(companion);
        hungerController.tick(companion);

        // Phase 6: Local behavior tree (idle/reactive)
        localBehaviorTree.tickIfDue(companion, hot, runtimeBlackboard, observerHub, skillExecutor);

        // Phase 7: Dialogue / voice delivery
        dialogueGenerator.refreshTruth(companion);
        // Feed diagnostic state for truth-checking
        {
            SkillResult lastResult = null;
            var activeExecs = skillExecutor.activeExecutions();
            if (!activeExecs.isEmpty()) {
                lastResult = activeExecs.values().iterator().next().result();
            }
            dialogueGenerator.updateDiagnosticState(lastResult, controlArbiter.snapshotClaims());
        }
        dialogueGenerator.tickPendingSpeech(companion);

        // Phase 8: Lifecycle maintenance
        lifecycleManager.tickMaintenanceIfDue(companion);

        // Phase 9: HUD packet to owner (internal cadence, not raw modulo)
        sendHudIfDue(companion, worldTick);

        // Phase 10a: EmotionController tick (every 20 ticks)
        if (worldTick % 20 == 0) {
            try {
                var emotionCtrl = companion.getEmotionController();
                if (emotionCtrl != null) {
                    emotionCtrl.tick(worldTick);
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CompanionBrainV2: EmotionController tick failed", e);
            }
        }

        // Phase 10b: MemorySystem maintenance (every 1200 ticks = 60 seconds)
        if (worldTick % 1200 == 0) {
            try {
                var memory = companion.getMemorySystem();
                if (memory != null) {
                    memory.decayImportance(worldTick);
                    memory.tickMemoryIntelligence(companion, worldTick);
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CompanionBrainV2: MemorySystem maintenance failed", e);
            }
        }

        // Phase 10c: LongTermGoalManager tick (every 2400 ticks = ~2 minutes)
        if (worldTick >= nextGoalManagerTick) {
            nextGoalManagerTick = worldTick + GOAL_MANAGER_INTERVAL;
            try {
                var goalManager = companion.getLongTermGoalManager();
                if (goalManager != null) {
                    goalManager.tick(companion);
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CompanionBrainV2: LongTermGoalManager tick failed", e);
            }
        }

        // Phase 10d: LearningSystemManager tick (every 600 ticks = ~30 seconds)
        if (worldTick >= nextLearningSystemTick) {
            nextLearningSystemTick = worldTick + LEARNING_SYSTEM_INTERVAL;
            try {
                var learning = companion.getLearningSystemManager();
                if (learning != null) {
                    learning.tick(companion);
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CompanionBrainV2: LearningSystemManager tick failed", e);
            }
        }

        // Phase 10e: PlayerHabitAnalyzer tick (every 2400 ticks = ~2 minutes)
        if (worldTick >= nextHabitAnalyzerTick) {
            nextHabitAnalyzerTick = worldTick + HABIT_ANALYZER_INTERVAL;
            try {
                var habitAnalyzer = companion.getHabitAnalyzer();
                if (habitAnalyzer != null) {
                    var owner = companion.getOwnerPlayer();
                    if (owner != null) {
                        habitAnalyzer.tick(owner);
                    }
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CompanionBrainV2: PlayerHabitAnalyzer tick failed", e);
            }
        }

        // Phase 10f: Reflection summarizer (every 6000 ticks = ~5 minutes)
        if (worldTick >= nextReflectionTick) {
            nextReflectionTick = worldTick + REFLECTION_INTERVAL;
            try {
                if (memoryFacade != null) {
                    String reflection = memoryFacade.buildReflectionSummary(worldTick, REFLECTION_INTERVAL);
                    if (!reflection.isBlank()) {
                        memoryFacade.recordReflection(reflection, worldTick);
                        AiCompanionMod.LOGGER.info("[REFLECTION] {}", reflection);
                    }
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CompanionBrainV2: Reflection summarizer failed", e);
            }
        }

        // Phase 10g: Capability graph refresh (every 200 ticks)
        if (worldTick >= nextCapabilityRefreshTick) {
            nextCapabilityRefreshTick = worldTick + CAPABILITY_REFRESH_INTERVAL;
            try {
                capabilityCompiler.refresh(companion, worldTick);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CompanionBrainV2: CapabilityCompiler refresh failed", e);
            }
        }

        // Phase 10: FeelScore periodic logging
        if (worldTick >= nextFeelScoreTick) {
            nextFeelScoreTick = worldTick + FEEL_SCORE_INTERVAL;
            try {
                FeelScoreCalculator.FeelScore score = feelScoreCalculator.calculate(runtimeStats);
                feelScoreCalculator.logScore(score);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[FEEL-SCORE] Calculation failed: {}", e.getMessage());
            }
        }

        // Phase 11: SessionRecorder periodic flush
        if (worldTick >= nextRecorderFlushTick) {
            nextRecorderFlushTick = worldTick + RECORDER_FLUSH_INTERVAL;
            sessionRecorder.flush();
        }

        // Phase 12: Record tick duration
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
        runtimeStats.recordCommandStart(companion.getWorld().getTime());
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

        // Record interaction for relationship tracking
        try {
            var rel = companion.getRelationshipState();
            if (rel != null) rel.onCommandAccepted();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("CompanionBrainV2: RelationshipState update failed", e);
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
                    recordReplayEntry(companion, message, "FAST_PATH", fast.skillName(),
                        null, List.of(), fast.speechKey(), "TEMPLATE", "FAILED", "EXCEPTION");
                    return;
                }

                SkillContext ctx = buildFastPathContext(companion, player, fast);
                SkillExecutorV2.StartDecision decision = skillExecutor.enqueueOrStart(
                    companion, skill, ctx, fast.priority());

                if (decision.started()) {
                    dialogueGenerator.enqueueAck(fast.speechKey(), companion);
                    recordReplayEntry(companion, message, "FAST_PATH", fast.skillName(),
                        null, List.of(fast.skillName()), fast.speechKey(), "TEMPLATE", "DISPATCHED", "");
                } else {
                    runtimeBlackboard.recordFailure(
                        FailureCode.BUSY, "fast_path_blocked:" + fast.skillName());
                    dialogueGenerator.enqueueAck("busy.ack", companion);
                    recordReplayEntry(companion, message, "FAST_PATH", fast.skillName(),
                        null, List.of(), "busy.ack", "TEMPLATE", "FAILED", "BUSY");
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
                recordReplayEntry(companion, message, "REJECT", "",
                    null, List.of(), reject.reasonKey(), "TEMPLATE", "DISPATCHED", "");
            }

            case CommandIntentRouter.FallbackRoute ignored -> {
                taskPlanner.submit(companion, player.getUuid(), message, SkillSource.PLAYER_PLAN);
                // Planner entries are recorded when the plan completes (see below).
                // Record a placeholder at dispatch time.
                recordReplayEntry(companion, message, "PLANNER", "",
                    null, List.of(), "", "LLM_PLAN", "DISPATCHED", "");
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

    // ── Replay recording ─────────────────────────────────────────────────────

    private void recordReplayEntry(
            CompanionEntity companion,
            String inputText,
            String routeResult,
            String routeSkill,
            String plannerRawResponse,
            List<String> planSkills,
            String speechEmitted,
            String speechSource,
            String finalStatus,
            String failureCode) {
        try {
            String hotJson = "";
            try {
                HotState hot = HotState.capture(companion, runtimeBlackboard);
                hotJson = RECORDER_GSON.toJson(hot);
            } catch (Exception ignored) {}

            String truthJson = "";
            try {
                SharedTruth truth = SharedTruth.capture(companion);
                truthJson = RECORDER_GSON.toJson(truth);
            } catch (Exception ignored) {}

            String failureCategory = categorizeFailure(routeResult, failureCode);

            SessionRecorder.ReplayEntry entry = new SessionRecorder.ReplayEntry(
                System.currentTimeMillis(),
                inputText,
                routeResult,
                routeSkill != null ? routeSkill : "",
                plannerRawResponse,
                planSkills != null ? planSkills : List.of(),
                speechEmitted != null ? speechEmitted : "",
                speechSource != null ? speechSource : "",
                finalStatus != null ? finalStatus : "DISPATCHED",
                failureCode != null ? failureCode : "",
                failureCategory,
                hotJson,
                truthJson
            );
            sessionRecorder.record(entry);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[SESSION-RECORDER] Failed to record entry: {}", e.getMessage());
        }
    }

    private static String categorizeFailure(String routeResult, String failureCode) {
        if (failureCode == null || failureCode.isEmpty()) return "";
        if ("REJECT".equals(routeResult)) return "ROUTING";
        return switch (failureCode) {
            case "EXCEPTION" -> "CONTRACT";
            case "BUSY", "STALE_PLAN", "THROTTLED" -> "ROUTING";
            case "STUCK", "TIMEOUT", "NO_PATH", "NO_ITEM", "TARGET_GONE" -> "EXECUTION";
            default -> "EXECUTION";
        };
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
    public RuntimeStats runtimeStats() { return runtimeStats; }
    public FeelScoreCalculator feelScoreCalculator() { return feelScoreCalculator; }
    public TruthChecker truthChecker() { return truthChecker; }
    public SessionRecorder sessionRecorder() { return sessionRecorder; }
    public dev.aicompanion.mod.capability.CapabilityCompiler capabilityCompiler() { return capabilityCompiler; }
    public ManipulationEngine manipulationEngine() { return manipulationEngine; }
    public MemoryFacade memoryFacade() { return memoryFacade; }
}
