package dev.aicompanion.mod.ai;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.diagnostic.FeelScoreCalculator;
import dev.aicompanion.mod.diagnostic.QuickGate;
import dev.aicompanion.mod.diagnostic.RuntimeStats;
import dev.aicompanion.mod.diagnostic.SessionRecorder;
import dev.aicompanion.mod.diagnostic.SmokeGate;
import dev.aicompanion.mod.diagnostic.StartupSelfCheck;
import dev.aicompanion.mod.diagnostic.TruthChecker;
import dev.aicompanion.mod.dialogue.DialogueGeneratorV2;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.runtime.MemoryFacade;
import net.minecraft.nbt.NbtCompound;
import dev.aicompanion.mod.entity.CompanionLifecycleManager;
import dev.aicompanion.mod.worldmodel.ManipulationEngine;
import dev.aicompanion.mod.network.CompanionHudPayload;
import dev.aicompanion.mod.observation.ObserverHub;
import dev.aicompanion.mod.skill.CommandIntentRouter;
import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.DefaultSkillRegistry;
import dev.aicompanion.mod.skill.intent.AutonomyLoop;
import dev.aicompanion.mod.skill.intent.Intent;
import dev.aicompanion.mod.skill.intent.IntentType;
import dev.aicompanion.mod.skill.intent.source.AutonomousIntentSource;
import dev.aicompanion.mod.skill.intent.source.CommitmentIntentSource;
import dev.aicompanion.mod.skill.intent.source.IntentSourceContext;
import dev.aicompanion.mod.skill.intent.source.PlayerIntentSource;
import dev.aicompanion.mod.skill.intent.source.ReactiveIntentSource;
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
    private volatile NbtCompound pendingFacadeNbt; // deferred NBT to apply when facade is first created
    private final AutonomyLoop autonomyLoop;
    private final dev.aicompanion.mod.diagnostic.LatencyTracer latencyTracer;

    // ── Diagnostic systems ──────────────────────────────────────────────────

    private final RuntimeStats runtimeStats;
    private final FeelScoreCalculator feelScoreCalculator;
    private final TruthChecker truthChecker;
    private final SessionRecorder sessionRecorder;

    // ── Self-check and data init (run once globally) ──────────────────────

    private static volatile boolean selfCheckDone = false;
    private static volatile boolean dataSystemsInitialized = false;

    /**
     * Resets static initialization flags so they run again on world reload.
     * Call from ServerLifecycleEvents.SERVER_STOPPING.
     */
    public static void resetStaticState() {
        selfCheckDone = false;
        dataSystemsInitialized = false;
    }

    private static final Gson RECORDER_GSON = new Gson();

    // ── HUD cadence ─────────────────────────────────────────────────────────

    private static final int HUD_SEND_INTERVAL = 10;
    private long nextHudSendTick = 20L; // stagger: delay first HUD send by 1 second

    // ── FeelScore periodic logging (every 6000 ticks = ~5 minutes) ─────────

    private static final int FEEL_SCORE_INTERVAL = 6000;
    private long nextFeelScoreTick = FEEL_SCORE_INTERVAL + 40;

    // ── SessionRecorder flush (every 12000 ticks = ~10 minutes) ─────────

    private static final int RECORDER_FLUSH_INTERVAL = 12000;
    private long nextRecorderFlushTick = RECORDER_FLUSH_INTERVAL + 60;

    // ── LongTermGoalManager tick (every 2400 ticks = ~2 minutes) ─────────

    private static final int GOAL_MANAGER_INTERVAL = 2400;
    private long nextGoalManagerTick = GOAL_MANAGER_INTERVAL + 80;

    // ── LearningSystemManager tick (every 600 ticks = ~30 seconds) ───────

    private static final int LEARNING_SYSTEM_INTERVAL = 600;
    private long nextLearningSystemTick = LEARNING_SYSTEM_INTERVAL + 100;

    // ── PlayerHabitAnalyzer tick (every 2400 ticks = ~2 minutes) ─────────

    private static final int HABIT_ANALYZER_INTERVAL = 2400;
    private long nextHabitAnalyzerTick = HABIT_ANALYZER_INTERVAL + 120;

    // ── Reflection summarizer (every 6000 ticks = ~5 minutes) ─────────────

    private static final int REFLECTION_INTERVAL = 6000;
    private long nextReflectionTick = REFLECTION_INTERVAL + 140;

    // ── Capability refresh (every 200 ticks = ~10 seconds) ─────────────────

    private static final int CAPABILITY_REFRESH_INTERVAL = 200;
    private long nextCapabilityRefreshTick = CAPABILITY_REFRESH_INTERVAL + 160;

    // ── Smoke Gate (every 6000 ticks = ~5 minutes) ─────────────────────────

    private static final int SMOKE_GATE_INTERVAL = 6000;
    private long nextSmokeGateTick = SMOKE_GATE_INTERVAL + 180;

    // ── Autonomy Gate (every 2400 ticks = ~2 minutes) ────────────────────

    private static final int AUTONOMY_GATE_INTERVAL = 2400;
    private long nextAutonomyGateTick = AUTONOMY_GATE_INTERVAL + 200;

    // ── Autonomy speech dedup (같은 key 반복 방지, 600틱=30초 cooldown) ────
    private static final int AUTONOMY_SPEECH_COOLDOWN_TICKS = 600;
    private String lastAutonomySpeechKey = "";
    private long lastAutonomySpeechTick = -999_999;

    // ── Player death detection ─────────────────────────────────────────────
    private boolean ownerWasAlive = true;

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
        this.skillExecutor.setSessionRecorder(this.sessionRecorder);
        this.commandRouter = new CommandIntentRouter(skillRegistry);
        this.dialogueGenerator = new DialogueGeneratorV2();
        this.dialogueGenerator.setDiagnostics(this.truthChecker, this.runtimeStats);
        this.latencyTracer = new dev.aicompanion.mod.diagnostic.LatencyTracer();
        this.truthChecker.setLatencyTracer(this.latencyTracer);
        this.skillExecutor.setLatencyTracer(this.latencyTracer);
        this.taskPlanner = new TaskPlanner(skillRegistry, runtimeBlackboard, new ReplanPolicy());
        this.taskPlanner.setDialogueGenerator(this.dialogueGenerator);
        this.taskPlanner.setCapabilityCompiler(this.capabilityCompiler);
        this.taskPlanner.setLatencyTracer(this.latencyTracer);
        this.skillExecutor.setDialogueGenerator(this.dialogueGenerator);
        this.skillExecutor.setReplanCallback(
            (companion, execution, reason) -> taskPlanner.submitReplan(companion, execution, reason)
        );
        this.localBehaviorTree = new LocalBehaviorTree();
        this.manipulationEngine = new ManipulationEngine();

        // AutonomyLoop: 자율판단 루프 초기화 + 4개 IntentSource 등록
        this.autonomyLoop = new AutonomyLoop();
        this.autonomyLoop.registerSource(new PlayerIntentSource());
        this.autonomyLoop.registerSource(new ReactiveIntentSource());
        this.autonomyLoop.registerSource(new CommitmentIntentSource());
        this.autonomyLoop.registerSource(new AutonomousIntentSource());
        // Wire Critic dependencies (MemoryFacade is lazy-init, wired later on first tick)
        this.autonomyLoop.critic().setTruthChecker(this.truthChecker);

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

        // Lazy-init MemoryFacade once MemorySystem is available (double-checked locking)
        if (this.memoryFacade == null) {
            synchronized (this) {
                if (this.memoryFacade == null) {
                    try {
                        var mem = companion.getMemorySystem();
                        if (mem != null) {
                            this.memoryFacade = new MemoryFacade(mem);
                            // Apply deferred NBT if it was loaded before facade init
                            if (this.pendingFacadeNbt != null) {
                                this.memoryFacade.readNbt(this.pendingFacadeNbt);
                                this.pendingFacadeNbt = null;
                            }
                            // Wire MemoryFacade into Critic now that it's available
                            this.autonomyLoop.critic().setMemoryFacade(this.memoryFacade);
                        }
                    } catch (Exception e) {
                        AiCompanionMod.LOGGER.debug("CompanionBrainV2: MemoryFacade init deferred", e);
                    }
                }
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

        // Phase 2c: Player death detection
        // If owner was alive last tick but is now dead or gone, react
        try {
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            boolean ownerAliveNow = owner != null && owner.isAlive();
            if (ownerWasAlive && !ownerAliveNow && owner != null) {
                // Owner just died — cancel all skills, stop, mourn
                AiCompanionMod.LOGGER.info("[BrainV2] Owner death detected — cancelling skills, mourning");
                skillExecutor.cancelAll(companion, FailureCode.CANCELLED, "owner_death");
                taskPlanner.cancelPending();
                companion.getNavigation().stop();
                runtimeBlackboard.suppressBehaviorTree(worldTick + 200); // suppress idle for 10 seconds
                dialogueGenerator.enqueueAck("owner.death", companion);
                // Record memory
                try {
                    companion.getMemorySystem().record(
                        MemoryEventType.OBSERVATION,
                        "owner_died",
                        3,
                        worldTick,
                        owner.getBlockPos()
                    );
                } catch (Exception ignored) {}
            }
            ownerWasAlive = ownerAliveNow;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("CompanionBrainV2: Player death check failed", e);
        }

        // Phase 3: Observers (budgeted, ~1.2ms soft budget)
        observerHub.tickBudgeted(companion, worldTick, 1200);

        // Phase 4: Active skill executions — ONLY the executor ticks skills
        safetyPostCheck.beginFrame();
        skillExecutor.tickAll(companion);

        // Phase 5: Planner completion check
        taskPlanner.pollCompleted(companion, skillExecutor);

        // Phase 5b: Day/night and hunger reaction controllers
        // AutonomyLoop 활성 시 건너뜀 — ReactiveIntentSource가 이 역할을 대체
        if (!autonomyLoop.isEnabled()) {
            dayNightController.tick(companion);
            hungerController.tick(companion);
        }

        // Phase 5c: AutonomyLoop — 자율판단 루프 (cadence 기반, non-blocking)
        try {
            var owner = companion.getOwnerPlayer();
            boolean playerNearby = owner != null && companion.squaredDistanceTo(owner) < 2500; // 50 blocks
            double playerDist = owner != null ? companion.distanceTo(owner) : 999;
            boolean isDaytime = companion.getWorld().isDay();
            boolean hasHostiles = hot.nearbyHostileCount() > 0;
            int hostileCount = hot.nearbyHostileCount();

            SharedTruth truth = SharedTruth.capture(companion);
            IntentSourceContext autonomyContext = new IntentSourceContext(
                    hot,
                    truth,
                    autonomyLoop.arena().activeIntents(),
                    worldTick,
                    playerNearby, playerDist, isDaytime,
                    companion.getHealth(), companion.getMaxHealth(),
                    hot.hunger(),
                    hot.freeSlots(),
                    hasHostiles, hostileCount,
                    hot.biome(), hot.dimension(),
                    memoryFacade
            );
            Intent selectedIntent = autonomyLoop.tickIfDue(autonomyContext, truth, worldTick);

            // Wire selected intent to SkillExecutorV2 — skip PLAYER_COMMAND (handled in handlePlayerInput)
            // Also skip if any autonomy skill is already running (prevents dispatch spam)
            // Use SkillSource.AUTONOMY for reliable source check instead of fragile metadata key presence
            boolean hasActiveAutonomySkill = skillExecutor.activeExecutions().values().stream()
                    .anyMatch(exec -> exec.context() != null
                            && exec.context().source() == SkillSource.AUTONOMY);
            if (selectedIntent != null
                    && selectedIntent.skillName() != null
                    && selectedIntent.type() != IntentType.PLAYER_COMMAND
                    && !skillExecutor.hasPlayerOwnedTask()
                    && !hasActiveAutonomySkill) {

                // Intent.args()를 JsonObject로 변환 (예: "x=123,y=64,z=-200" → {"x":123,"y":64,"z":-200})
                com.google.gson.JsonObject skillArgs = new com.google.gson.JsonObject();
                if (selectedIntent.args() != null && !selectedIntent.args().isBlank()) {
                    try {
                        // "key=value,key=value" 형식 파싱
                        for (String pair : selectedIntent.args().split(",")) {
                            String[] kv = pair.trim().split("=", 2);
                            if (kv.length == 2) {
                                try {
                                    skillArgs.addProperty(kv[0].trim(), Integer.parseInt(kv[1].trim()));
                                } catch (NumberFormatException e) {
                                    skillArgs.addProperty(kv[0].trim(), kv[1].trim());
                                }
                            }
                        }
                    } catch (Exception e) {
                        AiCompanionMod.LOGGER.debug("Intent args parse failed: {}", selectedIntent.args());
                    }
                }
                Skill autonomySkill = skillRegistry.create(selectedIntent.skillName(), skillArgs);
                if (autonomySkill != null) {
                    SkillContext autonomyCtx = new SkillContext(
                            -1L, 0L, SkillSource.AUTONOMY, selectedIntent.priority().ordinal(),
                            skillArgs,
                            null, null, null, null,
                            null, 0,
                            null, Map.of("intentId", selectedIntent.id().toString(),
                                         "intentType", selectedIntent.type().name())
                    );
                    SkillExecutorV2.StartDecision decision = skillExecutor.enqueueOrStart(
                            companion, autonomySkill, autonomyCtx, selectedIntent.priority());

                    AiCompanionMod.LOGGER.info("[TRACE] autonomy_dispatch intent={} skill={} priority={} started={}",
                            selectedIntent.description(), selectedIntent.skillName(),
                            selectedIntent.priority(), decision.started());

                    // Feed intent info to LatencyTracer
                    latencyTracer.beginTrace("autonomy:" + selectedIntent.skillName(), worldTick);
                    latencyTracer.recordIntentInfo(
                            selectedIntent.type().name(),
                            autonomyLoop.arena().activeIntents().size(),
                            selectedIntent.skillName(),
                            selectedIntent.generationReason() != null ? selectedIntent.generationReason() : "autonomy"
                    );
                    if (decision.started()) {
                        latencyTracer.recordExecuteSubmit();
                        latencyTracer.recordFirstActionStart();
                        // Enqueue autonomy speech (한국어 자연 설명) — 같은 key 반복 방지
                        String speechKey = "autonomy." + selectedIntent.skillName();
                        boolean speechOnCooldown = speechKey.equals(lastAutonomySpeechKey)
                                && (worldTick - lastAutonomySpeechTick) < AUTONOMY_SPEECH_COOLDOWN_TICKS;
                        if (!speechOnCooldown) {
                            dialogueGenerator.enqueueAck(speechKey, companion);
                            lastAutonomySpeechKey = speechKey;
                            lastAutonomySpeechTick = worldTick;
                        }
                    }
                    latencyTracer.endTrace();
                } else {
                    AiCompanionMod.LOGGER.debug("[TRACE] autonomy_dispatch_skip: unknown skill={}", selectedIntent.skillName());
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("CompanionBrainV2: AutonomyLoop tick failed", e);
        }

        // Phase 6: Local behavior tree (idle/reactive)
        // AutonomyLoop 활성 시 건너뜀 — AutonomousIntentSource가 유휴 행동을 대체
        if (!autonomyLoop.isEnabled()) {
            localBehaviorTree.tickIfDue(companion, hot, runtimeBlackboard, observerHub, skillExecutor);
        }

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
            // MemoryFacade confidence decay (POI/failure confidence 시간 경과 감소)
            try {
                if (memoryFacade != null) {
                    memoryFacade.decayAllConfidence(worldTick);
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CompanionBrainV2: MemoryFacade confidence decay failed", e);
            }
        }

        // Phase 10c: LongTermGoalManager tick (every 2400 ticks = ~2 minutes)
        // GUARD: AutonomyLoop의 GoalDeliberator가 활성이면 이중 판단 방지를 위해 건너뜀
        if (worldTick >= nextGoalManagerTick) {
            nextGoalManagerTick = worldTick + GOAL_MANAGER_INTERVAL;
            boolean autonomyGoalActive = autonomyLoop.isEnabled()
                    && autonomyLoop.deliberator().isEnabled();
            if (autonomyGoalActive) {
                AiCompanionMod.LOGGER.debug(
                        "CompanionBrainV2: LongTermGoalManager tick skipped — GoalDeliberator active (이중 판단 방지)");
            } else {
                try {
                    var goalManager = companion.getLongTermGoalManager();
                    if (goalManager != null) {
                        goalManager.tick(companion);
                    }
                } catch (Exception e) {
                    AiCompanionMod.LOGGER.debug("CompanionBrainV2: LongTermGoalManager tick failed", e);
                }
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

        // Phase 10g: Capability graph refresh + blackboard cleanup (every 200 ticks)
        if (worldTick >= nextCapabilityRefreshTick) {
            nextCapabilityRefreshTick = worldTick + CAPABILITY_REFRESH_INTERVAL;
            try {
                capabilityCompiler.refresh(companion, worldTick);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CompanionBrainV2: CapabilityCompiler refresh failed", e);
            }
            // Clean stale blackboard entries to prevent unbounded growth
            try {
                runtimeBlackboard.cleanStaleEntries(worldTick);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CompanionBrainV2: RuntimeBlackboard cleanup failed", e);
            }
        }

        // Phase 10: FeelScore periodic logging
        if (worldTick >= nextFeelScoreTick) {
            nextFeelScoreTick = worldTick + FEEL_SCORE_INTERVAL;
            try {
                FeelScoreCalculator.FeelScore score = feelScoreCalculator.calculate(runtimeStats);
                feelScoreCalculator.logScore(score);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[FEEL-SCORE] Calculation failed", e);
            }
        }

        // Phase 10h: Smoke Gate periodic check (every 6000 ticks = ~5 minutes)
        if (worldTick >= nextSmokeGateTick) {
            nextSmokeGateTick = worldTick + SMOKE_GATE_INTERVAL;
            try {
                SmokeGate.SmokeResult smokeResult = SmokeGate.evaluate(latencyTracer.recentTraces());
                AiCompanionMod.LOGGER.info("[GATE] {}", smokeResult.summary());
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[GATE] SmokeGate evaluation failed", e);
            }
        }

        // Phase 10i: Autonomy Gate periodic check (every 2400 ticks = ~2 minutes)
        if (worldTick >= nextAutonomyGateTick) {
            nextAutonomyGateTick = worldTick + AUTONOMY_GATE_INTERVAL;
            try {
                boolean arenaEnabled = autonomyLoop.arena().isEnabled();
                int activeIntentCount = autonomyLoop.arena().activeCount();
                int sourceCount = autonomyLoop.arena().sourceCount();
                boolean criticEnabled = autonomyLoop.critic().isEnabled();
                boolean deliberatorEnabled = autonomyLoop.deliberator().isEnabled();
                QuickGate.GateResult autonomyResult = QuickGate.evaluateAutonomy(
                        arenaEnabled, activeIntentCount, sourceCount,
                        criticEnabled, deliberatorEnabled);
                AiCompanionMod.LOGGER.info("[GATE] AUTONOMY: {}", autonomyResult.summary());
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[GATE] AutonomyGate evaluation failed", e);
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

        // LatencyTracer: trace 시작
        latencyTracer.beginTrace(message, companion.getWorld().getTime());

        CommandIntentRouter.RouteDecision route = commandRouter.tryRoute(message, companion);

        // [TRACE] Route result logging + LatencyTracer 기록
        switch (route) {
            case CommandIntentRouter.ImmediateRoute fast2 -> {
                latencyTracer.recordRouteResult("fast", System.nanoTime());
                AiCompanionMod.LOGGER.info("[TRACE] input=\"{}\" route=FAST_PATH skill={}", message, fast2.skillName());
            }
            case CommandIntentRouter.RejectRoute reject2 -> {
                latencyTracer.recordRouteResult("reject", System.nanoTime());
                AiCompanionMod.LOGGER.info("[TRACE] input=\"{}\" route=REJECT reason={}", message, reject2.reasonKey());
            }
            case CommandIntentRouter.FallbackRoute ignored2 -> {
                latencyTracer.recordRouteResult("normal", System.nanoTime());
                AiCompanionMod.LOGGER.info("[TRACE] input=\"{}\" route=PLANNER", message);
            }
        }

        // Notify AutonomyLoop: player command arrived → suspend autonomous intents
        try {
            long worldTime = companion.getWorld().getTime();
            Intent playerIntent = switch (route) {
                case CommandIntentRouter.ImmediateRoute fast2 ->
                    PlayerIntentSource.fromImmediateRoute(fast2.skillName(), fast2.args() != null ? fast2.args().toString() : null, message, worldTime);
                case CommandIntentRouter.FallbackRoute ignored ->
                    PlayerIntentSource.fromFallbackRoute(message, worldTime);
                case CommandIntentRouter.RejectRoute ignored ->
                    PlayerIntentSource.speechOnly(message, worldTime);
            };
            autonomyLoop.onPlayerCommand(playerIntent);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("CompanionBrainV2: AutonomyLoop player notify failed", e);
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
                    latencyTracer.recordExecuteSubmit();
                    latencyTracer.recordFirstActionStart();
                    latencyTracer.recordFirstSpeechVisible("template");
                    latencyTracer.recordCompletion(true, null);
                    latencyTracer.endTrace();
                    dialogueGenerator.enqueueAck(fast.speechKey(), companion);
                    recordReplayEntry(companion, message, "FAST_PATH", fast.skillName(),
                        null, List.of(fast.skillName()), fast.speechKey(), "TEMPLATE", "DISPATCHED", "");
                    // Invalidate capability cache for equipment-changing skills
                    if (isEquipmentChangingSkill(fast.skillName())) {
                        capabilityCompiler.invalidateCache();
                    }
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
                // Handle dismiss: cancel everything and schedule removal
                if ("dismiss.companion".equals(reject.reasonKey())) {
                    skillExecutor.cancelAll(companion, FailureCode.CANCELLED, "player_dismiss");
                    taskPlanner.cancelPending();
                    runtimeBlackboard.suppressBehaviorTree(companion.getWorld().getTime() + 200);
                    // Drop all inventory items at companion's feet
                    dropAllCompanionItems(companion);
                    // Schedule entity removal after 40 ticks (2 seconds) to allow speech/animation
                    companion.scheduleDismiss(40);
                    AiCompanionMod.LOGGER.info("[CompanionBrainV2] Companion {} dismissed by player",
                        companion.getDisplayName().getString());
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

        // Quick Gate: evaluate after every handlePlayerInput completion
        try {
            QuickGate.GateResult quickResult = QuickGate.evaluate(latencyTracer);
            AiCompanionMod.LOGGER.info("[GATE] POST_INPUT: {}", quickResult.summary());
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[GATE] QuickGate post-input evaluation failed", e);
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
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[BrainV2] HUD owner lookup failed", e);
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
        } catch (Exception e) { AiCompanionMod.LOGGER.debug("[BrainV2] HUD inventory check failed", e); }
        int reservedSlots = runtimeBlackboard.reservedSlots();

        // Performance
        float tickMs = lastTickDurationNanos / 1_000_000f;
        float avgMs = tickDurationCount > 0 ? (tickDurationSum / (float) tickDurationCount) / 1_000_000f : 0f;

        // Autonomy HUD data
        String aGoal = "";
        String aSource = "";
        int aActiveIntents = 0;
        String aCriticStatus = "";
        float aLoopDurationMs = 0f;
        try {
            var dGoal = autonomyLoop.deliberator().currentGoal();
            if (dGoal != null) {
                aGoal = dGoal.description();
                aSource = dGoal.type().name();
            }
            aActiveIntents = autonomyLoop.arena().activeCount();
            aCriticStatus = autonomyLoop.critic().statusSummary();
        } catch (Exception e) { AiCompanionMod.LOGGER.debug("[BrainV2] HUD autonomy data failed", e); }

        return new HudData(
            currentSkill, skillSubstate, skillProgress, skillElapsedTicks, skillTimeoutTicks,
            laneOccupancy,
            destination, pathDistance, stuckTicks, stuckPhase,
            plannerLatencyMs, plannerInFlight, lastFailureCode, lastReplanReason,
            lastSafetyRejection, throttled,
            freeSlots, reservedSlots,
            tickMs, avgMs,
            aGoal, aSource, aActiveIntents, aCriticStatus, aLoopDurationMs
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
            } catch (Exception e) { AiCompanionMod.LOGGER.debug("[BrainV2] replay HotState capture failed", e); }

            String truthJson = "";
            try {
                SharedTruth truth = SharedTruth.capture(companion);
                truthJson = RECORDER_GSON.toJson(truth);
            } catch (Exception e) { AiCompanionMod.LOGGER.debug("[BrainV2] replay SharedTruth capture failed", e); }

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
            AiCompanionMod.LOGGER.debug("[SESSION-RECORDER] Failed to record entry", e);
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

    private static boolean isEquipmentChangingSkill(String skillName) {
        return "equip_best_weapon".equals(skillName) || "repair".equals(skillName) || "enchant".equals(skillName);
    }

    /** Drops all items from the companion's inventory at its feet. */
    private void dropAllCompanionItems(CompanionEntity companion) {
        try {
            var inv = companion.getCompanionInventory();
            if (inv == null) return;
            if (!(companion.getWorld() instanceof net.minecraft.server.world.ServerWorld serverWorld)) return;
            for (int i = 0; i < inv.size(); i++) {
                net.minecraft.item.ItemStack stack = inv.getStack(i);
                if (stack != null && !stack.isEmpty()) {
                    companion.dropStack(serverWorld, stack.copy());
                    inv.setStack(i, net.minecraft.item.ItemStack.EMPTY);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("[CompanionBrainV2] Failed to drop companion items on dismiss", e);
        }
    }

    public ManipulationEngine manipulationEngine() { return manipulationEngine; }
    public MemoryFacade memoryFacade() { return memoryFacade; }
    /**
     * Store NBT to apply when the MemoryFacade is first initialized (deferred load).
     * If the facade already exists, apply immediately.
     */
    public void loadFacadeNbt(NbtCompound nbt) {
        if (this.memoryFacade != null) {
            this.memoryFacade.readNbt(nbt);
        } else {
            this.pendingFacadeNbt = nbt;
        }
    }
    public AutonomyLoop autonomyLoop() { return autonomyLoop; }
}
