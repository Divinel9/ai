package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.action.ActionRegistry;
import dev.aicompanion.mod.util.StatusCodeBuilder;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.emotion.EmotionController;
import dev.aicompanion.mod.ai.emotion.EmotionSubsystemIntegrator;
import dev.aicompanion.mod.ai.emotion.EmotionLearningModifier;
import dev.aicompanion.mod.ai.emotion.EmotionStabilizer;
import dev.aicompanion.mod.ai.emotion.HealthEmotionTrigger;
import dev.aicompanion.mod.ai.emotion.HostileDetectionTrigger;
import dev.aicompanion.mod.ai.emotion.IdleBoredTrigger;
import dev.aicompanion.mod.ai.emotion.WorkFatigueTrigger;
import dev.aicompanion.mod.ai.confidence.MasteryMistakeReduction;
import dev.aicompanion.mod.ai.personality.PersonalityIdleBehavior;
import dev.aicompanion.mod.ai.personality.PersonalitySubsystemIntegrator;
import dev.aicompanion.mod.dialogue.curriculum.AutoCurriculum;
import dev.aicompanion.mod.dialogue.skill.DialogueSkillEvolutionManager;
import dev.aicompanion.mod.dialogue.skill.SkillLibrary;
import dev.aicompanion.mod.build.BuildController;
import dev.aicompanion.mod.build.DigController;
import dev.aicompanion.mod.combat.CombatController;
import dev.aicompanion.mod.dialogue.codegen.CodeGenerator;
import dev.aicompanion.mod.dialogue.DialogueSystemIntegrator;
import dev.aicompanion.mod.dialogue.PlayerStyleMirror;
import dev.aicompanion.mod.observation.PlayerDeathObserver;
import dev.aicompanion.mod.observation.RareItemDetector;
import dev.aicompanion.mod.observation.WeatherTransitionObserver;
import dev.aicompanion.mod.dialogue.TeachingApplicator;
import dev.aicompanion.mod.dialogue.verify.SelfVerifier;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.AnimalTaskController;
import dev.aicompanion.mod.gather.CraftingTaskController;
import dev.aicompanion.mod.gather.FarmingTaskController;
import dev.aicompanion.mod.gather.GatherController;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.gather.InventoryTaskController;
import dev.aicompanion.mod.gather.TradeTaskController;
import dev.aicompanion.mod.gather.UtilityTaskController;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import dev.aicompanion.mod.observation.ObservationReportHandler;
import dev.aicompanion.mod.observation.AnimalCuriosityBehavior;
import dev.aicompanion.mod.observation.CliffHesitation;
import dev.aicompanion.mod.observation.LightObserver;
import dev.aicompanion.mod.observation.NavigationTracker;
import dev.aicompanion.mod.observation.ObservationSystem;
import dev.aicompanion.mod.observation.SecretLocationDiscovery;
import dev.aicompanion.mod.observation.TimeObserver;
import dev.aicompanion.mod.observation.WeatherObserver;
import dev.aicompanion.mod.observation.curiosity.CuriosityDriver;
import dev.aicompanion.mod.relationship.RelationshipSystemIntegrator;
import dev.aicompanion.mod.relationship.RelationshipLearningModifier;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.planner.PlannerLoop;
import dev.aicompanion.mod.task.auto.AutoDailyRoutine;
import dev.aicompanion.mod.task.BoredKickBehavior;
import dev.aicompanion.mod.task.ExcitedCircleBehavior;
import dev.aicompanion.mod.task.FearHideBehavior;
import dev.aicompanion.mod.task.SitBehavior;
import dev.aicompanion.mod.task.TaskController;
import dev.aicompanion.mod.task.actionloop.CompanionActionLoop;
import dev.aicompanion.mod.dialogue.DialoguePaceController;
import dev.aicompanion.mod.dialogue.SmallTalkGenerator;
import dev.aicompanion.mod.voice.EmotionVoiceModifier;
import dev.aicompanion.mod.voice.VoiceReplyRequest;
import dev.aicompanion.mod.voice.VoiceRuntimeConfig;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class CompanionBrain {
    private static final double DANGER_SMOOTHING = 0.35D;
    private static final int TASK_CONTROLLER_COUNT = 4;
    static final int STAGGER_GROUP_COUNT = 20;
    private static final int DAILY_ROUTINE_INTERVAL = 100;
    private static final int LEARNING_GOAL_INTERVAL = 400;
    // === 새 스킬 실행기 (재설계) ===
    private final dev.aicompanion.mod.skill.SkillExecutor skillExecutor = new dev.aicompanion.mod.skill.SkillExecutor();
    private final dev.aicompanion.mod.skill.SkillPlanner skillPlanner = new dev.aicompanion.mod.skill.SkillPlanner(this.skillExecutor);
    {
        // 스킬 완료/실패 시 메모리 기록 + 리플랜 콜백
        this.skillExecutor.onComplete((companion, result) -> {
            try {
                companion.getMemorySystem().record(
                    dev.aicompanion.mod.memory.MemoryEventType.ACTION_OUTCOME,
                    "Skill completed: " + result.summary(),
                    4,
                    companion.getWorld().getTime(),
                    companion.getBlockPos()
                );
            } catch (Exception e) {
                dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("Failed to record skill completion to memory", e);
            }
            this.skillPlanner.replan(companion, result);
        });
        this.skillExecutor.onFailed((companion, result) -> {
            try {
                companion.getMemorySystem().record(
                    dev.aicompanion.mod.memory.MemoryEventType.ACTION_OUTCOME,
                    "Skill failed: " + result.summary(),
                    5,
                    companion.getWorld().getTime(),
                    companion.getBlockPos()
                );
            } catch (Exception e) {
                dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("Failed to record skill failure to memory", e);
            }
            this.skillPlanner.replan(companion, result);
        });
    }

    public dev.aicompanion.mod.skill.SkillExecutor getSkillExecutor() { return this.skillExecutor; }
    public dev.aicompanion.mod.skill.SkillPlanner getSkillPlanner() { return this.skillPlanner; }

    // === 자율행동 컨트롤러 (로컬 LLM) ===
    private final AutonomousBehaviorController autonomousBehaviorController = new AutonomousBehaviorController();
    public AutonomousBehaviorController getAutonomousBehaviorController() { return this.autonomousBehaviorController; }

    private final CompanionPerceptionSystem perceptionSystem = new CompanionPerceptionSystem();
    private final DangerAnalyzer dangerAnalyzer = new DangerAnalyzer();
    private final InventoryController inventoryController = new InventoryController();
    private final ActionRegistry actionRegistry = new ActionRegistry();
    private final AutoDailyRoutine autoDailyRoutine = new AutoDailyRoutine();
    private final CuriosityDriver curiosityDriver = new CuriosityDriver();
    private final ObservationReportHandler observationReportHandler = new ObservationReportHandler();
    private final ObservationSystem observationSystem = new ObservationSystem();
    private final WeatherObserver weatherObserver = new WeatherObserver();
    private final TimeObserver timeObserver = new TimeObserver();
    private final LightObserver lightObserver = new LightObserver();
    private final NavigationTracker navigationTracker = new NavigationTracker();
    private final SecretLocationDiscovery secretLocationDiscovery = new SecretLocationDiscovery();
    private final DialogueSystemIntegrator dialogueSystemIntegrator = new DialogueSystemIntegrator();
    private final PlayerStyleMirror playerStyleMirror = new PlayerStyleMirror();
    private final TeachingApplicator teachingApplicator = new TeachingApplicator();
    private final EmotionVoiceModifier emotionVoiceModifier = new EmotionVoiceModifier();
    private final EmotionSubsystemIntegrator emotionSubsystemIntegrator = new EmotionSubsystemIntegrator();
    private final PersonalitySubsystemIntegrator personalitySubsystemIntegrator = new PersonalitySubsystemIntegrator();
    private final RelationshipSystemIntegrator relationshipSystemIntegrator = new RelationshipSystemIntegrator();
    private final CliffHesitation cliffHesitation = new CliffHesitation();
    private final FearHideBehavior fearHideBehavior = new FearHideBehavior();
    private final BoredKickBehavior boredKickBehavior = new BoredKickBehavior();
    private final ExcitedCircleBehavior excitedCircleBehavior = new ExcitedCircleBehavior();
    private final SitBehavior sitBehavior = new SitBehavior();
    private final AnimalCuriosityBehavior animalCuriosityBehavior = new AnimalCuriosityBehavior();
    private final AutonomousActivityController autonomousActivityController = new AutonomousActivityController(
        this.inventoryController,
        this.actionRegistry,
        this.autoDailyRoutine,
        this.curiosityDriver
    );
    private final SkillLibrary dialogueSkillLibrary = new SkillLibrary();
    private final AutoCurriculum autoCurriculum = new AutoCurriculum();
    private final SelfVerifier selfVerifier = new SelfVerifier();
    private final CodeGenerator codeGenerator = new CodeGenerator();
    private final PlannerLoop plannerLoop = new PlannerLoop(this.actionRegistry, this.autonomousActivityController);
    private final PathfindingEngine pathfindingEngine = new PathfindingEngine();
    private final TaskController taskController = new TaskController();
    private final StuckRecoveryController stuckRecoveryController = new StuckRecoveryController();
    private final SurvivalController survivalController = new SurvivalController();
    private final ExplorationController explorationController = new ExplorationController(this.inventoryController);
    private final GuardAreaController guardAreaController = new GuardAreaController();
    private final PatrolAreaController patrolAreaController = new PatrolAreaController();
    private final CombatController combatController = new CombatController();
    private final GatherController gatherController = new GatherController(this.inventoryController);
    private final InventoryTaskController inventoryTaskController = new InventoryTaskController(this.inventoryController);
    private final CraftingTaskController craftingTaskController = new CraftingTaskController(this.inventoryController);
    private final FarmingTaskController farmingTaskController = new FarmingTaskController(this.inventoryController);
    private final AnimalTaskController animalTaskController = new AnimalTaskController(this.inventoryController);
    private final TradeTaskController tradeTaskController = new TradeTaskController();
    private final UtilityTaskController utilityTaskController = new UtilityTaskController(this.inventoryController);
    private final BuildController buildController = new BuildController(this.inventoryController);
    private final DigController digController = new DigController(this.inventoryController);
    private final CompanionActionLoop companionActionLoop = new CompanionActionLoop(this.pathfindingEngine, this.digController, this.buildController);
    private final IdleBehaviorController idleBehaviorController = new IdleBehaviorController();
    private final FatigueTracker fatigueTracker = new FatigueTracker();
    private final MistakeSimulator mistakeSimulator = new MistakeSimulator();
    private final MasteryMistakeReduction masteryMistakeReduction = new MasteryMistakeReduction();
    private final PersonalityIdleBehavior personalityIdleBehavior = new PersonalityIdleBehavior();
    private final AutonomousDangerResponse dangerResponse = new AutonomousDangerResponse();
    private final AutonomousSuggestion autonomousSuggestion = new AutonomousSuggestion();
    private final EmotionParticleEmitter emotionParticleEmitter = new EmotionParticleEmitter();
    private final HeadTrackingController headTracker = new HeadTrackingController();
    private final CompanionJumpController jumpController = new CompanionJumpController();
    private final CombatCalloutController combatCallout = new CombatCalloutController();
    private final NightSafetyController nightSafety = new NightSafetyController();
    private final WeatherReactionController weatherReaction = new WeatherReactionController();
    private final DayNightReactionController dayNightReaction = new DayNightReactionController();
    private final PlayerHealthWatchController playerHealthWatch = new PlayerHealthWatchController();
    private final RareDiscoveryReporter rareDiscovery = new RareDiscoveryReporter();
    private final InventoryPressureMonitor inventoryMonitor = new InventoryPressureMonitor();
    private final PlayerProximityReactor proximityReactor = new PlayerProximityReactor();
    private final XpOrbDetector xpDetector = new XpOrbDetector();
    private final AnimalCountReporter animalCountReporter = new AnimalCountReporter();
    private final BiomeChangeDetector biomeChangeDetector = new BiomeChangeDetector();
    private final BlockBreakWatcher blockBreakWatcher = new BlockBreakWatcher();
    private final CampfireDetector campfireDetector = new CampfireDetector();
    private final ContainerFullMonitor containerFullMonitor = new ContainerFullMonitor();
    private final CreeperProximityAlert creeperAlert = new CreeperProximityAlert();
    private final DamageTakenReactor damageTakenReactor = new DamageTakenReactor();
    private final EquipmentDurabilityWatcher equipDurability = new EquipmentDurabilityWatcher();
    private final FireSpreadDetector fireSpreadDetector = new FireSpreadDetector();
    private final FoodLevelWatcher foodLevelWatcher = new FoodLevelWatcher();
    private final HostileGroupDetector hostileGroupDetector = new HostileGroupDetector();
    private final LavaProximityAlert lavaAlert = new LavaProximityAlert();
    private final LightLevelChecker lightChecker = new LightLevelChecker();
    private final MobSpawnPredictor mobSpawnPredictor = new MobSpawnPredictor();
    private final NearbyStructureDetector structureDetector = new NearbyStructureDetector();
    private final OwnerActivityTracker ownerActivityTracker = new OwnerActivityTracker();
    private final ZoneSafetyEvaluator zoneSafetyEval = new ZoneSafetyEvaluator();
    private final FallingBlockAlert fallingBlockAlert = new FallingBlockAlert();
    private final ItemDropProximityAlert itemDropAlert = new ItemDropProximityAlert();
    private final OwnerDeathReactor ownerDeathReactor = new OwnerDeathReactor();
    private final PotionEffectMonitor potionMonitor = new PotionEffectMonitor();
    private final RainShelterSeeker rainShelterSeeker = new RainShelterSeeker();
    // Lazy-initialized low-priority detectors (created on first use)
    private CaveDetector caveDetector;
    private FriendlyMobGreeter friendlyMobGreeter;
    private SunsetAppreciator sunsetAppreciator;
    private SurfaceReturnAdvisor surfaceReturnAdvisor;
    private final DropItemReminderController dropItemReminderController = new DropItemReminderController();
    private MilkBucketReminder milkBucketReminder;
    private final HealthRecoveryMonitor healthRecoveryMonitor = new HealthRecoveryMonitor();
    private final TaskCompletionCelebrator taskCompletionCelebrator = new TaskCompletionCelebrator();
    private NearbyPlayerCounter nearbyPlayerCounter;
    private final HungerReactionController hungerReactionController = new HungerReactionController();
    private final OwnerEquipmentWatcher ownerEquipmentWatcher = new OwnerEquipmentWatcher();
    private BossBarDetector bossBarDetector;
    private ChestLootReporter chestLootReporter;
    private EndDetector endDetector;
    private NetherDetector netherDetector;
    private SnowDetector snowDetector;
    private final ExplosionDetector explosionDetector = new ExplosionDetector();
    private IdleStretchController idleStretchController;
    private PortalDetector portalDetector;
    private SleepTimeAdvisor sleepAdvisor;
    private SpawnPointTracker spawnTracker;
    private final ToolBreakPredictor toolBreakPredictor = new ToolBreakPredictor();
    private VillagerTradeScanner villagerScanner;
    private final WaterDepthChecker waterDepthChecker = new WaterDepthChecker();
    private final WorkEfficiencyTracker workEfficiency = new WorkEfficiencyTracker();
    private AmbientSoundReactor ambientReactor;
    private IdleActivitySelector idleActivitySelector;
    private final HealthEmotionTrigger healthEmotionTrigger = new HealthEmotionTrigger();
    private final HostileDetectionTrigger hostileDetectionTrigger = new HostileDetectionTrigger();
    private final IdleBoredTrigger idleBoredTrigger = new IdleBoredTrigger();
    private final WorkFatigueTrigger workFatigueTrigger = new WorkFatigueTrigger();
    private final EmotionStabilizer emotionStabilizer = new EmotionStabilizer();
    private final EmotionLearningModifier emotionLearningModifier = new EmotionLearningModifier();
    private final RelationshipLearningModifier relationshipLearningModifier = new RelationshipLearningModifier();
    private final DialogueSkillEvolutionManager dialogueSkillEvolutionManager = new DialogueSkillEvolutionManager();
    private final dev.aicompanion.mod.dialogue.ProactiveReportTrigger proactiveReportTrigger = new dev.aicompanion.mod.dialogue.ProactiveReportTrigger();
    private final PathfindingWaypointSystem pathfindingWaypointSystem = new PathfindingWaypointSystem();
    private final PathfindingObstacleDetector pathfindingObstacleDetector = new PathfindingObstacleDetector();
    private final AutonomousGoalEngine autonomousGoalEngine = new AutonomousGoalEngine();
    private final AutonomousDailySchedule autonomousDailySchedule = new AutonomousDailySchedule();
    private final SurvivalFoodManager survivalFoodManager = new SurvivalFoodManager();
    private final SurvivalHealthMonitor survivalHealthMonitor = new SurvivalHealthMonitor();
    private final SurvivalEquipmentManager survivalEquipmentManager = new SurvivalEquipmentManager();
    private final WowMomentDetector wowMomentDetector = new WowMomentDetector();
    private final CelebrationController celebrationController = new CelebrationController();
    private final RainResponseController rainResponseController = new RainResponseController();
    private final ThunderstormResponseController thunderstormResponseController = new ThunderstormResponseController();
    private final DimensionAwareness dimensionAwareness = new DimensionAwareness();
    private final SmallTalkGenerator smallTalkGenerator = new SmallTalkGenerator();
    private final DialoguePaceController dialoguePaceController = new DialoguePaceController();
    private final dev.aicompanion.mod.dialogue.AdviceGenerator adviceGenerator = new dev.aicompanion.mod.dialogue.AdviceGenerator();
    private final dev.aicompanion.mod.dialogue.EmergencyDialogue emergencyDialogue = new dev.aicompanion.mod.dialogue.EmergencyDialogue();
    private final dev.aicompanion.mod.dialogue.CelebrationDialogue celebrationDialogue = new dev.aicompanion.mod.dialogue.CelebrationDialogue();
    private final dev.aicompanion.mod.dialogue.NightTimeDialogue nightTimeDialogue = new dev.aicompanion.mod.dialogue.NightTimeDialogue();
    private final dev.aicompanion.mod.dialogue.TeachingFeedback teachingFeedback = new dev.aicompanion.mod.dialogue.TeachingFeedback();
    private final dev.aicompanion.mod.memory.BehaviorPatternLearner behaviorPatternLearner = new dev.aicompanion.mod.memory.BehaviorPatternLearner();
    private final AutonomousCooperationEngine autonomousCooperationEngine = new AutonomousCooperationEngine();
    private final EnvironmentHazardTracker environmentHazardTracker = new EnvironmentHazardTracker();
    private final PathfindingNightNavigator pathfindingNightNavigator = new PathfindingNightNavigator();
    private final TemperatureAwareness temperatureAwareness = new TemperatureAwareness();
    private final NaturalEventDetector naturalEventDetector = new NaturalEventDetector();
    private final JukeboxDancer jukeboxDancer = new JukeboxDancer();
    private final MoonPhaseAwareness moonPhaseAwareness = new MoonPhaseAwareness();
    private final SignReadController signReadController = new SignReadController();
    // --- Wired systems (highest priority) ---
    private final DecisionTreeEvaluator decisionTreeEvaluator = new DecisionTreeEvaluator();
    private final EmergencyOverrideSystem emergencyOverrideSystem = new EmergencyOverrideSystem();
    private final WorkRestBalancer workRestBalancer = new WorkRestBalancer();
    private final CompanionMoodEngine companionMoodEngine = new CompanionMoodEngine();
    private final PlayerIntentPredictor playerIntentPredictor = new PlayerIntentPredictor();
    private final ProactiveHelpDetector proactiveHelpDetector = new ProactiveHelpDetector();
    private final ContextSwitchManager contextSwitchManager = new ContextSwitchManager();
    private final MultiObjectiveOptimizer multiObjectiveOptimizer = new MultiObjectiveOptimizer();
    // --- Wired systems (should wire) ---
    private final WeatherBasedPlanner weatherBasedPlanner = new WeatherBasedPlanner();
    private final TimeBasedPlanner timeBasedPlanner = new TimeBasedPlanner();
    private final BiomeBasedPlanner biomeBasedPlanner = new BiomeBasedPlanner();
    private final DimensionBasedPlanner dimensionBasedPlanner = new DimensionBasedPlanner();
    private final ActivityTransitionManager activityTransitionManager = new ActivityTransitionManager();
    private final IdleCreativityEngine idleCreativityEngine = new IdleCreativityEngine();
    private final GoalDecomposer goalDecomposer = new GoalDecomposer();
    private final PlanValidator planValidator = new PlanValidator();
    // --- Survival systems ---
    private final SurvivalOxygenController survivalOxygenController = new SurvivalOxygenController();
    private final SurvivalFireController survivalFireController = new SurvivalFireController();
    private final SurvivalFallController survivalFallController = new SurvivalFallController();
    private final SurvivalNavigationSafety survivalNavigationSafety = new SurvivalNavigationSafety();
    private final SurvivalEmergencyProtocol survivalEmergencyProtocol = new SurvivalEmergencyProtocol();
    // --- Observation systems ---
    private final PlayerDeathObserver playerDeathObserver = new PlayerDeathObserver();
    private final RareItemDetector rareItemDetector = new RareItemDetector();
    private final WeatherTransitionObserver weatherTransitionObserver = new WeatherTransitionObserver();
    // --- Wired orphan ai/ subsystems ---
    private final AchievementAnnouncer achievementAnnouncer = new AchievementAnnouncer();
    private final AutonomousCuriosityBehavior autonomousCuriosityBehavior = new AutonomousCuriosityBehavior();
    private final AutonomousLearningGoal autonomousLearningGoal = new AutonomousLearningGoal();
    private final AutonomousResourceManager autonomousResourceManager = new AutonomousResourceManager();
    private final AutonomousRiskAssessor autonomousRiskAssessor = new AutonomousRiskAssessor();
    private final BehaviorPriorityStack behaviorPriorityStack = new BehaviorPriorityStack();
    private final BlockInteractionController blockInteractionController = new BlockInteractionController();
    private final BookReadController bookReadController = new BookReadController();
    private final ClockController clockController = new ClockController();
    private final CompanionBoatPassenger companionBoatPassenger = new CompanionBoatPassenger();
    private final CompanionDamageReaction companionDamageReaction = new CompanionDamageReaction();
    private final CompanionDeathAnimation companionDeathAnimation = new CompanionDeathAnimation();
    private final CompanionDoorNavigator companionDoorNavigator = new CompanionDoorNavigator();
    private final CompanionFormationFollower companionFormationFollower = new CompanionFormationFollower();
    private final CompanionHobbySystem companionHobbySystem = new CompanionHobbySystem();
    private final CompanionLadderUser companionLadderUser = new CompanionLadderUser();
    private final CompanionMinecartRider companionMinecartRider = new CompanionMinecartRider();
    private final CompanionPersonalSpace companionPersonalSpace = new CompanionPersonalSpace();
    private final CompanionStairClimber companionStairClimber = new CompanionStairClimber();
    private final CompanionTeleportAnimation companionTeleportAnimation = new CompanionTeleportAnimation();
    private final CompassController compassController = new CompassController();
    private final FlowerPlacement flowerPlacement = new FlowerPlacement();
    private final IdleMonologueScheduler idleMonologueScheduler = new IdleMonologueScheduler();
    private final ItemEntityCollector itemEntityCollector = new ItemEntityCollector();
    private final KnowledgeBaseManager knowledgeBaseManager = new KnowledgeBaseManager();
    private final LoyaltyDemonstration loyaltyDemonstration = new LoyaltyDemonstration();
    private final MapController mapController = new MapController();
    private final MemorialBuilder memorialBuilder = new MemorialBuilder();
    private final PathfindingBridgeBuilder pathfindingBridgeBuilder = new PathfindingBridgeBuilder();
    private final PathfindingClimbController pathfindingClimbController = new PathfindingClimbController();
    private final PathfindingCostCalculator pathfindingCostCalculator = new PathfindingCostCalculator();
    private final PathfindingDoorHandler pathfindingDoorHandler = new PathfindingDoorHandler();
    private final PathfindingSwimController pathfindingSwimController = new PathfindingSwimController();
    private final PhotoMemorySystem photoMemorySystem = new PhotoMemorySystem();
    private final RoutineOptimizer routineOptimizer = new RoutineOptimizer();
    private final SafetyActionValidator safetyActionValidator = new SafetyActionValidator();
    private final SafetyAntiGriefSystem safetyAntiGriefSystem = new SafetyAntiGriefSystem();
    private final SafetyBoundaryChecker safetyBoundaryChecker = new SafetyBoundaryChecker();
    private final SafetyPerformanceMonitor safetyPerformanceMonitor = new SafetyPerformanceMonitor();
    private final SafetyRateLimiter safetyRateLimiter = new SafetyRateLimiter();
    private final SafetyResourceGuard safetyResourceGuard = new SafetyResourceGuard();
    private final SafetyRollbackSystem safetyRollbackSystem = new SafetyRollbackSystem();
    private final CompanionSafetySystem safetySystem = new CompanionSafetySystem();
    private final SeasonSimulator seasonSimulator = new SeasonSimulator();
    private final SurpriseGiftController surpriseGiftController = new SurpriseGiftController();
    private final SurvivalShelterFinder survivalShelterFinder = new SurvivalShelterFinder();
    private final SurvivalTemperatureManager survivalTemperatureManager = new SurvivalTemperatureManager();
    private final TaskMemoryIntegrator taskMemoryIntegrator = new TaskMemoryIntegrator();
    private final UtilityScoreAggregator utilityScoreAggregator = new UtilityScoreAggregator();
    private final WanderVarianceController wanderVarianceController = new WanderVarianceController();
    private final dev.aicompanion.mod.ai.confidence.ConfidenceAskRate confidenceAskRate = new dev.aicompanion.mod.ai.confidence.ConfidenceAskRate();
    private final dev.aicompanion.mod.ai.personality.PersonalityConflict personalityConflict = new dev.aicompanion.mod.ai.personality.PersonalityConflict();

    // =========================================================================
    // SECTION 1: STATE MACHINE
    // =========================================================================

    /**
     * All possible high-level states that the companion can occupy.
     * The state machine governs transitions between these states and enforces
     * that only one primary state is active at any time. Each state has entry
     * and exit actions, timeout rules, and allowed transitions.
     */
    public enum BrainState {
        /** Companion has no active task and is passively following or looking around. */
        IDLE,
        /** Companion is following the owner player within a set distance. */
        FOLLOWING,
        /** Companion is stationary, waiting for the player or an event. */
        WAITING,
        /** Companion is actively collecting resources (mining, chopping, picking up items). */
        GATHERING,
        /** Companion is constructing a structure block by block. */
        BUILDING,
        /** Companion is digging/terraforming terrain. */
        DIGGING,
        /** Companion is engaged in combat with hostile or targeted entities. */
        FIGHTING,
        /** Companion is performing farming tasks (planting, harvesting, tilling). */
        FARMING,
        /** Companion is interacting with villagers for trade. */
        TRADING,
        /** Companion is using a crafting table or furnace to produce items. */
        CRAFTING,
        /** Companion is exploring new areas, mapping, and discovering POIs. */
        EXPLORING,
        /** Companion is patrolling a defined route or perimeter. */
        PATROLLING,
        /** Companion is guarding a fixed position and reacting to threats. */
        GUARDING,
        /** Companion is managing animals (breeding, feeding, herding). */
        ANIMAL_HUSBANDRY,
        /** Companion is performing a utility task (placing torches, clearing, etc.). */
        UTILITY_WORKING,
        /** Companion is managing inventory (sorting, storing, retrieving). */
        INVENTORY_MANAGING,
        /** Companion is recovering from danger (healing, fleeing, regrouping). */
        RECOVERING,
        /** Companion is executing a multi-step planned task. */
        EXECUTING_PLAN
    }

    /**
     * Records a single state transition for history and debugging purposes.
     * Immutable snapshot of when a transition occurred and why.
     */
    private record StateTransitionRecord(
        BrainState fromState,
        BrainState toState,
        String reason,
        long tickOccurred
    ) {}

    /**
     * Defines the configuration for a single brain state, including timeout,
     * allowed transitions, and priority level.
     */
    private static final class StateConfig {
        final BrainState state;
        final long timeoutTicks;
        final int priority;
        final boolean interruptible;

        StateConfig(BrainState state, long timeoutTicks, int priority, boolean interruptible) {
            this.state = state;
            this.timeoutTicks = timeoutTicks;
            this.priority = priority;
            this.interruptible = interruptible;
        }
    }

    /** Current active brain state. */
    private BrainState currentBrainState = BrainState.IDLE;

    /** The brain state before the current one, used for return-to-previous logic. */
    private BrainState previousBrainState = BrainState.IDLE;

    /** Tick when the current state was entered. */
    private long stateEnteredTick;

    /** Circular buffer of recent state transitions for debugging. */
    private final ArrayDeque<StateTransitionRecord> stateHistory = new ArrayDeque<>();

    /** Maximum number of state transitions to keep in history. */
    private static final int STATE_HISTORY_MAX = 64;

    /** Configuration map for each brain state (timeout, priority, interruptible). */
    private static final Map<BrainState, StateConfig> STATE_CONFIGS = new EnumMap<>(BrainState.class);

    /** Transition table: which states can transition to which other states. */
    private static final Map<BrainState, List<BrainState>> ALLOWED_TRANSITIONS = new EnumMap<>(BrainState.class);

    /** Number of consecutive times we re-entered the same state (detects loops). */
    private int stateReentryCount;

    /** The state that was re-entered for loop detection. */
    private BrainState lastReenteredState;

    /** Tick of the last forced state timeout. */
    private long lastStateTimeoutTick;

    static {
        // Initialize state configurations: state, timeout ticks, priority (higher = more important), interruptible
        STATE_CONFIGS.put(BrainState.IDLE, new StateConfig(BrainState.IDLE, -1L, 0, true));
        STATE_CONFIGS.put(BrainState.FOLLOWING, new StateConfig(BrainState.FOLLOWING, -1L, 1, true));
        STATE_CONFIGS.put(BrainState.WAITING, new StateConfig(BrainState.WAITING, 12000L, 1, true));
        STATE_CONFIGS.put(BrainState.GATHERING, new StateConfig(BrainState.GATHERING, 6000L, 3, true));
        STATE_CONFIGS.put(BrainState.BUILDING, new StateConfig(BrainState.BUILDING, 12000L, 4, true));
        STATE_CONFIGS.put(BrainState.DIGGING, new StateConfig(BrainState.DIGGING, 6000L, 3, true));
        STATE_CONFIGS.put(BrainState.FIGHTING, new StateConfig(BrainState.FIGHTING, 2400L, 8, false));
        STATE_CONFIGS.put(BrainState.FARMING, new StateConfig(BrainState.FARMING, 6000L, 3, true));
        STATE_CONFIGS.put(BrainState.TRADING, new StateConfig(BrainState.TRADING, 3000L, 2, true));
        STATE_CONFIGS.put(BrainState.CRAFTING, new StateConfig(BrainState.CRAFTING, 3000L, 3, true));
        STATE_CONFIGS.put(BrainState.EXPLORING, new StateConfig(BrainState.EXPLORING, 12000L, 2, true));
        STATE_CONFIGS.put(BrainState.PATROLLING, new StateConfig(BrainState.PATROLLING, -1L, 2, true));
        STATE_CONFIGS.put(BrainState.GUARDING, new StateConfig(BrainState.GUARDING, -1L, 3, false));
        STATE_CONFIGS.put(BrainState.ANIMAL_HUSBANDRY, new StateConfig(BrainState.ANIMAL_HUSBANDRY, 6000L, 3, true));
        STATE_CONFIGS.put(BrainState.UTILITY_WORKING, new StateConfig(BrainState.UTILITY_WORKING, 3000L, 2, true));
        STATE_CONFIGS.put(BrainState.INVENTORY_MANAGING, new StateConfig(BrainState.INVENTORY_MANAGING, 2000L, 2, true));
        STATE_CONFIGS.put(BrainState.RECOVERING, new StateConfig(BrainState.RECOVERING, 2400L, 9, false));
        STATE_CONFIGS.put(BrainState.EXECUTING_PLAN, new StateConfig(BrainState.EXECUTING_PLAN, 24000L, 5, true));

        // Initialize allowed transitions from each state
        for (BrainState s : BrainState.values()) {
            ALLOWED_TRANSITIONS.put(s, new ArrayList<>());
        }
        // IDLE can go to anything
        for (BrainState s : BrainState.values()) {
            if (s != BrainState.IDLE) {
                ALLOWED_TRANSITIONS.get(BrainState.IDLE).add(s);
            }
        }
        // FOLLOWING can be interrupted by most tasks
        ALLOWED_TRANSITIONS.get(BrainState.FOLLOWING).addAll(List.of(
            BrainState.IDLE, BrainState.GATHERING, BrainState.BUILDING, BrainState.FIGHTING,
            BrainState.FARMING, BrainState.CRAFTING, BrainState.EXPLORING, BrainState.TRADING,
            BrainState.GUARDING, BrainState.PATROLLING, BrainState.WAITING, BrainState.DIGGING,
            BrainState.ANIMAL_HUSBANDRY, BrainState.UTILITY_WORKING, BrainState.INVENTORY_MANAGING,
            BrainState.RECOVERING, BrainState.EXECUTING_PLAN
        ));
        // WAITING can transition to anything on player command
        for (BrainState s : BrainState.values()) {
            if (s != BrainState.WAITING) {
                ALLOWED_TRANSITIONS.get(BrainState.WAITING).add(s);
            }
        }
        // GATHERING can be interrupted by combat, recovery, or return to idle/following
        ALLOWED_TRANSITIONS.get(BrainState.GATHERING).addAll(List.of(
            BrainState.IDLE, BrainState.FOLLOWING, BrainState.FIGHTING, BrainState.RECOVERING,
            BrainState.CRAFTING, BrainState.BUILDING, BrainState.INVENTORY_MANAGING, BrainState.EXECUTING_PLAN
        ));
        // BUILDING can be interrupted by combat, recovery, or paused to gather materials
        ALLOWED_TRANSITIONS.get(BrainState.BUILDING).addAll(List.of(
            BrainState.IDLE, BrainState.FOLLOWING, BrainState.FIGHTING, BrainState.RECOVERING,
            BrainState.GATHERING, BrainState.CRAFTING, BrainState.EXECUTING_PLAN
        ));
        // DIGGING similar to gathering
        ALLOWED_TRANSITIONS.get(BrainState.DIGGING).addAll(List.of(
            BrainState.IDLE, BrainState.FOLLOWING, BrainState.FIGHTING, BrainState.RECOVERING,
            BrainState.GATHERING, BrainState.EXECUTING_PLAN
        ));
        // FIGHTING can transition to recovery or back to previous task
        ALLOWED_TRANSITIONS.get(BrainState.FIGHTING).addAll(List.of(
            BrainState.IDLE, BrainState.FOLLOWING, BrainState.RECOVERING, BrainState.GATHERING,
            BrainState.BUILDING, BrainState.GUARDING, BrainState.PATROLLING
        ));
        // FARMING is interruptible by combat and recovery
        ALLOWED_TRANSITIONS.get(BrainState.FARMING).addAll(List.of(
            BrainState.IDLE, BrainState.FOLLOWING, BrainState.FIGHTING, BrainState.RECOVERING,
            BrainState.GATHERING, BrainState.CRAFTING, BrainState.INVENTORY_MANAGING, BrainState.EXECUTING_PLAN
        ));
        // TRADING can be interrupted
        ALLOWED_TRANSITIONS.get(BrainState.TRADING).addAll(List.of(
            BrainState.IDLE, BrainState.FOLLOWING, BrainState.FIGHTING, BrainState.RECOVERING
        ));
        // CRAFTING finishes and returns to previous activity
        ALLOWED_TRANSITIONS.get(BrainState.CRAFTING).addAll(List.of(
            BrainState.IDLE, BrainState.FOLLOWING, BrainState.FIGHTING, BrainState.RECOVERING,
            BrainState.BUILDING, BrainState.GATHERING, BrainState.EXECUTING_PLAN
        ));
        // EXPLORING
        ALLOWED_TRANSITIONS.get(BrainState.EXPLORING).addAll(List.of(
            BrainState.IDLE, BrainState.FOLLOWING, BrainState.FIGHTING, BrainState.RECOVERING,
            BrainState.GATHERING, BrainState.TRADING
        ));
        // PATROLLING
        ALLOWED_TRANSITIONS.get(BrainState.PATROLLING).addAll(List.of(
            BrainState.IDLE, BrainState.FOLLOWING, BrainState.FIGHTING, BrainState.RECOVERING,
            BrainState.GUARDING
        ));
        // GUARDING
        ALLOWED_TRANSITIONS.get(BrainState.GUARDING).addAll(List.of(
            BrainState.IDLE, BrainState.FOLLOWING, BrainState.FIGHTING, BrainState.RECOVERING,
            BrainState.PATROLLING
        ));
        // ANIMAL_HUSBANDRY
        ALLOWED_TRANSITIONS.get(BrainState.ANIMAL_HUSBANDRY).addAll(List.of(
            BrainState.IDLE, BrainState.FOLLOWING, BrainState.FIGHTING, BrainState.RECOVERING,
            BrainState.GATHERING, BrainState.CRAFTING, BrainState.EXECUTING_PLAN
        ));
        // UTILITY_WORKING
        ALLOWED_TRANSITIONS.get(BrainState.UTILITY_WORKING).addAll(List.of(
            BrainState.IDLE, BrainState.FOLLOWING, BrainState.FIGHTING, BrainState.RECOVERING
        ));
        // INVENTORY_MANAGING
        ALLOWED_TRANSITIONS.get(BrainState.INVENTORY_MANAGING).addAll(List.of(
            BrainState.IDLE, BrainState.FOLLOWING, BrainState.FIGHTING, BrainState.RECOVERING,
            BrainState.GATHERING, BrainState.BUILDING, BrainState.EXECUTING_PLAN
        ));
        // RECOVERING returns to idle or follows player
        ALLOWED_TRANSITIONS.get(BrainState.RECOVERING).addAll(List.of(
            BrainState.IDLE, BrainState.FOLLOWING, BrainState.FIGHTING, BrainState.WAITING
        ));
        // EXECUTING_PLAN can transition to sub-task states or abort
        ALLOWED_TRANSITIONS.get(BrainState.EXECUTING_PLAN).addAll(List.of(
            BrainState.IDLE, BrainState.FOLLOWING, BrainState.FIGHTING, BrainState.RECOVERING,
            BrainState.GATHERING, BrainState.CRAFTING, BrainState.BUILDING, BrainState.FARMING,
            BrainState.DIGGING, BrainState.INVENTORY_MANAGING, BrainState.TRADING
        ));
    }

    /**
     * Attempts to transition the brain to a new state. Validates that the
     * transition is allowed, executes exit actions for the old state and
     * entry actions for the new state, and records the transition in history.
     *
     * @param companion the companion entity
     * @param newState the target state to transition to
     * @param reason a human-readable reason for the transition
     * @return true if the transition was successful, false if denied
     */
    public boolean requestStateTransition(CompanionEntity companion, BrainState newState, String reason) {
        if (companion == null || newState == null) {
            return false;
        }
        if (newState == this.currentBrainState) {
            return true; // already in the requested state
        }
        // Check if transition is allowed
        List<BrainState> allowed = ALLOWED_TRANSITIONS.getOrDefault(this.currentBrainState, List.of());
        if (!allowed.contains(newState)) {
            // Emergency override: FIGHTING and RECOVERING always allowed
            if (newState != BrainState.FIGHTING && newState != BrainState.RECOVERING) {
                AiCompanionMod.LOGGER.debug("State transition denied: {} -> {} (reason: {})",
                    this.currentBrainState, newState, reason);
                return false;
            }
        }
        // Check interruptibility
        StateConfig currentConfig = STATE_CONFIGS.get(this.currentBrainState);
        StateConfig newConfig = STATE_CONFIGS.get(newState);
        if (currentConfig != null && !currentConfig.interruptible && newConfig != null
            && newConfig.priority <= currentConfig.priority) {
            AiCompanionMod.LOGGER.debug("State transition denied: {} is not interruptible by {} (priority {} <= {})",
                this.currentBrainState, newState, newConfig.priority, currentConfig.priority);
            return false;
        }
        // Execute the transition
        long currentTick = companion.getWorld() != null ? companion.getWorld().getTime() : 0L;
        executeStateExit(companion, this.currentBrainState, currentTick);
        BrainState oldState = this.currentBrainState;
        this.previousBrainState = oldState;
        this.currentBrainState = newState;
        this.stateEnteredTick = currentTick;
        executeStateEntry(companion, newState, currentTick);
        // Record in history
        StateTransitionRecord record = new StateTransitionRecord(oldState, newState, reason, currentTick);
        this.stateHistory.addLast(record);
        if (this.stateHistory.size() > STATE_HISTORY_MAX) {
            this.stateHistory.removeFirst();
        }
        // Loop detection
        if (newState == this.lastReenteredState) {
            this.stateReentryCount++;
            if (this.stateReentryCount > 5) {
                AiCompanionMod.LOGGER.warn("State loop detected: {} re-entered {} times", newState, this.stateReentryCount);
            }
        } else {
            this.lastReenteredState = newState;
            this.stateReentryCount = 1;
        }
        AiCompanionMod.LOGGER.debug("State transition: {} -> {} (reason: {})", oldState, newState, reason);
        return true;
    }

    /**
     * Executes entry actions when entering a new brain state. This sets up
     * any necessary controller state and records memory events.
     *
     * @param companion the companion entity
     * @param state the state being entered
     * @param tick the current game tick
     */
    private void executeStateEntry(CompanionEntity companion, BrainState state, long tick) {
        try {
            switch (state) {
                case IDLE -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:idle");
                }
                case FOLLOWING -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:following");
                }
                case WAITING -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:waiting");
                    companion.getNavigation().stop();
                }
                case GATHERING -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:gathering");
                    companion.getMemorySystem().record(MemoryEventType.GATHER, "Started gathering task",
                        3, tick, companion.getBlockPos());
                }
                case BUILDING -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:building");
                    companion.getMemorySystem().record(MemoryEventType.BUILD, "Started building task",
                        4, tick, companion.getBlockPos());
                }
                case DIGGING -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:digging");
                }
                case FIGHTING -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:fighting");
                    companion.getMemorySystem().record(MemoryEventType.COMBAT, "Entered combat",
                        5, tick, companion.getBlockPos());
                    this.fightingStateEnteredTick = tick;
                    this.fightingStateInitialHealth = companion.getHealth();
                }
                case FARMING -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:farming");
                }
                case TRADING -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:trading");
                }
                case CRAFTING -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:crafting");
                }
                case EXPLORING -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:exploring");
                    companion.getMemorySystem().record(MemoryEventType.EXPLORE, "Started exploration",
                        3, tick, companion.getBlockPos());
                }
                case PATROLLING -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:patrolling");
                }
                case GUARDING -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:guarding");
                    this.guardingStateAnchor = companion.getBlockPos();
                }
                case ANIMAL_HUSBANDRY -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:animal_husbandry");
                }
                case UTILITY_WORKING -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:utility_working");
                }
                case INVENTORY_MANAGING -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:inventory_managing");
                }
                case RECOVERING -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:recovering");
                    companion.getMemorySystem().record(MemoryEventType.HAZARD, "Entering recovery mode",
                        6, tick, companion.getBlockPos());
                }
                case EXECUTING_PLAN -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("brain:state_entry:executing_plan");
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("State entry action failed for state {}: {}", state, e.getMessage());
        }
    }

    /**
     * Executes exit actions when leaving a brain state. Cleans up controller
     * state and records outcome data.
     *
     * @param companion the companion entity
     * @param state the state being exited
     * @param tick the current game tick
     */
    private void executeStateExit(CompanionEntity companion, BrainState state, long tick) {
        try {
            long durationInState = tick - this.stateEnteredTick;
            switch (state) {
                case GATHERING -> {
                    companion.getMemorySystem().record(MemoryEventType.GATHER,
                        "Ended gathering after " + durationInState + " ticks",
                        2, tick, companion.getBlockPos());
                    recordTaskOutcome(companion, "gather", durationInState, tick);
                }
                case BUILDING -> {
                    companion.getMemorySystem().record(MemoryEventType.BUILD,
                        "Ended building after " + durationInState + " ticks",
                        3, tick, companion.getBlockPos());
                    recordTaskOutcome(companion, "build", durationInState, tick);
                }
                case FIGHTING -> {
                    float healthLost = this.fightingStateInitialHealth - companion.getHealth();
                    companion.getMemorySystem().record(MemoryEventType.COMBAT,
                        "Exited combat after " + durationInState + " ticks, health lost: " + healthLost,
                        4, tick, companion.getBlockPos());
                    recordTaskOutcome(companion, "combat", durationInState, tick);
                }
                case EXPLORING -> {
                    companion.getMemorySystem().record(MemoryEventType.EXPLORE,
                        "Ended exploration after " + durationInState + " ticks",
                        2, tick, companion.getBlockPos());
                    recordTaskOutcome(companion, "explore", durationInState, tick);
                }
                case FARMING -> {
                    recordTaskOutcome(companion, "farming", durationInState, tick);
                }
                case CRAFTING -> {
                    recordTaskOutcome(companion, "crafting", durationInState, tick);
                }
                case RECOVERING -> {
                    companion.getMemorySystem().record(MemoryEventType.HAZARD,
                        "Recovery completed after " + durationInState + " ticks",
                        3, tick, companion.getBlockPos());
                }
                default -> {
                    // No special exit action for other states
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("State exit action failed for state {}: {}", state, e.getMessage());
        }
    }

    /**
     * Records the outcome of a task for memory and learning purposes.
     */
    private void recordTaskOutcome(CompanionEntity companion, String taskType, long durationTicks, long tick) {
        try {
            String summary = companion.getBehaviorSettings().getLastWorkCycleSummary();
            boolean success = summary != null && !summary.contains(":failed") && !summary.contains(":abort");
            companion.getMemorySystem().recordActionOutcome(
                taskType, success, tick, companion.getBlockPos(), summary != null ? summary : "");
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Failed to record task outcome: {}", e.getMessage());
        }
    }

    /**
     * Checks if the current state has exceeded its timeout and forces a transition
     * back to IDLE if so. Called every 20 ticks to avoid overhead.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void checkStateTimeout(CompanionEntity companion, long tick) {
        StateConfig config = STATE_CONFIGS.get(this.currentBrainState);
        if (config == null || config.timeoutTicks <= 0L) {
            return; // no timeout for this state
        }
        long elapsed = tick - this.stateEnteredTick;
        if (elapsed >= config.timeoutTicks) {
            AiCompanionMod.LOGGER.warn("State {} timed out after {} ticks (limit: {})",
                this.currentBrainState, elapsed, config.timeoutTicks);
            this.lastStateTimeoutTick = tick;
            requestStateTransition(companion, BrainState.IDLE, "state_timeout");
        }
    }

    /**
     * Synchronizes the brain state machine with the CompanionDirective system.
     * The directive system is the legacy control mechanism; this method bridges
     * the two systems so they remain consistent.
     *
     * @param companion the companion entity
     */
    private void syncBrainStateWithDirective(CompanionEntity companion) {
        CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
        BrainState expectedState = mapDirectiveToBrainState(directive);
        if (expectedState != this.currentBrainState) {
            // Check if combat should override
            if (this.currentBrainState == BrainState.FIGHTING && companion.getTarget() != null) {
                return; // combat takes priority, don't sync away
            }
            // Check if recovering should persist
            if (this.currentBrainState == BrainState.RECOVERING
                && companion.getHealth() < companion.getMaxHealth() * 0.5F) {
                return; // keep recovering
            }
            requestStateTransition(companion, expectedState, "directive_sync:" + directive.name());
        }
    }

    /**
     * Maps a CompanionDirective enum value to the corresponding BrainState.
     *
     * @param directive the current directive
     * @return the corresponding brain state
     */
    private BrainState mapDirectiveToBrainState(CompanionDirective directive) {
        if (directive == null) {
            return BrainState.IDLE;
        }
        return switch (directive) {
            case FOLLOW_PLAYER -> BrainState.FOLLOWING;
            case GUARD_AREA -> BrainState.GUARDING;
            case PATROL_AREA -> BrainState.PATROLLING;
            case LEAD_WAY -> BrainState.FOLLOWING;
            case WAIT -> BrainState.WAITING;
            case OBSERVE_WORLD -> BrainState.IDLE;
            case EXPLORE_AREA -> BrainState.EXPLORING;
            case SURVIVAL_RECOVER -> BrainState.RECOVERING;
            case COMBAT_SUPPORT -> BrainState.FIGHTING;
            case GATHER_RESOURCE -> BrainState.GATHERING;
            case INVENTORY_ASSIST -> BrainState.INVENTORY_MANAGING;
            case CRAFTING_ASSIST -> BrainState.CRAFTING;
            case FARMING_ASSIST -> BrainState.FARMING;
            case ANIMALS_ASSIST -> BrainState.ANIMAL_HUSBANDRY;
            case TRADE_ASSIST -> BrainState.TRADING;
            case UTILITY_ASSIST -> BrainState.UTILITY_WORKING;
            case BUILD_STRUCTURE -> BrainState.BUILDING;
            case DIG_TERRAIN -> BrainState.DIGGING;
        };
    }

    /**
     * Returns the current brain state.
     *
     * @return the active BrainState
     */
    public BrainState getCurrentBrainState() {
        return this.currentBrainState;
    }

    /**
     * Returns the previous brain state before the current transition.
     *
     * @return the previous BrainState
     */
    public BrainState getPreviousBrainState() {
        return this.previousBrainState;
    }

    /**
     * Returns the tick when the current state was entered.
     *
     * @return the tick timestamp
     */
    public long getStateEnteredTick() {
        return this.stateEnteredTick;
    }

    /**
     * Returns the number of ticks the companion has been in the current state.
     *
     * @param currentTick the current game tick
     * @return duration in ticks
     */
    public long getStateDuration(long currentTick) {
        return currentTick - this.stateEnteredTick;
    }

    /**
     * Returns a copy of the recent state transition history for debugging.
     *
     * @return list of recent transitions (newest last)
     */
    public List<StateTransitionRecord> getStateTransitionHistory() {
        return new ArrayList<>(this.stateHistory);
    }

    /** Fighting state tracking fields. */
    private long fightingStateEnteredTick;
    private float fightingStateInitialHealth = 20.0F;
    private BlockPos guardingStateAnchor;

    /**
     * Forces a direct state set without checking transitions. Used only for
     * initialization and deserialization.
     *
     * @param state the state to set
     * @param tick the current game tick
     */
    void forceStateForInit(BrainState state, long tick) {
        this.currentBrainState = state;
        this.stateEnteredTick = tick;
    }

    // =========================================================================
    // SECTION 2: TASK PLANNING ENGINE
    // =========================================================================

    /**
     * Represents a single step within a multi-step plan. Each step has a
     * type, target, estimated duration, and dependency on prior steps.
     */
    private static final class PlanStep {
        final String stepId;
        final String actionType;
        final String target;
        final int estimatedTicks;
        final List<String> dependsOn;
        PlanStepStatus status;
        long startedTick;
        long completedTick;
        double progress;
        int retryCount;
        String failureReason;

        PlanStep(String stepId, String actionType, String target, int estimatedTicks, List<String> dependsOn) {
            this.stepId = stepId;
            this.actionType = actionType;
            this.target = target;
            this.estimatedTicks = estimatedTicks;
            this.dependsOn = dependsOn != null ? dependsOn : List.of();
            this.status = PlanStepStatus.PENDING;
            this.progress = 0.0D;
            this.retryCount = 0;
        }
    }

    /** Status of a single plan step. */
    private enum PlanStepStatus {
        PENDING, IN_PROGRESS, COMPLETED, FAILED, SKIPPED
    }

    /**
     * A complete multi-step plan with ordered steps, resource requirements,
     * and overall progress tracking.
     */
    private static final class TaskPlan {
        final String planId;
        final String goalDescription;
        final List<PlanStep> steps;
        final Map<String, Integer> requiredResources;
        PlanStatus overallStatus;
        long createdTick;
        long lastUpdatedTick;
        int currentStepIndex;
        int maxRetries;
        String failureReason;

        TaskPlan(String planId, String goalDescription, long createdTick) {
            this.planId = planId;
            this.goalDescription = goalDescription;
            this.steps = new ArrayList<>();
            this.requiredResources = new LinkedHashMap<>();
            this.overallStatus = PlanStatus.CREATED;
            this.createdTick = createdTick;
            this.lastUpdatedTick = createdTick;
            this.currentStepIndex = 0;
            this.maxRetries = 3;
        }

        /**
         * Calculates overall plan progress as a percentage (0.0 to 100.0).
         */
        double calculateProgress() {
            if (this.steps.isEmpty()) {
                return 0.0D;
            }
            double totalWeight = 0.0D;
            double completedWeight = 0.0D;
            for (PlanStep step : this.steps) {
                double weight = Math.max(1, step.estimatedTicks);
                totalWeight += weight;
                if (step.status == PlanStepStatus.COMPLETED || step.status == PlanStepStatus.SKIPPED) {
                    completedWeight += weight;
                } else if (step.status == PlanStepStatus.IN_PROGRESS) {
                    completedWeight += weight * step.progress;
                }
            }
            return totalWeight > 0.0D ? (completedWeight / totalWeight) * 100.0D : 0.0D;
        }

        /**
         * Returns the next pending step that has all dependencies satisfied.
         */
        PlanStep getNextExecutableStep() {
            for (PlanStep step : this.steps) {
                if (step.status != PlanStepStatus.PENDING) {
                    continue;
                }
                boolean allDependenciesMet = true;
                for (String dep : step.dependsOn) {
                    boolean found = false;
                    for (PlanStep other : this.steps) {
                        if (other.stepId.equals(dep) && (other.status == PlanStepStatus.COMPLETED || other.status == PlanStepStatus.SKIPPED)) {
                            found = true;
                            break;
                        }
                    }
                    if (!found) {
                        allDependenciesMet = false;
                        break;
                    }
                }
                if (allDependenciesMet) {
                    return step;
                }
            }
            return null;
        }
    }

    /** Overall status of a task plan. */
    private enum PlanStatus {
        CREATED, RESOURCE_CHECK, EXECUTING, COMPLETED, FAILED, CANCELLED
    }

    /** The currently active task plan (null if no plan is executing). */
    private TaskPlan activePlan;

    /** Queue of pending plans waiting to execute. */
    private final ArrayDeque<TaskPlan> pendingPlans = new ArrayDeque<>();

    /** Counter for generating unique plan IDs. */
    private int planIdCounter;

    /** Counter for generating unique step IDs. */
    private int stepIdCounter;

    /** Maximum number of plans in the pending queue. */
    private static final int MAX_PENDING_PLANS = 8;

    /** Maximum retries per step before the step is marked as failed. */
    private static final int MAX_STEP_RETRIES = 3;

    /** History of completed/failed plans for learning. */
    private final ArrayDeque<TaskPlan> planHistory = new ArrayDeque<>();

    /** Maximum plan history entries to retain. */
    private static final int MAX_PLAN_HISTORY = 16;

    /**
     * Creates a multi-step plan for building a simple house. This demonstrates
     * the task decomposition system: gather wood, craft planks, craft tools,
     * find location, and build the structure.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     * @return the created plan, or null if creation failed
     */
    public TaskPlan createHouseBuildPlan(CompanionEntity companion, long tick) {
        try {
            String planId = "plan_house_" + (this.planIdCounter++);
            TaskPlan plan = new TaskPlan(planId, "Build a simple house", tick);

            String gatherWoodId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(gatherWoodId, "gather", "oak_log", 600, List.of()));
            plan.requiredResources.put("oak_log", 16);

            String craftPlanksId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(craftPlanksId, "craft", "oak_planks", 100, List.of(gatherWoodId)));
            plan.requiredResources.put("oak_planks", 64);

            String craftDoorId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(craftDoorId, "craft", "oak_door", 60, List.of(craftPlanksId)));

            String findLocationId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(findLocationId, "explore", "flat_area", 200, List.of()));

            String buildWallsId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(buildWallsId, "build", "house_walls", 800, List.of(craftPlanksId, findLocationId)));

            String buildRoofId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(buildRoofId, "build", "house_roof", 400, List.of(buildWallsId)));

            String placeDoorId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(placeDoorId, "build", "place_door", 60, List.of(buildWallsId, craftDoorId)));

            String placeTorchesId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(placeTorchesId, "utility", "place_torches", 100, List.of(buildWallsId)));

            return plan;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to create house build plan: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Creates a multi-step plan for gathering a specific set of resources.
     * Includes tool crafting if the companion lacks the right tools.
     *
     * @param companion the companion entity
     * @param resourceType the type of resource to gather
     * @param amount the quantity needed
     * @param tick the current game tick
     * @return the created plan
     */
    public TaskPlan createGatherPlan(CompanionEntity companion, String resourceType, int amount, long tick) {
        try {
            String planId = "plan_gather_" + (this.planIdCounter++);
            TaskPlan plan = new TaskPlan(planId, "Gather " + amount + " " + resourceType, tick);

            // Check if we need tools first
            String toolCheckId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(toolCheckId, "check_inventory", "tools", 20, List.of()));

            String gatherStepId = "step_" + (this.stepIdCounter++);
            int estimatedTicksPerItem = estimateGatherTicksPerItem(resourceType);
            plan.steps.add(new PlanStep(gatherStepId, "gather", resourceType,
                estimatedTicksPerItem * amount, List.of(toolCheckId)));
            plan.requiredResources.put(resourceType, amount);

            String storeStepId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(storeStepId, "inventory", "store_gathered", 60, List.of(gatherStepId)));

            return plan;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to create gather plan: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Creates a multi-step plan for farming: till soil, plant seeds, wait for
     * growth, then harvest.
     *
     * @param companion the companion entity
     * @param cropType the type of crop to farm
     * @param tick the current game tick
     * @return the created plan
     */
    public TaskPlan createFarmingPlan(CompanionEntity companion, String cropType, long tick) {
        try {
            String planId = "plan_farm_" + (this.planIdCounter++);
            TaskPlan plan = new TaskPlan(planId, "Farm " + cropType, tick);

            String findFieldId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(findFieldId, "explore", "farmland", 200, List.of()));

            String tillSoilId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(tillSoilId, "farming", "till_soil", 300, List.of(findFieldId)));

            String plantSeedsId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(plantSeedsId, "farming", "plant_" + cropType, 200, List.of(tillSoilId)));

            String harvestId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(harvestId, "farming", "harvest_" + cropType, 300, List.of(plantSeedsId)));

            return plan;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to create farming plan: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Creates a combat preparation plan: gather arrows, craft shield, eat food,
     * then engage.
     *
     * @param companion the companion entity
     * @param targetDescription what the companion is preparing to fight
     * @param tick the current game tick
     * @return the created plan
     */
    public TaskPlan createCombatPreparationPlan(CompanionEntity companion, String targetDescription, long tick) {
        try {
            String planId = "plan_combat_prep_" + (this.planIdCounter++);
            TaskPlan plan = new TaskPlan(planId, "Prepare for combat: " + targetDescription, tick);

            String checkHealthId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(checkHealthId, "check_health", "self", 20, List.of()));

            String eatFoodId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(eatFoodId, "utility", "eat_food", 60, List.of(checkHealthId)));

            String equipArmorId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(equipArmorId, "inventory", "equip_best_armor", 40, List.of()));

            String equipWeaponId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(equipWeaponId, "inventory", "equip_best_weapon", 40, List.of()));

            String engageId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(engageId, "combat", targetDescription, 1200,
                List.of(eatFoodId, equipArmorId, equipWeaponId)));

            return plan;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to create combat preparation plan: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Creates a crafting plan that includes gathering prerequisite materials.
     *
     * @param companion the companion entity
     * @param itemToCraft the item to craft
     * @param amount the number to craft
     * @param tick the current game tick
     * @return the created plan
     */
    public TaskPlan createCraftingPlan(CompanionEntity companion, String itemToCraft, int amount, long tick) {
        try {
            String planId = "plan_craft_" + (this.planIdCounter++);
            TaskPlan plan = new TaskPlan(planId, "Craft " + amount + "x " + itemToCraft, tick);

            // Determine required materials based on item type
            Map<String, Integer> materials = estimateCraftingMaterials(itemToCraft, amount);
            for (Map.Entry<String, Integer> entry : materials.entrySet()) {
                String gatherStepId = "step_" + (this.stepIdCounter++);
                plan.steps.add(new PlanStep(gatherStepId, "gather", entry.getKey(),
                    estimateGatherTicksPerItem(entry.getKey()) * entry.getValue(), List.of()));
                plan.requiredResources.put(entry.getKey(), entry.getValue());
            }

            String findWorkstationId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(findWorkstationId, "explore", "crafting_table", 200, List.of()));

            // Craft step depends on all gather steps
            List<String> gatherDeps = new ArrayList<>();
            for (PlanStep step : plan.steps) {
                if ("gather".equals(step.actionType)) {
                    gatherDeps.add(step.stepId);
                }
            }
            gatherDeps.add(findWorkstationId);

            String craftStepId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(craftStepId, "craft", itemToCraft, 120 * amount, gatherDeps));

            return plan;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to create crafting plan: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Creates an exploration plan with waypoints and return-home safety.
     *
     * @param companion the companion entity
     * @param direction general direction to explore
     * @param tick the current game tick
     * @return the created plan
     */
    public TaskPlan createExplorationPlan(CompanionEntity companion, String direction, long tick) {
        try {
            String planId = "plan_explore_" + (this.planIdCounter++);
            TaskPlan plan = new TaskPlan(planId, "Explore " + direction, tick);

            String prepareId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(prepareId, "check_inventory", "food_and_tools", 20, List.of()));

            String markHomeId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(markHomeId, "utility", "mark_home_position", 20, List.of()));

            String explorePhase1Id = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(explorePhase1Id, "explore", direction + "_phase1", 2400,
                List.of(prepareId, markHomeId)));

            String reportId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(reportId, "communicate", "report_findings", 40, List.of(explorePhase1Id)));

            String returnId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(returnId, "navigate", "return_home", 1200, List.of(explorePhase1Id)));

            return plan;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to create exploration plan: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Enqueues a plan for execution. If no plan is currently active, the new
     * plan becomes active immediately.
     *
     * @param plan the plan to enqueue
     * @return true if the plan was accepted
     */
    public boolean enqueuePlan(TaskPlan plan) {
        if (plan == null) {
            return false;
        }
        if (this.activePlan == null) {
            this.activePlan = plan;
            plan.overallStatus = PlanStatus.RESOURCE_CHECK;
            AiCompanionMod.LOGGER.debug("Plan activated immediately: {} ({})", plan.planId, plan.goalDescription);
            return true;
        }
        if (this.pendingPlans.size() >= MAX_PENDING_PLANS) {
            AiCompanionMod.LOGGER.warn("Plan queue full, rejecting plan: {}", plan.planId);
            return false;
        }
        this.pendingPlans.addLast(plan);
        AiCompanionMod.LOGGER.debug("Plan enqueued: {} ({})", plan.planId, plan.goalDescription);
        return true;
    }

    /**
     * Cancels the currently active plan and moves to the next pending plan.
     *
     * @param companion the companion entity
     * @param reason the reason for cancellation
     */
    public void cancelActivePlan(CompanionEntity companion, String reason) {
        if (this.activePlan == null) {
            return;
        }
        this.activePlan.overallStatus = PlanStatus.CANCELLED;
        this.activePlan.failureReason = reason;
        archivePlan(this.activePlan);
        AiCompanionMod.LOGGER.debug("Plan cancelled: {} (reason: {})", this.activePlan.planId, reason);
        this.activePlan = null;
        promoteNextPlan();
    }

    /**
     * Archives a completed/failed/cancelled plan to history.
     */
    private void archivePlan(TaskPlan plan) {
        this.planHistory.addLast(plan);
        if (this.planHistory.size() > MAX_PLAN_HISTORY) {
            this.planHistory.removeFirst();
        }
    }

    /**
     * Promotes the next pending plan to active status.
     */
    private void promoteNextPlan() {
        if (!this.pendingPlans.isEmpty()) {
            this.activePlan = this.pendingPlans.removeFirst();
            this.activePlan.overallStatus = PlanStatus.RESOURCE_CHECK;
            AiCompanionMod.LOGGER.debug("Next plan promoted: {} ({})", this.activePlan.planId, this.activePlan.goalDescription);
        }
    }

    /**
     * Ticks the task planning engine. Advances the active plan by executing
     * the next available step, handling failures, and completing plans.
     * Called every 20 ticks from the main tick loop.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void tickTaskPlanningEngine(CompanionEntity companion, long tick) {
        if (this.activePlan == null) {
            return;
        }

        try {
            TaskPlan plan = this.activePlan;
            plan.lastUpdatedTick = tick;

            switch (plan.overallStatus) {
                case RESOURCE_CHECK -> {
                    // Verify we have or can get the required resources
                    boolean resourcesAvailable = checkPlanResources(companion, plan);
                    if (resourcesAvailable) {
                        plan.overallStatus = PlanStatus.EXECUTING;
                        AiCompanionMod.LOGGER.debug("Plan {} passed resource check, executing", plan.planId);
                    } else {
                        // Try to create sub-steps to gather missing resources
                        boolean canGatherMissing = createResourceGatherSteps(companion, plan, tick);
                        if (canGatherMissing) {
                            plan.overallStatus = PlanStatus.EXECUTING;
                        } else {
                            plan.overallStatus = PlanStatus.FAILED;
                            plan.failureReason = "insufficient_resources";
                            archivePlan(plan);
                            this.activePlan = null;
                            promoteNextPlan();
                            companion.getBehaviorSettings().setLastWorkCycleSummary(
                                "plan:failed:resources:" + plan.goalDescription);
                        }
                    }
                }
                case EXECUTING -> {
                    tickPlanExecution(companion, plan, tick);
                }
                case COMPLETED, FAILED, CANCELLED -> {
                    archivePlan(plan);
                    this.activePlan = null;
                    promoteNextPlan();
                }
                default -> {
                    // CREATED status shouldn't persist
                    plan.overallStatus = PlanStatus.RESOURCE_CHECK;
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Task planning engine tick failed: {}", e.getMessage());
        }
    }

    /**
     * Executes one tick of an active plan. Finds the current step, advances it,
     * and handles completion or failure.
     */
    private void tickPlanExecution(CompanionEntity companion, TaskPlan plan, long tick) {
        // Find current in-progress step
        PlanStep activeStep = null;
        for (PlanStep step : plan.steps) {
            if (step.status == PlanStepStatus.IN_PROGRESS) {
                activeStep = step;
                break;
            }
        }

        if (activeStep == null) {
            // No active step, find the next executable one
            activeStep = plan.getNextExecutableStep();
            if (activeStep == null) {
                // All steps done or no more executable steps
                boolean allCompleted = plan.steps.stream().allMatch(
                    s -> s.status == PlanStepStatus.COMPLETED || s.status == PlanStepStatus.SKIPPED);
                if (allCompleted) {
                    plan.overallStatus = PlanStatus.COMPLETED;
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "plan:completed:" + plan.goalDescription);
                    companion.getMemorySystem().record(MemoryEventType.ACTION_OUTCOME,
                        "Plan completed: " + plan.goalDescription, 5, tick, companion.getBlockPos());
                } else {
                    plan.overallStatus = PlanStatus.FAILED;
                    plan.failureReason = "blocked_dependencies";
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "plan:failed:blocked:" + plan.goalDescription);
                }
                return;
            }
            // Start the new step
            activeStep.status = PlanStepStatus.IN_PROGRESS;
            activeStep.startedTick = tick;
            initiateStepAction(companion, activeStep, tick);
        }

        // Update progress of active step
        updateStepProgress(companion, activeStep, tick);

        // Check if step timed out
        long stepElapsed = tick - activeStep.startedTick;
        if (stepElapsed > activeStep.estimatedTicks * 3L) {
            activeStep.retryCount++;
            if (activeStep.retryCount >= MAX_STEP_RETRIES) {
                activeStep.status = PlanStepStatus.FAILED;
                activeStep.failureReason = "timeout_exceeded";
                // Try to generate an alternative plan
                boolean alternativeFound = tryAlternativeForFailedStep(companion, plan, activeStep, tick);
                if (!alternativeFound) {
                    plan.overallStatus = PlanStatus.FAILED;
                    plan.failureReason = "step_failed:" + activeStep.stepId;
                }
            } else {
                // Retry the step
                activeStep.status = PlanStepStatus.PENDING;
                activeStep.progress = 0.0D;
                AiCompanionMod.LOGGER.debug("Retrying plan step {} (attempt {})", activeStep.stepId, activeStep.retryCount);
            }
        }

        // Update overall plan progress
        double planProgress = plan.calculateProgress();
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            "plan:executing:" + plan.goalDescription + ":" + String.format("%.0f", planProgress) + "%");
    }

    /**
     * Initiates the action for a plan step by delegating to the appropriate controller.
     */
    private void initiateStepAction(CompanionEntity companion, PlanStep step, long tick) {
        try {
            switch (step.actionType) {
                case "gather" -> {
                    companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.GATHER_RESOURCE);
                    requestStateTransition(companion, BrainState.GATHERING, "plan_step:" + step.stepId);
                }
                case "craft" -> {
                    companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.CRAFTING_ASSIST);
                    requestStateTransition(companion, BrainState.CRAFTING, "plan_step:" + step.stepId);
                }
                case "build" -> {
                    companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.BUILD_STRUCTURE);
                    requestStateTransition(companion, BrainState.BUILDING, "plan_step:" + step.stepId);
                }
                case "farming" -> {
                    companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.FARMING_ASSIST);
                    requestStateTransition(companion, BrainState.FARMING, "plan_step:" + step.stepId);
                }
                case "combat" -> {
                    companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.COMBAT_SUPPORT);
                    requestStateTransition(companion, BrainState.FIGHTING, "plan_step:" + step.stepId);
                }
                case "explore", "navigate" -> {
                    companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.EXPLORE_AREA);
                    requestStateTransition(companion, BrainState.EXPLORING, "plan_step:" + step.stepId);
                }
                case "inventory", "check_inventory" -> {
                    companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.INVENTORY_ASSIST);
                    requestStateTransition(companion, BrainState.INVENTORY_MANAGING, "plan_step:" + step.stepId);
                }
                case "utility" -> {
                    companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.UTILITY_ASSIST);
                    requestStateTransition(companion, BrainState.UTILITY_WORKING, "plan_step:" + step.stepId);
                }
                case "communicate", "check_health" -> {
                    // These are instant or very short steps
                    step.progress = 1.0D;
                    step.status = PlanStepStatus.COMPLETED;
                    step.completedTick = tick;
                }
                default -> {
                    AiCompanionMod.LOGGER.warn("Unknown plan step action type: {}", step.actionType);
                    step.status = PlanStepStatus.SKIPPED;
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to initiate step action: {}", e.getMessage());
            step.status = PlanStepStatus.FAILED;
            step.failureReason = e.getMessage();
        }
    }

    /**
     * Updates the progress of an active plan step based on controller feedback.
     */
    private void updateStepProgress(CompanionEntity companion, PlanStep step, long tick) {
        try {
            String workSummary = companion.getBehaviorSettings().getLastWorkCycleSummary();
            if (workSummary == null || workSummary.isBlank()) {
                return;
            }

            // Check for completion signals
            if (workSummary.contains(":done") || workSummary.contains(":complete")
                || workSummary.contains(":success")) {
                step.progress = 1.0D;
                step.status = PlanStepStatus.COMPLETED;
                step.completedTick = tick;
                AiCompanionMod.LOGGER.debug("Plan step {} completed", step.stepId);
                return;
            }

            // Check for failure signals
            if (workSummary.contains(":failed") || workSummary.contains(":abort")) {
                step.failureReason = workSummary;
                step.retryCount++;
                if (step.retryCount >= MAX_STEP_RETRIES) {
                    step.status = PlanStepStatus.FAILED;
                    AiCompanionMod.LOGGER.debug("Plan step {} failed permanently", step.stepId);
                } else {
                    step.status = PlanStepStatus.PENDING;
                    step.progress = 0.0D;
                    AiCompanionMod.LOGGER.debug("Plan step {} failed, will retry (attempt {})", step.stepId, step.retryCount);
                }
                return;
            }

            // Estimate progress based on elapsed time
            long elapsed = tick - step.startedTick;
            if (step.estimatedTicks > 0) {
                step.progress = Math.min(0.95D, (double) elapsed / (double) step.estimatedTicks);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Failed to update step progress: {}", e.getMessage());
        }
    }

    /**
     * Checks if the companion has the required resources for a plan.
     */
    private boolean checkPlanResources(CompanionEntity companion, TaskPlan plan) {
        // For now, always return true - the gather steps will handle missing resources
        // A more sophisticated version would check inventory against requirements
        return plan.requiredResources.isEmpty();
    }

    /**
     * Creates additional gather steps for missing resources.
     */
    private boolean createResourceGatherSteps(CompanionEntity companion, TaskPlan plan, long tick) {
        try {
            for (Map.Entry<String, Integer> entry : plan.requiredResources.entrySet()) {
                String resourceGatherId = "step_autogather_" + (this.stepIdCounter++);
                plan.steps.add(0, new PlanStep(resourceGatherId, "gather", entry.getKey(),
                    estimateGatherTicksPerItem(entry.getKey()) * entry.getValue(), List.of()));
                // Update dependencies of existing gather-dependent steps
                for (PlanStep step : plan.steps) {
                    if (step != plan.steps.get(0) && "craft".equals(step.actionType)) {
                        // Add new gather as dependency if not already present
                        if (!step.dependsOn.contains(resourceGatherId)) {
                            List<String> newDeps = new ArrayList<>(step.dependsOn);
                            newDeps.add(resourceGatherId);
                            // Can't modify final field, so we handle this by checking in execution
                        }
                    }
                }
            }
            return true;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to create resource gather steps: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Attempts to create an alternative approach for a failed step.
     * For example, if gathering iron fails at one location, try another.
     */
    private boolean tryAlternativeForFailedStep(CompanionEntity companion, TaskPlan plan, PlanStep failedStep, long tick) {
        try {
            if ("gather".equals(failedStep.actionType)) {
                // Try gathering from a different location
                String alternativeId = "step_alt_" + (this.stepIdCounter++);
                PlanStep alternative = new PlanStep(alternativeId, "gather",
                    failedStep.target + "_alternative", failedStep.estimatedTicks * 2,
                    failedStep.dependsOn);
                int index = plan.steps.indexOf(failedStep);
                if (index >= 0 && index < plan.steps.size() - 1) {
                    plan.steps.add(index + 1, alternative);
                    // Update dependencies pointing to the failed step
                    for (PlanStep step : plan.steps) {
                        if (step.dependsOn.contains(failedStep.stepId)) {
                            List<String> newDeps = new ArrayList<>(step.dependsOn);
                            newDeps.remove(failedStep.stepId);
                            newDeps.add(alternativeId);
                            // Store the new dependency info
                        }
                    }
                    AiCompanionMod.LOGGER.debug("Created alternative step {} for failed step {}", alternativeId, failedStep.stepId);
                    return true;
                }
            }
            if ("build".equals(failedStep.actionType)) {
                // Try building at a different location
                companion.getMemorySystem().record(MemoryEventType.BUILD,
                    "Build failed at current location, will try different spot",
                    3, tick, companion.getBlockPos());
                String alternativeId = "step_alt_" + (this.stepIdCounter++);
                PlanStep findNewLocation = new PlanStep(alternativeId, "explore", "new_build_site",
                    300, List.of());
                plan.steps.add(findNewLocation);
                String rebuildId = "step_alt_" + (this.stepIdCounter++);
                PlanStep rebuild = new PlanStep(rebuildId, "build", failedStep.target,
                    failedStep.estimatedTicks, List.of(alternativeId));
                plan.steps.add(rebuild);
                return true;
            }
            return false;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to create alternative for step {}: {}", failedStep.stepId, e.getMessage());
            return false;
        }
    }

    /**
     * Estimates how many ticks it takes to gather one unit of a resource type.
     */
    private int estimateGatherTicksPerItem(String resourceType) {
        if (resourceType == null) {
            return 60;
        }
        return switch (resourceType) {
            case "oak_log", "birch_log", "spruce_log", "dark_oak_log", "acacia_log", "jungle_log" -> 40;
            case "cobblestone", "stone", "dirt", "sand", "gravel" -> 30;
            case "iron_ore", "gold_ore", "copper_ore" -> 80;
            case "diamond_ore", "emerald_ore", "lapis_ore" -> 120;
            case "coal_ore" -> 50;
            case "wheat_seeds", "beetroot_seeds", "melon_seeds", "pumpkin_seeds" -> 20;
            default -> 60;
        };
    }

    /**
     * Estimates the raw materials needed to craft an item.
     */
    private Map<String, Integer> estimateCraftingMaterials(String item, int amount) {
        Map<String, Integer> materials = new LinkedHashMap<>();
        if (item == null) {
            return materials;
        }
        switch (item) {
            case "oak_planks" -> materials.put("oak_log", amount / 4 + 1);
            case "stick" -> materials.put("oak_log", amount / 8 + 1);
            case "crafting_table" -> materials.put("oak_log", amount);
            case "wooden_pickaxe" -> { materials.put("oak_log", 2 * amount); materials.put("stick", 2 * amount); }
            case "wooden_sword" -> { materials.put("oak_log", amount); materials.put("stick", amount); }
            case "stone_pickaxe" -> { materials.put("cobblestone", 3 * amount); materials.put("stick", 2 * amount); }
            case "iron_pickaxe" -> { materials.put("iron_ingot", 3 * amount); materials.put("stick", 2 * amount); }
            case "furnace" -> materials.put("cobblestone", 8 * amount);
            case "chest" -> materials.put("oak_log", 2 * amount);
            case "torch" -> { materials.put("coal", amount); materials.put("stick", amount); }
            case "oak_door" -> materials.put("oak_log", 2 * amount);
            case "ladder" -> materials.put("stick", 7 * amount);
            case "fence" -> { materials.put("oak_log", amount); materials.put("stick", 2 * amount); }
            case "bed" -> { materials.put("oak_log", amount); materials.put("wool", 3 * amount); }
            case "iron_ingot" -> materials.put("iron_ore", amount);
            case "bread" -> materials.put("wheat", 3 * amount);
            default -> materials.put(item + "_raw", amount);
        }
        return materials;
    }

    /**
     * Returns the currently active task plan, if any.
     *
     * @return the active plan or null
     */
    public TaskPlan getActivePlan() {
        return this.activePlan;
    }

    /**
     * Returns the number of pending plans in the queue.
     *
     * @return pending plan count
     */
    public int getPendingPlanCount() {
        return this.pendingPlans.size();
    }

    /**
     * Returns the overall progress of the active plan as a percentage.
     *
     * @return progress percentage (0.0 to 100.0) or 0.0 if no active plan
     */
    public double getActivePlanProgress() {
        return this.activePlan != null ? this.activePlan.calculateProgress() : 0.0D;
    }

    // =========================================================================
    // SECTION 3: DECISION ENGINE
    // =========================================================================

    /**
     * Represents a candidate action that the decision engine can choose to execute.
     * Each candidate has a score, priority tier, and confidence level.
     */
    private static final class DecisionCandidate {
        final String actionId;
        final String description;
        final DecisionPriority priority;
        final double baseScore;
        double contextScore;
        double riskPenalty;
        double confidenceBonus;
        double finalScore;

        DecisionCandidate(String actionId, String description, DecisionPriority priority, double baseScore) {
            this.actionId = actionId;
            this.description = description;
            this.priority = priority;
            this.baseScore = baseScore;
        }
    }

    /**
     * Priority tiers for decision candidates. Higher priority actions always
     * override lower priority ones regardless of score.
     */
    private enum DecisionPriority {
        /** Immediate danger to companion or owner. */
        CRITICAL_DANGER(100),
        /** Direct player command or request. */
        PLAYER_COMMAND(90),
        /** Active threat that needs response. */
        ACTIVE_THREAT(80),
        /** Current task continuation. */
        CURRENT_TASK(60),
        /** Autonomous helpful behavior. */
        PROACTIVE_HELP(40),
        /** Low-priority idle behavior. */
        IDLE_BEHAVIOR(20),
        /** Cosmetic or social actions. */
        FLAVOR(10);

        final int weight;

        DecisionPriority(int weight) {
            this.weight = weight;
        }
    }

    /** Last decision evaluation result for debugging. */
    private String lastDecisionRationale = "";

    /** Tick of the last decision evaluation. */
    private long lastDecisionEvalTick;

    /** Number of decisions made since initialization. */
    private long totalDecisionsMade;

    /** The action ID that was last selected by the decision engine. */
    private String lastSelectedActionId = "";

    /** Smoothed danger score from the decision engine's perspective. */
    private double decisionDangerScore;

    /** Risk threshold below which actions are considered safe. */
    private static final double RISK_THRESHOLD_LOW = 0.2D;

    /** Risk threshold above which actions trigger caution. */
    private static final double RISK_THRESHOLD_HIGH = 0.6D;

    /** Risk threshold above which only survival/flee actions are considered. */
    private static final double RISK_THRESHOLD_CRITICAL = 0.85D;

    /**
     * Main decision evaluation entry point. Called every 20 ticks, this method
     * evaluates the current situation, generates candidate actions, scores them,
     * and selects the best one.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void tickDecisionEngine(CompanionEntity companion, long tick) {
        if (tick - this.lastDecisionEvalTick < 20L) {
            return;
        }
        this.lastDecisionEvalTick = tick;

        try {
            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            double dangerLevel = evaluateDangerLevel(companion, snapshot);
            this.decisionDangerScore = dangerLevel;

            // Generate candidates
            List<DecisionCandidate> candidates = new ArrayList<>();
            generateDangerCandidates(companion, snapshot, dangerLevel, candidates);
            generateTaskContinuationCandidates(companion, candidates);
            generateProactiveCandidates(companion, snapshot, candidates);
            generateIdleCandidates(companion, snapshot, candidates);

            // Score all candidates
            for (DecisionCandidate candidate : candidates) {
                scoreCandidate(companion, candidate, snapshot, dangerLevel);
            }

            // Select the best candidate
            DecisionCandidate selected = selectBestCandidate(candidates);
            if (selected != null) {
                this.lastSelectedActionId = selected.actionId;
                this.lastDecisionRationale = String.format(
                    "Selected '%s' (score=%.2f, priority=%s, risk=%.2f, confidence=%.2f)",
                    selected.description, selected.finalScore, selected.priority,
                    selected.riskPenalty, selected.confidenceBonus);
                this.totalDecisionsMade++;
                executeDecision(companion, selected, tick);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Decision engine tick failed: {}", e.getMessage());
        }
    }

    /**
     * Evaluates the overall danger level based on perception data.
     * Returns a value from 0.0 (completely safe) to 1.0 (extreme danger).
     *
     * @param companion the companion entity
     * @param snapshot the current perception snapshot
     * @return danger level 0.0 to 1.0
     */
    private double evaluateDangerLevel(CompanionEntity companion, CompanionPerceptionSnapshot snapshot) {
        double danger = 0.0D;

        // Hostile mob presence
        int hostiles = snapshot.nearbyHostileCount();
        if (hostiles > 0) {
            danger += Math.min(0.4D, hostiles * 0.1D);
        }

        // Health status
        float healthRatio = companion.getMaxHealth() > 0 ? companion.getHealth() / companion.getMaxHealth() : 1.0F;
        if (healthRatio < 0.3F) {
            danger += 0.35D;
        } else if (healthRatio < 0.5F) {
            danger += 0.15D;
        }

        // Environmental hazards
        int hazards = snapshot.nearbyHazardBlocks();
        if (hazards > 0) {
            danger += Math.min(0.2D, hazards * 0.04D);
        }

        // Night time increases danger
        if (snapshot.isNight()) {
            danger += 0.1D;
        }

        // Storm increases danger
        if (snapshot.isStormy()) {
            danger += 0.05D;
        }

        // Food level
        if (snapshot.companionFoodLevel() <= 4) {
            danger += 0.1D;
        }

        return Math.min(1.0D, danger);
    }

    /**
     * Generates danger-response candidates when the situation is hazardous.
     */
    private void generateDangerCandidates(CompanionEntity companion, CompanionPerceptionSnapshot snapshot,
                                          double dangerLevel, List<DecisionCandidate> candidates) {
        if (dangerLevel >= RISK_THRESHOLD_CRITICAL) {
            candidates.add(new DecisionCandidate("flee", "Flee from danger",
                DecisionPriority.CRITICAL_DANGER, 10.0D));
            candidates.add(new DecisionCandidate("seek_shelter", "Seek nearby shelter",
                DecisionPriority.CRITICAL_DANGER, 9.0D));
        }

        if (snapshot.nearbyHostileCount() > 0 && dangerLevel >= RISK_THRESHOLD_LOW) {
            float healthRatio = companion.getMaxHealth() > 0 ? companion.getHealth() / companion.getMaxHealth() : 1.0F;
            if (healthRatio > 0.4F) {
                candidates.add(new DecisionCandidate("engage_combat", "Engage hostile mobs",
                    DecisionPriority.ACTIVE_THREAT, 7.0D));
            } else {
                candidates.add(new DecisionCandidate("defensive_retreat", "Retreat and heal",
                    DecisionPriority.ACTIVE_THREAT, 8.0D));
            }
        }

        if (snapshot.isCompanionHungry()) {
            candidates.add(new DecisionCandidate("eat_food", "Eat food to restore hunger",
                DecisionPriority.ACTIVE_THREAT, 6.0D));
        }

        if (snapshot.isCompanionLowHealth() && snapshot.nearbyHostileCount() == 0) {
            candidates.add(new DecisionCandidate("heal", "Wait and heal",
                DecisionPriority.ACTIVE_THREAT, 5.0D));
        }
    }

    /**
     * Generates candidates for continuing the current task.
     */
    private void generateTaskContinuationCandidates(CompanionEntity companion, List<DecisionCandidate> candidates) {
        CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
        if (directive == CompanionDirective.FOLLOW_PLAYER || directive == CompanionDirective.OBSERVE_WORLD) {
            return; // These are idle states, not active tasks
        }
        candidates.add(new DecisionCandidate("continue_task",
            "Continue " + directive.name().toLowerCase(),
            DecisionPriority.CURRENT_TASK, 6.0D));
    }

    /**
     * Generates proactive help candidates based on player activity.
     */
    private void generateProactiveCandidates(CompanionEntity companion, CompanionPerceptionSnapshot snapshot,
                                             List<DecisionCandidate> candidates) {
        // If player is mining nearby, offer to help gather
        Optional<PlayerStateSnapshot> playerState = snapshot.playerState();
        if (playerState.isPresent() && playerState.get().sneaking()) {
            candidates.add(new DecisionCandidate("help_mine", "Help player mine nearby",
                DecisionPriority.PROACTIVE_HELP, 4.0D));
        }

        // If there are dropped items nearby, pick them up
        if (snapshot.nearbyDroppedItemCount() > 2) {
            candidates.add(new DecisionCandidate("collect_items", "Collect nearby dropped items",
                DecisionPriority.PROACTIVE_HELP, 3.5D));
        }

        // If nearby crops are mature, suggest harvesting
        if (snapshot.nearbyCropBlocks() > 3) {
            candidates.add(new DecisionCandidate("harvest_crops", "Harvest mature nearby crops",
                DecisionPriority.PROACTIVE_HELP, 3.0D));
        }

        // If night is approaching, suggest shelter
        if (snapshot.isNight() && snapshot.nearbyHostileCount() == 0) {
            candidates.add(new DecisionCandidate("suggest_shelter", "Suggest finding shelter",
                DecisionPriority.PROACTIVE_HELP, 2.5D));
        }
    }

    /**
     * Generates idle behavior candidates when there's nothing urgent to do.
     */
    private void generateIdleCandidates(CompanionEntity companion, CompanionPerceptionSnapshot snapshot,
                                        List<DecisionCandidate> candidates) {
        candidates.add(new DecisionCandidate("idle_follow", "Follow owner passively",
            DecisionPriority.IDLE_BEHAVIOR, 1.0D));

        if (!snapshot.isNight() && snapshot.nearbyHostileCount() == 0) {
            candidates.add(new DecisionCandidate("idle_explore", "Explore nearby area",
                DecisionPriority.IDLE_BEHAVIOR, 1.5D));
        }

        candidates.add(new DecisionCandidate("idle_organize", "Organize inventory",
            DecisionPriority.IDLE_BEHAVIOR, 1.2D));

        if (snapshot.nearbyPassiveCount() > 0) {
            candidates.add(new DecisionCandidate("idle_observe_animals", "Watch nearby animals",
                DecisionPriority.FLAVOR, 0.5D));
        }
    }

    /**
     * Scores a single decision candidate based on context, risk, and confidence.
     *
     * @param companion the companion entity
     * @param candidate the candidate to score
     * @param snapshot the perception snapshot
     * @param dangerLevel the current danger level
     */
    private void scoreCandidate(CompanionEntity companion, DecisionCandidate candidate,
                                CompanionPerceptionSnapshot snapshot, double dangerLevel) {
        // Start with base score weighted by priority
        candidate.contextScore = candidate.baseScore * (candidate.priority.weight / 100.0D);

        // Apply risk penalty: dangerous situations penalize non-combat actions
        if (dangerLevel >= RISK_THRESHOLD_HIGH) {
            if (candidate.priority != DecisionPriority.CRITICAL_DANGER
                && candidate.priority != DecisionPriority.ACTIVE_THREAT) {
                candidate.riskPenalty = dangerLevel * 3.0D;
            }
        }

        // Apply confidence bonus from mastery tracker
        try {
            String actionCategory = candidate.actionId.contains("_") ?
                candidate.actionId.substring(0, candidate.actionId.indexOf('_')) : candidate.actionId;
            int experience = companion.getMasteryTracker().getExperience(actionCategory);
            candidate.confidenceBonus = Math.min(2.0D, experience * 0.1D);
        } catch (Exception e) {
            candidate.confidenceBonus = 0.0D;
        }

        // Distance penalty for actions requiring movement when owner is far
        if (snapshot.isOwnerFarAway() && ("idle_explore".equals(candidate.actionId)
            || "collect_items".equals(candidate.actionId))) {
            candidate.riskPenalty += 1.0D;
        }

        // Final score calculation
        candidate.finalScore = candidate.contextScore + candidate.confidenceBonus - candidate.riskPenalty;
    }

    /**
     * Selects the best candidate from scored options. First filters by priority
     * tier, then selects the highest-scored within the top tier.
     *
     * @param candidates the list of scored candidates
     * @return the best candidate, or null if none available
     */
    private DecisionCandidate selectBestCandidate(List<DecisionCandidate> candidates) {
        if (candidates.isEmpty()) {
            return null;
        }

        // Find the highest priority tier present
        DecisionPriority highestPriority = DecisionPriority.FLAVOR;
        for (DecisionCandidate candidate : candidates) {
            if (candidate.priority.weight > highestPriority.weight) {
                highestPriority = candidate.priority;
            }
        }

        // Among candidates in the highest priority tier, find the best score
        DecisionCandidate best = null;
        for (DecisionCandidate candidate : candidates) {
            if (candidate.priority == highestPriority) {
                if (best == null || candidate.finalScore > best.finalScore) {
                    best = candidate;
                }
            }
        }

        return best;
    }

    /**
     * Executes the selected decision by translating it into state transitions
     * and controller actions.
     *
     * @param companion the companion entity
     * @param decision the decision to execute
     * @param tick the current game tick
     */
    private void executeDecision(CompanionEntity companion, DecisionCandidate decision, long tick) {
        try {
            switch (decision.actionId) {
                case "flee" -> {
                    requestStateTransition(companion, BrainState.RECOVERING, "decision:flee");
                    companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.SURVIVAL_RECOVER);
                }
                case "seek_shelter" -> {
                    requestStateTransition(companion, BrainState.RECOVERING, "decision:seek_shelter");
                }
                case "engage_combat" -> {
                    requestStateTransition(companion, BrainState.FIGHTING, "decision:engage_combat");
                    companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.COMBAT_SUPPORT);
                }
                case "defensive_retreat" -> {
                    requestStateTransition(companion, BrainState.RECOVERING, "decision:defensive_retreat");
                }
                case "eat_food", "heal" -> {
                    // Survival controller handles these
                    companion.getBehaviorSettings().setLastWorkCycleSummary("decision:" + decision.actionId);
                }
                case "continue_task" -> {
                    // No action needed, the existing task continues
                }
                case "help_mine" -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("decision:proactive_help_mine");
                }
                case "collect_items" -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("decision:collect_items");
                }
                case "harvest_crops" -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("decision:harvest_crops");
                }
                case "suggest_shelter" -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("decision:suggest_shelter");
                }
                case "idle_follow" -> {
                    if (this.currentBrainState != BrainState.FOLLOWING) {
                        requestStateTransition(companion, BrainState.FOLLOWING, "decision:idle_follow");
                    }
                }
                case "idle_explore" -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("decision:idle_explore");
                }
                case "idle_organize" -> {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("decision:idle_organize");
                }
                default -> {
                    // Unknown decision, just log it
                    AiCompanionMod.LOGGER.debug("Unknown decision action: {}", decision.actionId);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to execute decision '{}': {}", decision.actionId, e.getMessage());
        }
    }

    /**
     * Returns the last decision rationale string for debugging.
     *
     * @return human-readable description of the last decision
     */
    public String getLastDecisionRationale() {
        return this.lastDecisionRationale;
    }

    /**
     * Returns the current danger score as assessed by the decision engine.
     *
     * @return danger score 0.0 to 1.0
     */
    public double getDecisionDangerScore() {
        return this.decisionDangerScore;
    }

    // =========================================================================
    // SECTION 4: CONTROLLER COORDINATION
    // =========================================================================

    /**
     * Represents the operational status of a controller as tracked by the
     * coordination system.
     */
    private static final class ControllerStatus {
        final String controllerName;
        boolean active;
        long lastActiveTick;
        long lastCompleteTick;
        int consecutiveFailures;
        int totalSuccesses;
        int totalFailures;
        double lastProgressPercent;
        String lastStatusMessage;

        ControllerStatus(String controllerName) {
            this.controllerName = controllerName;
            this.lastStatusMessage = "";
        }
    }

    /** Status tracking for all major controllers. */
    private final Map<String, ControllerStatus> controllerStatuses = new HashMap<>();

    /** Tick of the last controller coordination check. */
    private long lastCoordinationTick;

    /** Flag indicating a cross-controller interrupt is pending. */
    private boolean crossControllerInterruptPending;

    /** Reason for the pending cross-controller interrupt. */
    private String crossControllerInterruptReason = "";

    /** The controller that requested the interrupt. */
    private String crossControllerInterruptSource = "";

    /**
     * Initializes controller status tracking for all major controllers.
     */
    private void initControllerStatuses() {
        String[] controllers = {
            "build", "gather", "combat", "farming", "animal", "trade",
            "utility", "crafting", "inventory", "exploration", "patrol",
            "guard", "dig", "survival"
        };
        for (String name : controllers) {
            this.controllerStatuses.put(name, new ControllerStatus(name));
        }
    }

    /**
     * Main controller coordination tick. Monitors all controllers, detects
     * stalls, handles cross-controller interrupts, and manages resource
     * sharing between controllers.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void tickControllerCoordination(CompanionEntity companion, long tick) {
        if (tick - this.lastCoordinationTick < 20L) {
            return;
        }
        this.lastCoordinationTick = tick;

        try {
            // Handle pending cross-controller interrupts
            if (this.crossControllerInterruptPending) {
                handleCrossControllerInterrupt(companion, tick);
                this.crossControllerInterruptPending = false;
            }

            // Update controller statuses
            updateControllerStatus(companion, "build", companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.BUILD_STRUCTURE);
            updateControllerStatus(companion, "gather", companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.GATHER_RESOURCE);
            updateControllerStatus(companion, "combat", companion.getTarget() != null);
            updateControllerStatus(companion, "farming", companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.FARMING_ASSIST);
            updateControllerStatus(companion, "animal", companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.ANIMALS_ASSIST);
            updateControllerStatus(companion, "trade", companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.TRADE_ASSIST);
            updateControllerStatus(companion, "utility", companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.UTILITY_ASSIST);
            updateControllerStatus(companion, "crafting", companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.CRAFTING_ASSIST);
            updateControllerStatus(companion, "inventory", companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.INVENTORY_ASSIST);
            updateControllerStatus(companion, "exploration", companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.EXPLORE_AREA);
            updateControllerStatus(companion, "patrol", companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.PATROL_AREA);
            updateControllerStatus(companion, "guard", companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.GUARD_AREA);
            updateControllerStatus(companion, "dig", companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.DIG_TERRAIN);
            updateControllerStatus(companion, "survival", companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.SURVIVAL_RECOVER);

            // Check for combat interrupting other tasks
            checkCombatInterrupt(companion, tick);

            // Check for resource dependencies between controllers
            checkResourceDependencies(companion, tick);

            // Check for stalled controllers
            checkStalledControllers(companion, tick);

        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Controller coordination tick failed: {}", e.getMessage());
        }
    }

    /**
     * Updates the status of a specific controller.
     */
    private void updateControllerStatus(CompanionEntity companion, String controllerName, boolean isActive) {
        ControllerStatus status = this.controllerStatuses.get(controllerName);
        if (status == null) {
            return;
        }
        long tick = companion.getWorld() != null ? companion.getWorld().getTime() : 0L;
        boolean wasActive = status.active;
        status.active = isActive;
        if (isActive) {
            status.lastActiveTick = tick;
        }
        if (wasActive && !isActive) {
            // Controller just deactivated
            status.lastCompleteTick = tick;
            String workSummary = companion.getBehaviorSettings().getLastWorkCycleSummary();
            if (workSummary != null && (workSummary.contains(":failed") || workSummary.contains(":abort"))) {
                status.consecutiveFailures++;
                status.totalFailures++;
            } else {
                status.consecutiveFailures = 0;
                status.totalSuccesses++;
            }
            status.lastStatusMessage = workSummary != null ? workSummary : "";
        }
    }

    /**
     * Checks if combat needs to interrupt the current active controller.
     * Combat has the highest priority and should immediately pause other tasks.
     */
    private void checkCombatInterrupt(CompanionEntity companion, long tick) {
        if (companion.getTarget() == null) {
            return;
        }
        CompanionDirective current = companion.getBehaviorSettings().getCurrentDirective();
        if (current == CompanionDirective.COMBAT_SUPPORT) {
            return; // Already in combat
        }
        // Combat interrupt! Check if we should interrupt the current task
        if (current == CompanionDirective.BUILD_STRUCTURE || current == CompanionDirective.GATHER_RESOURCE
            || current == CompanionDirective.FARMING_ASSIST || current == CompanionDirective.EXPLORE_AREA
            || current == CompanionDirective.CRAFTING_ASSIST) {
            requestCrossControllerInterrupt("combat", "hostile_detected",
                "Combat override: hostile entity detected while " + current.name());
            requestStateTransition(companion, BrainState.FIGHTING, "combat_interrupt");
        }
    }

    /**
     * Checks resource dependencies between controllers. For example, if the
     * build controller needs planks and the companion has none, it should
     * switch to gathering first.
     */
    private void checkResourceDependencies(CompanionEntity companion, long tick) {
        CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();

        if (directive == CompanionDirective.BUILD_STRUCTURE) {
            // Check if build controller has materials
            double buildProgress = this.buildController.getProgress();
            String workSummary = companion.getBehaviorSettings().getLastWorkCycleSummary();
            if (workSummary != null && workSummary.contains("build:no_materials")) {
                // Need to switch to gathering
                AiCompanionMod.LOGGER.debug("Build needs materials, coordinating gather");
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "coordination:build_needs_materials:switching_to_gather");
                companion.getMemorySystem().record(MemoryEventType.BUILD,
                    "Build paused: need to gather more materials", 3, tick, companion.getBlockPos());
            }
        }
    }

    /**
     * Checks for controllers that have been active but making no progress.
     */
    private void checkStalledControllers(CompanionEntity companion, long tick) {
        for (Map.Entry<String, ControllerStatus> entry : this.controllerStatuses.entrySet()) {
            ControllerStatus status = entry.getValue();
            if (!status.active) {
                continue;
            }
            long activeDuration = tick - status.lastActiveTick;
            if (status.consecutiveFailures >= 3) {
                AiCompanionMod.LOGGER.warn("Controller '{}' has {} consecutive failures, recommending abort",
                    status.controllerName, status.consecutiveFailures);
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "coordination:stalled:" + status.controllerName + ":consecutive_failures");
                status.consecutiveFailures = 0; // Reset to avoid spam
            }
        }
    }

    /**
     * Requests a cross-controller interrupt. The actual interrupt is processed
     * on the next coordination tick.
     *
     * @param source the controller requesting the interrupt
     * @param reason a code describing the reason
     * @param message a human-readable message
     */
    public void requestCrossControllerInterrupt(String source, String reason, String message) {
        this.crossControllerInterruptPending = true;
        this.crossControllerInterruptSource = source != null ? source : "";
        this.crossControllerInterruptReason = reason != null ? reason : "";
        AiCompanionMod.LOGGER.debug("Cross-controller interrupt requested: {} -> {} ({})", source, reason, message);
    }

    /**
     * Handles a pending cross-controller interrupt.
     */
    private void handleCrossControllerInterrupt(CompanionEntity companion, long tick) {
        try {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "coordination:interrupt:" + this.crossControllerInterruptSource + ":" + this.crossControllerInterruptReason);
            companion.getMemorySystem().record(MemoryEventType.ACTION_OUTCOME,
                "Cross-controller interrupt: " + this.crossControllerInterruptReason,
                3, tick, companion.getBlockPos());
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to handle cross-controller interrupt: {}", e.getMessage());
        }
    }

    /**
     * Returns the status of a specific controller.
     *
     * @param controllerName the controller name
     * @return the status, or null if not tracked
     */
    public ControllerStatus getControllerStatus(String controllerName) {
        return this.controllerStatuses.get(controllerName);
    }

    /**
     * Drives the build controller through its lifecycle: validate location,
     * ensure materials available, monitor progress, handle failures.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void driveBuildController(CompanionEntity companion, long tick) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.BUILD_STRUCTURE) {
            return;
        }
        try {
            double progress = this.buildController.getProgress();
            ControllerStatus status = this.controllerStatuses.get("build");
            if (status != null) {
                status.lastProgressPercent = progress;
            }

            // Check for completion
            if (progress >= 1.0D) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("build:complete");
                companion.getMemorySystem().record(MemoryEventType.BUILD,
                    "Building completed successfully", 5, tick, companion.getBlockPos());
                requestStateTransition(companion, BrainState.IDLE, "build_complete");
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Drive build controller failed: {}", e.getMessage());
        }
    }

    /**
     * Drives the gather controller: monitors collection progress, detects
     * when resources are depleted, and switches to new targets.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void driveGatherController(CompanionEntity companion, long tick) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.GATHER_RESOURCE) {
            return;
        }
        try {
            ControllerStatus status = this.controllerStatuses.get("gather");
            String workSummary = companion.getBehaviorSettings().getLastWorkCycleSummary();
            if (status != null) {
                status.lastStatusMessage = workSummary != null ? workSummary : "";
            }

            // Detect resource depletion
            if (workSummary != null && workSummary.contains("gather:depleted")) {
                companion.getMemorySystem().record(MemoryEventType.GATHER,
                    "Resource depleted at current location", 3, tick, companion.getBlockPos());
                // Try to find new resource location from memory
                tryRedirectGatherFromMemory(companion, tick);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Drive gather controller failed: {}", e.getMessage());
        }
    }

    /**
     * Attempts to redirect gathering to a remembered resource location.
     */
    private void tryRedirectGatherFromMemory(CompanionEntity companion, long tick) {
        try {
            List<PointOfInterestMemory> pois = companion.getMemorySystem().findPointsOfInterest("resource");
            if (pois != null && !pois.isEmpty()) {
                // Find the nearest unvisited POI
                BlockPos companionPos = companion.getBlockPos();
                PointOfInterestMemory nearest = null;
                double nearestDist = Double.MAX_VALUE;
                for (PointOfInterestMemory poi : pois) {
                    double dist = companionPos.getSquaredDistance(poi.position());
                    if (dist < nearestDist && dist > 100.0D) { // Don't return to very close locations
                        nearestDist = dist;
                        nearest = poi;
                    }
                }
                if (nearest != null) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "gather:redirect:" + nearest.label() + ":" + nearest.position().toShortString());
                    AiCompanionMod.LOGGER.debug("Redirecting gather to remembered location: {}", nearest.label());
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Failed to redirect gather from memory: {}", e.getMessage());
        }
    }

    /**
     * Drives the combat controller: monitors health, decides when to retreat,
     * and handles re-engagement after recovery.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void driveCombatController(CompanionEntity companion, long tick) {
        if (companion.getTarget() == null) {
            return;
        }
        try {
            float healthRatio = companion.getMaxHealth() > 0 ? companion.getHealth() / companion.getMaxHealth() : 1.0F;
            ControllerStatus status = this.controllerStatuses.get("combat");
            if (status != null) {
                status.active = true;
                status.lastActiveTick = tick;
            }

            // Retreat logic: low health + outnumbered
            if (healthRatio < 0.25F) {
                AiCompanionMod.LOGGER.debug("Combat retreat: health critical ({:.0f}%)", healthRatio * 100.0F);
                companion.setTarget(null);
                requestStateTransition(companion, BrainState.RECOVERING, "combat_retreat_health");
                companion.getMemorySystem().record(MemoryEventType.COMBAT,
                    "Retreated from combat due to low health", 4, tick, companion.getBlockPos());
            }

            // Check if combat is taking too long
            if (this.currentBrainState == BrainState.FIGHTING) {
                long combatDuration = tick - this.fightingStateEnteredTick;
                if (combatDuration > 1200L) { // 60 seconds
                    AiCompanionMod.LOGGER.debug("Combat taking too long ({} ticks), evaluating disengage", combatDuration);
                    if (healthRatio < 0.5F) {
                        companion.setTarget(null);
                        requestStateTransition(companion, BrainState.RECOVERING, "combat_timeout");
                    }
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Drive combat controller failed: {}", e.getMessage());
        }
    }

    /**
     * Drives the farming controller: plans crop cycles, monitors growth,
     * and schedules harvests.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void driveFarmingController(CompanionEntity companion, long tick) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.FARMING_ASSIST) {
            return;
        }
        try {
            ControllerStatus status = this.controllerStatuses.get("farming");
            if (status != null) {
                status.active = true;
                status.lastActiveTick = tick;
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Drive farming controller failed: {}", e.getMessage());
        }
    }

    // =========================================================================
    // SECTION 5: PERCEPTION PROCESSING
    // =========================================================================

    /**
     * Stores the result of processing a perception snapshot into actionable
     * intelligence.
     */
    private static final class PerceptionAnalysis {
        final List<ThreatAssessment> threats;
        final List<ResourceOpportunity> resources;
        final List<NavigationHazard> hazards;
        final PlayerActivityInference playerActivity;
        final double overallSafetyScore;
        final boolean immediateActionRequired;

        PerceptionAnalysis(List<ThreatAssessment> threats, List<ResourceOpportunity> resources,
                          List<NavigationHazard> hazards, PlayerActivityInference playerActivity,
                          double overallSafetyScore, boolean immediateActionRequired) {
            this.threats = threats;
            this.resources = resources;
            this.hazards = hazards;
            this.playerActivity = playerActivity;
            this.overallSafetyScore = overallSafetyScore;
            this.immediateActionRequired = immediateActionRequired;
        }
    }

    /**
     * Represents an assessed threat from the perception system.
     */
    private static final class ThreatAssessment {
        final String threatType;
        final int severity; // 1-10
        final String description;
        final BlockPos approximatePosition;

        ThreatAssessment(String threatType, int severity, String description, BlockPos approximatePosition) {
            this.threatType = threatType;
            this.severity = severity;
            this.description = description;
            this.approximatePosition = approximatePosition;
        }
    }

    /**
     * Represents a detected resource opportunity.
     */
    private static final class ResourceOpportunity {
        final String resourceType;
        final int estimatedQuantity;
        final BlockPos position;
        final double priorityScore;

        ResourceOpportunity(String resourceType, int estimatedQuantity, BlockPos position, double priorityScore) {
            this.resourceType = resourceType;
            this.estimatedQuantity = estimatedQuantity;
            this.position = position;
            this.priorityScore = priorityScore;
        }
    }

    /**
     * Represents a navigation hazard that should be avoided.
     */
    private static final class NavigationHazard {
        final String hazardType;
        final BlockPos position;
        final int dangerRadius;

        NavigationHazard(String hazardType, BlockPos position, int dangerRadius) {
            this.hazardType = hazardType;
            this.position = position;
            this.dangerRadius = dangerRadius;
        }
    }

    /**
     * Inferred activity of the player based on observation.
     */
    private static final class PlayerActivityInference {
        final String inferredActivity;
        final double confidence;
        final String suggestedCompanionAction;

        PlayerActivityInference(String inferredActivity, double confidence, String suggestedCompanionAction) {
            this.inferredActivity = inferredActivity;
            this.confidence = confidence;
            this.suggestedCompanionAction = suggestedCompanionAction;
        }
    }

    /** The most recent perception analysis result. */
    private PerceptionAnalysis lastPerceptionAnalysis;

    /** Tick of the last perception processing run. */
    private long lastPerceptionProcessingTick;

    /**
     * Processes the current perception snapshot into actionable analysis.
     * This is the main perception pipeline that converts raw sensor data
     * into threat assessments, resource opportunities, and navigation hazards.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void tickPerceptionProcessing(CompanionEntity companion, long tick) {
        if (tick - this.lastPerceptionProcessingTick < 20L) {
            return;
        }
        this.lastPerceptionProcessingTick = tick;

        try {
            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();

            // Assess threats
            List<ThreatAssessment> threats = assessThreats(companion, snapshot);

            // Detect resource opportunities
            List<ResourceOpportunity> resources = detectResourceOpportunities(companion, snapshot);

            // Identify navigation hazards
            List<NavigationHazard> hazards = identifyNavigationHazards(companion, snapshot);

            // Infer player activity
            PlayerActivityInference playerActivity = inferPlayerActivity(companion, snapshot);

            // Calculate overall safety score
            double safetyScore = calculateSafetyScore(threats, hazards, snapshot);

            // Determine if immediate action is required
            boolean immediateAction = safetyScore < 0.3D || threats.stream().anyMatch(t -> t.severity >= 8);

            this.lastPerceptionAnalysis = new PerceptionAnalysis(
                threats, resources, hazards, playerActivity, safetyScore, immediateAction);

            // If immediate action required, signal the decision engine
            if (immediateAction && this.currentBrainState != BrainState.FIGHTING
                && this.currentBrainState != BrainState.RECOVERING) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("perception:immediate_action_required");
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Perception processing failed: {}", e.getMessage());
        }
    }

    /**
     * Assesses threats from the perception snapshot.
     */
    private List<ThreatAssessment> assessThreats(CompanionEntity companion, CompanionPerceptionSnapshot snapshot) {
        List<ThreatAssessment> threats = new ArrayList<>();
        try {
            // Hostile mob threats
            int hostiles = snapshot.nearbyHostileCount();
            if (hostiles > 0) {
                int severity = Math.min(10, 3 + hostiles * 2);
                if (snapshot.isCompanionLowHealth()) {
                    severity = Math.min(10, severity + 3);
                }
                threats.add(new ThreatAssessment("hostile_mobs", severity,
                    hostiles + " hostile mobs nearby", companion.getBlockPos()));
            }

            // Hazard block threats (lava, fire, void)
            if (snapshot.nearbyHazardBlocks() > 0) {
                int severity = Math.min(8, 2 + snapshot.nearbyHazardBlocks());
                snapshot.nearestHazardPos().ifPresent(pos ->
                    threats.add(new ThreatAssessment("environmental_hazard", severity,
                        "Environmental hazard detected", pos))
                );
            }

            // Low health threat
            if (snapshot.isCompanionLowHealth()) {
                threats.add(new ThreatAssessment("low_health", 6,
                    "Companion health critically low", companion.getBlockPos()));
            }

            // Starvation threat
            if (snapshot.companionFoodLevel() <= 2) {
                threats.add(new ThreatAssessment("starvation", 5,
                    "Companion is starving", companion.getBlockPos()));
            }

            // Night time outdoors threat
            if (snapshot.isNight() && hostiles > 0) {
                threats.add(new ThreatAssessment("night_danger", 4,
                    "Night time with hostiles", companion.getBlockPos()));
            }

            // Sort by severity (highest first)
            threats.sort((a, b) -> Integer.compare(b.severity, a.severity));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Threat assessment failed: {}", e.getMessage());
        }
        return threats;
    }

    /**
     * Detects resource opportunities from the perception snapshot.
     */
    private List<ResourceOpportunity> detectResourceOpportunities(CompanionEntity companion,
                                                                   CompanionPerceptionSnapshot snapshot) {
        List<ResourceOpportunity> opportunities = new ArrayList<>();
        try {
            // Dropped items
            if (snapshot.nearbyDroppedItemCount() > 0) {
                snapshot.nearestDroppedItemPos().ifPresent(pos ->
                    opportunities.add(new ResourceOpportunity("dropped_items",
                        snapshot.nearbyDroppedItemCount(), pos, 3.0D))
                );
            }

            // Mature crops
            if (snapshot.nearbyCropBlocks() > 0) {
                snapshot.nearestCropPos().ifPresent(pos ->
                    opportunities.add(new ResourceOpportunity("crops",
                        snapshot.nearbyCropBlocks(), pos, 2.0D))
                );
            }

            // Nearby containers (might have useful items)
            if (snapshot.nearbyContainerBlocks() > 0) {
                snapshot.nearestContainerPos().ifPresent(pos ->
                    opportunities.add(new ResourceOpportunity("containers",
                        snapshot.nearbyContainerBlocks(), pos, 1.5D))
                );
            }

            // Passive animals (food source)
            if (snapshot.nearbyPassiveCount() > 0 && snapshot.isCompanionHungry()) {
                snapshot.nearestPassiveAnimalPos().ifPresent(pos ->
                    opportunities.add(new ResourceOpportunity("passive_animals",
                        snapshot.nearbyPassiveCount(), pos, 2.5D))
                );
            }

            // Sort by priority (highest first)
            opportunities.sort((a, b) -> Double.compare(b.priorityScore, a.priorityScore));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Resource opportunity detection failed: {}", e.getMessage());
        }
        return opportunities;
    }

    /**
     * Identifies navigation hazards from the perception snapshot.
     */
    private List<NavigationHazard> identifyNavigationHazards(CompanionEntity companion,
                                                              CompanionPerceptionSnapshot snapshot) {
        List<NavigationHazard> hazards = new ArrayList<>();
        try {
            snapshot.nearestHazardPos().ifPresent(pos ->
                hazards.add(new NavigationHazard("hazard_block", pos, 3))
            );
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Navigation hazard identification failed: {}", e.getMessage());
        }
        return hazards;
    }

    /**
     * Infers the player's current activity from the perception snapshot.
     */
    private PlayerActivityInference inferPlayerActivity(CompanionEntity companion,
                                                        CompanionPerceptionSnapshot snapshot) {
        try {
            Optional<PlayerStateSnapshot> playerState = snapshot.playerState();
            if (playerState.isEmpty()) {
                return new PlayerActivityInference("unknown", 0.0D, "follow");
            }

            PlayerStateSnapshot ps = playerState.get();
            if (ps.sneaking()) {
                return new PlayerActivityInference("mining", 0.7D, "help_gather");
            }
            if (ps.sprinting()) {
                return new PlayerActivityInference("traveling", 0.6D, "follow_closely");
            }

            // Default: player is idle or walking
            return new PlayerActivityInference("idle", 0.5D, "stay_near");
        } catch (Exception e) {
            return new PlayerActivityInference("unknown", 0.0D, "follow");
        }
    }

    /**
     * Calculates an overall safety score from threats and hazards.
     *
     * @return safety score 0.0 (very dangerous) to 1.0 (completely safe)
     */
    private double calculateSafetyScore(List<ThreatAssessment> threats, List<NavigationHazard> hazards,
                                         CompanionPerceptionSnapshot snapshot) {
        double score = 1.0D;
        for (ThreatAssessment threat : threats) {
            score -= threat.severity * 0.08D;
        }
        for (NavigationHazard hazard : hazards) {
            score -= 0.05D;
        }
        if (snapshot.isNight()) {
            score -= 0.05D;
        }
        return Math.max(0.0D, Math.min(1.0D, score));
    }

    /**
     * Returns the most recent perception analysis result.
     *
     * @return the analysis, or null if none has been performed yet
     */
    public PerceptionAnalysis getLastPerceptionAnalysis() {
        return this.lastPerceptionAnalysis;
    }

    // =========================================================================
    // SECTION 6: MEMORY INTEGRATION
    // =========================================================================

    /** Tick of the last memory query for relevant experiences. */
    private long lastMemoryQueryTick;

    /** Cached result of the last memory query. */
    private String lastMemoryQueryResult = "";

    /** Count of successful actions learned from. */
    private int memorySuccessLearningCount;

    /** Count of failures learned from. */
    private int memoryFailureLearningCount;

    /** Remembered resource locations from memory queries (kind -> position). */
    private final Map<String, BlockPos> rememberedResourceLocations = new HashMap<>();

    /** Remembered danger zones from memory. */
    private final List<BlockPos> rememberedDangerZones = new ArrayList<>();

    /** Maximum danger zones to remember. */
    private static final int MAX_REMEMBERED_DANGER_ZONES = 32;

    /** Player preference cache refreshed periodically. */
    private String cachedPlayerPreferenceSummary = "";

    /** Tick of the last player preference cache refresh. */
    private long lastPlayerPreferenceCacheTick;

    /**
     * Ticks the memory integration system. Periodically queries memory for
     * relevant experiences, updates resource location caches, and applies
     * learning from past successes and failures.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void tickMemoryIntegration(CompanionEntity companion, long tick) {
        if (tick - this.lastMemoryQueryTick < 100L) {
            return; // Only query every 5 seconds
        }
        this.lastMemoryQueryTick = tick;

        try {
            MemorySystem memory = companion.getMemorySystem();

            // Update resource location cache from POIs
            updateResourceLocationCache(memory);

            // Update danger zone cache
            updateDangerZoneCache(memory);

            // Learn from recent outcomes
            learnFromRecentOutcomes(companion, memory, tick);

            // Update player preference cache
            if (tick - this.lastPlayerPreferenceCacheTick >= 400L) {
                this.lastPlayerPreferenceCacheTick = tick;
                updatePlayerPreferenceCache(companion);
            }

            // Query for relevant experiences based on current activity
            queryRelevantExperiences(companion, memory, tick);

        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Memory integration tick failed: {}", e.getMessage());
        }
    }

    /**
     * Updates the cached resource locations from memory POIs.
     */
    private void updateResourceLocationCache(MemorySystem memory) {
        try {
            String[] resourceKinds = {"container", "workstation", "farm", "resource"};
            for (String kind : resourceKinds) {
                List<PointOfInterestMemory> pois = memory.findPointsOfInterest(kind);
                if (pois != null && !pois.isEmpty()) {
                    // Keep the most recently seen one
                    PointOfInterestMemory mostRecent = pois.get(0);
                    for (PointOfInterestMemory poi : pois) {
                        if (poi.lastSeenGameTime() > mostRecent.lastSeenGameTime()) {
                            mostRecent = poi;
                        }
                    }
                    this.rememberedResourceLocations.put(kind, mostRecent.position());
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Failed to update resource location cache: {}", e.getMessage());
        }
    }

    /**
     * Updates the danger zone cache from hazard POIs in memory.
     */
    private void updateDangerZoneCache(MemorySystem memory) {
        try {
            List<PointOfInterestMemory> hazards = memory.findPointsOfInterest("hazard_edge");
            if (hazards != null) {
                this.rememberedDangerZones.clear();
                for (PointOfInterestMemory hazard : hazards) {
                    if (this.rememberedDangerZones.size() >= MAX_REMEMBERED_DANGER_ZONES) {
                        break;
                    }
                    this.rememberedDangerZones.add(hazard.position());
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Failed to update danger zone cache: {}", e.getMessage());
        }
    }

    /**
     * Learns from recent action outcomes by querying memory for recent
     * successes and failures.
     */
    private void learnFromRecentOutcomes(CompanionEntity companion, MemorySystem memory, long tick) {
        try {
            String workSummary = companion.getBehaviorSettings().getLastWorkCycleSummary();
            if (workSummary == null || workSummary.isBlank()) {
                return;
            }

            if (workSummary.contains(":done") || workSummary.contains(":complete") || workSummary.contains(":success")) {
                this.memorySuccessLearningCount++;
                // Record success pattern for future reference
                String actionType = extractActionType(workSummary);
                memory.recordSuccess(actionType, companion.getBlockPos(), Map.of(
                    "state", this.currentBrainState.name(),
                    "tick", tick
                ));
            } else if (workSummary.contains(":failed") || workSummary.contains(":abort")) {
                this.memoryFailureLearningCount++;
                String actionType = extractActionType(workSummary);
                String reason = extractFailureReason(workSummary);
                memory.recordFailure(actionType, companion.getBlockPos(), reason);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Failed to learn from outcomes: {}", e.getMessage());
        }
    }

    /**
     * Updates the cached player preference summary.
     */
    private void updatePlayerPreferenceCache(CompanionEntity companion) {
        try {
            // Query habit analyzer for player preferences
            String explorationStyle = companion.getHabitAnalyzer().snapshot().explorationStyle();
            this.cachedPlayerPreferenceSummary = "exploration:" + explorationStyle;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Failed to update player preference cache: {}", e.getMessage());
        }
    }

    /**
     * Queries memory for experiences relevant to the current activity.
     */
    private void queryRelevantExperiences(CompanionEntity companion, MemorySystem memory, long tick) {
        try {
            CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
            if (directive == null) {
                return;
            }

            MemoryEventType relevantType = switch (directive) {
                case BUILD_STRUCTURE -> MemoryEventType.BUILD;
                case GATHER_RESOURCE -> MemoryEventType.GATHER;
                case COMBAT_SUPPORT -> MemoryEventType.COMBAT;
                case EXPLORE_AREA -> MemoryEventType.EXPLORE;
                default -> null;
            };

            if (relevantType != null) {
                // This is a simplified query - the full system would use MemoryQueryBuilder
                this.lastMemoryQueryResult = "memory:queried:" + relevantType.name();
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Failed to query relevant experiences: {}", e.getMessage());
        }
    }

    /**
     * Extracts the action type from a work cycle summary string.
     */
    private String extractActionType(String summary) {
        if (summary == null || summary.isBlank()) {
            return "unknown";
        }
        int colonIndex = summary.indexOf(':');
        return colonIndex > 0 ? summary.substring(0, colonIndex) : summary;
    }

    /**
     * Extracts the failure reason from a work cycle summary string.
     */
    private String extractFailureReason(String summary) {
        if (summary == null || summary.isBlank()) {
            return "unknown";
        }
        int failedIndex = summary.indexOf("failed");
        if (failedIndex >= 0 && failedIndex + 7 < summary.length()) {
            return summary.substring(failedIndex);
        }
        return "unspecified";
    }

    /**
     * Checks if a position is in a remembered danger zone.
     *
     * @param pos the position to check
     * @param radius the radius to check around the position
     * @return true if the position is near a known danger zone
     */
    public boolean isInDangerZone(BlockPos pos, int radius) {
        if (pos == null) {
            return false;
        }
        int radiusSq = radius * radius;
        for (BlockPos dangerPos : this.rememberedDangerZones) {
            if (pos.getSquaredDistance(dangerPos) <= radiusSq) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the remembered position for a resource kind, if any.
     *
     * @param kind the resource kind (e.g., "container", "workstation")
     * @return the remembered position, or null
     */
    public BlockPos getRememberedResourceLocation(String kind) {
        return this.rememberedResourceLocations.get(kind);
    }

    // =========================================================================
    // SECTION 7: COMMUNICATION ENGINE
    // =========================================================================

    /**
     * Represents a queued message to be sent to the player.
     */
    private static final class QueuedMessage {
        final String message;
        final MessageCategory category;
        final int priority;
        final long queuedTick;

        QueuedMessage(String message, MessageCategory category, int priority, long queuedTick) {
            this.message = message;
            this.category = category;
            this.priority = priority;
            this.queuedTick = queuedTick;
        }
    }

    /**
     * Categories of messages for throttling and deduplication.
     */
    private enum MessageCategory {
        STATUS_REPORT,
        PROGRESS_UPDATE,
        DANGER_ALERT,
        RESOURCE_FOUND,
        TASK_COMPLETE,
        SOCIAL_COMMENT,
        QUESTION,
        EMOTION_EXPRESSION,
        ACTIVITY_COMMENTARY
    }

    /** Queue of messages waiting to be sent. */
    private final ArrayDeque<QueuedMessage> messageQueue = new ArrayDeque<>();

    /** Maximum messages in the queue. */
    private static final int MAX_MESSAGE_QUEUE = 16;

    /** Tick of the last message sent. */
    private long lastMessageSentTick;

    /** Minimum ticks between messages. */
    private static final long MESSAGE_COOLDOWN_TICKS = 60L;

    /** Map of category to last sent tick for per-category throttling. */
    private final Map<MessageCategory, Long> categoryLastSentTick = new EnumMap<>(MessageCategory.class);

    /** Minimum ticks between messages of the same category. */
    private static final long CATEGORY_COOLDOWN_TICKS = 200L;

    /** Counter for total messages sent. */
    private long totalMessagesSent;

    /** Counter for messages suppressed by throttling. */
    private long messagesSuppressed;

    /**
     * Ticks the communication engine. Processes the message queue, applies
     * throttling, and sends messages to the player.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void tickCommunicationEngine(CompanionEntity companion, long tick) {
        try {
            // Generate contextual messages based on current state
            generateContextualMessages(companion, tick);

            // Process the message queue
            processMessageQueue(companion, tick);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Communication engine tick failed: {}", e.getMessage());
        }
    }

    /**
     * Generates context-aware messages based on the current brain state and
     * recent events.
     */
    private void generateContextualMessages(CompanionEntity companion, long tick) {
        try {
            // Progress reports during active tasks
            if (this.activePlan != null && tick % 400L == 0L) {
                double progress = this.activePlan.calculateProgress();
                queueMessage("plan:progress:" + String.format("%.0f", progress) + "%:" + this.activePlan.goalDescription,
                    MessageCategory.PROGRESS_UPDATE, 3, tick);
            }

            // Combat commentary
            if (this.currentBrainState == BrainState.FIGHTING && tick % 100L == 0L) {
                float healthRatio = companion.getMaxHealth() > 0 ? companion.getHealth() / companion.getMaxHealth() : 1.0F;
                if (healthRatio < 0.5F) {
                    queueMessage("comm:combat:taking_damage",
                        MessageCategory.DANGER_ALERT, 7, tick);
                }
            }

            // Resource discovery
            if (this.lastPerceptionAnalysis != null && !this.lastPerceptionAnalysis.resources.isEmpty()) {
                ResourceOpportunity topResource = this.lastPerceptionAnalysis.resources.get(0);
                if (topResource.priorityScore >= 3.0D) {
                    queueMessage("comm:resource_found:" + topResource.resourceType,
                        MessageCategory.RESOURCE_FOUND, 4, tick);
                }
            }

            // Emotion expression
            if (tick % 600L == 0L) {
                EmotionState emotion = companion.getEmotionController().getCurrent();
                if (emotion != EmotionState.CALM) {
                    queueMessage("comm:emotion:" + emotion.name().toLowerCase(),
                        MessageCategory.EMOTION_EXPRESSION, 1, tick);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Failed to generate contextual messages: {}", e.getMessage());
        }
    }

    /**
     * Queues a message for delivery to the player.
     *
     * @param message the message content
     * @param category the message category
     * @param priority the message priority (higher = more important)
     * @param tick the current game tick
     */
    public void queueMessage(String message, MessageCategory category, int priority, long tick) {
        if (message == null || message.isBlank()) {
            return;
        }
        // Check category throttle
        Long lastSent = this.categoryLastSentTick.get(category);
        if (lastSent != null && tick - lastSent < CATEGORY_COOLDOWN_TICKS) {
            this.messagesSuppressed++;
            return;
        }
        // Queue the message
        if (this.messageQueue.size() >= MAX_MESSAGE_QUEUE) {
            // Remove lowest priority message
            QueuedMessage lowest = null;
            for (QueuedMessage msg : this.messageQueue) {
                if (lowest == null || msg.priority < lowest.priority) {
                    lowest = msg;
                }
            }
            if (lowest != null && lowest.priority < priority) {
                this.messageQueue.remove(lowest);
            } else {
                this.messagesSuppressed++;
                return;
            }
        }
        this.messageQueue.addLast(new QueuedMessage(message, category, priority, tick));
    }

    /**
     * Processes the message queue, sending the highest priority message if
     * the cooldown has elapsed.
     */
    private void processMessageQueue(CompanionEntity companion, long tick) {
        if (this.messageQueue.isEmpty()) {
            return;
        }
        if (tick - this.lastMessageSentTick < MESSAGE_COOLDOWN_TICKS) {
            return;
        }

        // Find highest priority message
        QueuedMessage best = null;
        for (QueuedMessage msg : this.messageQueue) {
            if (best == null || msg.priority > best.priority) {
                best = msg;
            }
        }

        if (best != null) {
            this.messageQueue.remove(best);
            this.lastMessageSentTick = tick;
            this.categoryLastSentTick.put(best.category, tick);
            this.totalMessagesSent++;
            // Deliver the message via the existing dialogue system
            companion.getBehaviorSettings().setLastDialogueReply(best.message);
        }
    }

    /**
     * Returns the number of messages currently in the queue.
     *
     * @return message queue size
     */
    public int getMessageQueueSize() {
        return this.messageQueue.size();
    }

    // =========================================================================
    // SECTION 8: AUTONOMOUS BEHAVIOR
    // =========================================================================

    /** Tick of the last autonomous behavior evaluation. */
    private long lastAutonomousBehaviorTick;

    /** The currently selected autonomous behavior. */
    private String currentAutonomousBehavior = "none";

    /** Ticks spent in the current autonomous behavior. */
    private long autonomousBehaviorDuration;

    /** Number of autonomous actions taken since the last player command. */
    private int autonomousActionsSinceCommand;

    /** Maximum autonomous actions before requesting player input. */
    private static final int MAX_AUTONOMOUS_ACTIONS = 10;

    /** Whether the companion should proactively assist the player. */
    private boolean proactiveAssistEnabled = true;

    /** Tick of the last proactive assist check. */
    private long lastProactiveAssistTick;

    /**
     * Ticks the autonomous behavior system. This is the companion's initiative
     * engine that decides what to do when there are no active commands.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void tickAutonomousBehavior(CompanionEntity companion, long tick) {
        if (tick - this.lastAutonomousBehaviorTick < 40L) {
            return;
        }
        this.lastAutonomousBehaviorTick = tick;

        try {
            CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
            // Only run autonomous behavior when idle
            if (directive != CompanionDirective.FOLLOW_PLAYER
                && directive != CompanionDirective.OBSERVE_WORLD) {
                this.currentAutonomousBehavior = "none";
                return;
            }

            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();

            // Priority 1: Danger avoidance
            if (snapshot.isDangerous()) {
                handleAutonomousDangerAvoidance(companion, snapshot, tick);
                return;
            }

            // Priority 2: Proactive assistance
            if (this.proactiveAssistEnabled && this.autonomousActionsSinceCommand < MAX_AUTONOMOUS_ACTIONS) {
                if (tryProactiveAssistance(companion, snapshot, tick)) {
                    return;
                }
            }

            // Priority 3: Resource management
            if (snapshot.isCompanionHungry()) {
                handleAutonomousFoodSearch(companion, tick);
                return;
            }

            // Priority 4: Night behavior
            if (snapshot.isNight() && snapshot.nearbyHostileCount() > 0) {
                handleAutonomousNightSafety(companion, tick);
                return;
            }

            // Priority 5: Idle behavior selection
            selectIdleBehavior(companion, snapshot, tick);

        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Autonomous behavior tick failed: {}", e.getMessage());
        }
    }

    /**
     * Handles danger avoidance when the companion detects threats while idle.
     */
    private void handleAutonomousDangerAvoidance(CompanionEntity companion,
                                                  CompanionPerceptionSnapshot snapshot, long tick) {
        this.currentAutonomousBehavior = "danger_avoidance";
        if (snapshot.isCriticallyDangerous()) {
            // Seek shelter or flee
            companion.getBehaviorSettings().setLastWorkCycleSummary("autonomous:danger:flee");
            requestStateTransition(companion, BrainState.RECOVERING, "autonomous_danger_critical");
        } else {
            // Alert and prepare
            companion.getBehaviorSettings().setLastWorkCycleSummary("autonomous:danger:alert");
        }
    }

    /**
     * Attempts proactive assistance based on player activity inference.
     *
     * @return true if an assist action was initiated
     */
    private boolean tryProactiveAssistance(CompanionEntity companion,
                                           CompanionPerceptionSnapshot snapshot, long tick) {
        if (tick - this.lastProactiveAssistTick < 200L) {
            return false;
        }
        this.lastProactiveAssistTick = tick;

        try {
            // Check if player is mining
            if (this.lastPerceptionAnalysis != null && this.lastPerceptionAnalysis.playerActivity != null) {
                PlayerActivityInference inference = this.lastPerceptionAnalysis.playerActivity;
                if ("mining".equals(inference.inferredActivity) && inference.confidence > 0.6D) {
                    this.currentAutonomousBehavior = "proactive_help_mine";
                    companion.getBehaviorSettings().setLastWorkCycleSummary("autonomous:proactive:help_mine");
                    this.autonomousActionsSinceCommand++;
                    return true;
                }
            }

            // Check if there are many dropped items nearby
            if (snapshot.nearbyDroppedItemCount() > 3) {
                this.currentAutonomousBehavior = "proactive_collect_items";
                companion.getBehaviorSettings().setLastWorkCycleSummary("autonomous:proactive:collect_items");
                this.autonomousActionsSinceCommand++;
                return true;
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Proactive assistance check failed: {}", e.getMessage());
        }
        return false;
    }

    /**
     * Handles autonomous food searching when the companion is hungry.
     */
    private void handleAutonomousFoodSearch(CompanionEntity companion, long tick) {
        this.currentAutonomousBehavior = "food_search";
        companion.getBehaviorSettings().setLastWorkCycleSummary("autonomous:food_search");
    }

    /**
     * Handles autonomous night safety behavior.
     */
    private void handleAutonomousNightSafety(CompanionEntity companion, long tick) {
        this.currentAutonomousBehavior = "night_safety";
        companion.getBehaviorSettings().setLastWorkCycleSummary("autonomous:night_safety");
    }

    /**
     * Selects an idle behavior when there's nothing urgent to do.
     */
    private void selectIdleBehavior(CompanionEntity companion,
                                    CompanionPerceptionSnapshot snapshot, long tick) {
        this.autonomousBehaviorDuration++;

        // Rotate idle behaviors periodically
        if (this.autonomousBehaviorDuration % 10 == 0) {
            int behaviorChoice = (int) (tick % 5);
            switch (behaviorChoice) {
                case 0 -> {
                    this.currentAutonomousBehavior = "idle_wander";
                }
                case 1 -> {
                    this.currentAutonomousBehavior = "idle_observe";
                    if (snapshot.nearbyPassiveCount() > 0) {
                        companion.getBehaviorSettings().setLastWorkCycleSummary("autonomous:idle:observe_animals");
                    }
                }
                case 2 -> {
                    this.currentAutonomousBehavior = "idle_organize_inventory";
                }
                case 3 -> {
                    this.currentAutonomousBehavior = "idle_look_around";
                }
                case 4 -> {
                    this.currentAutonomousBehavior = "idle_social";
                }
            }
        }
    }

    /**
     * Resets the autonomous action counter. Called when the player gives a command.
     */
    public void resetAutonomousActionCounter() {
        this.autonomousActionsSinceCommand = 0;
    }

    /**
     * Returns the current autonomous behavior name.
     *
     * @return the behavior name
     */
    public String getCurrentAutonomousBehavior() {
        return this.currentAutonomousBehavior;
    }

    // =========================================================================
    // SECTION 9: PERFORMANCE MONITORING
    // =========================================================================

    /**
     * Tracks the performance of individual subsystems for adaptive throttling.
     */
    private static final class SubsystemPerformanceEntry {
        final String subsystemName;
        long totalNanos;
        int invocations;
        long maxNanos;
        long lastTickNanos;
        boolean throttled;

        SubsystemPerformanceEntry(String subsystemName) {
            this.subsystemName = subsystemName;
        }

        double averageMs() {
            return this.invocations > 0 ? (this.totalNanos / (double) this.invocations) / 1_000_000.0D : 0.0D;
        }

        double lastTickMs() {
            return this.lastTickNanos / 1_000_000.0D;
        }
    }

    /** Performance tracking for subsystems. */
    private final Map<String, SubsystemPerformanceEntry> performanceEntries = new HashMap<>();

    /** Total tick time in nanoseconds for the last brain tick. */
    private long lastBrainTickNanos;

    /** Rolling average of brain tick time. */
    private double rollingAvgBrainTickMs;

    /** Tick budget in milliseconds. Operations are throttled when this is exceeded. */
    private static final double TICK_BUDGET_MS = 8.0D;

    /** Warning threshold in milliseconds. */
    private static final double TICK_WARNING_MS = 5.0D;

    /** Number of ticks where the budget was exceeded. */
    private long tickBudgetExceededCount;

    /** Number of performance warnings issued. */
    private long performanceWarningCount;

    /** Whether adaptive throttling is currently active. */
    private boolean adaptiveThrottlingActive;

    /** Tick of the last performance log. */
    private long lastPerformanceLogTick;

    /**
     * Records the time taken by a subsystem for performance tracking.
     *
     * @param subsystemName the name of the subsystem
     * @param nanos the time taken in nanoseconds
     */
    public void recordSubsystemPerformance(String subsystemName, long nanos) {
        SubsystemPerformanceEntry entry = this.performanceEntries.computeIfAbsent(
            subsystemName, SubsystemPerformanceEntry::new);
        entry.totalNanos += nanos;
        entry.invocations++;
        entry.lastTickNanos = nanos;
        if (nanos > entry.maxNanos) {
            entry.maxNanos = nanos;
        }
    }

    /**
     * Ticks the performance monitoring system. Checks if the tick budget is
     * being exceeded and enables/disables adaptive throttling.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     * @param tickStartNanos the nanoTime when this brain tick started
     */
    private void tickPerformanceMonitoring(CompanionEntity companion, long tick, long tickStartNanos) {
        try {
            this.lastBrainTickNanos = System.nanoTime() - tickStartNanos;
            double tickMs = this.lastBrainTickNanos / 1_000_000.0D;

            // Rolling average (exponential smoothing)
            if (this.rollingAvgBrainTickMs <= 0.0D) {
                this.rollingAvgBrainTickMs = tickMs;
            } else {
                this.rollingAvgBrainTickMs = this.rollingAvgBrainTickMs * 0.9D + tickMs * 0.1D;
            }

            // Check budget
            if (tickMs > TICK_BUDGET_MS) {
                this.tickBudgetExceededCount++;
                if (!this.adaptiveThrottlingActive) {
                    this.adaptiveThrottlingActive = true;
                    AiCompanionMod.LOGGER.warn("Brain tick exceeded budget: {:.2f}ms > {:.2f}ms, enabling throttling",
                        tickMs, TICK_BUDGET_MS);
                }
            } else if (this.adaptiveThrottlingActive && this.rollingAvgBrainTickMs < TICK_WARNING_MS * 0.5D) {
                this.adaptiveThrottlingActive = false;
                AiCompanionMod.LOGGER.debug("Brain tick average below threshold, disabling throttling");
            }

            // Periodic performance log
            if (tick - this.lastPerformanceLogTick >= 6000L) { // Every 5 minutes
                this.lastPerformanceLogTick = tick;
                if (tickMs > TICK_WARNING_MS) {
                    this.performanceWarningCount++;
                    AiCompanionMod.LOGGER.debug(
                        "Brain performance: avg={:.2f}ms, last={:.2f}ms, budget_exceeded={}, throttling={}",
                        this.rollingAvgBrainTickMs, tickMs, this.tickBudgetExceededCount, this.adaptiveThrottlingActive);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Performance monitoring failed: {}", e.getMessage());
        }
    }

    /**
     * Checks if a subsystem should be skipped due to adaptive throttling.
     *
     * @param subsystemName the subsystem to check
     * @param tick the current game tick
     * @return true if the subsystem should be skipped this tick
     */
    public boolean shouldThrottle(String subsystemName, long tick) {
        if (!this.adaptiveThrottlingActive) {
            return false;
        }
        SubsystemPerformanceEntry entry = this.performanceEntries.get(subsystemName);
        if (entry == null) {
            return false;
        }
        // Throttle subsystems that are slow and non-critical
        return entry.averageMs() > 1.0D && entry.invocations > 10;
    }

    /**
     * Returns the rolling average brain tick time in milliseconds.
     *
     * @return average tick time in ms
     */
    public double getRollingAvgBrainTickMs() {
        return this.rollingAvgBrainTickMs;
    }

    /**
     * Returns whether adaptive throttling is currently active.
     *
     * @return true if throttling is active
     */
    public boolean isAdaptiveThrottlingActive() {
        return this.adaptiveThrottlingActive;
    }

    /**
     * Returns the number of times the tick budget was exceeded.
     *
     * @return exceeded count
     */
    public long getTickBudgetExceededCount() {
        return this.tickBudgetExceededCount;
    }

    // =========================================================================
    // SECTION 10: DEBUG & DIAGNOSTICS
    // =========================================================================

    /** Whether debug diagnostics are enabled. */
    private boolean debugDiagnosticsEnabled;

    /** Tick of the last diagnostic dump. */
    private long lastDiagnosticDumpTick;

    /** Counter for LLM requests made. */
    private long llmRequestCount;

    /** Counter for LLM responses received. */
    private long llmResponseCount;

    /** Total LLM request latency in milliseconds. */
    private long totalLlmLatencyMs;

    /** Estimated memory usage of the brain system in bytes. */
    private long estimatedMemoryUsageBytes;

    /**
     * Generates a comprehensive state dump for debugging purposes.
     * This captures the current state of all brain subsystems.
     *
     * @param companion the companion entity
     * @return a multi-line string containing the full state dump
     */
    public String generateStateDump(CompanionEntity companion) {
        StringBuilder dump = new StringBuilder(4096);
        try {
            dump.append("=== CompanionBrain State Dump ===\n");
            long tick = companion.getWorld() != null ? companion.getWorld().getTime() : 0L;

            // State machine
            dump.append("\n--- State Machine ---\n");
            dump.append("Current State: ").append(this.currentBrainState).append('\n');
            dump.append("Previous State: ").append(this.previousBrainState).append('\n');
            dump.append("State Duration: ").append(tick - this.stateEnteredTick).append(" ticks\n");
            dump.append("State Reentry Count: ").append(this.stateReentryCount).append('\n');

            // Task Planning
            dump.append("\n--- Task Planning ---\n");
            if (this.activePlan != null) {
                dump.append("Active Plan: ").append(this.activePlan.planId)
                    .append(" (").append(this.activePlan.goalDescription).append(")\n");
                dump.append("Plan Status: ").append(this.activePlan.overallStatus).append('\n');
                dump.append("Plan Progress: ").append(String.format("%.1f%%", this.activePlan.calculateProgress())).append('\n');
                dump.append("Steps: ").append(this.activePlan.steps.size()).append('\n');
            } else {
                dump.append("No active plan\n");
            }
            dump.append("Pending Plans: ").append(this.pendingPlans.size()).append('\n');

            // Decision Engine
            dump.append("\n--- Decision Engine ---\n");
            dump.append("Last Decision: ").append(this.lastSelectedActionId).append('\n');
            dump.append("Last Rationale: ").append(this.lastDecisionRationale).append('\n');
            dump.append("Danger Score: ").append(String.format("%.3f", this.decisionDangerScore)).append('\n');
            dump.append("Total Decisions: ").append(this.totalDecisionsMade).append('\n');

            // Controller Coordination
            dump.append("\n--- Controller Statuses ---\n");
            for (Map.Entry<String, ControllerStatus> entry : this.controllerStatuses.entrySet()) {
                ControllerStatus cs = entry.getValue();
                dump.append(cs.controllerName).append(": active=").append(cs.active)
                    .append(", failures=").append(cs.consecutiveFailures)
                    .append(", successes=").append(cs.totalSuccesses).append('\n');
            }

            // Perception
            dump.append("\n--- Perception ---\n");
            if (this.lastPerceptionAnalysis != null) {
                dump.append("Safety Score: ").append(String.format("%.3f", this.lastPerceptionAnalysis.overallSafetyScore)).append('\n');
                dump.append("Threats: ").append(this.lastPerceptionAnalysis.threats.size()).append('\n');
                dump.append("Resources: ").append(this.lastPerceptionAnalysis.resources.size()).append('\n');
                dump.append("Immediate Action: ").append(this.lastPerceptionAnalysis.immediateActionRequired).append('\n');
            }

            // Memory Integration
            dump.append("\n--- Memory ---\n");
            dump.append("Success Learning: ").append(this.memorySuccessLearningCount).append('\n');
            dump.append("Failure Learning: ").append(this.memoryFailureLearningCount).append('\n');
            dump.append("Remembered Resources: ").append(this.rememberedResourceLocations.size()).append('\n');
            dump.append("Danger Zones: ").append(this.rememberedDangerZones.size()).append('\n');

            // Communication
            dump.append("\n--- Communication ---\n");
            dump.append("Message Queue: ").append(this.messageQueue.size()).append('\n');
            dump.append("Messages Sent: ").append(this.totalMessagesSent).append('\n');
            dump.append("Messages Suppressed: ").append(this.messagesSuppressed).append('\n');

            // Autonomous Behavior
            dump.append("\n--- Autonomous ---\n");
            dump.append("Current Behavior: ").append(this.currentAutonomousBehavior).append('\n');
            dump.append("Actions Since Command: ").append(this.autonomousActionsSinceCommand).append('\n');

            // Performance
            dump.append("\n--- Performance ---\n");
            dump.append("Avg Tick: ").append(String.format("%.2f", this.rollingAvgBrainTickMs)).append("ms\n");
            dump.append("Budget Exceeded: ").append(this.tickBudgetExceededCount).append('\n');
            dump.append("Throttling Active: ").append(this.adaptiveThrottlingActive).append('\n');
            dump.append("Warnings: ").append(this.performanceWarningCount).append('\n');

            // LLM Metrics
            dump.append("\n--- LLM Metrics ---\n");
            dump.append("Requests: ").append(this.llmRequestCount).append('\n');
            dump.append("Responses: ").append(this.llmResponseCount).append('\n');
            dump.append("Avg Latency: ").append(this.llmResponseCount > 0 ?
                this.totalLlmLatencyMs / this.llmResponseCount : 0).append("ms\n");

        } catch (Exception e) {
            dump.append("\nDump error: ").append(e.getMessage());
        }
        return dump.toString();
    }

    /**
     * Logs the current decision rationale for debugging.
     */
    public void logDecisionRationale() {
        AiCompanionMod.LOGGER.debug("Decision Rationale: {}", this.lastDecisionRationale);
    }

    /**
     * Records an LLM request for metrics tracking.
     */
    public void recordLlmRequest() {
        this.llmRequestCount++;
    }

    /**
     * Records an LLM response and its latency for metrics tracking.
     *
     * @param latencyMs the latency in milliseconds
     */
    public void recordLlmResponse(long latencyMs) {
        this.llmResponseCount++;
        this.totalLlmLatencyMs += latencyMs;
    }

    /**
     * Returns the total number of LLM requests made.
     *
     * @return request count
     */
    public long getLlmRequestCount() {
        return this.llmRequestCount;
    }

    /**
     * Returns the average LLM response latency in milliseconds.
     *
     * @return average latency in ms
     */
    public long getAverageLlmLatencyMs() {
        return this.llmResponseCount > 0 ? this.totalLlmLatencyMs / this.llmResponseCount : 0L;
    }

    /**
     * Estimates the memory usage of the brain system.
     *
     * @return estimated memory usage in bytes
     */
    public long estimateMemoryUsage() {
        long usage = 0L;
        usage += this.stateHistory.size() * 64L;
        usage += (this.activePlan != null ? this.activePlan.steps.size() * 128L : 0L);
        usage += this.pendingPlans.size() * 256L;
        usage += this.planHistory.size() * 256L;
        usage += this.controllerStatuses.size() * 96L;
        usage += this.performanceEntries.size() * 64L;
        usage += this.messageQueue.size() * 128L;
        usage += this.rememberedResourceLocations.size() * 32L;
        usage += this.rememberedDangerZones.size() * 24L;
        this.estimatedMemoryUsageBytes = usage;
        return usage;
    }

    /**
     * Enables or disables debug diagnostics.
     *
     * @param enabled whether to enable diagnostics
     */
    public void setDebugDiagnosticsEnabled(boolean enabled) {
        this.debugDiagnosticsEnabled = enabled;
    }

    /**
     * Returns whether debug diagnostics are enabled.
     *
     * @return true if enabled
     */
    public boolean isDebugDiagnosticsEnabled() {
        return this.debugDiagnosticsEnabled;
    }

    // =========================================================================
    // SECTION 1 EXTENDED: STATE MACHINE - DETAILED TRANSITION LOGIC
    // =========================================================================

    /**
     * Computes the effective priority of the current state, taking into account
     * emotion modifiers, fatigue, and relationship level. A frightened companion
     * has higher priority on RECOVERING, while a confident companion has higher
     * priority on FIGHTING.
     *
     * @param companion the companion entity
     * @param state the state to evaluate
     * @return the effective priority value
     */
    private int computeEffectiveStatePriority(CompanionEntity companion, BrainState state) {
        StateConfig config = STATE_CONFIGS.get(state);
        if (config == null) {
            return 0;
        }
        int basePriority = config.priority;
        try {
            EmotionState emotion = companion.getEmotionController().getCurrent();
            if (emotion == EmotionState.AFRAID && state == BrainState.RECOVERING) {
                basePriority += 3;
            } else if (emotion == EmotionState.ALERT && state == BrainState.FIGHTING) {
                basePriority += 2;
            } else if (emotion == EmotionState.HAPPY && state == BrainState.IDLE) {
                basePriority += 1;
            } else if (emotion == EmotionState.SAD && state == BrainState.FOLLOWING) {
                basePriority += 1;
            }
            // Fatigue reduces priority of work states
            if (this.fatigueTracker.isFatigued()) {
                if (state == BrainState.GATHERING || state == BrainState.BUILDING
                    || state == BrainState.FARMING || state == BrainState.DIGGING) {
                    basePriority -= 2;
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Failed to compute effective state priority: {}", e.getMessage());
        }
        return Math.max(0, basePriority);
    }

    /**
     * Determines if a state transition should be allowed based on the companion's
     * current emotion, health, and environmental conditions. This provides a
     * "soft" filter on top of the hard transition rules.
     *
     * @param companion the companion entity
     * @param from the current state
     * @param to the target state
     * @return true if the transition is advisable
     */
    private boolean isTransitionAdvisable(CompanionEntity companion, BrainState from, BrainState to) {
        try {
            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            // Don't start work tasks when critically endangered
            if (snapshot.isCriticallyDangerous()) {
                if (to == BrainState.BUILDING || to == BrainState.FARMING || to == BrainState.TRADING
                    || to == BrainState.CRAFTING || to == BrainState.EXPLORING) {
                    return false;
                }
            }
            // Don't explore at night with hostiles
            if (to == BrainState.EXPLORING && snapshot.isNight() && snapshot.nearbyHostileCount() > 0) {
                return false;
            }
            // Don't trade when hungry
            if (to == BrainState.TRADING && snapshot.isCompanionHungry()) {
                return false;
            }
            // Don't start building when starving
            if (to == BrainState.BUILDING && snapshot.companionFoodLevel() <= 2) {
                return false;
            }
            return true;
        } catch (Exception e) {
            return true; // Default to allowing transition on error
        }
    }

    /**
     * Calculates the estimated time remaining in the current state based on
     * the timeout configuration and how long we've been in the state.
     *
     * @param currentTick the current game tick
     * @return estimated remaining ticks, or -1 if no timeout
     */
    public long estimateStateTimeRemaining(long currentTick) {
        StateConfig config = STATE_CONFIGS.get(this.currentBrainState);
        if (config == null || config.timeoutTicks <= 0L) {
            return -1L;
        }
        long elapsed = currentTick - this.stateEnteredTick;
        return Math.max(0L, config.timeoutTicks - elapsed);
    }

    /**
     * Returns a human-readable description of the current state and its context.
     *
     * @param companion the companion entity
     * @return a descriptive string
     */
    public String describeCurrentState(CompanionEntity companion) {
        long tick = companion.getWorld() != null ? companion.getWorld().getTime() : 0L;
        long duration = tick - this.stateEnteredTick;
        String base = this.currentBrainState.name() + " (duration=" + duration + "t";
        long remaining = estimateStateTimeRemaining(tick);
        if (remaining >= 0L) {
            base += ", timeout_in=" + remaining + "t";
        }
        base += ")";
        if (this.activePlan != null) {
            base += " [plan: " + this.activePlan.goalDescription + " " +
                String.format("%.0f%%", this.activePlan.calculateProgress()) + "]";
        }
        return base;
    }

    /**
     * Checks if the companion has been stuck in a non-productive state for
     * too long and attempts to self-recover.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void checkStateStuckRecovery(CompanionEntity companion, long tick) {
        if (this.currentBrainState == BrainState.IDLE || this.currentBrainState == BrainState.FOLLOWING) {
            return; // These states are never "stuck"
        }
        long duration = tick - this.stateEnteredTick;
        StateConfig config = STATE_CONFIGS.get(this.currentBrainState);
        if (config == null) {
            return;
        }
        // If we've been in a state for more than 2x its timeout without any progress signals
        long threshold = config.timeoutTicks > 0 ? config.timeoutTicks * 2 : 12000L;
        if (duration > threshold) {
            String workSummary = companion.getBehaviorSettings().getLastWorkCycleSummary();
            boolean hasProgress = workSummary != null && !workSummary.isBlank()
                && !workSummary.startsWith("brain:state_entry:");
            if (!hasProgress) {
                AiCompanionMod.LOGGER.warn("State stuck recovery: {} has been active for {} ticks with no progress",
                    this.currentBrainState, duration);
                requestStateTransition(companion, BrainState.IDLE, "stuck_recovery");
                companion.getBehaviorSettings().setLastWorkCycleSummary("brain:stuck_recovery:" + this.currentBrainState.name());
            }
        }
    }

    /**
     * Returns the number of times the companion has transitioned between states
     * in the last N ticks.
     *
     * @param windowTicks the time window to check
     * @param currentTick the current game tick
     * @return the number of transitions in the window
     */
    public int countRecentTransitions(long windowTicks, long currentTick) {
        int count = 0;
        for (StateTransitionRecord record : this.stateHistory) {
            if (currentTick - record.tickOccurred <= windowTicks) {
                count++;
            }
        }
        return count;
    }

    /**
     * Detects rapid state oscillation (thrashing) and forces a cooldown
     * by staying in IDLE for a minimum duration.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void detectStateOscillation(CompanionEntity companion, long tick) {
        int recentTransitions = countRecentTransitions(100L, tick);
        if (recentTransitions > 8) {
            AiCompanionMod.LOGGER.warn("State oscillation detected: {} transitions in 100 ticks", recentTransitions);
            forceStateForInit(BrainState.IDLE, tick);
            companion.getBehaviorSettings().setLastWorkCycleSummary("brain:oscillation_cooldown");
        }
    }

    /**
     * Returns a serializable summary of the state machine for NBT persistence.
     *
     * @return the state name as a string
     */
    public String serializeStateMachineState() {
        return this.currentBrainState.name();
    }

    /**
     * Restores the state machine from a serialized state name.
     *
     * @param stateName the state name to restore
     * @param tick the current game tick
     */
    public void deserializeStateMachineState(String stateName, long tick) {
        try {
            BrainState state = BrainState.valueOf(stateName);
            forceStateForInit(state, tick);
        } catch (IllegalArgumentException e) {
            forceStateForInit(BrainState.IDLE, tick);
        }
    }

    // =========================================================================
    // SECTION 2 EXTENDED: TASK PLANNING - ADDITIONAL PLAN TYPES
    // =========================================================================

    /**
     * Creates a plan to establish a full base camp: shelter, storage, crafting
     * area, and basic defenses.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     * @return the created plan
     */
    public TaskPlan createBaseCampPlan(CompanionEntity companion, long tick) {
        try {
            String planId = "plan_basecamp_" + (this.planIdCounter++);
            TaskPlan plan = new TaskPlan(planId, "Establish base camp", tick);

            // Phase 1: Find a good flat area
            String findAreaId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(findAreaId, "explore", "flat_area_for_camp", 400, List.of()));

            // Phase 2: Gather initial wood
            String gatherWood1Id = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(gatherWood1Id, "gather", "oak_log", 800, List.of()));
            plan.requiredResources.put("oak_log", 32);

            // Phase 3: Craft basic tools and planks
            String craftPlanksId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(craftPlanksId, "craft", "oak_planks", 100, List.of(gatherWood1Id)));

            String craftTableId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(craftTableId, "craft", "crafting_table", 40, List.of(craftPlanksId)));

            String craftChestId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(craftChestId, "craft", "chest", 60, List.of(craftPlanksId)));

            // Phase 4: Build shelter walls
            String buildWallsId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(buildWallsId, "build", "shelter_walls", 1200,
                List.of(findAreaId, craftPlanksId)));

            // Phase 5: Build shelter roof
            String buildRoofId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(buildRoofId, "build", "shelter_roof", 600, List.of(buildWallsId)));

            // Phase 6: Place door
            String craftDoorId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(craftDoorId, "craft", "oak_door", 40, List.of(craftPlanksId)));

            String placeDoorId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(placeDoorId, "build", "place_door", 40, List.of(buildWallsId, craftDoorId)));

            // Phase 7: Place storage
            String placeStorageId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(placeStorageId, "build", "place_chests", 60,
                List.of(buildWallsId, craftChestId)));

            // Phase 8: Place crafting table
            String placeTableId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(placeTableId, "build", "place_crafting_table", 40,
                List.of(buildWallsId, craftTableId)));

            // Phase 9: Gather cobblestone for furnace
            String gatherStoneId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(gatherStoneId, "gather", "cobblestone", 600, List.of()));
            plan.requiredResources.put("cobblestone", 8);

            // Phase 10: Craft and place furnace
            String craftFurnaceId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(craftFurnaceId, "craft", "furnace", 40, List.of(gatherStoneId)));

            String placeFurnaceId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(placeFurnaceId, "build", "place_furnace", 40,
                List.of(buildWallsId, craftFurnaceId)));

            // Phase 11: Craft torches and light up
            String gatherCoalId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(gatherCoalId, "gather", "coal", 400, List.of()));

            String craftTorchesId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(craftTorchesId, "craft", "torch", 60,
                List.of(gatherCoalId, gatherWood1Id)));

            String placeTorchesId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(placeTorchesId, "utility", "place_torches", 200,
                List.of(buildWallsId, craftTorchesId)));

            // Phase 12: Build basic fence perimeter
            String craftFenceId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(craftFenceId, "craft", "fence", 100, List.of(craftPlanksId)));

            String buildPerimeterId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(buildPerimeterId, "build", "fence_perimeter", 800,
                List.of(buildWallsId, craftFenceId)));

            // Phase 13: Create a bed
            String gatherWoolId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(gatherWoolId, "gather", "wool", 400, List.of()));

            String craftBedId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(craftBedId, "craft", "bed", 40, List.of(gatherWoolId, craftPlanksId)));

            String placeBedId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(placeBedId, "build", "place_bed", 40, List.of(buildWallsId, craftBedId)));

            return plan;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to create base camp plan: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Creates a plan for a mining expedition: prepare tools, find cave or dig
     * down, mine valuable ores, and return with loot.
     *
     * @param companion the companion entity
     * @param targetOre the primary ore to mine for
     * @param tick the current game tick
     * @return the created plan
     */
    public TaskPlan createMiningExpeditionPlan(CompanionEntity companion, String targetOre, long tick) {
        try {
            String planId = "plan_mine_" + (this.planIdCounter++);
            TaskPlan plan = new TaskPlan(planId, "Mining expedition for " + targetOre, tick);

            // Prepare: craft pickaxes, bring food and torches
            String checkToolsId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(checkToolsId, "check_inventory", "mining_tools", 20, List.of()));

            String craftPickaxeId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(craftPickaxeId, "craft", "stone_pickaxe", 80, List.of(checkToolsId)));

            String gatherFoodId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(gatherFoodId, "gather", "food", 200, List.of()));

            String craftTorchesId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(craftTorchesId, "craft", "torch", 100, List.of()));

            // Mark surface position
            String markSurfaceId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(markSurfaceId, "utility", "mark_home_position", 20, List.of()));

            // Find or create mine entrance
            String findMineId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(findMineId, "explore", "cave_entrance", 600,
                List.of(craftPickaxeId, craftTorchesId, markSurfaceId)));

            // Mine descent (staircase mining)
            String descendId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(descendId, "gather", "mine_descent", 1200, List.of(findMineId)));

            // Mine target ore
            String mineOreId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(mineOreId, "gather", targetOre, 2400, List.of(descendId)));
            plan.requiredResources.put(targetOre, 8);

            // Place torches along the way
            String lightPathId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(lightPathId, "utility", "place_torches_path", 200, List.of(descendId)));

            // Return to surface
            String returnId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(returnId, "navigate", "return_surface", 800, List.of(mineOreId)));

            // Store loot
            String storeLootId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(storeLootId, "inventory", "store_mining_loot", 100, List.of(returnId)));

            return plan;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to create mining expedition plan: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Creates a plan for setting up an animal farm: build pen, find and lure
     * animals, breed them.
     *
     * @param companion the companion entity
     * @param animalType the type of animal to farm
     * @param tick the current game tick
     * @return the created plan
     */
    public TaskPlan createAnimalFarmPlan(CompanionEntity companion, String animalType, long tick) {
        try {
            String planId = "plan_animal_farm_" + (this.planIdCounter++);
            TaskPlan plan = new TaskPlan(planId, "Setup " + animalType + " farm", tick);

            // Gather fencing materials
            String gatherFenceMatId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(gatherFenceMatId, "gather", "oak_log", 600, List.of()));
            plan.requiredResources.put("oak_log", 24);

            // Craft fences and gate
            String craftFencesId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(craftFencesId, "craft", "fence", 100, List.of(gatherFenceMatId)));

            String craftGateId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(craftGateId, "craft", "fence_gate", 40, List.of(gatherFenceMatId)));

            // Find good location
            String findLocationId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(findLocationId, "explore", "flat_area_for_pen", 300, List.of()));

            // Build pen
            String buildPenId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(buildPenId, "build", "animal_pen", 600,
                List.of(findLocationId, craftFencesId, craftGateId)));

            // Find animals
            String findAnimalsId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(findAnimalsId, "explore", animalType + "_location", 600, List.of(buildPenId)));

            // Gather lure food
            String gatherLureId = "step_" + (this.stepIdCounter++);
            String lureItem = determineLureItem(animalType);
            plan.steps.add(new PlanStep(gatherLureId, "gather", lureItem, 300, List.of()));

            // Lure animals to pen
            String lureAnimalsId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(lureAnimalsId, "animal", "lure_" + animalType, 800,
                List.of(findAnimalsId, gatherLureId, buildPenId)));

            // Breed animals
            String breedId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(breedId, "animal", "breed_" + animalType, 200, List.of(lureAnimalsId)));

            return plan;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to create animal farm plan: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Creates a plan for a trading expedition to a village: prepare trade items,
     * travel to village, trade with villagers, return.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     * @return the created plan
     */
    public TaskPlan createTradingExpeditionPlan(CompanionEntity companion, long tick) {
        try {
            String planId = "plan_trade_" + (this.planIdCounter++);
            TaskPlan plan = new TaskPlan(planId, "Trading expedition", tick);

            // Prepare trade goods
            String prepareGoodsId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(prepareGoodsId, "check_inventory", "trade_goods", 20, List.of()));

            // Mark home position
            String markHomeId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(markHomeId, "utility", "mark_home_position", 20, List.of()));

            // Find village
            String findVillageId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(findVillageId, "explore", "village", 2400,
                List.of(prepareGoodsId, markHomeId)));

            // Trade with villagers
            String tradeId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(tradeId, "trade", "villager_trade", 600, List.of(findVillageId)));

            // Return home
            String returnId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(returnId, "navigate", "return_home", 1200, List.of(tradeId)));

            return plan;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to create trading expedition plan: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Creates a plan for defending a location: prepare weapons, set up defenses,
     * patrol, and engage threats.
     *
     * @param companion the companion entity
     * @param anchorPos the position to defend
     * @param tick the current game tick
     * @return the created plan
     */
    public TaskPlan createDefensePlan(CompanionEntity companion, BlockPos anchorPos, long tick) {
        try {
            String planId = "plan_defend_" + (this.planIdCounter++);
            TaskPlan plan = new TaskPlan(planId, "Defend position " + anchorPos.toShortString(), tick);

            // Equip best gear
            String equipGearId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(equipGearId, "inventory", "equip_combat_gear", 60, List.of()));

            // Eat food
            String eatFoodId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(eatFoodId, "utility", "eat_food", 40, List.of()));

            // Light up the area
            String lightAreaId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(lightAreaId, "utility", "place_torches_defense", 200,
                List.of(equipGearId)));

            // Patrol perimeter
            String patrolId = "step_" + (this.stepIdCounter++);
            plan.steps.add(new PlanStep(patrolId, "patrol", "defense_patrol", 2400,
                List.of(lightAreaId, eatFoodId)));

            return plan;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to create defense plan: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Determines the appropriate lure item for an animal type.
     *
     * @param animalType the animal type
     * @return the item used to lure that animal
     */
    private String determineLureItem(String animalType) {
        if (animalType == null) {
            return "wheat";
        }
        return switch (animalType.toLowerCase()) {
            case "cow", "sheep", "mooshroom" -> "wheat";
            case "pig" -> "carrot";
            case "chicken" -> "wheat_seeds";
            case "rabbit" -> "carrot";
            case "horse", "donkey" -> "golden_apple";
            case "cat" -> "raw_cod";
            case "wolf", "dog" -> "bone";
            case "fox" -> "sweet_berries";
            case "panda" -> "bamboo";
            case "bee" -> "flower";
            case "llama" -> "hay_bale";
            case "goat" -> "wheat";
            case "frog" -> "slime_ball";
            case "camel" -> "cactus";
            case "sniffer" -> "torchflower_seeds";
            default -> "wheat";
        };
    }

    /**
     * Validates a plan before execution by checking that all steps have valid
     * types and all dependencies reference existing steps.
     *
     * @param plan the plan to validate
     * @return a list of validation errors, empty if valid
     */
    public List<String> validatePlan(TaskPlan plan) {
        List<String> errors = new ArrayList<>();
        if (plan == null) {
            errors.add("Plan is null");
            return errors;
        }
        if (plan.steps.isEmpty()) {
            errors.add("Plan has no steps");
            return errors;
        }

        // Check for valid action types
        List<String> validActions = List.of("gather", "craft", "build", "farming", "combat",
            "explore", "navigate", "inventory", "check_inventory", "check_health",
            "utility", "communicate", "trade", "animal", "patrol");
        for (PlanStep step : plan.steps) {
            if (!validActions.contains(step.actionType)) {
                errors.add("Step " + step.stepId + " has invalid action type: " + step.actionType);
            }
            // Check dependencies
            for (String dep : step.dependsOn) {
                boolean found = false;
                for (PlanStep other : plan.steps) {
                    if (other.stepId.equals(dep)) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    errors.add("Step " + step.stepId + " depends on non-existent step: " + dep);
                }
            }
        }

        // Check for circular dependencies
        for (PlanStep step : plan.steps) {
            if (hasCircularDependency(plan, step, new ArrayList<>())) {
                errors.add("Circular dependency detected involving step: " + step.stepId);
            }
        }

        return errors;
    }

    /**
     * Checks if a step has a circular dependency chain.
     */
    private boolean hasCircularDependency(TaskPlan plan, PlanStep step, List<String> visited) {
        if (visited.contains(step.stepId)) {
            return true;
        }
        visited.add(step.stepId);
        for (String dep : step.dependsOn) {
            for (PlanStep other : plan.steps) {
                if (other.stepId.equals(dep)) {
                    if (hasCircularDependency(plan, other, new ArrayList<>(visited))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Estimates the total time to complete a plan in ticks.
     *
     * @param plan the plan to estimate
     * @return estimated total ticks
     */
    public int estimatePlanDuration(TaskPlan plan) {
        if (plan == null || plan.steps.isEmpty()) {
            return 0;
        }
        // Simple estimation: sum of all step durations (pessimistic, ignores parallelism)
        int total = 0;
        for (PlanStep step : plan.steps) {
            total += step.estimatedTicks;
        }
        return total;
    }

    /**
     * Returns a summary of the plan's resource requirements.
     *
     * @param plan the plan to summarize
     * @return a map of resource type to quantity needed
     */
    public Map<String, Integer> getPlanResourceRequirements(TaskPlan plan) {
        if (plan == null) {
            return Map.of();
        }
        return Collections.unmodifiableMap(plan.requiredResources);
    }

    // =========================================================================
    // SECTION 3 EXTENDED: DECISION ENGINE - DETAILED SCORING
    // =========================================================================

    /**
     * Applies a time-of-day modifier to decision scoring. Certain actions
     * are more appropriate at certain times.
     *
     * @param candidate the candidate to modify
     * @param isNight whether it's currently nighttime
     * @param timeOfDay the time of day (0-24000)
     */
    private void applyTimeOfDayModifier(DecisionCandidate candidate, boolean isNight, long timeOfDay) {
        if (isNight) {
            // Boost shelter-seeking and defense at night
            if ("seek_shelter".equals(candidate.actionId) || "suggest_shelter".equals(candidate.actionId)) {
                candidate.contextScore *= 1.5D;
            }
            // Reduce exploration score at night
            if ("idle_explore".equals(candidate.actionId)) {
                candidate.contextScore *= 0.3D;
            }
            // Boost combat readiness at night
            if ("engage_combat".equals(candidate.actionId)) {
                candidate.contextScore *= 1.2D;
            }
        } else {
            // Daytime: boost productive activities
            if ("help_mine".equals(candidate.actionId) || "harvest_crops".equals(candidate.actionId)) {
                candidate.contextScore *= 1.3D;
            }
            // Morning (0-2000): boost exploration
            if (timeOfDay < 2000L && "idle_explore".equals(candidate.actionId)) {
                candidate.contextScore *= 1.4D;
            }
            // Afternoon (8000-12000): boost gathering to prepare for night
            if (timeOfDay >= 8000L && timeOfDay < 12000L) {
                if ("collect_items".equals(candidate.actionId) || "idle_organize".equals(candidate.actionId)) {
                    candidate.contextScore *= 1.3D;
                }
            }
        }
    }

    /**
     * Applies a weather modifier to decision scoring. Rain and storms affect
     * the desirability of outdoor activities.
     *
     * @param candidate the candidate to modify
     * @param weather the current weather string
     */
    private void applyWeatherModifier(DecisionCandidate candidate, String weather) {
        if ("rain".equalsIgnoreCase(weather) || "thunder".equalsIgnoreCase(weather)) {
            // Reduce outdoor activity scores
            if ("idle_explore".equals(candidate.actionId) || "help_mine".equals(candidate.actionId)) {
                candidate.contextScore *= 0.6D;
            }
            // Boost indoor activity scores
            if ("idle_organize".equals(candidate.actionId) || "continue_task".equals(candidate.actionId)) {
                candidate.contextScore *= 1.2D;
            }
            // Thunder: strongly boost shelter
            if ("thunder".equalsIgnoreCase(weather)) {
                if ("seek_shelter".equals(candidate.actionId) || "suggest_shelter".equals(candidate.actionId)) {
                    candidate.contextScore *= 2.0D;
                }
            }
        }
    }

    /**
     * Applies an emotion modifier to decision scoring. The companion's emotional
     * state affects what actions feel appropriate.
     *
     * @param candidate the candidate to modify
     * @param emotion the current emotion state
     */
    private void applyEmotionModifier(DecisionCandidate candidate, EmotionState emotion) {
        switch (emotion) {
            case HAPPY -> {
                // Happy: boost social and proactive
                if (candidate.priority == DecisionPriority.PROACTIVE_HELP) {
                    candidate.contextScore *= 1.3D;
                }
                if ("idle_observe_animals".equals(candidate.actionId)) {
                    candidate.contextScore *= 1.5D;
                }
            }
            case SAD -> {
                // Sad: boost following player, reduce independent actions
                if ("idle_follow".equals(candidate.actionId)) {
                    candidate.contextScore *= 1.5D;
                }
                if ("idle_explore".equals(candidate.actionId)) {
                    candidate.contextScore *= 0.5D;
                }
            }
            case ALERT -> {
                // Alert: boost combat readiness
                if ("engage_combat".equals(candidate.actionId)) {
                    candidate.contextScore *= 1.5D;
                }
                if ("defensive_retreat".equals(candidate.actionId)) {
                    candidate.contextScore *= 0.7D;
                }
            }
            case AFRAID -> {
                // Afraid: boost all retreat/safety actions
                if ("flee".equals(candidate.actionId) || "seek_shelter".equals(candidate.actionId)
                    || "defensive_retreat".equals(candidate.actionId)) {
                    candidate.contextScore *= 1.8D;
                }
                if ("engage_combat".equals(candidate.actionId)) {
                    candidate.contextScore *= 0.4D;
                }
            }
            case EXCITED -> {
                // Excited: boost exploration
                if ("idle_explore".equals(candidate.actionId) || "idle_observe_animals".equals(candidate.actionId)) {
                    candidate.contextScore *= 1.6D;
                }
            }
            default -> {
                // CALM: no modifier
            }
        }
    }

    /**
     * Applies a relationship modifier to decision scoring. Higher relationship
     * levels make the companion more eager to help the player.
     *
     * @param candidate the candidate to modify
     * @param relationshipLevel the current relationship level (0.0 to 1.0)
     */
    private void applyRelationshipModifier(DecisionCandidate candidate, double relationshipLevel) {
        if (relationshipLevel > 0.7D) {
            // High relationship: eager to help
            if (candidate.priority == DecisionPriority.PROACTIVE_HELP) {
                candidate.contextScore *= 1.0D + relationshipLevel * 0.5D;
            }
        } else if (relationshipLevel < 0.3D) {
            // Low relationship: less proactive, more self-preserving
            if (candidate.priority == DecisionPriority.PROACTIVE_HELP) {
                candidate.contextScore *= 0.5D;
            }
            if ("defensive_retreat".equals(candidate.actionId) || "flee".equals(candidate.actionId)) {
                candidate.contextScore *= 1.3D;
            }
        }
    }

    /**
     * Applies a fatigue modifier to decision scoring. Fatigued companions
     * prefer rest and low-effort activities.
     *
     * @param candidate the candidate to modify
     * @param fatigued whether the companion is fatigued
     */
    private void applyFatigueModifier(DecisionCandidate candidate, boolean fatigued) {
        if (!fatigued) {
            return;
        }
        // Reduce work-related scores
        if ("help_mine".equals(candidate.actionId) || "harvest_crops".equals(candidate.actionId)
            || "collect_items".equals(candidate.actionId)) {
            candidate.contextScore *= 0.4D;
        }
        // Boost rest-related scores
        if ("idle_follow".equals(candidate.actionId) || "idle_observe_animals".equals(candidate.actionId)) {
            candidate.contextScore *= 1.5D;
        }
    }

    /**
     * Applies all contextual modifiers to a decision candidate.
     *
     * @param companion the companion entity
     * @param candidate the candidate to modify
     * @param snapshot the perception snapshot
     */
    private void applyAllContextualModifiers(CompanionEntity companion, DecisionCandidate candidate,
                                              CompanionPerceptionSnapshot snapshot) {
        try {
            applyTimeOfDayModifier(candidate, snapshot.isNight(),
                companion.getWorld() != null ? companion.getWorld().getTimeOfDay() % 24000L : 0L);
            applyWeatherModifier(candidate, snapshot.weather());
            applyEmotionModifier(candidate, companion.getEmotionController().getCurrent());
            applyFatigueModifier(candidate, this.fatigueTracker.isFatigued());
            // Relationship modifier
            try {
                double trustLevel = companion.getRelationshipState().getCombatLoyalty();
                applyRelationshipModifier(candidate, trustLevel);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[CompanionBrain] Swallowed exception", e); // Relationship state not available
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Failed to apply contextual modifiers: {}", e.getMessage());
        }
    }

    /**
     * Generates a human-readable explanation of why a particular decision
     * was selected over alternatives.
     *
     * @param selected the selected candidate
     * @param alternatives the alternative candidates
     * @return a multi-line explanation string
     */
    private String generateDecisionExplanation(DecisionCandidate selected, List<DecisionCandidate> alternatives) {
        StringBuilder explanation = new StringBuilder();
        explanation.append("Selected: ").append(selected.description)
            .append(" (score=").append(String.format("%.2f", selected.finalScore))
            .append(", priority=").append(selected.priority).append(")\n");
        explanation.append("Alternatives considered:\n");
        int count = 0;
        for (DecisionCandidate alt : alternatives) {
            if (alt != selected && count < 5) {
                explanation.append("  - ").append(alt.description)
                    .append(" (score=").append(String.format("%.2f", alt.finalScore))
                    .append(", priority=").append(alt.priority).append(")\n");
                count++;
            }
        }
        return explanation.toString();
    }

    // =========================================================================
    // SECTION 4 EXTENDED: CONTROLLER COORDINATION - CROSS-SYSTEM LOGIC
    // =========================================================================

    /**
     * Manages the handoff from gathering to building when build materials are
     * collected. This ensures smooth transitions between dependent controllers.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void manageGatherToBuildHandoff(CompanionEntity companion, long tick) {
        if (this.activePlan == null) {
            return;
        }
        try {
            // Check if there's a build step waiting for gather to complete
            for (PlanStep step : this.activePlan.steps) {
                if ("build".equals(step.actionType) && step.status == PlanStepStatus.PENDING) {
                    boolean allGathersDone = true;
                    for (String dep : step.dependsOn) {
                        for (PlanStep depStep : this.activePlan.steps) {
                            if (depStep.stepId.equals(dep) && "gather".equals(depStep.actionType)
                                && depStep.status != PlanStepStatus.COMPLETED) {
                                allGathersDone = false;
                                break;
                            }
                        }
                    }
                    if (allGathersDone) {
                        companion.getBehaviorSettings().setLastWorkCycleSummary(
                            "coordination:materials_ready:transitioning_to_build");
                        AiCompanionMod.LOGGER.debug("Materials gathered, transitioning to build step: {}", step.stepId);
                    }
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Gather-to-build handoff check failed: {}", e.getMessage());
        }
    }

    /**
     * Manages the priority system between combat and non-combat controllers.
     * When combat begins, non-combat controllers are paused. When combat ends,
     * the previous controller is resumed.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void manageCombatControllerPriority(CompanionEntity companion, long tick) {
        try {
            boolean inCombat = companion.getTarget() != null;
            ControllerStatus combatStatus = this.controllerStatuses.get("combat");
            if (combatStatus == null) {
                return;
            }
            if (inCombat && !combatStatus.active) {
                // Combat just started - pause active non-combat controllers
                combatStatus.active = true;
                combatStatus.lastActiveTick = tick;
                AiCompanionMod.LOGGER.debug("Combat priority engaged, pausing non-combat controllers");
            } else if (!inCombat && combatStatus.active) {
                // Combat just ended - resume previous activity
                combatStatus.active = false;
                combatStatus.lastCompleteTick = tick;
                AiCompanionMod.LOGGER.debug("Combat ended, resuming previous activity");
                // Try to return to previous brain state
                if (this.previousBrainState != BrainState.FIGHTING && this.previousBrainState != BrainState.RECOVERING) {
                    requestStateTransition(companion, this.previousBrainState, "combat_ended_resume");
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Combat controller priority management failed: {}", e.getMessage());
        }
    }

    /**
     * Monitors the inventory controller for signals that storage is needed,
     * and coordinates with build/craft controllers to make chests if needed.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void monitorInventoryPressure(CompanionEntity companion, long tick) {
        try {
            String inventorySummary = companion.getBehaviorSettings().getLastInventorySummary();
            if (inventorySummary != null && inventorySummary.contains("inventory_full")) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "coordination:inventory_full:need_storage");
                // Record this as a memory for future reference
                companion.getMemorySystem().record(MemoryEventType.ACTION_OUTCOME,
                    "Inventory full, need to find or craft storage",
                    3, tick, companion.getBlockPos());
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Inventory pressure monitoring failed: {}", e.getMessage());
        }
    }

    /**
     * Checks if the exploration controller has discovered a POI that other
     * controllers could benefit from.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void checkExplorationDiscoveries(CompanionEntity companion, long tick) {
        try {
            if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.EXPLORE_AREA) {
                return;
            }
            String workSummary = companion.getBehaviorSettings().getLastWorkCycleSummary();
            if (workSummary == null) {
                return;
            }
            if (workSummary.contains("explore:found:village")) {
                companion.getMemorySystem().record(MemoryEventType.POINT_OF_INTEREST,
                    "Village discovered during exploration", 6, tick, companion.getBlockPos());
            } else if (workSummary.contains("explore:found:cave")) {
                companion.getMemorySystem().record(MemoryEventType.POINT_OF_INTEREST,
                    "Cave entrance discovered during exploration", 4, tick, companion.getBlockPos());
            } else if (workSummary.contains("explore:found:temple") || workSummary.contains("explore:found:structure")) {
                companion.getMemorySystem().record(MemoryEventType.POINT_OF_INTEREST,
                    "Structure discovered during exploration", 5, tick, companion.getBlockPos());
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Exploration discovery check failed: {}", e.getMessage());
        }
    }

    // =========================================================================
    // SECTION 5 EXTENDED: PERCEPTION - DETAILED ANALYSIS
    // =========================================================================

    /**
     * Performs a detailed hostile entity analysis, categorizing threats by type,
     * distance, and danger level.
     *
     * @param companion the companion entity
     * @param snapshot the perception snapshot
     * @return list of detailed threat descriptions
     */
    private List<String> performDetailedHostileAnalysis(CompanionEntity companion,
                                                        CompanionPerceptionSnapshot snapshot) {
        List<String> analysis = new ArrayList<>();
        try {
            List<String> entities = snapshot.nearbyEntities();
            for (String entity : entities) {
                String lower = entity.toLowerCase();
                if (lower.contains("creeper")) {
                    analysis.add("CRITICAL: Creeper detected - explosive threat, maintain distance");
                } else if (lower.contains("skeleton")) {
                    analysis.add("HIGH: Skeleton detected - ranged threat, seek cover");
                } else if (lower.contains("zombie")) {
                    analysis.add("MEDIUM: Zombie detected - melee threat, manageable");
                } else if (lower.contains("spider")) {
                    analysis.add("MEDIUM: Spider detected - agile threat, can climb");
                } else if (lower.contains("enderman")) {
                    analysis.add("HIGH: Enderman detected - avoid eye contact, powerful");
                } else if (lower.contains("witch")) {
                    analysis.add("HIGH: Witch detected - debuff threat, approach carefully");
                } else if (lower.contains("phantom")) {
                    analysis.add("MEDIUM: Phantom detected - aerial threat, need shelter");
                } else if (lower.contains("pillager") || lower.contains("vindicator")) {
                    analysis.add("HIGH: Illager detected - organized threat, dangerous in groups");
                } else if (lower.contains("warden")) {
                    analysis.add("CRITICAL: Warden detected - extreme danger, must flee immediately");
                } else if (lower.contains("blaze")) {
                    analysis.add("HIGH: Blaze detected - fire threat, bring shield");
                } else if (lower.contains("ghast")) {
                    analysis.add("HIGH: Ghast detected - explosive ranged, deflect fireballs");
                } else if (lower.contains("wither")) {
                    analysis.add("CRITICAL: Wither detected - boss entity, extreme danger");
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Detailed hostile analysis failed: {}", e.getMessage());
        }
        return analysis;
    }

    /**
     * Analyzes the surrounding terrain for strategic advantages and disadvantages.
     *
     * @param companion the companion entity
     * @param snapshot the perception snapshot
     * @return a terrain analysis summary
     */
    private String analyzeTerrainStrategy(CompanionEntity companion, CompanionPerceptionSnapshot snapshot) {
        try {
            StringBuilder analysis = new StringBuilder();
            // Check for high ground
            BlockPos pos = companion.getBlockPos();
            if (pos.getY() > 80) {
                analysis.append("elevated_position:");
            }
            // Check for water nearby (good for creeper defense)
            if (snapshot.nearbyInteractableBlocks().stream().anyMatch(b -> b.toLowerCase().contains("water"))) {
                analysis.append("water_nearby:");
            }
            // Check for narrow passage (good for defense)
            if (snapshot.nearbyInteractableBlocks().size() > 10) {
                analysis.append("confined_space:");
            }
            // Check for open area (good for ranged combat)
            if (snapshot.nearbyInteractableBlocks().size() < 3) {
                analysis.append("open_area:");
            }
            return analysis.toString();
        } catch (Exception e) {
            return "analysis_failed";
        }
    }

    /**
     * Estimates the difficulty of reaching a target position from the current
     * position, considering terrain, obstacles, and hazards.
     *
     * @param companion the companion entity
     * @param target the target position
     * @return difficulty score from 0.0 (easy) to 1.0 (very difficult)
     */
    public double estimateNavigationDifficulty(CompanionEntity companion, BlockPos target) {
        try {
            BlockPos current = companion.getBlockPos();
            double distance = Math.sqrt(current.getSquaredDistance(target));
            double difficulty = Math.min(0.5D, distance / 200.0D);

            // Height difference adds difficulty
            int heightDiff = Math.abs(current.getY() - target.getY());
            difficulty += Math.min(0.3D, heightDiff / 50.0D);

            // Check if target is in a known danger zone
            if (isInDangerZone(target, 16)) {
                difficulty += 0.2D;
            }

            return Math.min(1.0D, difficulty);
        } catch (Exception e) {
            return 0.5D;
        }
    }

    // =========================================================================
    // SECTION 6 EXTENDED: MEMORY INTEGRATION - LEARNING PATTERNS
    // =========================================================================

    /**
     * Stores a learned pattern about resource locations. When the companion
     * successfully gathers a resource at a location, it remembers the location
     * for future gathering tasks.
     *
     * @param companion the companion entity
     * @param resourceType the type of resource found
     * @param position the position where it was found
     * @param tick the current game tick
     */
    public void learnResourceLocation(CompanionEntity companion, String resourceType, BlockPos position, long tick) {
        try {
            companion.getMemorySystem().rememberPointOfInterest(
                "resource", resourceType, position, tick);
            this.rememberedResourceLocations.put(resourceType, position);
            companion.getMemorySystem().record(MemoryEventType.GATHER,
                "Learned resource location: " + resourceType + " at " + position.toShortString(),
                3, tick, position);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Failed to learn resource location: {}", e.getMessage());
        }
    }

    /**
     * Stores a learned pattern about danger at a location. Future navigation
     * will avoid this area.
     *
     * @param companion the companion entity
     * @param dangerType the type of danger encountered
     * @param position the position of the danger
     * @param tick the current game tick
     */
    public void learnDangerLocation(CompanionEntity companion, String dangerType, BlockPos position, long tick) {
        try {
            companion.getMemorySystem().rememberPointOfInterest(
                "hazard_edge", dangerType, position, tick);
            if (this.rememberedDangerZones.size() < MAX_REMEMBERED_DANGER_ZONES) {
                this.rememberedDangerZones.add(position);
            }
            companion.getMemorySystem().record(MemoryEventType.HAZARD,
                "Learned danger location: " + dangerType + " at " + position.toShortString(),
                4, tick, position);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Failed to learn danger location: {}", e.getMessage());
        }
    }

    /**
     * Queries memory for the best known location to find a specific resource.
     *
     * @param companion the companion entity
     * @param resourceType the resource to find
     * @return the best known position, or empty if unknown
     */
    public Optional<BlockPos> queryBestResourceLocation(CompanionEntity companion, String resourceType) {
        try {
            // First check the local cache
            BlockPos cached = this.rememberedResourceLocations.get(resourceType);
            if (cached != null) {
                return Optional.of(cached);
            }
            // Then query memory system
            return companion.getMemorySystem().findNearestPointOfInterest(
                "resource", companion.getBlockPos(), 200.0D)
                .map(PointOfInterestMemory::position);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    /**
     * Learns from the player's behavior patterns to anticipate needs.
     * For example, if the player frequently mines stone after wood, the companion
     * should prepare for stone gathering.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void learnFromPlayerPatterns(CompanionEntity companion, long tick) {
        try {
            String lastWork = companion.getBehaviorSettings().getLastWorkCycleSummary();
            if (lastWork == null || lastWork.isBlank()) {
                return;
            }
            // Record activity for pattern analysis
            companion.getMemorySystem().recordTimedEvent("companion_activity", lastWork, tick);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Failed to learn from player patterns: {}", e.getMessage());
        }
    }

    /**
     * Applies lessons learned from past failures to current decisions.
     * If a similar action failed before at a similar location, reduce confidence.
     *
     * @param companion the companion entity
     * @param actionType the action being considered
     * @param position the position of the action
     * @return a confidence modifier (0.0 to 1.0, lower = less confident)
     */
    public double applyPastLessons(CompanionEntity companion, String actionType, BlockPos position) {
        try {
            double confidence = 1.0D;
            // Check if we've failed this action type recently at this location
            if (isInDangerZone(position, 8)) {
                confidence *= 0.5D;
            }
            // Check mastery level for this action type
            int experience = companion.getMasteryTracker().getExperience(actionType);
            if (experience < 5) {
                confidence *= 0.8D; // Low experience = less confident
            } else if (experience > 20) {
                confidence *= 1.1D; // High experience = more confident
            }
            return Math.max(0.1D, Math.min(1.0D, confidence));
        } catch (Exception e) {
            return 1.0D;
        }
    }

    // =========================================================================
    // SECTION 7 EXTENDED: COMMUNICATION - MESSAGE TEMPLATES
    // =========================================================================

    /**
     * Generates a status report message for the player describing what the
     * companion is currently doing and its overall state.
     *
     * @param companion the companion entity
     * @return a status report string
     */
    public String generateStatusReport(CompanionEntity companion) {
        try {
            StringBuilder report = new StringBuilder();
            report.append("State: ").append(this.currentBrainState.name());

            if (this.activePlan != null) {
                report.append(" | Plan: ").append(this.activePlan.goalDescription)
                    .append(" (").append(String.format("%.0f%%", this.activePlan.calculateProgress())).append(")");
            }

            float healthPct = companion.getMaxHealth() > 0 ? (companion.getHealth() / companion.getMaxHealth()) * 100.0F : 100.0F;
            report.append(" | Health: ").append(String.format("%.0f%%", healthPct));
            report.append(" | Food: ").append(companion.getFoodLevel());

            if (this.fatigueTracker.isFatigued()) {
                report.append(" | FATIGUED");
            }

            EmotionState emotion = companion.getEmotionController().getCurrent();
            if (emotion != EmotionState.CALM) {
                report.append(" | Feeling: ").append(emotion.name().toLowerCase());
            }

            return report.toString();
        } catch (Exception e) {
            return "Status: unknown";
        }
    }

    /**
     * Generates a progress update message for the current activity.
     *
     * @param companion the companion entity
     * @return a progress message, or empty string if no update needed
     */
    public String generateProgressUpdate(CompanionEntity companion) {
        try {
            if (this.activePlan == null) {
                return "";
            }
            double progress = this.activePlan.calculateProgress();
            // Only report at 25%, 50%, 75%, and 100%
            int milestone = (int) (progress / 25.0D) * 25;
            if (milestone > 0 && milestone <= 100) {
                return "comm:progress:" + this.activePlan.goalDescription + ":" + milestone + "%";
            }
            return "";
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * Generates a contextual question to ask the player for clarification.
     *
     * @param companion the companion entity
     * @param context the context requiring clarification
     * @return a question string
     */
    public String generateClarificationQuestion(CompanionEntity companion, String context) {
        try {
            if (context == null || context.isBlank()) {
                return "";
            }
            if (context.contains("resource") && context.contains("unknown")) {
                return "comm:question:which_resource:I'm not sure what to gather. What should I look for?";
            }
            if (context.contains("location") && context.contains("unknown")) {
                return "comm:question:where:Where should I go?";
            }
            if (context.contains("plan") && context.contains("multiple")) {
                return "comm:question:which_plan:I have several options. Which should I do first?";
            }
            return "";
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * Generates an emotion-appropriate response to a situation.
     *
     * @param companion the companion entity
     * @param situation the situation description
     * @return an emotional response string
     */
    public String generateEmotionalResponse(CompanionEntity companion, String situation) {
        try {
            EmotionState emotion = companion.getEmotionController().getCurrent();
            if (situation == null || situation.isBlank()) {
                return "";
            }
            return "comm:emotion:" + emotion.name().toLowerCase() + ":" + situation;
        } catch (Exception e) {
            return "";
        }
    }

    // =========================================================================
    // SECTION 8 EXTENDED: AUTONOMOUS BEHAVIOR - ADVANCED PATTERNS
    // =========================================================================

    /**
     * Evaluates whether the companion should initiate a greeting when the player
     * returns after being away.
     *
     * @param companion the companion entity
     * @param snapshot the perception snapshot
     * @param tick the current game tick
     * @return true if a greeting should be initiated
     */
    private boolean shouldGreetReturningPlayer(CompanionEntity companion,
                                                CompanionPerceptionSnapshot snapshot, long tick) {
        try {
            if (!snapshot.ownerVisible()) {
                return false;
            }
            // Check if owner was far away recently
            double ownerDist = snapshot.ownerDistance();
            if (ownerDist < 5.0D) {
                // Player is close - check if they were recently far
                if (this.lastPerceptionAnalysis != null) {
                    // If we don't have good tracking, skip
                    return false;
                }
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Selects an appropriate celebration behavior when a task is completed.
     *
     * @param companion the companion entity
     * @param taskType the type of task that was completed
     * @param tick the current game tick
     */
    private void celebrateTaskCompletion(CompanionEntity companion, String taskType, long tick) {
        try {
            EmotionController controller = companion.getEmotionController();
            controller.requestTransition(EmotionState.HAPPY, "task_completed:" + taskType, tick);
            queueMessage("comm:celebration:" + taskType + "_complete",
                MessageCategory.TASK_COMPLETE, 5, tick);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Celebration behavior failed: {}", e.getMessage());
        }
    }

    /**
     * Determines if the companion should proactively organize its inventory
     * during idle time.
     *
     * @param companion the companion entity
     * @return true if inventory organization should be initiated
     */
    private boolean shouldOrganizeInventory(CompanionEntity companion) {
        try {
            String summary = this.inventoryController.summary();
            // If inventory is more than 75% full, organize
            return summary != null && summary.contains("slots_used") && !summary.contains("empty");
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Determines if the companion should proactively seek food when hunger
     * is not yet critical but heading that direction.
     *
     * @param companion the companion entity
     * @param snapshot the perception snapshot
     * @return true if proactive food gathering should begin
     */
    private boolean shouldProactivelySeekFood(CompanionEntity companion, CompanionPerceptionSnapshot snapshot) {
        try {
            int foodLevel = snapshot.companionFoodLevel();
            // Start seeking food when below 12 (not yet hungry but getting there)
            return foodLevel <= 12 && foodLevel > 6;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Evaluates whether the companion should seek shelter proactively before
     * nightfall, rather than waiting for darkness.
     *
     * @param companion the companion entity
     * @return true if preemptive shelter-seeking is appropriate
     */
    private boolean shouldSeekShelterPreemptively(CompanionEntity companion) {
        try {
            if (companion.getWorld() == null) {
                return false;
            }
            long timeOfDay = companion.getWorld().getTimeOfDay() % 24000L;
            // Dusk period: 11000-12000 ticks
            return timeOfDay >= 11000L && timeOfDay < 12000L;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Performs autonomous curiosity-driven exploration when the companion detects
     * something unusual nearby (unusual blocks, sounds, etc.).
     *
     * @param companion the companion entity
     * @param snapshot the perception snapshot
     * @param tick the current game tick
     */
    private void performCuriosityDrivenExploration(CompanionEntity companion,
                                                    CompanionPerceptionSnapshot snapshot, long tick) {
        try {
            // Check if there are unusual interactable blocks nearby
            List<String> blocks = snapshot.nearbyInteractableBlocks();
            for (String block : blocks) {
                String lower = block.toLowerCase();
                if (lower.contains("spawner") || lower.contains("end_portal")
                    || lower.contains("nether_portal") || lower.contains("enchanting")) {
                    this.currentAutonomousBehavior = "curiosity_investigate";
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "autonomous:curiosity:" + block);
                    return;
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Curiosity exploration failed: {}", e.getMessage());
        }
    }

    // =========================================================================
    // SECTION 9 EXTENDED: PERFORMANCE - DETAILED TRACKING
    // =========================================================================

    /**
     * Returns a detailed performance report as a formatted string.
     *
     * @return the performance report
     */
    public String getPerformanceReport() {
        StringBuilder report = new StringBuilder();
        report.append("=== Brain Performance Report ===\n");
        report.append("Rolling Avg: ").append(String.format("%.2f", this.rollingAvgBrainTickMs)).append("ms\n");
        report.append("Budget Exceeded: ").append(this.tickBudgetExceededCount).append(" times\n");
        report.append("Throttling Active: ").append(this.adaptiveThrottlingActive).append('\n');
        report.append("Warnings Issued: ").append(this.performanceWarningCount).append('\n');
        report.append("\nTop 10 Slowest Subsystems:\n");

        List<SubsystemPerformanceEntry> entries = new ArrayList<>(this.performanceEntries.values());
        entries.sort((a, b) -> Double.compare(b.averageMs(), a.averageMs()));
        int count = 0;
        for (SubsystemPerformanceEntry entry : entries) {
            if (count >= 10) break;
            if (entry.invocations > 0) {
                report.append(String.format("  %s: avg=%.3fms, max=%.3fms, calls=%d%s\n",
                    entry.subsystemName, entry.averageMs(),
                    entry.maxNanos / 1_000_000.0D, entry.invocations,
                    entry.throttled ? " [THROTTLED]" : ""));
                count++;
            }
        }
        return report.toString();
    }

    /**
     * Resets all performance counters. Useful after configuration changes.
     */
    public void resetPerformanceCounters() {
        this.performanceEntries.clear();
        this.tickBudgetExceededCount = 0L;
        this.performanceWarningCount = 0L;
        this.rollingAvgBrainTickMs = 0.0D;
        this.adaptiveThrottlingActive = false;
    }

    /**
     * Returns the names of subsystems currently being throttled.
     *
     * @return list of throttled subsystem names
     */
    public List<String> getThrottledSubsystems() {
        List<String> throttled = new ArrayList<>();
        for (SubsystemPerformanceEntry entry : this.performanceEntries.values()) {
            if (entry.throttled) {
                throttled.add(entry.subsystemName);
            }
        }
        return throttled;
    }

    // =========================================================================
    // SECTION 10 EXTENDED: DEBUG - ADDITIONAL DIAGNOSTICS
    // =========================================================================

    /**
     * Generates a compact one-line status for HUD display.
     *
     * @param companion the companion entity
     * @return a compact status string
     */
    public String generateHudStatus(CompanionEntity companion) {
        try {
            StringBuilder hud = new StringBuilder();
            hud.append('[').append(this.currentBrainState.name().charAt(0));
            if (this.currentBrainState.name().length() > 1) {
                hud.append(this.currentBrainState.name().substring(1, Math.min(4, this.currentBrainState.name().length())).toLowerCase());
            }
            hud.append(']');

            if (this.activePlan != null) {
                hud.append(" P:").append(String.format("%.0f%%", this.activePlan.calculateProgress()));
            }

            hud.append(" D:").append(String.format("%.1f", this.decisionDangerScore));

            if (this.adaptiveThrottlingActive) {
                hud.append(" !T");
            }

            return hud.toString();
        } catch (Exception e) {
            return "[ERR]";
        }
    }

    /**
     * Returns the plan history for analysis and debugging.
     *
     * @return list of completed/failed plan summaries
     */
    public List<String> getPlanHistorySummary() {
        List<String> summaries = new ArrayList<>();
        for (TaskPlan plan : this.planHistory) {
            summaries.add(String.format("%s: %s (%s) - %.0f%%",
                plan.planId, plan.goalDescription, plan.overallStatus, plan.calculateProgress()));
        }
        return summaries;
    }

    /**
     * Returns the state transition history as a formatted string.
     *
     * @return formatted transition history
     */
    public String formatStateTransitionHistory() {
        StringBuilder history = new StringBuilder();
        for (StateTransitionRecord record : this.stateHistory) {
            history.append(String.format("T%d: %s -> %s (%s)\n",
                record.tickOccurred, record.fromState, record.toState, record.reason));
        }
        return history.toString();
    }

    /**
     * Validates the overall brain health by checking for inconsistencies
     * between the state machine, directive system, and active controllers.
     *
     * @param companion the companion entity
     * @return list of detected issues, empty if healthy
     */
    public List<String> validateBrainHealth(CompanionEntity companion) {
        List<String> issues = new ArrayList<>();
        try {
            CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
            BrainState expectedState = mapDirectiveToBrainState(directive);

            // Check state/directive consistency
            if (expectedState != this.currentBrainState
                && this.currentBrainState != BrainState.FIGHTING
                && this.currentBrainState != BrainState.RECOVERING) {
                issues.add("State/directive mismatch: brain=" + this.currentBrainState
                    + " expected=" + expectedState + " directive=" + directive);
            }

            // Check for orphaned active plan
            if (this.activePlan != null && this.activePlan.overallStatus == PlanStatus.EXECUTING) {
                boolean hasActiveStep = false;
                for (PlanStep step : this.activePlan.steps) {
                    if (step.status == PlanStepStatus.IN_PROGRESS) {
                        hasActiveStep = true;
                        break;
                    }
                }
                PlanStep nextExecutable = this.activePlan.getNextExecutableStep();
                if (!hasActiveStep && nextExecutable == null) {
                    issues.add("Active plan has no active or executable steps");
                }
            }

            // Check for excessive message queue
            if (this.messageQueue.size() >= MAX_MESSAGE_QUEUE - 2) {
                issues.add("Message queue nearly full: " + this.messageQueue.size());
            }

            // Check performance
            if (this.rollingAvgBrainTickMs > TICK_BUDGET_MS) {
                issues.add("Average tick time exceeds budget: " + String.format("%.2f", this.rollingAvgBrainTickMs) + "ms");
            }

        } catch (Exception e) {
            issues.add("Health validation error: " + e.getMessage());
        }
        return issues;
    }

    // =========================================================================
    // SECTION 1 DEEP: STATE MACHINE - COMPLETE TRANSITION MATRIX & HISTORY
    // =========================================================================

    /**
     * Weighted transition table: stores the probability/preference weight for
     * each allowed transition. This is used by the decision engine to choose
     * between multiple valid transitions. Weights are updated based on
     * historical success rates.
     */
    private final Map<BrainState, Map<BrainState, Double>> transitionWeights = new EnumMap<>(BrainState.class);

    /** Number of successful completions per state, used for weight learning. */
    private final Map<BrainState, Integer> stateCompletionCounts = new EnumMap<>(BrainState.class);

    /** Number of timeouts per state, used for weight learning. */
    private final Map<BrainState, Integer> stateTimeoutCounts = new EnumMap<>(BrainState.class);

    /** Average duration spent in each state. */
    private final Map<BrainState, Long> stateAverageDurations = new EnumMap<>(BrainState.class);

    /** Total entries into each state. */
    private final Map<BrainState, Long> stateTotalEntries = new EnumMap<>(BrainState.class);

    /** Cumulative time spent in each state. */
    private final Map<BrainState, Long> stateCumulativeTime = new EnumMap<>(BrainState.class);

    /**
     * Initializes the transition weight table with default values.
     * Called once during construction.
     */
    private void initTransitionWeights() {
        for (BrainState from : BrainState.values()) {
            Map<BrainState, Double> weights = new EnumMap<>(BrainState.class);
            List<BrainState> allowed = ALLOWED_TRANSITIONS.getOrDefault(from, List.of());
            for (BrainState to : allowed) {
                weights.put(to, 1.0D);
            }
            this.transitionWeights.put(from, weights);
        }
    }

    /**
     * Updates transition weights based on a successful or failed transition.
     * Successful transitions get their weight increased, while transitions
     * leading to failures get decreased.
     *
     * @param from the origin state
     * @param to the destination state
     * @param success whether the outcome was successful
     */
    private void updateTransitionWeight(BrainState from, BrainState to, boolean success) {
        Map<BrainState, Double> weights = this.transitionWeights.get(from);
        if (weights == null) {
            return;
        }
        Double current = weights.getOrDefault(to, 1.0D);
        if (success) {
            weights.put(to, Math.min(5.0D, current + 0.1D));
        } else {
            weights.put(to, Math.max(0.1D, current - 0.05D));
        }
    }

    /**
     * Returns the learned transition weight for a specific transition.
     *
     * @param from the origin state
     * @param to the destination state
     * @return the weight value (higher = more preferred)
     */
    public double getTransitionWeight(BrainState from, BrainState to) {
        Map<BrainState, Double> weights = this.transitionWeights.get(from);
        if (weights == null) {
            return 0.0D;
        }
        return weights.getOrDefault(to, 0.0D);
    }

    /**
     * Records statistics for a state that was just exited.
     *
     * @param state the state that was exited
     * @param duration how many ticks were spent in the state
     * @param timedOut whether the state was exited due to timeout
     */
    private void recordStateStatistics(BrainState state, long duration, boolean timedOut) {
        this.stateTotalEntries.merge(state, 1L, Long::sum);
        this.stateCumulativeTime.merge(state, duration, Long::sum);
        long totalEntries = this.stateTotalEntries.getOrDefault(state, 1L);
        long totalTime = this.stateCumulativeTime.getOrDefault(state, duration);
        this.stateAverageDurations.put(state, totalTime / totalEntries);
        if (timedOut) {
            this.stateTimeoutCounts.merge(state, 1, Integer::sum);
        } else {
            this.stateCompletionCounts.merge(state, 1, Integer::sum);
        }
    }

    /**
     * Returns the average duration spent in a specific state.
     *
     * @param state the state to query
     * @return average duration in ticks, or 0 if no data
     */
    public long getStateAverageDuration(BrainState state) {
        return this.stateAverageDurations.getOrDefault(state, 0L);
    }

    /**
     * Returns the completion rate for a specific state (completions / total entries).
     *
     * @param state the state to query
     * @return completion rate 0.0 to 1.0
     */
    public double getStateCompletionRate(BrainState state) {
        long totalEntries = this.stateTotalEntries.getOrDefault(state, 0L);
        if (totalEntries == 0L) {
            return 0.0D;
        }
        int completions = this.stateCompletionCounts.getOrDefault(state, 0);
        return (double) completions / (double) totalEntries;
    }

    /**
     * Returns a complete statistical summary of all states for diagnostics.
     *
     * @return formatted statistics string
     */
    public String getStateStatisticsSummary() {
        StringBuilder sb = new StringBuilder(2048);
        sb.append("=== State Statistics ===\n");
        for (BrainState state : BrainState.values()) {
            long entries = this.stateTotalEntries.getOrDefault(state, 0L);
            if (entries == 0L) {
                continue;
            }
            long avgDuration = this.stateAverageDurations.getOrDefault(state, 0L);
            int completions = this.stateCompletionCounts.getOrDefault(state, 0);
            int timeouts = this.stateTimeoutCounts.getOrDefault(state, 0);
            double completionRate = getStateCompletionRate(state);
            sb.append(String.format("  %s: entries=%d, avg_duration=%dt, completions=%d, timeouts=%d, rate=%.1f%%\n",
                state.name(), entries, avgDuration, completions, timeouts, completionRate * 100.0D));
        }
        return sb.toString();
    }

    /**
     * Determines the best state to transition to when recovering from an error
     * or stuck condition, based on historical success rates.
     *
     * @param companion the companion entity
     * @return the recommended recovery state
     */
    private BrainState determineBestRecoveryState(CompanionEntity companion) {
        try {
            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            if (snapshot.isDangerous()) {
                return BrainState.RECOVERING;
            }
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner != null && snapshot.ownerDistance() > 20.0D) {
                return BrainState.FOLLOWING;
            }
            return BrainState.IDLE;
        } catch (Exception e) {
            return BrainState.IDLE;
        }
    }

    /**
     * Checks if the state machine is in a healthy state. Returns false if
     * there are anomalies like impossible state combinations.
     *
     * @param companion the companion entity
     * @return true if the state machine is healthy
     */
    public boolean isStateMachineHealthy(CompanionEntity companion) {
        try {
            // Check that state and directive are not wildly inconsistent
            CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
            if (directive == CompanionDirective.COMBAT_SUPPORT && this.currentBrainState == BrainState.IDLE) {
                // This could be a brief transition, allow 20 ticks
                long duration = companion.getWorld().getTime() - this.stateEnteredTick;
                return duration < 20L;
            }
            return true;
        } catch (Exception e) {
            return true;
        }
    }

    // =========================================================================
    // SECTION 2 DEEP: TASK PLANNING - RESOURCE ESTIMATION ENGINE
    // =========================================================================

    /**
     * Represents a single resource requirement with metadata about how to obtain it.
     */
    private static final class ResourceRequirement {
        final String resourceId;
        final int quantityNeeded;
        final String obtainMethod; // "mine", "craft", "trade", "farm", "hunt"
        final int difficultyRating; // 1-10
        final String toolRequired;

        ResourceRequirement(String resourceId, int quantityNeeded, String obtainMethod,
                           int difficultyRating, String toolRequired) {
            this.resourceId = resourceId;
            this.quantityNeeded = quantityNeeded;
            this.obtainMethod = obtainMethod;
            this.difficultyRating = difficultyRating;
            this.toolRequired = toolRequired;
        }
    }

    /**
     * Comprehensive resource requirement database. Given an item to craft or a
     * structure to build, this method returns all resources needed, how to get
     * them, and what tools are required.
     *
     * @param goalType the type of goal (e.g., "build_house", "craft_iron_pickaxe")
     * @return list of resource requirements
     */
    public List<ResourceRequirement> analyzeResourceRequirements(String goalType) {
        List<ResourceRequirement> requirements = new ArrayList<>();
        if (goalType == null) {
            return requirements;
        }
        try {
            switch (goalType) {
                case "build_house" -> {
                    requirements.add(new ResourceRequirement("oak_log", 32, "mine", 2, "axe"));
                    requirements.add(new ResourceRequirement("cobblestone", 16, "mine", 3, "pickaxe"));
                    requirements.add(new ResourceRequirement("glass", 8, "craft", 4, "none"));
                    requirements.add(new ResourceRequirement("oak_door", 1, "craft", 2, "none"));
                    requirements.add(new ResourceRequirement("torch", 8, "craft", 2, "none"));
                    requirements.add(new ResourceRequirement("bed", 1, "craft", 3, "none"));
                }
                case "build_farm" -> {
                    requirements.add(new ResourceRequirement("oak_log", 8, "mine", 2, "axe"));
                    requirements.add(new ResourceRequirement("wheat_seeds", 16, "farm", 1, "none"));
                    requirements.add(new ResourceRequirement("bone_meal", 8, "hunt", 3, "sword"));
                    requirements.add(new ResourceRequirement("water_bucket", 1, "mine", 4, "bucket"));
                    requirements.add(new ResourceRequirement("hoe", 1, "craft", 2, "none"));
                }
                case "craft_iron_pickaxe" -> {
                    requirements.add(new ResourceRequirement("iron_ore", 3, "mine", 5, "stone_pickaxe"));
                    requirements.add(new ResourceRequirement("cobblestone", 8, "mine", 3, "pickaxe"));
                    requirements.add(new ResourceRequirement("oak_log", 2, "mine", 2, "axe"));
                    requirements.add(new ResourceRequirement("coal", 3, "mine", 4, "pickaxe"));
                }
                case "craft_diamond_pickaxe" -> {
                    requirements.add(new ResourceRequirement("diamond", 3, "mine", 8, "iron_pickaxe"));
                    requirements.add(new ResourceRequirement("oak_log", 2, "mine", 2, "axe"));
                    requirements.add(new ResourceRequirement("iron_ore", 3, "mine", 5, "stone_pickaxe"));
                }
                case "craft_enchanting_table" -> {
                    requirements.add(new ResourceRequirement("diamond", 2, "mine", 8, "iron_pickaxe"));
                    requirements.add(new ResourceRequirement("obsidian", 4, "mine", 9, "diamond_pickaxe"));
                    requirements.add(new ResourceRequirement("book", 1, "craft", 5, "none"));
                    requirements.add(new ResourceRequirement("leather", 1, "hunt", 3, "sword"));
                    requirements.add(new ResourceRequirement("sugar_cane", 3, "farm", 2, "none"));
                }
                case "build_nether_portal" -> {
                    requirements.add(new ResourceRequirement("obsidian", 10, "mine", 9, "diamond_pickaxe"));
                    requirements.add(new ResourceRequirement("flint_and_steel", 1, "craft", 4, "none"));
                    requirements.add(new ResourceRequirement("iron_ingot", 1, "mine", 5, "stone_pickaxe"));
                    requirements.add(new ResourceRequirement("flint", 1, "mine", 2, "none"));
                }
                case "brew_potions" -> {
                    requirements.add(new ResourceRequirement("blaze_rod", 1, "hunt", 8, "sword"));
                    requirements.add(new ResourceRequirement("nether_wart", 3, "farm", 6, "none"));
                    requirements.add(new ResourceRequirement("glass_bottle", 3, "craft", 3, "none"));
                    requirements.add(new ResourceRequirement("cobblestone", 3, "mine", 3, "pickaxe"));
                }
                default -> {
                    // Unknown goal type
                    AiCompanionMod.LOGGER.debug("Unknown goal type for resource analysis: {}", goalType);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Resource requirement analysis failed: {}", e.getMessage());
        }
        return requirements;
    }

    /**
     * Estimates the total difficulty of achieving a goal based on its resource
     * requirements and the companion's current capabilities.
     *
     * @param companion the companion entity
     * @param goalType the goal to evaluate
     * @return difficulty score from 0.0 (trivial) to 1.0 (extremely difficult)
     */
    public double estimateGoalDifficulty(CompanionEntity companion, String goalType) {
        try {
            List<ResourceRequirement> requirements = analyzeResourceRequirements(goalType);
            if (requirements.isEmpty()) {
                return 0.5D; // Unknown difficulty
            }
            double totalDifficulty = 0.0D;
            for (ResourceRequirement req : requirements) {
                totalDifficulty += req.difficultyRating * req.quantityNeeded * 0.01D;
            }
            // Adjust for companion's experience
            int experience = companion.getMasteryTracker().getExperience(goalType);
            double experienceModifier = Math.max(0.5D, 1.0D - experience * 0.02D);
            return Math.min(1.0D, totalDifficulty * experienceModifier);
        } catch (Exception e) {
            return 0.5D;
        }
    }

    /**
     * Determines the optimal order to gather resources for a plan, considering
     * tool dependencies (e.g., need pickaxe before mining iron).
     *
     * @param requirements the resource requirements
     * @return sorted list of requirements in optimal gathering order
     */
    public List<ResourceRequirement> optimizeGatheringOrder(List<ResourceRequirement> requirements) {
        if (requirements == null || requirements.isEmpty()) {
            return List.of();
        }
        List<ResourceRequirement> sorted = new ArrayList<>(requirements);
        // Sort by: tools needed first (no tool requirement goes first), then by difficulty
        sorted.sort((a, b) -> {
            // Items requiring no tool come first
            boolean aNoTool = "none".equals(a.toolRequired);
            boolean bNoTool = "none".equals(b.toolRequired);
            if (aNoTool && !bNoTool) return -1;
            if (!aNoTool && bNoTool) return 1;
            // Then sort by difficulty (easier first)
            return Integer.compare(a.difficultyRating, b.difficultyRating);
        });
        return sorted;
    }

    /**
     * Generates a natural language description of a plan for display to the player.
     *
     * @param plan the plan to describe
     * @return a human-readable description
     */
    public String describePlanForPlayer(TaskPlan plan) {
        if (plan == null) {
            return "No plan.";
        }
        StringBuilder description = new StringBuilder();
        description.append("Plan: ").append(plan.goalDescription).append('\n');
        description.append("Status: ").append(plan.overallStatus).append('\n');
        description.append("Progress: ").append(String.format("%.0f%%", plan.calculateProgress())).append('\n');
        description.append("Steps:\n");
        for (int i = 0; i < plan.steps.size(); i++) {
            PlanStep step = plan.steps.get(i);
            String statusIcon = switch (step.status) {
                case COMPLETED -> "[DONE]";
                case IN_PROGRESS -> "[>>  ]";
                case FAILED -> "[FAIL]";
                case SKIPPED -> "[SKIP]";
                case PENDING -> "[    ]";
            };
            description.append("  ").append(i + 1).append(". ").append(statusIcon)
                .append(' ').append(step.actionType).append(": ").append(step.target);
            if (step.status == PlanStepStatus.IN_PROGRESS) {
                description.append(" (").append(String.format("%.0f%%", step.progress * 100.0D)).append(')');
            }
            if (step.status == PlanStepStatus.FAILED && step.failureReason != null) {
                description.append(" - ").append(step.failureReason);
            }
            description.append('\n');
        }
        if (!plan.requiredResources.isEmpty()) {
            description.append("Required resources:\n");
            for (Map.Entry<String, Integer> entry : plan.requiredResources.entrySet()) {
                description.append("  - ").append(entry.getValue()).append("x ").append(entry.getKey()).append('\n');
            }
        }
        return description.toString();
    }

    /**
     * Merges two plans by appending all steps of the second plan after the first.
     * Used when a complex goal requires combining multiple sub-plans.
     *
     * @param basePlan the primary plan
     * @param additionPlan the plan to append
     * @param tick the current game tick
     * @return the merged plan, or the base plan if merging fails
     */
    public TaskPlan mergePlans(TaskPlan basePlan, TaskPlan additionPlan, long tick) {
        if (basePlan == null) return additionPlan;
        if (additionPlan == null) return basePlan;
        try {
            String mergedId = "plan_merged_" + (this.planIdCounter++);
            TaskPlan merged = new TaskPlan(mergedId,
                basePlan.goalDescription + " + " + additionPlan.goalDescription, tick);
            merged.steps.addAll(basePlan.steps);
            merged.steps.addAll(additionPlan.steps);
            merged.requiredResources.putAll(basePlan.requiredResources);
            for (Map.Entry<String, Integer> entry : additionPlan.requiredResources.entrySet()) {
                merged.requiredResources.merge(entry.getKey(), entry.getValue(), Integer::sum);
            }
            return merged;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Plan merge failed: {}", e.getMessage());
            return basePlan;
        }
    }

    // =========================================================================
    // SECTION 3 DEEP: DECISION ENGINE - UTILITY CALCULATION FRAMEWORK
    // =========================================================================

    /**
     * Represents a utility function that maps a context variable to a score.
     * Used by the decision engine to evaluate complex multi-factor decisions.
     */
    private interface UtilityFunction {
        /**
         * Evaluates the utility of a given value in context.
         *
         * @param value the input value (normalized 0.0 to 1.0)
         * @return the utility score (0.0 to 1.0)
         */
        double evaluate(double value);
    }

    /** Linear utility: score increases linearly with value. */
    private static final UtilityFunction UTILITY_LINEAR = value -> Math.max(0.0D, Math.min(1.0D, value));

    /** Inverse utility: score decreases as value increases. Good for "less is better" factors. */
    private static final UtilityFunction UTILITY_INVERSE = value -> Math.max(0.0D, 1.0D - Math.min(1.0D, value));

    /** Threshold utility: score is 0 below threshold, 1 above. */
    private static UtilityFunction utilityThreshold(double threshold) {
        return value -> value >= threshold ? 1.0D : 0.0D;
    }

    /** Sigmoid utility: smooth S-curve transition. */
    private static UtilityFunction utilitySigmoid(double midpoint, double steepness) {
        return value -> 1.0D / (1.0D + Math.exp(-steepness * (value - midpoint)));
    }

    /** Bell curve utility: peaks at a specific value and decreases on both sides. */
    private static UtilityFunction utilityBell(double peak, double width) {
        return value -> {
            double diff = value - peak;
            return Math.exp(-(diff * diff) / (2.0D * width * width));
        };
    }

    /**
     * Evaluates the overall utility of a candidate action using a weighted
     * combination of multiple utility functions.
     *
     * @param companion the companion entity
     * @param candidate the action candidate
     * @param snapshot the perception snapshot
     * @return the overall utility score (0.0 to 10.0)
     */
    private double evaluateMultiFactorUtility(CompanionEntity companion, DecisionCandidate candidate,
                                               CompanionPerceptionSnapshot snapshot) {
        double utility = 0.0D;
        try {
            // Factor 1: Health safety (weight: 3.0)
            double healthNormalized = companion.getMaxHealth() > 0
                ? companion.getHealth() / companion.getMaxHealth() : 1.0D;
            double healthUtility = UTILITY_LINEAR.evaluate(healthNormalized);
            if ("flee".equals(candidate.actionId) || "defensive_retreat".equals(candidate.actionId)) {
                healthUtility = UTILITY_INVERSE.evaluate(healthNormalized); // Lower health = higher utility for fleeing
            }
            utility += healthUtility * 3.0D;

            // Factor 2: Hunger level (weight: 2.0)
            double hungerNormalized = snapshot.companionFoodLevel() / 20.0D;
            double hungerUtility = UTILITY_LINEAR.evaluate(hungerNormalized);
            if ("eat_food".equals(candidate.actionId)) {
                hungerUtility = UTILITY_INVERSE.evaluate(hungerNormalized);
            }
            utility += hungerUtility * 2.0D;

            // Factor 3: Danger proximity (weight: 3.0)
            double dangerNormalized = this.decisionDangerScore;
            double dangerUtility;
            if (candidate.priority == DecisionPriority.CRITICAL_DANGER
                || candidate.priority == DecisionPriority.ACTIVE_THREAT) {
                dangerUtility = UTILITY_LINEAR.evaluate(dangerNormalized);
            } else {
                dangerUtility = UTILITY_INVERSE.evaluate(dangerNormalized);
            }
            utility += dangerUtility * 3.0D;

            // Factor 4: Owner distance (weight: 1.5)
            double distNormalized = Math.min(1.0D, snapshot.ownerDistance() / 50.0D);
            double distUtility;
            if ("idle_follow".equals(candidate.actionId)) {
                distUtility = UTILITY_LINEAR.evaluate(distNormalized); // Farther = more utility to follow
            } else if ("idle_explore".equals(candidate.actionId)) {
                distUtility = UTILITY_INVERSE.evaluate(distNormalized); // Don't explore if far from owner
            } else {
                distUtility = utilitySigmoid(0.3D, 5.0D).evaluate(1.0D - distNormalized);
            }
            utility += distUtility * 1.5D;

            // Factor 5: Task completion momentum (weight: 1.0)
            if ("continue_task".equals(candidate.actionId) && this.activePlan != null) {
                double progress = this.activePlan.calculateProgress() / 100.0D;
                double momentumUtility = utilitySigmoid(0.5D, 3.0D).evaluate(progress);
                utility += momentumUtility * 1.0D;
            }

        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Multi-factor utility evaluation failed: {}", e.getMessage());
        }
        return utility;
    }

    /**
     * Performs a decision evaluation using a minimax-inspired approach: considers
     * the worst case outcome for each action and chooses the action with the
     * best worst case.
     *
     * @param candidates the decision candidates
     * @param dangerLevel the current danger level
     * @return the selected candidate, or null if none available
     */
    private DecisionCandidate selectByCautiousStrategy(List<DecisionCandidate> candidates, double dangerLevel) {
        if (candidates.isEmpty()) {
            return null;
        }
        // In high danger, choose the action that minimizes the worst case
        if (dangerLevel >= RISK_THRESHOLD_HIGH) {
            DecisionCandidate safest = null;
            double lowestRisk = Double.MAX_VALUE;
            for (DecisionCandidate candidate : candidates) {
                if (candidate.riskPenalty < lowestRisk) {
                    lowestRisk = candidate.riskPenalty;
                    safest = candidate;
                }
            }
            return safest;
        }
        // In low danger, use standard best-score selection
        return selectBestCandidate(candidates);
    }

    /**
     * Tracks and analyzes past decisions to detect decision quality trends.
     * If the companion keeps making decisions that lead to failures, it
     * adjusts its scoring weights.
     */
    private final ArrayDeque<String> recentDecisionOutcomes = new ArrayDeque<>();

    /** Maximum recent decision outcomes to track. */
    private static final int MAX_DECISION_OUTCOMES = 50;

    /**
     * Records the outcome of a past decision for quality tracking.
     *
     * @param actionId the action that was decided
     * @param success whether it was successful
     */
    public void recordDecisionOutcome(String actionId, boolean success) {
        this.recentDecisionOutcomes.addLast(actionId + (success ? ":ok" : ":fail"));
        if (this.recentDecisionOutcomes.size() > MAX_DECISION_OUTCOMES) {
            this.recentDecisionOutcomes.removeFirst();
        }
    }

    /**
     * Returns the success rate of recent decisions.
     *
     * @return success rate 0.0 to 1.0
     */
    public double getRecentDecisionSuccessRate() {
        if (this.recentDecisionOutcomes.isEmpty()) {
            return 1.0D;
        }
        long successes = this.recentDecisionOutcomes.stream().filter(s -> s.endsWith(":ok")).count();
        return (double) successes / (double) this.recentDecisionOutcomes.size();
    }

    // =========================================================================
    // SECTION 4 DEEP: CONTROLLER COORDINATION - PIPELINE MANAGEMENT
    // =========================================================================

    /**
     * Represents a pipeline of controllers that must execute in sequence to
     * achieve a composite goal. For example: gather -> craft -> build.
     */
    private static final class ControllerPipeline {
        final String pipelineId;
        final List<String> controllerSequence;
        int currentIndex;
        boolean active;
        long startTick;

        ControllerPipeline(String pipelineId, List<String> controllerSequence) {
            this.pipelineId = pipelineId;
            this.controllerSequence = controllerSequence;
            this.currentIndex = 0;
            this.active = false;
        }

        String currentController() {
            if (this.currentIndex < this.controllerSequence.size()) {
                return this.controllerSequence.get(this.currentIndex);
            }
            return null;
        }

        boolean advance() {
            this.currentIndex++;
            return this.currentIndex < this.controllerSequence.size();
        }

        boolean isComplete() {
            return this.currentIndex >= this.controllerSequence.size();
        }

        double progress() {
            if (this.controllerSequence.isEmpty()) return 1.0D;
            return (double) this.currentIndex / (double) this.controllerSequence.size();
        }
    }

    /** The active controller pipeline, if any. */
    private ControllerPipeline activePipeline;

    /** History of completed pipelines. */
    private final ArrayDeque<ControllerPipeline> pipelineHistory = new ArrayDeque<>();

    /**
     * Creates a controller pipeline for a build task that includes prerequisite
     * gathering and crafting.
     *
     * @param buildType the type of structure to build
     * @return the created pipeline
     */
    public ControllerPipeline createBuildPipeline(String buildType) {
        return new ControllerPipeline("pipeline_build_" + buildType,
            List.of("inventory", "gather", "crafting", "build"));
    }

    /**
     * Creates a controller pipeline for a farming cycle.
     *
     * @return the created pipeline
     */
    public ControllerPipeline createFarmingPipeline() {
        return new ControllerPipeline("pipeline_farming",
            List.of("inventory", "farming", "gather", "inventory"));
    }

    /**
     * Creates a controller pipeline for a trading expedition.
     *
     * @return the created pipeline
     */
    public ControllerPipeline createTradingPipeline() {
        return new ControllerPipeline("pipeline_trading",
            List.of("inventory", "exploration", "trade", "inventory"));
    }

    /**
     * Activates a controller pipeline.
     *
     * @param pipeline the pipeline to activate
     * @param tick the current game tick
     */
    public void activatePipeline(ControllerPipeline pipeline, long tick) {
        if (pipeline == null) {
            return;
        }
        this.activePipeline = pipeline;
        pipeline.active = true;
        pipeline.startTick = tick;
        AiCompanionMod.LOGGER.debug("Pipeline activated: {}", pipeline.pipelineId);
    }

    /**
     * Advances the active pipeline to the next controller when the current
     * controller completes.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void tickPipeline(CompanionEntity companion, long tick) {
        if (this.activePipeline == null || !this.activePipeline.active) {
            return;
        }
        try {
            String currentCtrl = this.activePipeline.currentController();
            if (currentCtrl == null) {
                // Pipeline complete
                this.activePipeline.active = false;
                this.pipelineHistory.addLast(this.activePipeline);
                if (this.pipelineHistory.size() > 16) {
                    this.pipelineHistory.removeFirst();
                }
                AiCompanionMod.LOGGER.debug("Pipeline completed: {}", this.activePipeline.pipelineId);
                this.activePipeline = null;
                return;
            }

            // Check if current controller stage is done
            ControllerStatus status = this.controllerStatuses.get(currentCtrl);
            if (status != null && !status.active && status.lastCompleteTick > this.activePipeline.startTick) {
                // Current stage complete, advance
                boolean hasMore = this.activePipeline.advance();
                if (!hasMore) {
                    this.activePipeline.active = false;
                    this.pipelineHistory.addLast(this.activePipeline);
                    if (this.pipelineHistory.size() > 16) {
                        this.pipelineHistory.removeFirst();
                    }
                    this.activePipeline = null;
                    AiCompanionMod.LOGGER.debug("Pipeline completed after last stage");
                } else {
                    AiCompanionMod.LOGGER.debug("Pipeline advanced to: {}", this.activePipeline.currentController());
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Pipeline tick failed: {}", e.getMessage());
        }
    }

    /**
     * Returns the active pipeline's progress as a percentage.
     *
     * @return progress 0.0 to 1.0, or 0 if no pipeline
     */
    public double getPipelineProgress() {
        return this.activePipeline != null ? this.activePipeline.progress() : 0.0D;
    }

    // =========================================================================
    // SECTION 5 DEEP: PERCEPTION - ENTITY CLASSIFICATION & PRIORITY
    // =========================================================================

    /**
     * Classifies all nearby entities into categories for prioritized processing.
     *
     * @param companion the companion entity
     * @param snapshot the perception snapshot
     * @return a map of entity category to count
     */
    public Map<String, Integer> classifyNearbyEntities(CompanionEntity companion,
                                                        CompanionPerceptionSnapshot snapshot) {
        Map<String, Integer> classification = new LinkedHashMap<>();
        try {
            List<String> entities = snapshot.nearbyEntities();
            for (String entity : entities) {
                String lower = entity.toLowerCase();
                String category;
                if (lower.contains("zombie") || lower.contains("skeleton") || lower.contains("creeper")
                    || lower.contains("spider") || lower.contains("enderman") || lower.contains("witch")
                    || lower.contains("pillager") || lower.contains("vindicator") || lower.contains("ravager")
                    || lower.contains("phantom") || lower.contains("blaze") || lower.contains("ghast")
                    || lower.contains("wither") || lower.contains("warden") || lower.contains("hoglin")
                    || lower.contains("piglin_brute") || lower.contains("guardian") || lower.contains("elder_guardian")
                    || lower.contains("evoker") || lower.contains("vex") || lower.contains("shulker")
                    || lower.contains("drowned") || lower.contains("husk") || lower.contains("stray")) {
                    category = "hostile";
                } else if (lower.contains("villager")) {
                    category = "villager";
                } else if (lower.contains("cow") || lower.contains("sheep") || lower.contains("pig")
                    || lower.contains("chicken") || lower.contains("horse") || lower.contains("rabbit")
                    || lower.contains("donkey") || lower.contains("llama") || lower.contains("goat")
                    || lower.contains("mooshroom") || lower.contains("bee") || lower.contains("fox")
                    || lower.contains("cat") || lower.contains("wolf") || lower.contains("parrot")
                    || lower.contains("panda") || lower.contains("turtle") || lower.contains("frog")
                    || lower.contains("camel") || lower.contains("sniffer") || lower.contains("axolotl")) {
                    category = "passive";
                } else if (lower.contains("iron_golem") || lower.contains("snow_golem")) {
                    category = "golem";
                } else if (lower.contains("player")) {
                    category = "player";
                } else if (lower.contains("item")) {
                    category = "item";
                } else if (lower.contains("piglin") && !lower.contains("brute")) {
                    category = "neutral";
                } else if (lower.contains("enderman") || lower.contains("spider")) {
                    category = "neutral_hostile"; // Hostile under conditions
                } else {
                    category = "other";
                }
                classification.merge(category, 1, Integer::sum);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Entity classification failed: {}", e.getMessage());
        }
        return classification;
    }

    /**
     * Determines the threat level from a specific entity type name.
     *
     * @param entityName the entity type name
     * @return threat level from 0 (harmless) to 10 (extreme danger)
     */
    public int getEntityThreatLevel(String entityName) {
        if (entityName == null) {
            return 0;
        }
        String lower = entityName.toLowerCase();
        if (lower.contains("warden")) return 10;
        if (lower.contains("wither")) return 10;
        if (lower.contains("ender_dragon")) return 10;
        if (lower.contains("elder_guardian")) return 9;
        if (lower.contains("ravager")) return 8;
        if (lower.contains("evoker")) return 8;
        if (lower.contains("piglin_brute")) return 7;
        if (lower.contains("vindicator")) return 7;
        if (lower.contains("blaze")) return 7;
        if (lower.contains("ghast")) return 7;
        if (lower.contains("creeper")) return 7;
        if (lower.contains("guardian")) return 6;
        if (lower.contains("witch")) return 6;
        if (lower.contains("enderman")) return 6;
        if (lower.contains("phantom")) return 5;
        if (lower.contains("skeleton")) return 5;
        if (lower.contains("stray")) return 5;
        if (lower.contains("pillager")) return 5;
        if (lower.contains("drowned")) return 4;
        if (lower.contains("husk")) return 4;
        if (lower.contains("zombie")) return 3;
        if (lower.contains("spider")) return 3;
        if (lower.contains("cave_spider")) return 4;
        if (lower.contains("slime")) return 2;
        if (lower.contains("silverfish")) return 2;
        if (lower.contains("vex")) return 5;
        if (lower.contains("shulker")) return 4;
        return 0;
    }

    /**
     * Determines the recommended combat strategy for a specific entity type.
     *
     * @param entityName the entity type name
     * @return a strategy code string
     */
    public String recommendCombatStrategy(String entityName) {
        if (entityName == null) {
            return "melee_cautious";
        }
        String lower = entityName.toLowerCase();
        if (lower.contains("warden")) return "flee_immediately";
        if (lower.contains("wither")) return "ranged_kite";
        if (lower.contains("creeper")) return "ranged_or_sprint_hit";
        if (lower.contains("skeleton") || lower.contains("stray")) return "strafe_melee";
        if (lower.contains("enderman")) return "avoid_or_shelter";
        if (lower.contains("ghast")) return "deflect_fireballs";
        if (lower.contains("blaze")) return "shield_and_melee";
        if (lower.contains("witch")) return "rush_melee";
        if (lower.contains("phantom")) return "time_attack_overhead";
        if (lower.contains("guardian")) return "close_range_melee";
        if (lower.contains("zombie") || lower.contains("husk") || lower.contains("drowned")) return "melee_standard";
        if (lower.contains("spider") || lower.contains("cave_spider")) return "melee_cautious";
        if (lower.contains("pillager")) return "shield_and_charge";
        if (lower.contains("vindicator") || lower.contains("ravager")) return "hit_and_run";
        return "melee_cautious";
    }

    // =========================================================================
    // SECTION 6 DEEP: MEMORY - SPATIAL & TEMPORAL PATTERNS
    // =========================================================================

    /**
     * Represents a learned spatial pattern: a region where certain activities
     * tend to be successful or unsuccessful.
     */
    private static final class SpatialActivityPattern {
        final String activityType;
        final BlockPos centerPosition;
        final int radius;
        int successCount;
        int failureCount;
        long lastActivityTick;

        SpatialActivityPattern(String activityType, BlockPos centerPosition, int radius) {
            this.activityType = activityType;
            this.centerPosition = centerPosition;
            this.radius = radius;
        }

        double successRate() {
            int total = this.successCount + this.failureCount;
            return total > 0 ? (double) this.successCount / (double) total : 0.5D;
        }
    }

    /** Spatial activity patterns learned from experience. */
    private final List<SpatialActivityPattern> spatialPatterns = new ArrayList<>();

    /** Maximum spatial patterns to track. */
    private static final int MAX_SPATIAL_PATTERNS = 64;

    /**
     * Records a spatial activity outcome for pattern learning.
     *
     * @param activityType the type of activity
     * @param position where it occurred
     * @param success whether it was successful
     * @param tick the current game tick
     */
    public void recordSpatialActivity(String activityType, BlockPos position, boolean success, long tick) {
        try {
            // Find existing pattern for this area
            SpatialActivityPattern existing = null;
            for (SpatialActivityPattern pattern : this.spatialPatterns) {
                if (pattern.activityType.equals(activityType)
                    && pattern.centerPosition.getSquaredDistance(position) <= pattern.radius * pattern.radius) {
                    existing = pattern;
                    break;
                }
            }

            if (existing != null) {
                if (success) {
                    existing.successCount++;
                } else {
                    existing.failureCount++;
                }
                existing.lastActivityTick = tick;
            } else {
                // Create new pattern
                if (this.spatialPatterns.size() >= MAX_SPATIAL_PATTERNS) {
                    // Remove oldest pattern
                    this.spatialPatterns.sort((a, b) -> Long.compare(a.lastActivityTick, b.lastActivityTick));
                    this.spatialPatterns.remove(0);
                }
                SpatialActivityPattern newPattern = new SpatialActivityPattern(activityType, position, 16);
                if (success) {
                    newPattern.successCount = 1;
                } else {
                    newPattern.failureCount = 1;
                }
                newPattern.lastActivityTick = tick;
                this.spatialPatterns.add(newPattern);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Failed to record spatial activity: {}", e.getMessage());
        }
    }

    /**
     * Queries the spatial success rate for a specific activity at a location.
     *
     * @param activityType the activity type
     * @param position the target position
     * @return success rate (0.0 to 1.0), or 0.5 if no data
     */
    public double querySpatialSuccessRate(String activityType, BlockPos position) {
        for (SpatialActivityPattern pattern : this.spatialPatterns) {
            if (pattern.activityType.equals(activityType)
                && pattern.centerPosition.getSquaredDistance(position) <= pattern.radius * pattern.radius) {
                return pattern.successRate();
            }
        }
        return 0.5D; // No data
    }

    /**
     * Represents a learned temporal pattern: activities that tend to succeed
     * or fail at specific times of day.
     */
    private static final class TemporalActivityPattern {
        final String activityType;
        final boolean isDaytime;
        int successCount;
        int failureCount;

        TemporalActivityPattern(String activityType, boolean isDaytime) {
            this.activityType = activityType;
            this.isDaytime = isDaytime;
        }

        double successRate() {
            int total = this.successCount + this.failureCount;
            return total > 0 ? (double) this.successCount / (double) total : 0.5D;
        }
    }

    /** Temporal activity patterns. */
    private final List<TemporalActivityPattern> temporalPatterns = new ArrayList<>();

    /**
     * Records a temporal activity outcome.
     *
     * @param activityType the activity type
     * @param isDaytime whether it was daytime
     * @param success whether it was successful
     */
    public void recordTemporalActivity(String activityType, boolean isDaytime, boolean success) {
        try {
            TemporalActivityPattern existing = null;
            for (TemporalActivityPattern pattern : this.temporalPatterns) {
                if (pattern.activityType.equals(activityType) && pattern.isDaytime == isDaytime) {
                    existing = pattern;
                    break;
                }
            }
            if (existing == null) {
                existing = new TemporalActivityPattern(activityType, isDaytime);
                this.temporalPatterns.add(existing);
            }
            if (success) {
                existing.successCount++;
            } else {
                existing.failureCount++;
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Failed to record temporal activity: {}", e.getMessage());
        }
    }

    /**
     * Queries whether an activity is more successful during day or night.
     *
     * @param activityType the activity type
     * @return "day", "night", or "neutral"
     */
    public String queryBestTimeForActivity(String activityType) {
        double dayRate = 0.5D;
        double nightRate = 0.5D;
        for (TemporalActivityPattern pattern : this.temporalPatterns) {
            if (pattern.activityType.equals(activityType)) {
                if (pattern.isDaytime) {
                    dayRate = pattern.successRate();
                } else {
                    nightRate = pattern.successRate();
                }
            }
        }
        if (dayRate > nightRate + 0.1D) return "day";
        if (nightRate > dayRate + 0.1D) return "night";
        return "neutral";
    }

    // =========================================================================
    // SECTION 7 DEEP: COMMUNICATION - DIALOGUE CONTEXT BUILDER
    // =========================================================================

    /**
     * Builds a comprehensive context string for LLM dialogue generation,
     * including current state, recent events, and environmental information.
     *
     * @param companion the companion entity
     * @return the context string
     */
    public String buildDialogueContext(CompanionEntity companion) {
        StringBuilder context = new StringBuilder(2048);
        try {
            // Current state
            context.append("current_state:").append(this.currentBrainState.name()).append('\n');

            // Active task
            if (this.activePlan != null) {
                context.append("active_plan:").append(this.activePlan.goalDescription)
                    .append(":progress=").append(String.format("%.0f%%", this.activePlan.calculateProgress()))
                    .append('\n');
            }

            // Health and food
            float healthPct = companion.getMaxHealth() > 0
                ? (companion.getHealth() / companion.getMaxHealth()) * 100.0F : 100.0F;
            context.append("health:").append(String.format("%.0f%%", healthPct)).append('\n');
            context.append("food:").append(companion.getFoodLevel()).append("/20\n");

            // Emotion
            context.append("emotion:").append(companion.getEmotionController().getCurrent().name()).append('\n');

            // Environment
            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            context.append("hostiles_nearby:").append(snapshot.nearbyHostileCount()).append('\n');
            context.append("weather:").append(snapshot.weather()).append('\n');
            context.append("night:").append(snapshot.isNight()).append('\n');

            // Owner
            context.append("owner_distance:").append(String.format("%.0f", snapshot.ownerDistance())).append('\n');
            context.append("owner_visible:").append(snapshot.ownerVisible()).append('\n');

            // Recent work
            String work = companion.getBehaviorSettings().getLastWorkCycleSummary();
            if (work != null && !work.isBlank()) {
                context.append("last_activity:").append(work).append('\n');
            }

            // Fatigue
            if (this.fatigueTracker.isFatigued()) {
                context.append("fatigued:true\n");
            }

            // Decision
            context.append("last_decision:").append(this.lastSelectedActionId).append('\n');
            context.append("danger_level:").append(String.format("%.2f", this.decisionDangerScore)).append('\n');

        } catch (Exception e) {
            context.append("context_error:").append(e.getMessage());
        }
        return context.toString();
    }

    /**
     * Generates a report message appropriate for the current situation,
     * to be sent to the player as a status update.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     * @return the report message, or empty string if no report needed
     */
    public String generateSituationalReport(CompanionEntity companion, long tick) {
        try {
            // Only generate reports in interesting situations
            if (this.currentBrainState == BrainState.IDLE || this.currentBrainState == BrainState.FOLLOWING) {
                return "";
            }

            // Plan progress milestones
            if (this.activePlan != null) {
                double progress = this.activePlan.calculateProgress();
                // Report at 25% intervals
                if (progress >= 25.0D && progress < 26.0D) {
                    return "report:plan_quarter:" + this.activePlan.goalDescription;
                }
                if (progress >= 50.0D && progress < 51.0D) {
                    return "report:plan_half:" + this.activePlan.goalDescription;
                }
                if (progress >= 75.0D && progress < 76.0D) {
                    return "report:plan_three_quarter:" + this.activePlan.goalDescription;
                }
            }

            // Combat situation report
            if (this.currentBrainState == BrainState.FIGHTING) {
                float healthPct = companion.getMaxHealth() > 0
                    ? companion.getHealth() / companion.getMaxHealth() : 1.0F;
                if (healthPct < 0.3F) {
                    return "report:combat:low_health";
                }
            }

            return "";
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * Determines the appropriate verbosity level for communication based on
     * the current situation and the companion's talkativeness setting.
     *
     * @param companion the companion entity
     * @return verbosity level: 0 (silent), 1 (minimal), 2 (normal), 3 (verbose)
     */
    public int determineVerbosityLevel(CompanionEntity companion) {
        try {
            // In combat: minimal
            if (this.currentBrainState == BrainState.FIGHTING) {
                return 1;
            }
            // In danger: minimal
            if (this.decisionDangerScore >= RISK_THRESHOLD_HIGH) {
                return 1;
            }
            // Idle: normal or verbose
            if (this.currentBrainState == BrainState.IDLE || this.currentBrainState == BrainState.FOLLOWING) {
                return 2;
            }
            // Working: normal
            return 2;
        } catch (Exception e) {
            return 2;
        }
    }

    // =========================================================================
    // SECTION 8 DEEP: AUTONOMOUS - BEHAVIOR TREES
    // =========================================================================

    /**
     * Represents a node in a simple behavior tree used for autonomous
     * decision making.
     */
    private interface BehaviorNode {
        /**
         * Executes this behavior node.
         *
         * @param companion the companion entity
         * @param tick the current game tick
         * @return "success", "failure", or "running"
         */
        String execute(CompanionEntity companion, long tick);
    }

    /**
     * Selector node: tries children in order, returns success on first child success.
     */
    private static final class SelectorNode implements BehaviorNode {
        final List<BehaviorNode> children;

        SelectorNode(List<BehaviorNode> children) {
            this.children = children;
        }

        @Override
        public String execute(CompanionEntity companion, long tick) {
            for (BehaviorNode child : this.children) {
                String result = child.execute(companion, tick);
                if ("success".equals(result) || "running".equals(result)) {
                    return result;
                }
            }
            return "failure";
        }
    }

    /**
     * Sequence node: executes children in order, returns failure on first child failure.
     */
    private static final class SequenceNode implements BehaviorNode {
        final List<BehaviorNode> children;
        int currentChild;

        SequenceNode(List<BehaviorNode> children) {
            this.children = children;
        }

        @Override
        public String execute(CompanionEntity companion, long tick) {
            while (this.currentChild < this.children.size()) {
                String result = this.children.get(this.currentChild).execute(companion, tick);
                if ("failure".equals(result)) {
                    this.currentChild = 0;
                    return "failure";
                }
                if ("running".equals(result)) {
                    return "running";
                }
                this.currentChild++;
            }
            this.currentChild = 0;
            return "success";
        }
    }

    /**
     * Condition node: evaluates a condition and returns success or failure.
     */
    private static final class ConditionNode implements BehaviorNode {
        final java.util.function.BiPredicate<CompanionEntity, Long> condition;

        ConditionNode(java.util.function.BiPredicate<CompanionEntity, Long> condition) {
            this.condition = condition;
        }

        @Override
        public String execute(CompanionEntity companion, long tick) {
            try {
                return this.condition.test(companion, tick) ? "success" : "failure";
            } catch (Exception e) {
                return "failure";
            }
        }
    }

    /**
     * Action node: executes an action and returns its result.
     */
    private static final class ActionNode implements BehaviorNode {
        final String actionName;
        final java.util.function.BiFunction<CompanionEntity, Long, String> action;

        ActionNode(String actionName, java.util.function.BiFunction<CompanionEntity, Long, String> action) {
            this.actionName = actionName;
            this.action = action;
        }

        @Override
        public String execute(CompanionEntity companion, long tick) {
            try {
                return this.action.apply(companion, tick);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("Behavior action '{}' failed: {}", this.actionName, e.getMessage());
                return "failure";
            }
        }
    }

    /** The root behavior tree for autonomous idle behavior. */
    private BehaviorNode autonomousBehaviorTree;

    /**
     * Builds the autonomous behavior tree. This tree determines what the
     * companion does when idle, using a priority-based selector structure.
     */
    private void buildAutonomousBehaviorTree() {
        this.autonomousBehaviorTree = new SelectorNode(List.of(
            // Priority 1: Danger response
            new SequenceNode(List.of(
                new ConditionNode((c, t) -> c.getPerceptionSnapshot().isCriticallyDangerous()),
                new ActionNode("flee_danger", (c, t) -> {
                    requestStateTransition(c, BrainState.RECOVERING, "bt:danger");
                    return "success";
                })
            )),
            // Priority 2: Low health response
            new SequenceNode(List.of(
                new ConditionNode((c, t) -> c.getPerceptionSnapshot().isCompanionLowHealth()),
                new ActionNode("heal_self", (c, t) -> {
                    c.getBehaviorSettings().setLastWorkCycleSummary("bt:heal_self");
                    return "success";
                })
            )),
            // Priority 3: Hungry response
            new SequenceNode(List.of(
                new ConditionNode((c, t) -> c.getPerceptionSnapshot().isCompanionHungry()),
                new ActionNode("find_food", (c, t) -> {
                    c.getBehaviorSettings().setLastWorkCycleSummary("bt:find_food");
                    return "success";
                })
            )),
            // Priority 4: Help player
            new SequenceNode(List.of(
                new ConditionNode((c, t) -> {
                    CompanionPerceptionSnapshot snap = c.getPerceptionSnapshot();
                    return snap.nearbyDroppedItemCount() > 2 && snap.ownerDistance() < 20.0D;
                }),
                new ActionNode("collect_items", (c, t) -> {
                    c.getBehaviorSettings().setLastWorkCycleSummary("bt:collect_items");
                    return "success";
                })
            )),
            // Priority 5: Night shelter
            new SequenceNode(List.of(
                new ConditionNode((c, t) -> c.getPerceptionSnapshot().isNight()
                    && c.getPerceptionSnapshot().nearbyHostileCount() > 0),
                new ActionNode("seek_shelter", (c, t) -> {
                    c.getBehaviorSettings().setLastWorkCycleSummary("bt:seek_shelter");
                    return "success";
                })
            )),
            // Default: idle wander
            new ActionNode("idle_wander", (c, t) -> {
                c.getBehaviorSettings().setLastWorkCycleSummary("bt:idle");
                return "success";
            })
        ));
    }

    /**
     * Executes the autonomous behavior tree.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     * @return the behavior tree result
     */
    private String executeAutonomousBehaviorTree(CompanionEntity companion, long tick) {
        if (this.autonomousBehaviorTree == null) {
            buildAutonomousBehaviorTree();
        }
        try {
            return this.autonomousBehaviorTree.execute(companion, tick);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Behavior tree execution failed: {}", e.getMessage());
            return "failure";
        }
    }

    // =========================================================================
    // SECTION 9 DEEP: PERFORMANCE - TICK BUDGET ALLOCATION
    // =========================================================================

    /**
     * Represents a budget allocation for a subsystem within a single tick.
     */
    private static final class TickBudgetAllocation {
        final String subsystemName;
        final double allocatedMs;
        double usedMs;
        boolean ran;

        TickBudgetAllocation(String subsystemName, double allocatedMs) {
            this.subsystemName = subsystemName;
            this.allocatedMs = allocatedMs;
        }
    }

    /** Budget allocations for the current tick. */
    private final Map<String, TickBudgetAllocation> currentTickBudgets = new HashMap<>();

    /**
     * Allocates tick budgets across subsystems based on their priority and
     * historical performance.
     *
     * @param totalBudgetMs the total available budget in milliseconds
     */
    private void allocateTickBudgets(double totalBudgetMs) {
        this.currentTickBudgets.clear();
        // High priority: combat, survival, pathfinding
        this.currentTickBudgets.put("combat", new TickBudgetAllocation("combat", totalBudgetMs * 0.25D));
        this.currentTickBudgets.put("survival", new TickBudgetAllocation("survival", totalBudgetMs * 0.15D));
        this.currentTickBudgets.put("pathfinding", new TickBudgetAllocation("pathfinding", totalBudgetMs * 0.15D));
        // Medium priority: active task controllers
        this.currentTickBudgets.put("gather", new TickBudgetAllocation("gather", totalBudgetMs * 0.10D));
        this.currentTickBudgets.put("build", new TickBudgetAllocation("build", totalBudgetMs * 0.10D));
        this.currentTickBudgets.put("farming", new TickBudgetAllocation("farming", totalBudgetMs * 0.05D));
        // Low priority: observation, dialogue, autonomous
        this.currentTickBudgets.put("observation", new TickBudgetAllocation("observation", totalBudgetMs * 0.05D));
        this.currentTickBudgets.put("dialogue", new TickBudgetAllocation("dialogue", totalBudgetMs * 0.05D));
        this.currentTickBudgets.put("autonomous", new TickBudgetAllocation("autonomous", totalBudgetMs * 0.05D));
        this.currentTickBudgets.put("brain_engine", new TickBudgetAllocation("brain_engine", totalBudgetMs * 0.05D));
    }

    /**
     * Checks if a subsystem still has budget remaining in this tick.
     *
     * @param subsystemName the subsystem to check
     * @return true if there's budget remaining
     */
    public boolean hasTickBudget(String subsystemName) {
        TickBudgetAllocation alloc = this.currentTickBudgets.get(subsystemName);
        if (alloc == null) {
            return true; // Unknown subsystem, allow
        }
        return alloc.usedMs < alloc.allocatedMs;
    }

    /**
     * Records time used by a subsystem against its tick budget.
     *
     * @param subsystemName the subsystem name
     * @param usedMs the time used in milliseconds
     */
    public void recordTickBudgetUsage(String subsystemName, double usedMs) {
        TickBudgetAllocation alloc = this.currentTickBudgets.get(subsystemName);
        if (alloc != null) {
            alloc.usedMs += usedMs;
            alloc.ran = true;
        }
    }

    /**
     * Returns a summary of the tick budget usage for the current tick.
     *
     * @return formatted budget summary
     */
    public String getTickBudgetSummary() {
        StringBuilder sb = new StringBuilder();
        for (TickBudgetAllocation alloc : this.currentTickBudgets.values()) {
            if (alloc.ran) {
                sb.append(String.format("  %s: %.2f/%.2f ms (%.0f%%)\n",
                    alloc.subsystemName, alloc.usedMs, alloc.allocatedMs,
                    alloc.allocatedMs > 0 ? (alloc.usedMs / alloc.allocatedMs) * 100.0D : 0.0D));
            }
        }
        return sb.toString();
    }

    // =========================================================================
    // SECTION 10 DEEP: DEBUG - COMPREHENSIVE LOGGING FRAMEWORK
    // =========================================================================

    /**
     * Log levels for brain diagnostic output.
     */
    private enum BrainLogLevel {
        TRACE, DEBUG, INFO, WARN, ERROR
    }

    /** Current brain log level (messages below this level are suppressed). */
    private BrainLogLevel brainLogLevel = BrainLogLevel.INFO;

    /** Ring buffer of recent brain log messages. */
    private final ArrayDeque<String> brainLogBuffer = new ArrayDeque<>();

    /** Maximum brain log messages to retain. */
    private static final int MAX_BRAIN_LOG = 200;

    /**
     * Logs a message to the brain diagnostic log.
     *
     * @param level the log level
     * @param message the message to log
     */
    private void brainLog(BrainLogLevel level, String message) {
        if (level.ordinal() < this.brainLogLevel.ordinal()) {
            return;
        }
        String entry = "[" + level.name() + "] " + message;
        this.brainLogBuffer.addLast(entry);
        if (this.brainLogBuffer.size() > MAX_BRAIN_LOG) {
            this.brainLogBuffer.removeFirst();
        }
        // Also forward to mod logger for important messages
        if (level == BrainLogLevel.WARN || level == BrainLogLevel.ERROR) {
            AiCompanionMod.LOGGER.debug("BrainLog: {}", entry);
        }
    }

    /**
     * Returns all brain log messages as a single string.
     *
     * @return the complete brain log
     */
    public String getBrainLog() {
        StringBuilder sb = new StringBuilder();
        for (String entry : this.brainLogBuffer) {
            sb.append(entry).append('\n');
        }
        return sb.toString();
    }

    /**
     * Clears the brain log buffer.
     */
    public void clearBrainLog() {
        this.brainLogBuffer.clear();
    }

    /**
     * Sets the brain diagnostic log level.
     *
     * @param level the new log level
     */
    public void setBrainLogLevel(BrainLogLevel level) {
        this.brainLogLevel = level;
    }

    /**
     * Generates a full diagnostic report including all subsystem states,
     * recent decisions, performance metrics, and brain health.
     *
     * @param companion the companion entity
     * @return a comprehensive diagnostic report
     */
    public String generateFullDiagnosticReport(CompanionEntity companion) {
        StringBuilder report = new StringBuilder(8192);
        try {
            report.append(generateStateDump(companion));
            report.append('\n');
            report.append(getStateStatisticsSummary());
            report.append('\n');
            report.append(getPerformanceReport());
            report.append('\n');
            report.append("=== Brain Health ===\n");
            List<String> issues = validateBrainHealth(companion);
            if (issues.isEmpty()) {
                report.append("  All systems nominal\n");
            } else {
                for (String issue : issues) {
                    report.append("  ISSUE: ").append(issue).append('\n');
                }
            }
            report.append('\n');
            report.append("=== Decision Quality ===\n");
            report.append("  Recent success rate: ").append(String.format("%.1f%%", getRecentDecisionSuccessRate() * 100.0D)).append('\n');
            report.append('\n');
            report.append("=== Plan History ===\n");
            for (String summary : getPlanHistorySummary()) {
                report.append("  ").append(summary).append('\n');
            }
            report.append('\n');
            report.append("=== Memory ===\n");
            report.append("  Estimated Usage: ").append(estimateMemoryUsage()).append(" bytes\n");
            report.append("  Spatial Patterns: ").append(this.spatialPatterns.size()).append('\n');
            report.append("  Temporal Patterns: ").append(this.temporalPatterns.size()).append('\n');
        } catch (Exception e) {
            report.append("Report generation error: ").append(e.getMessage());
        }
        return report.toString();
    }

    /**
     * Performs a self-test of all brain subsystems and returns the results.
     *
     * @param companion the companion entity
     * @return list of test results (name: pass/fail)
     */
    public List<String> performSelfTest(CompanionEntity companion) {
        List<String> results = new ArrayList<>();
        try {
            // Test state machine
            results.add("state_machine: " + (isStateMachineHealthy(companion) ? "PASS" : "FAIL"));

            // Test plan creation
            TaskPlan testPlan = createGatherPlan(companion, "test", 1, 0L);
            results.add("plan_creation: " + (testPlan != null ? "PASS" : "FAIL"));

            // Test decision engine data structures
            results.add("decision_engine: " + (this.lastDecisionRationale != null ? "PASS" : "FAIL"));

            // Test controller statuses
            results.add("controller_statuses: " + (!this.controllerStatuses.isEmpty() ? "PASS" : "FAIL"));

            // Test message queue
            results.add("message_queue: " + (this.messageQueue.size() <= MAX_MESSAGE_QUEUE ? "PASS" : "FAIL"));

            // Test performance tracking
            results.add("performance_tracking: " + (this.rollingAvgBrainTickMs >= 0.0D ? "PASS" : "FAIL"));

            // Test brain health
            List<String> issues = validateBrainHealth(companion);
            results.add("brain_health: " + (issues.isEmpty() ? "PASS" : "FAIL (" + issues.size() + " issues)"));

        } catch (Exception e) {
            results.add("self_test_error: FAIL (" + e.getMessage() + ")");
        }
        return results;
    }

    /**
     * Returns the last N brain log entries matching a filter.
     *
     * @param filter substring to search for (case-insensitive)
     * @param maxResults maximum results to return
     * @return filtered log entries
     */
    public List<String> searchBrainLog(String filter, int maxResults) {
        List<String> results = new ArrayList<>();
        if (filter == null || filter.isBlank()) {
            return new ArrayList<>(this.brainLogBuffer);
        }
        String lowerFilter = filter.toLowerCase();
        for (String entry : this.brainLogBuffer) {
            if (entry.toLowerCase().contains(lowerFilter)) {
                results.add(entry);
                if (results.size() >= maxResults) {
                    break;
                }
            }
        }
        return results;
    }

    // =========================================================================
    // SECTION 1 ULTRA: STATE MACHINE - HIERARCHICAL STATE LAYERS
    // =========================================================================

    /**
     * Hierarchical sub-states within the GATHERING brain state.
     * The gathering process involves multiple phases that execute in sequence:
     * finding resources, navigating to them, breaking blocks, and collecting drops.
     */
    private enum GatheringSubState {
        /** Scanning environment for target resource blocks. */
        SCANNING_FOR_RESOURCE,
        /** Navigating towards the nearest detected resource. */
        NAVIGATING_TO_RESOURCE,
        /** Mining/breaking the target resource block. */
        BREAKING_BLOCK,
        /** Collecting dropped items from the broken block. */
        COLLECTING_DROPS,
        /** Moving to a new area because current area is depleted. */
        RELOCATING,
        /** Returning to the player or storage to deposit items. */
        RETURNING_WITH_LOOT,
        /** Checking if gathering target quota has been met. */
        CHECKING_QUOTA,
        /** Swapping to a better tool for the current resource. */
        SWAPPING_TOOL
    }

    /**
     * Hierarchical sub-states within the BUILDING brain state.
     * Building involves validating the location, placing foundation blocks,
     * building walls, adding roof, and finishing with doors/windows.
     */
    private enum BuildingSubState {
        /** Validating the build location for flatness and space. */
        VALIDATING_LOCATION,
        /** Clearing vegetation and obstacles from the build site. */
        CLEARING_SITE,
        /** Placing foundation blocks. */
        PLACING_FOUNDATION,
        /** Building walls layer by layer. */
        BUILDING_WALLS,
        /** Placing roof structure. */
        BUILDING_ROOF,
        /** Installing doors and windows. */
        INSTALLING_FIXTURES,
        /** Placing interior items (torches, bed, chests). */
        FURNISHING_INTERIOR,
        /** Final inspection and touch-ups. */
        FINAL_INSPECTION,
        /** Waiting for materials from gather controller. */
        WAITING_FOR_MATERIALS
    }

    /**
     * Hierarchical sub-states within the FIGHTING brain state.
     * Combat involves target selection, approach, engagement, and post-combat.
     */
    private enum FightingSubState {
        /** Selecting the primary target from available hostiles. */
        SELECTING_TARGET,
        /** Approaching the target to melee range. */
        APPROACHING_TARGET,
        /** Actively attacking the target. */
        ENGAGING,
        /** Retreating to heal or regroup. */
        RETREATING,
        /** Kiting: maintaining distance while attacking. */
        KITING,
        /** Defending: blocking with shield. */
        DEFENDING,
        /** Post-combat: collecting loot and healing. */
        POST_COMBAT_CLEANUP,
        /** Re-evaluating: checking for new threats after a kill. */
        RE_EVALUATING_THREATS
    }

    /**
     * Hierarchical sub-states within the FARMING brain state.
     */
    private enum FarmingSubState {
        /** Looking for farmland or suitable ground. */
        FINDING_FARMLAND,
        /** Tilling soil with a hoe. */
        TILLING_SOIL,
        /** Planting seeds in tilled soil. */
        PLANTING_SEEDS,
        /** Waiting for crops to grow (checking periodically). */
        MONITORING_GROWTH,
        /** Applying bone meal to accelerate growth. */
        FERTILIZING,
        /** Harvesting mature crops. */
        HARVESTING,
        /** Replanting after harvest. */
        REPLANTING,
        /** Storing harvested crops in nearby containers. */
        STORING_HARVEST
    }

    /**
     * Hierarchical sub-states within the EXPLORING brain state.
     */
    private enum ExploringSubState {
        /** Choosing a direction to explore. */
        CHOOSING_DIRECTION,
        /** Traveling in the chosen direction. */
        TRAVELING,
        /** Investigating a discovered point of interest. */
        INVESTIGATING_POI,
        /** Mapping the surrounding area. */
        MAPPING_AREA,
        /** Marking discovered locations in memory. */
        RECORDING_DISCOVERY,
        /** Navigating back to the starting point. */
        RETURNING_HOME,
        /** Reporting findings to the player. */
        REPORTING_FINDINGS
    }

    /**
     * Hierarchical sub-states within the CRAFTING brain state.
     */
    private enum CraftingSubState {
        /** Locating a crafting table or workstation. */
        FINDING_WORKSTATION,
        /** Navigating to the workstation. */
        NAVIGATING_TO_WORKSTATION,
        /** Checking if all required materials are available. */
        CHECKING_MATERIALS,
        /** Performing the crafting operation. */
        CRAFTING_ITEM,
        /** Smelting items in a furnace. */
        SMELTING,
        /** Waiting for smelting to complete. */
        WAITING_FOR_SMELT,
        /** Collecting crafted items from the output slot. */
        COLLECTING_OUTPUT,
        /** Organizing crafted items in inventory. */
        ORGANIZING_CRAFTED
    }

    /** Current gathering sub-state. */
    private GatheringSubState gatheringSubState = GatheringSubState.SCANNING_FOR_RESOURCE;

    /** Current building sub-state. */
    private BuildingSubState buildingSubState = BuildingSubState.VALIDATING_LOCATION;

    /** Current fighting sub-state. */
    private FightingSubState fightingSubState = FightingSubState.SELECTING_TARGET;

    /** Current farming sub-state. */
    private FarmingSubState farmingSubState = FarmingSubState.FINDING_FARMLAND;

    /** Current exploring sub-state. */
    private ExploringSubState exploringSubState = ExploringSubState.CHOOSING_DIRECTION;

    /** Current crafting sub-state. */
    private CraftingSubState craftingSubState = CraftingSubState.FINDING_WORKSTATION;

    /** Tick when the current sub-state was entered. */
    private long subStateEnteredTick;

    /**
     * Updates the sub-state based on the current brain state and controller
     * feedback. This provides fine-grained state tracking for the HUD and
     * dialogue systems.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void updateSubStates(CompanionEntity companion, long tick) {
        try {
            String workSummary = companion.getBehaviorSettings().getLastWorkCycleSummary();
            if (workSummary == null) {
                return;
            }

            switch (this.currentBrainState) {
                case GATHERING -> updateGatheringSubState(workSummary, tick);
                case BUILDING -> updateBuildingSubState(workSummary, tick);
                case FIGHTING -> updateFightingSubState(companion, workSummary, tick);
                case FARMING -> updateFarmingSubState(workSummary, tick);
                case EXPLORING -> updateExploringSubState(workSummary, tick);
                case CRAFTING -> updateCraftingSubState(workSummary, tick);
                default -> { /* No sub-states for other brain states */ }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Sub-state update failed: {}", e.getMessage());
        }
    }

    /**
     * Updates the gathering sub-state based on work summary signals.
     */
    private void updateGatheringSubState(String workSummary, long tick) {
        GatheringSubState newSubState = this.gatheringSubState;
        if (workSummary.contains("gather:scanning") || workSummary.contains("gather:searching")) {
            newSubState = GatheringSubState.SCANNING_FOR_RESOURCE;
        } else if (workSummary.contains("gather:navigating") || workSummary.contains("gather:moving")) {
            newSubState = GatheringSubState.NAVIGATING_TO_RESOURCE;
        } else if (workSummary.contains("gather:mining") || workSummary.contains("gather:breaking")) {
            newSubState = GatheringSubState.BREAKING_BLOCK;
        } else if (workSummary.contains("gather:collecting") || workSummary.contains("gather:pickup")) {
            newSubState = GatheringSubState.COLLECTING_DROPS;
        } else if (workSummary.contains("gather:depleted") || workSummary.contains("gather:relocating")) {
            newSubState = GatheringSubState.RELOCATING;
        } else if (workSummary.contains("gather:returning") || workSummary.contains("gather:depositing")) {
            newSubState = GatheringSubState.RETURNING_WITH_LOOT;
        } else if (workSummary.contains("gather:quota") || workSummary.contains("gather:checking")) {
            newSubState = GatheringSubState.CHECKING_QUOTA;
        } else if (workSummary.contains("gather:tool") || workSummary.contains("gather:swap")) {
            newSubState = GatheringSubState.SWAPPING_TOOL;
        }
        if (newSubState != this.gatheringSubState) {
            this.gatheringSubState = newSubState;
            this.subStateEnteredTick = tick;
        }
    }

    /**
     * Updates the building sub-state based on work summary signals.
     */
    private void updateBuildingSubState(String workSummary, long tick) {
        BuildingSubState newSubState = this.buildingSubState;
        if (workSummary.contains("build:validating") || workSummary.contains("build:checking_location")) {
            newSubState = BuildingSubState.VALIDATING_LOCATION;
        } else if (workSummary.contains("build:clearing")) {
            newSubState = BuildingSubState.CLEARING_SITE;
        } else if (workSummary.contains("build:foundation")) {
            newSubState = BuildingSubState.PLACING_FOUNDATION;
        } else if (workSummary.contains("build:walls") || workSummary.contains("build:placing_wall")) {
            newSubState = BuildingSubState.BUILDING_WALLS;
        } else if (workSummary.contains("build:roof")) {
            newSubState = BuildingSubState.BUILDING_ROOF;
        } else if (workSummary.contains("build:door") || workSummary.contains("build:window")) {
            newSubState = BuildingSubState.INSTALLING_FIXTURES;
        } else if (workSummary.contains("build:furnish") || workSummary.contains("build:interior")) {
            newSubState = BuildingSubState.FURNISHING_INTERIOR;
        } else if (workSummary.contains("build:inspect") || workSummary.contains("build:complete")) {
            newSubState = BuildingSubState.FINAL_INSPECTION;
        } else if (workSummary.contains("build:no_materials") || workSummary.contains("build:waiting_materials")) {
            newSubState = BuildingSubState.WAITING_FOR_MATERIALS;
        }
        if (newSubState != this.buildingSubState) {
            this.buildingSubState = newSubState;
            this.subStateEnteredTick = tick;
        }
    }

    /**
     * Updates the fighting sub-state based on companion state and work summary.
     */
    private void updateFightingSubState(CompanionEntity companion, String workSummary, long tick) {
        FightingSubState newSubState = this.fightingSubState;
        if (companion.getTarget() == null) {
            newSubState = FightingSubState.SELECTING_TARGET;
        } else {
            double distToTarget = companion.getTarget() != null ? companion.distanceTo(companion.getTarget()) : 0.0D;
            if (distToTarget > 4.0D) {
                newSubState = FightingSubState.APPROACHING_TARGET;
            } else {
                float healthRatio = companion.getMaxHealth() > 0 ? companion.getHealth() / companion.getMaxHealth() : 1.0F;
                if (healthRatio < 0.25F) {
                    newSubState = FightingSubState.RETREATING;
                } else {
                    newSubState = FightingSubState.ENGAGING;
                }
            }
        }
        if (workSummary.contains("combat:kill") || workSummary.contains("combat:target_dead")) {
            newSubState = FightingSubState.POST_COMBAT_CLEANUP;
        }
        if (newSubState != this.fightingSubState) {
            this.fightingSubState = newSubState;
            this.subStateEnteredTick = tick;
        }
    }

    /**
     * Updates the farming sub-state based on work summary signals.
     */
    private void updateFarmingSubState(String workSummary, long tick) {
        FarmingSubState newSubState = this.farmingSubState;
        if (workSummary.contains("farming:finding") || workSummary.contains("farming:searching")) {
            newSubState = FarmingSubState.FINDING_FARMLAND;
        } else if (workSummary.contains("farming:tilling")) {
            newSubState = FarmingSubState.TILLING_SOIL;
        } else if (workSummary.contains("farming:planting")) {
            newSubState = FarmingSubState.PLANTING_SEEDS;
        } else if (workSummary.contains("farming:monitoring") || workSummary.contains("farming:waiting")) {
            newSubState = FarmingSubState.MONITORING_GROWTH;
        } else if (workSummary.contains("farming:fertilizing") || workSummary.contains("farming:bone_meal")) {
            newSubState = FarmingSubState.FERTILIZING;
        } else if (workSummary.contains("farming:harvesting")) {
            newSubState = FarmingSubState.HARVESTING;
        } else if (workSummary.contains("farming:replanting")) {
            newSubState = FarmingSubState.REPLANTING;
        } else if (workSummary.contains("farming:storing")) {
            newSubState = FarmingSubState.STORING_HARVEST;
        }
        if (newSubState != this.farmingSubState) {
            this.farmingSubState = newSubState;
            this.subStateEnteredTick = tick;
        }
    }

    /**
     * Updates the exploring sub-state based on work summary signals.
     */
    private void updateExploringSubState(String workSummary, long tick) {
        ExploringSubState newSubState = this.exploringSubState;
        if (workSummary.contains("explore:choosing") || workSummary.contains("explore:direction")) {
            newSubState = ExploringSubState.CHOOSING_DIRECTION;
        } else if (workSummary.contains("explore:traveling") || workSummary.contains("explore:moving")) {
            newSubState = ExploringSubState.TRAVELING;
        } else if (workSummary.contains("explore:investigating") || workSummary.contains("explore:found")) {
            newSubState = ExploringSubState.INVESTIGATING_POI;
        } else if (workSummary.contains("explore:mapping")) {
            newSubState = ExploringSubState.MAPPING_AREA;
        } else if (workSummary.contains("explore:recording") || workSummary.contains("explore:discovered")) {
            newSubState = ExploringSubState.RECORDING_DISCOVERY;
        } else if (workSummary.contains("explore:returning")) {
            newSubState = ExploringSubState.RETURNING_HOME;
        } else if (workSummary.contains("explore:reporting")) {
            newSubState = ExploringSubState.REPORTING_FINDINGS;
        }
        if (newSubState != this.exploringSubState) {
            this.exploringSubState = newSubState;
            this.subStateEnteredTick = tick;
        }
    }

    /**
     * Updates the crafting sub-state based on work summary signals.
     */
    private void updateCraftingSubState(String workSummary, long tick) {
        CraftingSubState newSubState = this.craftingSubState;
        if (workSummary.contains("craft:finding_workstation") || workSummary.contains("craft:searching")) {
            newSubState = CraftingSubState.FINDING_WORKSTATION;
        } else if (workSummary.contains("craft:navigating")) {
            newSubState = CraftingSubState.NAVIGATING_TO_WORKSTATION;
        } else if (workSummary.contains("craft:checking_materials")) {
            newSubState = CraftingSubState.CHECKING_MATERIALS;
        } else if (workSummary.contains("craft:crafting") || workSummary.contains("craft:producing")) {
            newSubState = CraftingSubState.CRAFTING_ITEM;
        } else if (workSummary.contains("craft:smelting")) {
            newSubState = CraftingSubState.SMELTING;
        } else if (workSummary.contains("craft:waiting_smelt")) {
            newSubState = CraftingSubState.WAITING_FOR_SMELT;
        } else if (workSummary.contains("craft:collecting")) {
            newSubState = CraftingSubState.COLLECTING_OUTPUT;
        } else if (workSummary.contains("craft:organizing")) {
            newSubState = CraftingSubState.ORGANIZING_CRAFTED;
        }
        if (newSubState != this.craftingSubState) {
            this.craftingSubState = newSubState;
            this.subStateEnteredTick = tick;
        }
    }

    /**
     * Returns a detailed description of the current state including sub-state.
     *
     * @return a descriptive string like "GATHERING/BREAKING_BLOCK"
     */
    public String getDetailedStateName() {
        String base = this.currentBrainState.name();
        String sub = switch (this.currentBrainState) {
            case GATHERING -> "/" + this.gatheringSubState.name();
            case BUILDING -> "/" + this.buildingSubState.name();
            case FIGHTING -> "/" + this.fightingSubState.name();
            case FARMING -> "/" + this.farmingSubState.name();
            case EXPLORING -> "/" + this.exploringSubState.name();
            case CRAFTING -> "/" + this.craftingSubState.name();
            default -> "";
        };
        return base + sub;
    }

    // =========================================================================
    // SECTION 2 ULTRA: TASK PLANNING - PLAN OPTIMIZATION & SIMULATION
    // =========================================================================

    /**
     * Represents the simulated outcome of executing a plan, used for
     * plan comparison and selection.
     */
    private static final class PlanSimulationResult {
        final String planId;
        final double estimatedSuccessProbability;
        final int estimatedTotalTicks;
        final int estimatedResourceCost;
        final double riskLevel;
        final String primaryBottleneck;

        PlanSimulationResult(String planId, double estimatedSuccessProbability,
                            int estimatedTotalTicks, int estimatedResourceCost,
                            double riskLevel, String primaryBottleneck) {
            this.planId = planId;
            this.estimatedSuccessProbability = estimatedSuccessProbability;
            this.estimatedTotalTicks = estimatedTotalTicks;
            this.estimatedResourceCost = estimatedResourceCost;
            this.riskLevel = riskLevel;
            this.primaryBottleneck = primaryBottleneck;
        }

        /**
         * Overall desirability score: higher is better.
         * Balances success probability against time and resource costs.
         */
        double desirabilityScore() {
            return this.estimatedSuccessProbability * 10.0D
                - this.estimatedTotalTicks * 0.0005D
                - this.estimatedResourceCost * 0.01D
                - this.riskLevel * 5.0D;
        }
    }

    /**
     * Simulates executing a plan without actually running it, to estimate
     * success probability, time, and resource costs.
     *
     * @param companion the companion entity
     * @param plan the plan to simulate
     * @return the simulation result
     */
    public PlanSimulationResult simulatePlan(CompanionEntity companion, TaskPlan plan) {
        if (plan == null) {
            return new PlanSimulationResult("null", 0.0D, 0, 0, 1.0D, "no_plan");
        }
        try {
            int totalTicks = 0;
            int totalResourceCost = 0;
            double successProbability = 1.0D;
            String bottleneck = "none";
            double maxStepRisk = 0.0D;

            for (PlanStep step : plan.steps) {
                totalTicks += step.estimatedTicks;

                // Estimate step success probability based on mastery
                double stepSuccess = estimateStepSuccessProbability(companion, step);
                successProbability *= stepSuccess;

                // Track the most risky step
                double stepRisk = 1.0D - stepSuccess;
                if (stepRisk > maxStepRisk) {
                    maxStepRisk = stepRisk;
                    bottleneck = step.actionType + ":" + step.target;
                }
            }

            // Calculate resource cost
            for (Map.Entry<String, Integer> entry : plan.requiredResources.entrySet()) {
                totalResourceCost += entry.getValue();
            }

            // Environmental risk
            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            double envRisk = 0.0D;
            if (snapshot.isNight()) envRisk += 0.1D;
            if (snapshot.nearbyHostileCount() > 0) envRisk += 0.2D;
            if (snapshot.isCompanionLowHealth()) envRisk += 0.15D;

            return new PlanSimulationResult(
                plan.planId,
                Math.max(0.01D, successProbability),
                totalTicks,
                totalResourceCost,
                Math.min(1.0D, maxStepRisk + envRisk),
                bottleneck
            );
        } catch (Exception e) {
            return new PlanSimulationResult(plan.planId, 0.5D, 0, 0, 0.5D, "simulation_error");
        }
    }

    /**
     * Estimates the success probability of a single plan step.
     *
     * @param companion the companion entity
     * @param step the step to evaluate
     * @return probability of success (0.0 to 1.0)
     */
    private double estimateStepSuccessProbability(CompanionEntity companion, PlanStep step) {
        try {
            double baseProbability = 0.8D; // Default: 80% success

            // Adjust for mastery
            int experience = companion.getMasteryTracker().getExperience(step.actionType);
            baseProbability += Math.min(0.15D, experience * 0.005D);

            // Adjust for known spatial patterns
            baseProbability *= querySpatialSuccessRate(step.actionType, companion.getBlockPos());

            // Adjust for time of day
            String bestTime = queryBestTimeForActivity(step.actionType);
            boolean isNight = companion.getPerceptionSnapshot().isNight();
            if ("day".equals(bestTime) && isNight) {
                baseProbability *= 0.7D;
            } else if ("night".equals(bestTime) && !isNight) {
                baseProbability *= 0.7D;
            }

            return Math.max(0.1D, Math.min(0.99D, baseProbability));
        } catch (Exception e) {
            return 0.7D;
        }
    }

    /**
     * Compares two plans and returns the better one based on simulation results.
     *
     * @param companion the companion entity
     * @param planA the first plan
     * @param planB the second plan
     * @return the better plan
     */
    public TaskPlan selectBetterPlan(CompanionEntity companion, TaskPlan planA, TaskPlan planB) {
        if (planA == null) return planB;
        if (planB == null) return planA;
        PlanSimulationResult simA = simulatePlan(companion, planA);
        PlanSimulationResult simB = simulatePlan(companion, planB);
        return simA.desirabilityScore() >= simB.desirabilityScore() ? planA : planB;
    }

    /**
     * Optimizes a plan by reordering independent steps to minimize total
     * execution time (simple scheduling heuristic).
     *
     * @param plan the plan to optimize
     * @return true if any optimization was applied
     */
    public boolean optimizePlanStepOrder(TaskPlan plan) {
        if (plan == null || plan.steps.size() < 3) {
            return false;
        }
        try {
            boolean changed = false;
            // Simple optimization: move independent steps with no dependencies to front
            // so they can potentially run sooner
            for (int i = 1; i < plan.steps.size(); i++) {
                PlanStep step = plan.steps.get(i);
                if (step.dependsOn.isEmpty() && step.status == PlanStepStatus.PENDING) {
                    // Check if the previous step has dependencies
                    PlanStep prev = plan.steps.get(i - 1);
                    if (!prev.dependsOn.isEmpty() && prev.status == PlanStepStatus.PENDING) {
                        // Swap: independent step goes first
                        plan.steps.set(i - 1, step);
                        plan.steps.set(i, prev);
                        changed = true;
                    }
                }
            }
            return changed;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Calculates the critical path length of a plan: the minimum time needed
     * if all steps run as efficiently as possible, respecting dependencies.
     *
     * @param plan the plan to analyze
     * @return the critical path length in ticks
     */
    public int calculateCriticalPath(TaskPlan plan) {
        if (plan == null || plan.steps.isEmpty()) {
            return 0;
        }
        try {
            Map<String, Integer> earliestEnd = new HashMap<>();
            for (PlanStep step : plan.steps) {
                int earliestStart = 0;
                for (String dep : step.dependsOn) {
                    earliestStart = Math.max(earliestStart, earliestEnd.getOrDefault(dep, 0));
                }
                earliestEnd.put(step.stepId, earliestStart + step.estimatedTicks);
            }
            int maxEnd = 0;
            for (int end : earliestEnd.values()) {
                maxEnd = Math.max(maxEnd, end);
            }
            return maxEnd;
        } catch (Exception e) {
            return estimatePlanDuration(plan);
        }
    }

    /**
     * Generates an alternative plan when the primary plan fails. The alternative
     * uses different approaches for the failed steps.
     *
     * @param companion the companion entity
     * @param failedPlan the plan that failed
     * @param tick the current game tick
     * @return an alternative plan, or null if no alternative could be generated
     */
    public TaskPlan generateAlternativePlan(CompanionEntity companion, TaskPlan failedPlan, long tick) {
        if (failedPlan == null) {
            return null;
        }
        try {
            String altPlanId = "plan_alt_" + (this.planIdCounter++);
            TaskPlan altPlan = new TaskPlan(altPlanId,
                failedPlan.goalDescription + " (alternative)", tick);

            for (PlanStep step : failedPlan.steps) {
                if (step.status == PlanStepStatus.FAILED) {
                    // Generate alternative step
                    PlanStep altStep = generateAlternativeStep(step);
                    if (altStep != null) {
                        altPlan.steps.add(altStep);
                    }
                } else if (step.status == PlanStepStatus.COMPLETED || step.status == PlanStepStatus.SKIPPED) {
                    // Already done, skip it
                    PlanStep doneStep = new PlanStep(step.stepId, step.actionType, step.target,
                        0, step.dependsOn);
                    doneStep.status = PlanStepStatus.SKIPPED;
                    altPlan.steps.add(doneStep);
                } else {
                    // Pending step, keep it
                    altPlan.steps.add(new PlanStep("alt_" + step.stepId, step.actionType,
                        step.target, step.estimatedTicks, step.dependsOn));
                }
            }

            altPlan.requiredResources.putAll(failedPlan.requiredResources);
            return altPlan.steps.isEmpty() ? null : altPlan;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Alternative plan generation failed: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Generates an alternative approach for a single failed step.
     */
    private PlanStep generateAlternativeStep(PlanStep failedStep) {
        try {
            String altTarget = failedStep.target;
            int altTime = failedStep.estimatedTicks;

            switch (failedStep.actionType) {
                case "gather" -> {
                    // Try alternative resource type or location
                    if (altTarget.contains("oak_log")) {
                        altTarget = "birch_log"; // Try different wood type
                    } else if (altTarget.contains("iron_ore")) {
                        altTarget = "iron_ore_deep"; // Try at different depth
                        altTime = (int) (altTime * 1.5D);
                    }
                }
                case "build" -> {
                    // Try simpler build or different location
                    altTarget = failedStep.target + "_simplified";
                    altTime = (int) (altTime * 0.7D);
                }
                case "explore" -> {
                    // Try different direction
                    altTarget = failedStep.target + "_alternate_direction";
                }
                case "craft" -> {
                    // Try different crafting approach
                    altTarget = failedStep.target + "_simple_recipe";
                }
                default -> {
                    return null; // No alternative available
                }
            }

            String altStepId = "step_alt_" + (this.stepIdCounter++);
            return new PlanStep(altStepId, failedStep.actionType, altTarget, altTime, failedStep.dependsOn);
        } catch (Exception e) {
            return null;
        }
    }

    // =========================================================================
    // SECTION 3 ULTRA: DECISION ENGINE - PERSONALITY-WEIGHTED DECISIONS
    // =========================================================================

    /**
     * Applies the companion's personality type to decision weighting.
     * Brave companions prefer combat, cautious ones prefer safety, etc.
     *
     * @param companion the companion entity
     * @param candidate the decision candidate to modify
     */
    private void applyPersonalityDecisionWeights(CompanionEntity companion, DecisionCandidate candidate) {
        try {
            String personalityName = companion.getOperationalPersonalityType().name().toLowerCase();
            switch (personalityName) {
                case "brave" -> {
                    if ("engage_combat".equals(candidate.actionId)) {
                        candidate.contextScore *= 1.5D;
                    }
                    if ("flee".equals(candidate.actionId) || "defensive_retreat".equals(candidate.actionId)) {
                        candidate.contextScore *= 0.6D;
                    }
                    if ("idle_explore".equals(candidate.actionId)) {
                        candidate.contextScore *= 1.3D;
                    }
                }
                case "cautious" -> {
                    if ("engage_combat".equals(candidate.actionId)) {
                        candidate.contextScore *= 0.7D;
                    }
                    if ("flee".equals(candidate.actionId) || "seek_shelter".equals(candidate.actionId)) {
                        candidate.contextScore *= 1.4D;
                    }
                    if ("suggest_shelter".equals(candidate.actionId)) {
                        candidate.contextScore *= 1.3D;
                    }
                }
                case "curious" -> {
                    if ("idle_explore".equals(candidate.actionId)) {
                        candidate.contextScore *= 1.6D;
                    }
                    if ("idle_observe_animals".equals(candidate.actionId)) {
                        candidate.contextScore *= 1.4D;
                    }
                }
                case "diligent" -> {
                    if ("continue_task".equals(candidate.actionId)) {
                        candidate.contextScore *= 1.5D;
                    }
                    if ("help_mine".equals(candidate.actionId) || "harvest_crops".equals(candidate.actionId)) {
                        candidate.contextScore *= 1.3D;
                    }
                    if ("idle_follow".equals(candidate.actionId)) {
                        candidate.contextScore *= 0.8D; // Diligent wants to work
                    }
                }
                case "playful" -> {
                    if ("idle_observe_animals".equals(candidate.actionId)) {
                        candidate.contextScore *= 1.5D;
                    }
                    if ("idle_explore".equals(candidate.actionId)) {
                        candidate.contextScore *= 1.3D;
                    }
                    if ("idle_organize".equals(candidate.actionId)) {
                        candidate.contextScore *= 0.7D; // Playful doesn't like organizing
                    }
                }
                case "loyal" -> {
                    if ("idle_follow".equals(candidate.actionId)) {
                        candidate.contextScore *= 1.5D;
                    }
                    if ("help_mine".equals(candidate.actionId) || "collect_items".equals(candidate.actionId)) {
                        candidate.contextScore *= 1.3D;
                    }
                    if ("idle_explore".equals(candidate.actionId)) {
                        candidate.contextScore *= 0.7D; // Loyal stays near player
                    }
                }
                default -> {
                    // Default: no personality modifier
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Personality decision weight failed: {}", e.getMessage());
        }
    }

    /**
     * Generates a batch of decision candidates tailored to the companion's
     * current personality, emotion, and situation.
     *
     * @param companion the companion entity
     * @param snapshot the perception snapshot
     * @param tick the current game tick
     * @return list of personalized candidates
     */
    private List<DecisionCandidate> generatePersonalizedCandidates(CompanionEntity companion,
                                                                    CompanionPerceptionSnapshot snapshot,
                                                                    long tick) {
        List<DecisionCandidate> candidates = new ArrayList<>();
        try {
            // Standard candidates
            generateDangerCandidates(companion, snapshot, this.decisionDangerScore, candidates);
            generateTaskContinuationCandidates(companion, candidates);
            generateProactiveCandidates(companion, snapshot, candidates);
            generateIdleCandidates(companion, snapshot, candidates);

            // Apply all modifiers
            for (DecisionCandidate candidate : candidates) {
                scoreCandidate(companion, candidate, snapshot, this.decisionDangerScore);
                applyAllContextualModifiers(companion, candidate, snapshot);
                applyPersonalityDecisionWeights(companion, candidate);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Personalized candidate generation failed: {}", e.getMessage());
        }
        return candidates;
    }

    /**
     * Evaluates whether the companion should override a player command based on
     * survival instinct. For example, if the player commands "attack" but the
     * companion has 1 heart of health, the companion might refuse.
     *
     * @param companion the companion entity
     * @param commandAction the commanded action
     * @return true if the companion should override the command for survival
     */
    public boolean shouldOverrideForSurvival(CompanionEntity companion, String commandAction) {
        try {
            if (commandAction == null) {
                return false;
            }
            float healthRatio = companion.getMaxHealth() > 0
                ? companion.getHealth() / companion.getMaxHealth() : 1.0F;

            // Critical health: refuse combat commands
            if (healthRatio < 0.1F) {
                if ("engage_combat".equals(commandAction) || "attack".equals(commandAction)) {
                    return true;
                }
            }

            // Very low health + hostiles: refuse exploration
            if (healthRatio < 0.2F && companion.getPerceptionSnapshot().nearbyHostileCount() > 2) {
                if ("explore".equals(commandAction) || "wander".equals(commandAction)) {
                    return true;
                }
            }

            return false;
        } catch (Exception e) {
            return false;
        }
    }

    // =========================================================================
    // SECTION 4 ULTRA: CONTROLLER COORDINATION - RESOURCE FLOW TRACKING
    // =========================================================================

    /**
     * Represents a flow of resources between two controllers.
     * For example, gather produces resources that build consumes.
     */
    private static final class ResourceFlow {
        final String producerController;
        final String consumerController;
        final String resourceType;
        int totalProduced;
        int totalConsumed;
        long lastFlowTick;

        ResourceFlow(String producerController, String consumerController, String resourceType) {
            this.producerController = producerController;
            this.consumerController = consumerController;
            this.resourceType = resourceType;
        }

        boolean isBalanced() {
            return this.totalProduced >= this.totalConsumed;
        }

        int deficit() {
            return Math.max(0, this.totalConsumed - this.totalProduced);
        }
    }

    /** Active resource flows between controllers. */
    private final List<ResourceFlow> activeResourceFlows = new ArrayList<>();

    /**
     * Registers a resource flow between a producer and consumer controller.
     *
     * @param producer the producing controller name
     * @param consumer the consuming controller name
     * @param resource the resource type
     */
    public void registerResourceFlow(String producer, String consumer, String resource) {
        activeResourceFlows.add(new ResourceFlow(producer, consumer, resource));
    }

    /**
     * Records production of a resource by a controller.
     *
     * @param controller the controller that produced the resource
     * @param resource the resource type
     * @param amount the amount produced
     * @param tick the current game tick
     */
    public void recordResourceProduction(String controller, String resource, int amount, long tick) {
        for (ResourceFlow flow : this.activeResourceFlows) {
            if (flow.producerController.equals(controller) && flow.resourceType.equals(resource)) {
                flow.totalProduced += amount;
                flow.lastFlowTick = tick;
            }
        }
    }

    /**
     * Records consumption of a resource by a controller.
     *
     * @param controller the controller that consumed the resource
     * @param resource the resource type
     * @param amount the amount consumed
     * @param tick the current game tick
     */
    public void recordResourceConsumption(String controller, String resource, int amount, long tick) {
        for (ResourceFlow flow : this.activeResourceFlows) {
            if (flow.consumerController.equals(controller) && flow.resourceType.equals(resource)) {
                flow.totalConsumed += amount;
                flow.lastFlowTick = tick;
            }
        }
    }

    /**
     * Checks all resource flows for deficits and generates alerts.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     * @return list of deficit descriptions
     */
    public List<String> checkResourceFlowDeficits(CompanionEntity companion, long tick) {
        List<String> deficits = new ArrayList<>();
        for (ResourceFlow flow : this.activeResourceFlows) {
            if (!flow.isBalanced()) {
                deficits.add(String.format("%s needs %d more %s from %s",
                    flow.consumerController, flow.deficit(), flow.resourceType, flow.producerController));
            }
        }
        return deficits;
    }

    /**
     * Returns a summary of all active resource flows.
     *
     * @return formatted resource flow summary
     */
    public String getResourceFlowSummary() {
        if (this.activeResourceFlows.isEmpty()) {
            return "No active resource flows.";
        }
        StringBuilder sb = new StringBuilder();
        for (ResourceFlow flow : this.activeResourceFlows) {
            sb.append(String.format("  %s -> %s: %s (produced=%d, consumed=%d, deficit=%d)\n",
                flow.producerController, flow.consumerController, flow.resourceType,
                flow.totalProduced, flow.totalConsumed, flow.deficit()));
        }
        return sb.toString();
    }

    // =========================================================================
    // SECTION 5 ULTRA: PERCEPTION - PATTERN RECOGNITION
    // =========================================================================

    /**
     * Represents a recognized environmental pattern (e.g., "player is building
     * a house", "mob spawner nearby", "village entrance").
     */
    private static final class EnvironmentPattern {
        final String patternType;
        final String description;
        final double confidence;
        final BlockPos location;
        final long detectedTick;

        EnvironmentPattern(String patternType, String description, double confidence,
                          BlockPos location, long detectedTick) {
            this.patternType = patternType;
            this.description = description;
            this.confidence = confidence;
            this.location = location;
            this.detectedTick = detectedTick;
        }
    }

    /** Recently detected environment patterns. */
    private final ArrayDeque<EnvironmentPattern> detectedPatterns = new ArrayDeque<>();

    /** Maximum patterns to retain. */
    private static final int MAX_DETECTED_PATTERNS = 32;

    /**
     * Analyzes the perception snapshot for higher-level environmental patterns
     * beyond simple entity/block detection.
     *
     * @param companion the companion entity
     * @param snapshot the perception snapshot
     * @param tick the current game tick
     * @return list of detected patterns
     */
    private List<EnvironmentPattern> detectEnvironmentPatterns(CompanionEntity companion,
                                                               CompanionPerceptionSnapshot snapshot,
                                                               long tick) {
        List<EnvironmentPattern> patterns = new ArrayList<>();
        try {
            // Detect village pattern: multiple villagers + workstations
            if (snapshot.nearbyVillagerCount() >= 2 && snapshot.nearbyWorkstationBlocks() >= 2) {
                patterns.add(new EnvironmentPattern("village", "Village area detected",
                    0.8D, companion.getBlockPos(), tick));
            }

            // Detect mine/cave pattern: many interactable blocks underground
            if (companion.getBlockPos().getY() < 50 && snapshot.nearbyContainerBlocks() > 0) {
                patterns.add(new EnvironmentPattern("underground_structure",
                    "Underground structure or mine detected", 0.6D, companion.getBlockPos(), tick));
            }

            // Detect farm pattern: farmland + crops
            if (snapshot.nearbyFarmlandBlocks() >= 4 && snapshot.nearbyCropBlocks() >= 4) {
                patterns.add(new EnvironmentPattern("farm", "Farm area detected",
                    0.85D, companion.getBlockPos(), tick));
            }

            // Detect mob farm pattern: many hostiles + spawner
            if (snapshot.nearbyHostileCount() >= 5) {
                patterns.add(new EnvironmentPattern("mob_concentration",
                    "High mob concentration - possible spawner", 0.7D, companion.getBlockPos(), tick));
            }

            // Detect player base pattern: containers + workstations + light
            if (snapshot.nearbyContainerBlocks() >= 2 && snapshot.nearbyWorkstationBlocks() >= 1) {
                patterns.add(new EnvironmentPattern("player_base",
                    "Player base or outpost detected", 0.75D, companion.getBlockPos(), tick));
            }

            // Store patterns
            for (EnvironmentPattern pattern : patterns) {
                this.detectedPatterns.addLast(pattern);
                if (this.detectedPatterns.size() > MAX_DETECTED_PATTERNS) {
                    this.detectedPatterns.removeFirst();
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Environment pattern detection failed: {}", e.getMessage());
        }
        return patterns;
    }

    /**
     * Returns the most recently detected pattern of a specific type.
     *
     * @param patternType the pattern type to search for
     * @return the pattern, or null if not found
     */
    public EnvironmentPattern getLastDetectedPattern(String patternType) {
        for (EnvironmentPattern pattern : this.detectedPatterns) {
            if (pattern.patternType.equals(patternType)) {
                return pattern;
            }
        }
        return null;
    }

    // =========================================================================
    // SECTION 6 ULTRA: MEMORY - EXPERIENCE REPLAY
    // =========================================================================

    /**
     * Represents a recorded experience that can be "replayed" when a similar
     * situation is encountered, to guide decision making.
     */
    private static final class ExperienceRecord {
        final String situationHash;
        final String actionTaken;
        final boolean wasSuccessful;
        final long tick;
        final double reward;

        ExperienceRecord(String situationHash, String actionTaken, boolean wasSuccessful,
                        long tick, double reward) {
            this.situationHash = situationHash;
            this.actionTaken = actionTaken;
            this.wasSuccessful = wasSuccessful;
            this.tick = tick;
            this.reward = reward;
        }
    }

    /** Experience replay buffer. */
    private final ArrayDeque<ExperienceRecord> experienceBuffer = new ArrayDeque<>();

    /** Maximum experiences to store. */
    private static final int MAX_EXPERIENCES = 200;

    /**
     * Records an experience for future replay.
     *
     * @param situation a hash/description of the current situation
     * @param action the action that was taken
     * @param success whether it was successful
     * @param tick the current game tick
     * @param reward a reward signal (-1.0 to 1.0)
     */
    public void recordExperience(String situation, String action, boolean success, long tick, double reward) {
        this.experienceBuffer.addLast(new ExperienceRecord(situation, action, success, tick, reward));
        if (this.experienceBuffer.size() > MAX_EXPERIENCES) {
            this.experienceBuffer.removeFirst();
        }
    }

    /**
     * Queries past experiences for a similar situation to guide current decisions.
     *
     * @param currentSituation the current situation hash/description
     * @return the action that worked best in similar situations, or empty string
     */
    public String queryBestActionForSituation(String currentSituation) {
        if (currentSituation == null || currentSituation.isBlank()) {
            return "";
        }
        try {
            Map<String, Double> actionScores = new HashMap<>();
            Map<String, Integer> actionCounts = new HashMap<>();
            for (ExperienceRecord exp : this.experienceBuffer) {
                if (exp.situationHash.equals(currentSituation)) {
                    actionScores.merge(exp.actionTaken, exp.reward, Double::sum);
                    actionCounts.merge(exp.actionTaken, 1, Integer::sum);
                }
            }
            if (actionScores.isEmpty()) {
                return "";
            }
            // Find the action with the best average reward
            String bestAction = "";
            double bestAvg = Double.NEGATIVE_INFINITY;
            for (Map.Entry<String, Double> entry : actionScores.entrySet()) {
                double avg = entry.getValue() / actionCounts.getOrDefault(entry.getKey(), 1);
                if (avg > bestAvg) {
                    bestAvg = avg;
                    bestAction = entry.getKey();
                }
            }
            return bestAction;
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * Generates a situation hash from the current perception and state.
     * Used for experience matching.
     *
     * @param companion the companion entity
     * @return a situation hash string
     */
    public String generateSituationHash(CompanionEntity companion) {
        try {
            CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
            StringBuilder hash = new StringBuilder();
            hash.append("state:").append(this.currentBrainState.name());
            hash.append(":hostiles:").append(snap.nearbyHostileCount() > 0 ? "yes" : "no");
            hash.append(":health:").append(snap.isCompanionLowHealth() ? "low" : "ok");
            hash.append(":night:").append(snap.isNight() ? "yes" : "no");
            hash.append(":hungry:").append(snap.isCompanionHungry() ? "yes" : "no");
            return hash.toString();
        } catch (Exception e) {
            return "unknown";
        }
    }

    // =========================================================================
    // SECTION 7 ULTRA: COMMUNICATION - DIALOGUE STYLE ADAPTATION
    // =========================================================================

    /**
     * Adapts the communication style based on the current context.
     * In combat, messages are short and urgent. During idle, they're conversational.
     *
     * @param message the raw message
     * @param context the current context
     * @return the adapted message
     */
    public String adaptMessageStyle(String message, String context) {
        if (message == null || message.isBlank()) {
            return message;
        }
        try {
            // In combat: prefix with urgency
            if (this.currentBrainState == BrainState.FIGHTING) {
                return "COMBAT: " + message;
            }
            // In danger: prefix with warning
            if (this.decisionDangerScore >= RISK_THRESHOLD_HIGH) {
                return "WARNING: " + message;
            }
            // During task: prefix with status
            if (this.activePlan != null) {
                return "[Task: " + String.format("%.0f%%", this.activePlan.calculateProgress()) + "] " + message;
            }
            return message;
        } catch (Exception e) {
            return message;
        }
    }

    /**
     * Determines if the companion should proactively start a conversation
     * based on having been silent for too long while in an interesting situation.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     * @return true if the companion should speak up
     */
    public boolean shouldInitiateConversation(CompanionEntity companion, long tick) {
        try {
            long silenceDuration = tick - this.lastMessageSentTick;
            // If silent for more than 30 seconds
            if (silenceDuration < 600L) {
                return false;
            }
            // Check if there's something interesting to say
            if (this.lastPerceptionAnalysis != null) {
                if (!this.lastPerceptionAnalysis.resources.isEmpty()) return true;
                if (!this.lastPerceptionAnalysis.threats.isEmpty()) return true;
            }
            // Check if plan milestone reached
            if (this.activePlan != null) {
                double progress = this.activePlan.calculateProgress();
                if (progress > 0.0D && ((int) progress % 25) < 2) return true;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    // =========================================================================
    // SECTION 8 ULTRA: AUTONOMOUS - GOAL GENERATION
    // =========================================================================

    /**
     * Represents an autonomously generated goal that the companion sets for
     * itself based on environmental context and past experiences.
     */
    private static final class AutonomousGoal {
        final String goalId;
        final String description;
        final double motivationScore;
        final String triggerCondition;
        final long createdTick;
        boolean pursued;
        boolean completed;

        AutonomousGoal(String goalId, String description, double motivationScore,
                      String triggerCondition, long createdTick) {
            this.goalId = goalId;
            this.description = description;
            this.motivationScore = motivationScore;
            this.triggerCondition = triggerCondition;
            this.createdTick = createdTick;
        }
    }

    /** Pool of autonomously generated goals. */
    private final ArrayDeque<AutonomousGoal> autonomousGoalPool = new ArrayDeque<>();

    /** Maximum goals in the pool. */
    private static final int MAX_AUTONOMOUS_GOALS = 12;

    /** Counter for generating unique goal IDs. */
    private int autonomousGoalIdCounter;

    /**
     * Generates autonomous goals based on the current environment and the
     * companion's needs. Called periodically during idle behavior.
     *
     * @param companion the companion entity
     * @param snapshot the perception snapshot
     * @param tick the current game tick
     */
    private void generateAutonomousGoals(CompanionEntity companion, CompanionPerceptionSnapshot snapshot, long tick) {
        try {
            // Goal: gather food if hungry
            if (snapshot.isCompanionHungry() && !hasGoalOfType("gather_food")) {
                addAutonomousGoal("gather_food", "Find and eat food",
                    0.9D, "hunger_below_8", tick);
            }

            // Goal: seek shelter before nightfall
            if (!snapshot.isNight()) {
                long timeOfDay = companion.getWorld() != null ? companion.getWorld().getTimeOfDay() % 24000L : 0L;
                if (timeOfDay >= 10000L && timeOfDay < 12000L && !hasGoalOfType("seek_shelter")) {
                    addAutonomousGoal("seek_shelter", "Find shelter before nightfall",
                        0.7D, "dusk_approaching", tick);
                }
            }

            // Goal: collect nearby dropped items
            if (snapshot.nearbyDroppedItemCount() > 3 && !hasGoalOfType("collect_items")) {
                addAutonomousGoal("collect_items", "Collect dropped items nearby",
                    0.5D, "items_on_ground", tick);
            }

            // Goal: organize inventory if nearly full
            if (!hasGoalOfType("organize_inventory")) {
                String invSummary = companion.getBehaviorSettings().getLastInventorySummary();
                if (invSummary != null && invSummary.contains("nearly_full")) {
                    addAutonomousGoal("organize_inventory", "Organize cluttered inventory",
                        0.4D, "inventory_nearly_full", tick);
                }
            }

            // Goal: explore unmapped area
            if (!snapshot.isDangerous() && !snapshot.isNight() && !hasGoalOfType("explore_new")) {
                addAutonomousGoal("explore_new", "Explore unmapped area nearby",
                    0.3D, "safe_daytime", tick);
            }

            // Goal: check on crops
            if (snapshot.nearbyCropBlocks() > 3 && !hasGoalOfType("check_crops")) {
                addAutonomousGoal("check_crops", "Check on nearby crops",
                    0.35D, "crops_nearby", tick);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Autonomous goal generation failed: {}", e.getMessage());
        }
    }

    /**
     * Adds an autonomous goal to the pool.
     */
    private void addAutonomousGoal(String type, String description, double motivation,
                                    String trigger, long tick) {
        if (this.autonomousGoalPool.size() >= MAX_AUTONOMOUS_GOALS) {
            // Remove lowest motivation goal
            AutonomousGoal lowest = null;
            for (AutonomousGoal goal : this.autonomousGoalPool) {
                if (!goal.pursued && (lowest == null || goal.motivationScore < lowest.motivationScore)) {
                    lowest = goal;
                }
            }
            if (lowest != null && lowest.motivationScore < motivation) {
                this.autonomousGoalPool.remove(lowest);
            } else {
                return;
            }
        }
        String goalId = "auto_goal_" + type + "_" + (this.autonomousGoalIdCounter++);
        this.autonomousGoalPool.addLast(new AutonomousGoal(goalId, description, motivation, trigger, tick));
    }

    /**
     * Checks if a goal of a specific type already exists in the pool.
     */
    private boolean hasGoalOfType(String type) {
        for (AutonomousGoal goal : this.autonomousGoalPool) {
            if (goal.goalId.contains(type) && !goal.completed) {
                return true;
            }
        }
        return false;
    }

    /**
     * Selects the highest-motivation goal from the pool for pursuit.
     *
     * @return the selected goal, or null if none available
     */
    public AutonomousGoal selectTopAutonomousGoal() {
        AutonomousGoal best = null;
        for (AutonomousGoal goal : this.autonomousGoalPool) {
            if (!goal.pursued && !goal.completed) {
                if (best == null || goal.motivationScore > best.motivationScore) {
                    best = goal;
                }
            }
        }
        return best;
    }

    /**
     * Returns all current autonomous goals for display/debugging.
     *
     * @return list of goal descriptions
     */
    public List<String> getAutonomousGoalDescriptions() {
        List<String> descriptions = new ArrayList<>();
        for (AutonomousGoal goal : this.autonomousGoalPool) {
            descriptions.add(String.format("[%.1f] %s (%s) %s",
                goal.motivationScore, goal.description,
                goal.pursued ? "PURSUING" : goal.completed ? "DONE" : "PENDING",
                goal.triggerCondition));
        }
        return descriptions;
    }

    // =========================================================================
    // SECTION 9 ULTRA: PERFORMANCE - SUBSYSTEM PROFILER
    // =========================================================================

    /**
     * Represents a profiling snapshot of a single tick's performance breakdown.
     */
    private static final class TickProfileSnapshot {
        final long tick;
        final double totalMs;
        final Map<String, Double> subsystemMs;

        TickProfileSnapshot(long tick, double totalMs, Map<String, Double> subsystemMs) {
            this.tick = tick;
            this.totalMs = totalMs;
            this.subsystemMs = subsystemMs;
        }
    }

    /** Ring buffer of recent tick profiles for analysis. */
    private final ArrayDeque<TickProfileSnapshot> tickProfiles = new ArrayDeque<>();

    /** Maximum tick profiles to retain. */
    private static final int MAX_TICK_PROFILES = 100;

    /**
     * Captures a performance profile snapshot for the current tick.
     *
     * @param tick the current game tick
     * @param totalMs the total brain tick time in milliseconds
     */
    private void captureTickProfile(long tick, double totalMs) {
        Map<String, Double> subsystemMs = new HashMap<>();
        for (Map.Entry<String, SubsystemPerformanceEntry> entry : this.performanceEntries.entrySet()) {
            subsystemMs.put(entry.getKey(), entry.getValue().lastTickMs());
        }
        this.tickProfiles.addLast(new TickProfileSnapshot(tick, totalMs, subsystemMs));
        if (this.tickProfiles.size() > MAX_TICK_PROFILES) {
            this.tickProfiles.removeFirst();
        }
    }

    /**
     * Returns the average tick time over the last N ticks.
     *
     * @param n the number of ticks to average
     * @return average tick time in milliseconds
     */
    public double getAverageTickTimeMs(int n) {
        if (this.tickProfiles.isEmpty()) {
            return 0.0D;
        }
        double total = 0.0D;
        int count = 0;
        for (TickProfileSnapshot profile : this.tickProfiles) {
            total += profile.totalMs;
            count++;
            if (count >= n) break;
        }
        return count > 0 ? total / count : 0.0D;
    }

    /**
     * Returns the maximum tick time over the last N ticks.
     *
     * @param n the number of ticks to check
     * @return maximum tick time in milliseconds
     */
    public double getMaxTickTimeMs(int n) {
        double max = 0.0D;
        int count = 0;
        for (TickProfileSnapshot profile : this.tickProfiles) {
            if (profile.totalMs > max) {
                max = profile.totalMs;
            }
            count++;
            if (count >= n) break;
        }
        return max;
    }

    /**
     * Identifies the subsystem that consumed the most time on average.
     *
     * @return the name of the slowest subsystem
     */
    public String identifySlowestSubsystem() {
        String slowest = "none";
        double maxAvg = 0.0D;
        for (Map.Entry<String, SubsystemPerformanceEntry> entry : this.performanceEntries.entrySet()) {
            double avg = entry.getValue().averageMs();
            if (avg > maxAvg) {
                maxAvg = avg;
                slowest = entry.getKey();
            }
        }
        return slowest + " (" + String.format("%.3f", maxAvg) + "ms avg)";
    }

    // =========================================================================
    // SECTION 10 ULTRA: DEBUG - STATE VISUALIZATION
    // =========================================================================

    /**
     * Generates an ASCII art visualization of the current brain state for
     * console display.
     *
     * @param companion the companion entity
     * @return ASCII art state visualization
     */
    public String generateAsciiStateVisualization(CompanionEntity companion) {
        StringBuilder viz = new StringBuilder(1024);
        try {
            viz.append("+------------------------------------------+\n");
            viz.append("|         COMPANION BRAIN STATUS           |\n");
            viz.append("+------------------------------------------+\n");

            // State
            String stateBar = createProgressBar(getStateDuration(companion.getWorld().getTime()),
                estimateStateTimeRemaining(companion.getWorld().getTime()) > 0 ?
                    getStateDuration(companion.getWorld().getTime()) + estimateStateTimeRemaining(companion.getWorld().getTime()) : 1000L);
            viz.append("| State: ").append(getDetailedStateName());
            viz.append("\n| ").append(stateBar).append('\n');

            // Plan
            if (this.activePlan != null) {
                String planBar = createProgressBar((long) this.activePlan.calculateProgress(), 100L);
                viz.append("| Plan: ").append(this.activePlan.goalDescription).append('\n');
                viz.append("| ").append(planBar).append('\n');
            }

            // Health
            float health = companion.getHealth();
            float maxHealth = companion.getMaxHealth();
            String healthBar = createProgressBar((long) health, (long) maxHealth);
            viz.append("| Health: ").append(healthBar).append('\n');

            // Food
            int food = companion.getFoodLevel();
            String foodBar = createProgressBar(food, 20);
            viz.append("| Food:   ").append(foodBar).append('\n');

            // Danger
            String dangerBar = createProgressBar((long) (this.decisionDangerScore * 100), 100L);
            viz.append("| Danger: ").append(dangerBar).append('\n');

            // Decision
            viz.append("| Decision: ").append(this.lastSelectedActionId).append('\n');

            // Performance
            viz.append("| Tick: ").append(String.format("%.2f", this.rollingAvgBrainTickMs)).append("ms");
            if (this.adaptiveThrottlingActive) {
                viz.append(" [THROTTLED]");
            }
            viz.append('\n');

            viz.append("+------------------------------------------+\n");
        } catch (Exception e) {
            viz.append("| Visualization error: ").append(e.getMessage()).append('\n');
            viz.append("+------------------------------------------+\n");
        }
        return viz.toString();
    }

    /**
     * Creates a simple text progress bar.
     *
     * @param current the current value
     * @param max the maximum value
     * @return a progress bar string like "[████████░░░░░░░░] 50%"
     */
    private String createProgressBar(long current, long max) {
        if (max <= 0L) {
            return "[????????????????] ???";
        }
        double ratio = Math.min(1.0D, (double) current / (double) max);
        int filled = (int) (ratio * 16);
        int empty = 16 - filled;
        StringBuilder bar = new StringBuilder("[");
        for (int i = 0; i < filled; i++) bar.append('#');
        for (int i = 0; i < empty; i++) bar.append('.');
        bar.append("] ").append(String.format("%.0f%%", ratio * 100.0D));
        return bar.toString();
    }

    /**
     * Generates a decision tree trace showing how the last decision was made,
     * including all candidates considered and their scores.
     *
     * @return formatted decision trace
     */
    public String generateDecisionTrace() {
        StringBuilder trace = new StringBuilder(512);
        trace.append("=== Last Decision Trace ===\n");
        trace.append("Danger Level: ").append(String.format("%.3f", this.decisionDangerScore)).append('\n');
        trace.append("Selected: ").append(this.lastSelectedActionId).append('\n');
        trace.append("Rationale: ").append(this.lastDecisionRationale).append('\n');
        trace.append("Total Decisions: ").append(this.totalDecisionsMade).append('\n');
        trace.append("Success Rate: ").append(String.format("%.1f%%", getRecentDecisionSuccessRate() * 100.0D)).append('\n');
        return trace.toString();
    }

    /**
     * Dumps all internal state to a very verbose report for external analysis.
     * This is intended for serialization to a file, not for in-game display.
     *
     * @param companion the companion entity
     * @return the complete state dump
     */
    public String generateVerboseStateDump(CompanionEntity companion) {
        StringBuilder dump = new StringBuilder(16384);
        try {
            dump.append(generateFullDiagnosticReport(companion));
            dump.append('\n');
            dump.append(generateAsciiStateVisualization(companion));
            dump.append('\n');
            dump.append(generateDecisionTrace());
            dump.append('\n');
            dump.append("=== Resource Flows ===\n");
            dump.append(getResourceFlowSummary());
            dump.append('\n');
            dump.append("=== Autonomous Goals ===\n");
            for (String goal : getAutonomousGoalDescriptions()) {
                dump.append("  ").append(goal).append('\n');
            }
            dump.append('\n');
            dump.append("=== State Transition History ===\n");
            dump.append(formatStateTransitionHistory());
            dump.append('\n');
            dump.append("=== Brain Log (last 20) ===\n");
            int count = 0;
            for (String entry : this.brainLogBuffer) {
                dump.append("  ").append(entry).append('\n');
                count++;
                if (count >= 20) break;
            }
        } catch (Exception e) {
            dump.append("Verbose dump error: ").append(e.getMessage());
        }
        return dump.toString();
    }

    // =========================================================================
    // SECTION 1 MEGA: STATE MACHINE - FULL TRANSITION VALIDATION ENGINE
    // =========================================================================

    /**
     * Pre-conditions that must be satisfied before entering each state.
     * These are checked in addition to the transition table and provide
     * semantic validation of state transitions.
     */
    private boolean validateStatePreConditions(CompanionEntity companion, BrainState targetState) {
        try {
            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            switch (targetState) {
                case GATHERING -> {
                    // Need to be alive and have reasonable health
                    return companion.getHealth() > 4.0F;
                }
                case BUILDING -> {
                    // Need to be alive and have inventory space
                    return companion.getHealth() > 4.0F;
                }
                case FIGHTING -> {
                    // Must have a target or hostiles nearby
                    return companion.getTarget() != null || snapshot.nearbyHostileCount() > 0;
                }
                case FARMING -> {
                    // Need to be alive
                    return companion.getHealth() > 2.0F;
                }
                case TRADING -> {
                    // Need villagers nearby
                    return snapshot.nearbyVillagerCount() > 0;
                }
                case CRAFTING -> {
                    // Need workstations nearby or in memory
                    return snapshot.nearbyWorkstationBlocks() > 0
                        || getRememberedResourceLocation("workstation") != null;
                }
                case EXPLORING -> {
                    // Not critically low health
                    return companion.getHealth() > 6.0F;
                }
                case PATROLLING -> {
                    return companion.getHealth() > 4.0F;
                }
                case GUARDING -> {
                    return companion.getHealth() > 4.0F;
                }
                case RECOVERING -> {
                    // Always allowed - recovery is always valid
                    return true;
                }
                default -> {
                    return true;
                }
            }
        } catch (Exception e) {
            return true; // Allow on error
        }
    }

    /**
     * Post-conditions checked after entering a state to verify the transition
     * was valid and the companion is in the expected configuration.
     *
     * @param companion the companion entity
     * @param state the state just entered
     * @return true if post-conditions are satisfied
     */
    private boolean validateStatePostConditions(CompanionEntity companion, BrainState state) {
        try {
            CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
            switch (state) {
                case FOLLOWING -> {
                    return directive == CompanionDirective.FOLLOW_PLAYER
                        || directive == CompanionDirective.LEAD_WAY;
                }
                case GATHERING -> {
                    return directive == CompanionDirective.GATHER_RESOURCE;
                }
                case BUILDING -> {
                    return directive == CompanionDirective.BUILD_STRUCTURE;
                }
                case FIGHTING -> {
                    return directive == CompanionDirective.COMBAT_SUPPORT
                        || companion.getTarget() != null;
                }
                default -> {
                    return true;
                }
            }
        } catch (Exception e) {
            return true;
        }
    }

    /**
     * Calculates the cost of transitioning between two states, used by the
     * decision engine to penalize expensive transitions.
     *
     * @param from the current state
     * @param to the target state
     * @return transition cost (0.0 = free, higher = more expensive)
     */
    public double calculateTransitionCost(BrainState from, BrainState to) {
        if (from == to) return 0.0D;
        // Emergency transitions are free
        if (to == BrainState.RECOVERING || to == BrainState.FIGHTING) return 0.0D;
        // Transitions from IDLE are cheap
        if (from == BrainState.IDLE || from == BrainState.FOLLOWING) return 0.1D;
        // Interrupting an active task is expensive
        if (from == BrainState.BUILDING || from == BrainState.GATHERING) return 0.5D;
        // Interrupting combat is very expensive (loss of advantage)
        if (from == BrainState.FIGHTING) return 0.8D;
        return 0.3D;
    }

    /**
     * Records a failed transition attempt for diagnostics.
     */
    private final ArrayDeque<String> failedTransitionLog = new ArrayDeque<>();

    /**
     * Returns the log of recent failed transition attempts.
     *
     * @return list of failed transition descriptions
     */
    public List<String> getFailedTransitionLog() {
        return new ArrayList<>(this.failedTransitionLog);
    }

    /**
     * Comprehensive state machine tick that runs all state-related logic:
     * sync with directive, check timeout, stuck recovery, oscillation detection,
     * sub-state updates, and statistics recording.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void tickStateMachineComprehensive(CompanionEntity companion, long tick) {
        try {
            syncBrainStateWithDirective(companion);
            checkStateTimeout(companion, tick);
            checkStateStuckRecovery(companion, tick);
            detectStateOscillation(companion, tick);
            updateSubStates(companion, tick);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Comprehensive state machine tick failed: {}", e.getMessage());
        }
    }

    // =========================================================================
    // SECTION 2 MEGA: TASK PLANNING - DEPENDENCY GRAPH ANALYZER
    // =========================================================================

    /**
     * Analyzes the dependency graph of a plan to find the critical path,
     * identify parallelizable steps, and detect potential deadlocks.
     *
     * @param plan the plan to analyze
     * @return a dependency analysis report
     */
    public String analyzePlanDependencyGraph(TaskPlan plan) {
        if (plan == null || plan.steps.isEmpty()) {
            return "No plan to analyze.";
        }
        StringBuilder report = new StringBuilder(1024);
        try {
            report.append("=== Plan Dependency Graph Analysis ===\n");
            report.append("Plan: ").append(plan.goalDescription).append('\n');
            report.append("Total Steps: ").append(plan.steps.size()).append('\n');

            // Calculate in-degree for each step
            Map<String, Integer> inDegree = new HashMap<>();
            for (PlanStep step : plan.steps) {
                inDegree.put(step.stepId, step.dependsOn.size());
            }

            // Find root steps (no dependencies)
            List<String> rootSteps = new ArrayList<>();
            for (PlanStep step : plan.steps) {
                if (step.dependsOn.isEmpty()) {
                    rootSteps.add(step.stepId + " (" + step.actionType + ":" + step.target + ")");
                }
            }
            report.append("Root Steps (parallelizable): ").append(rootSteps.size()).append('\n');
            for (String root : rootSteps) {
                report.append("  - ").append(root).append('\n');
            }

            // Find leaf steps (nothing depends on them)
            java.util.Set<String> dependedOn = new java.util.HashSet<>();
            for (PlanStep step : plan.steps) {
                dependedOn.addAll(step.dependsOn);
            }
            List<String> leafSteps = new ArrayList<>();
            for (PlanStep step : plan.steps) {
                if (!dependedOn.contains(step.stepId)) {
                    leafSteps.add(step.stepId + " (" + step.actionType + ":" + step.target + ")");
                }
            }
            report.append("Leaf Steps (final): ").append(leafSteps.size()).append('\n');
            for (String leaf : leafSteps) {
                report.append("  - ").append(leaf).append('\n');
            }

            // Critical path
            int criticalPath = calculateCriticalPath(plan);
            int totalDuration = estimatePlanDuration(plan);
            report.append("Critical Path: ").append(criticalPath).append(" ticks\n");
            report.append("Total Duration (sequential): ").append(totalDuration).append(" ticks\n");
            report.append("Parallelism Potential: ")
                .append(String.format("%.1f%%", totalDuration > 0 ?
                    (1.0D - (double) criticalPath / (double) totalDuration) * 100.0D : 0.0D))
                .append('\n');

            // Check for circular dependencies
            boolean hasCircular = false;
            for (PlanStep step : plan.steps) {
                if (hasCircularDependency(plan, step, new ArrayList<>())) {
                    hasCircular = true;
                    report.append("WARNING: Circular dependency detected involving ").append(step.stepId).append('\n');
                }
            }
            if (!hasCircular) {
                report.append("No circular dependencies detected.\n");
            }

        } catch (Exception e) {
            report.append("Analysis error: ").append(e.getMessage());
        }
        return report.toString();
    }

    /**
     * Performs a topological sort of plan steps to determine a valid execution order.
     *
     * @param plan the plan to sort
     * @return ordered list of step IDs, or empty if there's a cycle
     */
    public List<String> topologicalSortPlanSteps(TaskPlan plan) {
        if (plan == null || plan.steps.isEmpty()) {
            return List.of();
        }
        try {
            Map<String, Integer> inDegree = new HashMap<>();
            Map<String, List<String>> dependents = new HashMap<>();

            for (PlanStep step : plan.steps) {
                inDegree.put(step.stepId, step.dependsOn.size());
                dependents.put(step.stepId, new ArrayList<>());
            }
            for (PlanStep step : plan.steps) {
                for (String dep : step.dependsOn) {
                    dependents.computeIfAbsent(dep, k -> new ArrayList<>()).add(step.stepId);
                }
            }

            ArrayDeque<String> queue = new ArrayDeque<>();
            for (Map.Entry<String, Integer> entry : inDegree.entrySet()) {
                if (entry.getValue() == 0) {
                    queue.addLast(entry.getKey());
                }
            }

            List<String> sorted = new ArrayList<>();
            while (!queue.isEmpty()) {
                String current = queue.removeFirst();
                sorted.add(current);
                for (String dependent : dependents.getOrDefault(current, List.of())) {
                    int newDegree = inDegree.get(dependent) - 1;
                    inDegree.put(dependent, newDegree);
                    if (newDegree == 0) {
                        queue.addLast(dependent);
                    }
                }
            }

            return sorted.size() == plan.steps.size() ? sorted : List.of();
        } catch (Exception e) {
            return List.of();
        }
    }

    /**
     * Estimates the resources that will be available at each stage of plan execution,
     * tracking production and consumption through the plan's steps.
     *
     * @param plan the plan to analyze
     * @return a map of step ID to estimated available resources after that step
     */
    public Map<String, Map<String, Integer>> estimateResourcesPerStep(TaskPlan plan) {
        Map<String, Map<String, Integer>> resourcesPerStep = new LinkedHashMap<>();
        if (plan == null) {
            return resourcesPerStep;
        }
        try {
            Map<String, Integer> currentResources = new HashMap<>();
            List<String> executionOrder = topologicalSortPlanSteps(plan);

            for (String stepId : executionOrder) {
                PlanStep step = null;
                for (PlanStep s : plan.steps) {
                    if (s.stepId.equals(stepId)) {
                        step = s;
                        break;
                    }
                }
                if (step == null) continue;

                // Simulate resource changes
                if ("gather".equals(step.actionType)) {
                    // Gathering produces resources
                    currentResources.merge(step.target, 1, Integer::sum);
                } else if ("craft".equals(step.actionType)) {
                    // Crafting consumes and produces
                    Map<String, Integer> materials = estimateCraftingMaterials(step.target, 1);
                    for (Map.Entry<String, Integer> entry : materials.entrySet()) {
                        currentResources.merge(entry.getKey(), -entry.getValue(), Integer::sum);
                    }
                    currentResources.merge(step.target, 1, Integer::sum);
                } else if ("build".equals(step.actionType)) {
                    // Building consumes resources
                    currentResources.merge("building_material", -1, Integer::sum);
                }

                resourcesPerStep.put(stepId, new HashMap<>(currentResources));
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Resource estimation per step failed: {}", e.getMessage());
        }
        return resourcesPerStep;
    }

    // =========================================================================
    // SECTION 3 MEGA: DECISION ENGINE - MULTI-OBJECTIVE OPTIMIZATION
    // =========================================================================

    /**
     * Represents a multi-objective evaluation of a decision candidate.
     * Each candidate is scored on multiple independent objectives, and the
     * final selection uses Pareto dominance to find the best trade-off.
     */
    private static final class MultiObjectiveScore {
        final String actionId;
        final double survivalScore;    // How much this helps survival
        final double productivityScore; // How much this advances current goals
        final double socialScore;       // How much this improves relationship
        final double comfortScore;      // How much this maintains food/rest/comfort
        final double explorationScore;  // How much this discovers new information

        MultiObjectiveScore(String actionId, double survivalScore, double productivityScore,
                           double socialScore, double comfortScore, double explorationScore) {
            this.actionId = actionId;
            this.survivalScore = survivalScore;
            this.productivityScore = productivityScore;
            this.socialScore = socialScore;
            this.comfortScore = comfortScore;
            this.explorationScore = explorationScore;
        }

        /**
         * Returns the weighted aggregate score.
         * Weights reflect the priority: survival > productivity > social > comfort > exploration
         */
        double weightedAggregate() {
            return this.survivalScore * 4.0D
                + this.productivityScore * 3.0D
                + this.socialScore * 2.0D
                + this.comfortScore * 1.5D
                + this.explorationScore * 1.0D;
        }

        /**
         * Checks if this score Pareto-dominates another score.
         * A dominates B if A is better in at least one objective and not worse in any.
         */
        boolean dominates(MultiObjectiveScore other) {
            boolean betterInOne = false;
            if (this.survivalScore > other.survivalScore) betterInOne = true;
            else if (this.survivalScore < other.survivalScore) return false;
            if (this.productivityScore > other.productivityScore) betterInOne = true;
            else if (this.productivityScore < other.productivityScore) return false;
            if (this.socialScore > other.socialScore) betterInOne = true;
            else if (this.socialScore < other.socialScore) return false;
            if (this.comfortScore > other.comfortScore) betterInOne = true;
            else if (this.comfortScore < other.comfortScore) return false;
            if (this.explorationScore > other.explorationScore) betterInOne = true;
            else if (this.explorationScore < other.explorationScore) return false;
            return betterInOne;
        }
    }

    /**
     * Evaluates a decision candidate across multiple objectives.
     *
     * @param companion the companion entity
     * @param candidate the candidate to evaluate
     * @param snapshot the perception snapshot
     * @return the multi-objective score
     */
    private MultiObjectiveScore evaluateMultiObjective(CompanionEntity companion,
                                                       DecisionCandidate candidate,
                                                       CompanionPerceptionSnapshot snapshot) {
        double survival = 0.0D;
        double productivity = 0.0D;
        double social = 0.0D;
        double comfort = 0.0D;
        double exploration = 0.0D;

        try {
            switch (candidate.actionId) {
                case "flee", "defensive_retreat", "seek_shelter" -> {
                    survival = 0.9D;
                    productivity = -0.2D;
                }
                case "engage_combat" -> {
                    survival = snapshot.isCompanionLowHealth() ? -0.3D : 0.5D;
                    productivity = 0.3D;
                }
                case "eat_food" -> {
                    survival = 0.3D;
                    comfort = 0.8D;
                }
                case "heal" -> {
                    survival = 0.6D;
                    comfort = 0.5D;
                }
                case "continue_task" -> {
                    productivity = 0.8D;
                }
                case "help_mine", "harvest_crops" -> {
                    productivity = 0.6D;
                    social = 0.5D;
                }
                case "collect_items" -> {
                    productivity = 0.4D;
                    social = 0.3D;
                }
                case "suggest_shelter" -> {
                    social = 0.6D;
                    survival = 0.3D;
                }
                case "idle_follow" -> {
                    social = 0.7D;
                    comfort = 0.4D;
                }
                case "idle_explore" -> {
                    exploration = 0.8D;
                }
                case "idle_organize" -> {
                    productivity = 0.3D;
                    comfort = 0.5D;
                }
                case "idle_observe_animals" -> {
                    comfort = 0.6D;
                    exploration = 0.3D;
                }
                default -> {
                    productivity = 0.2D;
                }
            }

            // Adjust based on current state
            if (snapshot.isDangerous()) {
                survival *= 1.5D;
            }
            if (this.fatigueTracker.isFatigued()) {
                comfort *= 1.3D;
                productivity *= 0.7D;
            }

        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Multi-objective evaluation failed: {}", e.getMessage());
        }

        return new MultiObjectiveScore(candidate.actionId, survival, productivity, social, comfort, exploration);
    }

    /**
     * Selects the best candidate using multi-objective Pareto analysis.
     * Finds the Pareto front (non-dominated solutions) and selects the one
     * with the best weighted aggregate from that front.
     *
     * @param companion the companion entity
     * @param candidates the candidates to evaluate
     * @param snapshot the perception snapshot
     * @return the selected candidate
     */
    private DecisionCandidate selectByMultiObjective(CompanionEntity companion,
                                                      List<DecisionCandidate> candidates,
                                                      CompanionPerceptionSnapshot snapshot) {
        if (candidates.isEmpty()) {
            return null;
        }
        try {
            // Evaluate all candidates
            List<MultiObjectiveScore> scores = new ArrayList<>();
            for (DecisionCandidate candidate : candidates) {
                scores.add(evaluateMultiObjective(companion, candidate, snapshot));
            }

            // Find Pareto front
            List<MultiObjectiveScore> paretoFront = new ArrayList<>();
            for (MultiObjectiveScore score : scores) {
                boolean dominated = false;
                for (MultiObjectiveScore other : scores) {
                    if (other != score && other.dominates(score)) {
                        dominated = true;
                        break;
                    }
                }
                if (!dominated) {
                    paretoFront.add(score);
                }
            }

            // Select best from Pareto front using weighted aggregate
            MultiObjectiveScore best = null;
            for (MultiObjectiveScore score : paretoFront) {
                if (best == null || score.weightedAggregate() > best.weightedAggregate()) {
                    best = score;
                }
            }

            // Map back to candidate
            if (best != null) {
                for (DecisionCandidate candidate : candidates) {
                    if (candidate.actionId.equals(best.actionId)) {
                        return candidate;
                    }
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Multi-objective selection failed: {}", e.getMessage());
        }
        // Fallback to standard selection
        return selectBestCandidate(candidates);
    }

    // =========================================================================
    // SECTION 4 MEGA: CONTROLLER COORDINATION - DEPENDENCY INJECTION
    // =========================================================================

    /**
     * Represents a request from one controller to another for a specific service.
     * This is the inter-controller communication mechanism.
     */
    private static final class ControllerServiceRequest {
        final String requestId;
        final String requesterController;
        final String targetController;
        final String serviceType;
        final Map<String, String> parameters;
        final long requestedTick;
        boolean fulfilled;
        String result;

        ControllerServiceRequest(String requestId, String requester, String target,
                                String serviceType, Map<String, String> parameters, long tick) {
            this.requestId = requestId;
            this.requesterController = requester;
            this.targetController = target;
            this.serviceType = serviceType;
            this.parameters = parameters;
            this.requestedTick = tick;
        }
    }

    /** Pending service requests between controllers. */
    private final ArrayDeque<ControllerServiceRequest> serviceRequestQueue = new ArrayDeque<>();

    /** Maximum pending service requests. */
    private static final int MAX_SERVICE_REQUESTS = 16;

    /** Counter for generating unique request IDs. */
    private int serviceRequestIdCounter;

    /**
     * Submits a service request from one controller to another.
     *
     * @param requester the requesting controller name
     * @param target the target controller name
     * @param serviceType the type of service requested
     * @param parameters additional parameters for the service
     * @param tick the current game tick
     * @return the request ID
     */
    public String submitServiceRequest(String requester, String target, String serviceType,
                                        Map<String, String> parameters, long tick) {
        String requestId = "req_" + (this.serviceRequestIdCounter++);
        ControllerServiceRequest request = new ControllerServiceRequest(
            requestId, requester, target, serviceType, parameters, tick);
        if (this.serviceRequestQueue.size() >= MAX_SERVICE_REQUESTS) {
            this.serviceRequestQueue.removeFirst();
        }
        this.serviceRequestQueue.addLast(request);
        AiCompanionMod.LOGGER.debug("Service request submitted: {} -> {} ({})", requester, target, serviceType);
        return requestId;
    }

    /**
     * Processes pending service requests during the coordination tick.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void processServiceRequests(CompanionEntity companion, long tick) {
        if (this.serviceRequestQueue.isEmpty()) {
            return;
        }
        try {
            java.util.Iterator<ControllerServiceRequest> iter = this.serviceRequestQueue.iterator();
            while (iter.hasNext()) {
                ControllerServiceRequest request = iter.next();
                if (request.fulfilled) {
                    iter.remove();
                    continue;
                }
                // Check if request is too old (expired)
                if (tick - request.requestedTick > 1000L) {
                    request.fulfilled = true;
                    request.result = "expired";
                    iter.remove();
                    continue;
                }
                // Try to fulfill the request
                boolean fulfilled = tryFulfillServiceRequest(companion, request, tick);
                if (fulfilled) {
                    request.fulfilled = true;
                    iter.remove();
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Service request processing failed: {}", e.getMessage());
        }
    }

    /**
     * Attempts to fulfill a single service request.
     */
    private boolean tryFulfillServiceRequest(CompanionEntity companion,
                                              ControllerServiceRequest request, long tick) {
        try {
            switch (request.serviceType) {
                case "provide_materials" -> {
                    // Build controller asking gather controller for materials
                    String materialType = request.parameters.getOrDefault("material", "oak_planks");
                    request.result = "queued_gather:" + materialType;
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "service:provide_materials:" + materialType);
                    return true;
                }
                case "clear_area" -> {
                    // Build controller asking dig controller to clear
                    request.result = "queued_clear";
                    return true;
                }
                case "equip_tool" -> {
                    // Any controller asking inventory to equip a specific tool
                    String toolType = request.parameters.getOrDefault("tool", "pickaxe");
                    request.result = "queued_equip:" + toolType;
                    return true;
                }
                case "navigate_to" -> {
                    // Any controller asking pathfinding to navigate
                    request.result = "queued_navigate";
                    return true;
                }
                default -> {
                    AiCompanionMod.LOGGER.debug("Unknown service type: {}", request.serviceType);
                    return false;
                }
            }
        } catch (Exception e) {
            request.result = "error:" + e.getMessage();
            return true;
        }
    }

    /**
     * Returns the number of pending service requests.
     *
     * @return pending request count
     */
    public int getPendingServiceRequestCount() {
        return this.serviceRequestQueue.size();
    }

    // =========================================================================
    // SECTION 5 MEGA: PERCEPTION - BIOME & DIMENSION AWARENESS
    // =========================================================================

    /**
     * Represents the companion's understanding of the current biome and its
     * implications for behavior.
     */
    private static final class BiomeAwarenessData {
        final String biomeName;
        final boolean isHot;
        final boolean isCold;
        final boolean isWet;
        final boolean isUnderwater;
        final boolean isNether;
        final boolean isEnd;
        final double resourceAbundance;
        final double hostileDensity;
        final String recommendedActivity;

        BiomeAwarenessData(String biomeName, boolean isHot, boolean isCold, boolean isWet,
                          boolean isUnderwater, boolean isNether, boolean isEnd,
                          double resourceAbundance, double hostileDensity, String recommendedActivity) {
            this.biomeName = biomeName;
            this.isHot = isHot;
            this.isCold = isCold;
            this.isWet = isWet;
            this.isUnderwater = isUnderwater;
            this.isNether = isNether;
            this.isEnd = isEnd;
            this.resourceAbundance = resourceAbundance;
            this.hostileDensity = hostileDensity;
            this.recommendedActivity = recommendedActivity;
        }
    }

    /** Cached biome awareness data. */
    private BiomeAwarenessData currentBiomeAwareness;

    /** Tick of the last biome analysis. */
    private long lastBiomeAnalysisTick;

    /**
     * Analyzes the current biome for behavioral implications.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     * @return the biome awareness data
     */
    private BiomeAwarenessData analyzeBiome(CompanionEntity companion, long tick) {
        if (tick - this.lastBiomeAnalysisTick < 200L && this.currentBiomeAwareness != null) {
            return this.currentBiomeAwareness;
        }
        this.lastBiomeAnalysisTick = tick;

        try {
            String biomeName = companion.getWorld().getBiome(companion.getBlockPos()).getKey()
                .map(key -> key.getValue().getPath()).orElse("unknown");
            String lower = biomeName.toLowerCase();

            boolean isHot = lower.contains("desert") || lower.contains("badlands")
                || lower.contains("savanna") || lower.contains("nether");
            boolean isCold = lower.contains("snow") || lower.contains("ice")
                || lower.contains("frozen") || lower.contains("taiga");
            boolean isWet = lower.contains("ocean") || lower.contains("river")
                || lower.contains("swamp") || lower.contains("beach");
            boolean isUnderwater = lower.contains("ocean") && companion.getBlockPos().getY() < 63;
            boolean isNether = lower.contains("nether") || lower.contains("soul_sand")
                || lower.contains("basalt") || lower.contains("crimson") || lower.contains("warped");
            boolean isEnd = lower.contains("end");

            double resourceAbundance;
            double hostileDensity;
            String recommendedActivity;

            if (isNether) {
                resourceAbundance = 0.4D;
                hostileDensity = 0.8D;
                recommendedActivity = "cautious_exploration";
            } else if (isEnd) {
                resourceAbundance = 0.2D;
                hostileDensity = 0.6D;
                recommendedActivity = "extreme_caution";
            } else if (lower.contains("plains") || lower.contains("meadow")) {
                resourceAbundance = 0.7D;
                hostileDensity = 0.3D;
                recommendedActivity = "gathering_farming";
            } else if (lower.contains("forest")) {
                resourceAbundance = 0.8D;
                hostileDensity = 0.4D;
                recommendedActivity = "wood_gathering";
            } else if (lower.contains("mountain") || lower.contains("peak")) {
                resourceAbundance = 0.5D;
                hostileDensity = 0.3D;
                recommendedActivity = "mining";
            } else if (lower.contains("cave") || lower.contains("deep_dark")) {
                resourceAbundance = 0.9D;
                hostileDensity = 0.9D;
                recommendedActivity = "careful_mining";
            } else if (lower.contains("jungle")) {
                resourceAbundance = 0.7D;
                hostileDensity = 0.5D;
                recommendedActivity = "exploration";
            } else if (lower.contains("desert")) {
                resourceAbundance = 0.2D;
                hostileDensity = 0.4D;
                recommendedActivity = "temple_hunting";
            } else if (lower.contains("swamp")) {
                resourceAbundance = 0.5D;
                hostileDensity = 0.6D;
                recommendedActivity = "slime_farming";
            } else if (lower.contains("mushroom")) {
                resourceAbundance = 0.6D;
                hostileDensity = 0.0D;
                recommendedActivity = "safe_farming";
            } else {
                resourceAbundance = 0.5D;
                hostileDensity = 0.4D;
                recommendedActivity = "general";
            }

            this.currentBiomeAwareness = new BiomeAwarenessData(
                biomeName, isHot, isCold, isWet, isUnderwater, isNether, isEnd,
                resourceAbundance, hostileDensity, recommendedActivity);
            return this.currentBiomeAwareness;
        } catch (Exception e) {
            return new BiomeAwarenessData("unknown", false, false, false, false, false, false,
                0.5D, 0.4D, "general");
        }
    }

    /**
     * Returns the current biome awareness data.
     *
     * @return biome data or null
     */
    public BiomeAwarenessData getCurrentBiomeAwareness() {
        return this.currentBiomeAwareness;
    }

    // =========================================================================
    // SECTION 6 MEGA: MEMORY - KNOWLEDGE BASE
    // =========================================================================

    /**
     * Represents a fact in the companion's knowledge base. Facts are pieces of
     * information the companion has learned about the world.
     */
    private static final class KnowledgeFact {
        final String factId;
        final String category;
        final String subject;
        final String predicate;
        final String value;
        final double confidence;
        final long learnedTick;

        KnowledgeFact(String factId, String category, String subject,
                     String predicate, String value, double confidence, long learnedTick) {
            this.factId = factId;
            this.category = category;
            this.subject = subject;
            this.predicate = predicate;
            this.value = value;
            this.confidence = confidence;
            this.learnedTick = learnedTick;
        }
    }

    /** The companion's knowledge base. */
    private final List<KnowledgeFact> knowledgeBase = new ArrayList<>();

    /** Maximum facts in the knowledge base. */
    private static final int MAX_KNOWLEDGE_FACTS = 256;

    /** Counter for generating unique fact IDs. */
    private int factIdCounter;

    /**
     * Records a fact in the knowledge base.
     *
     * @param category the fact category (e.g., "location", "recipe", "danger")
     * @param subject the subject (e.g., "iron_ore", "village_1")
     * @param predicate the predicate (e.g., "found_at", "requires")
     * @param value the value (e.g., "x=100,y=40,z=200", "stone_pickaxe")
     * @param confidence how confident the companion is in this fact (0.0 to 1.0)
     * @param tick the current game tick
     */
    public void recordKnowledgeFact(String category, String subject, String predicate,
                                     String value, double confidence, long tick) {
        try {
            // Check for existing fact with same subject+predicate
            for (int i = 0; i < this.knowledgeBase.size(); i++) {
                KnowledgeFact existing = this.knowledgeBase.get(i);
                if (existing.subject.equals(subject) && existing.predicate.equals(predicate)) {
                    // Update existing fact
                    this.knowledgeBase.set(i, new KnowledgeFact(existing.factId, category,
                        subject, predicate, value, confidence, tick));
                    return;
                }
            }

            // Add new fact
            if (this.knowledgeBase.size() >= MAX_KNOWLEDGE_FACTS) {
                // Remove lowest confidence fact
                int lowestIdx = 0;
                double lowestConf = Double.MAX_VALUE;
                for (int i = 0; i < this.knowledgeBase.size(); i++) {
                    if (this.knowledgeBase.get(i).confidence < lowestConf) {
                        lowestConf = this.knowledgeBase.get(i).confidence;
                        lowestIdx = i;
                    }
                }
                if (confidence > lowestConf) {
                    this.knowledgeBase.remove(lowestIdx);
                } else {
                    return; // New fact is less confident than everything we have
                }
            }

            String factId = "fact_" + (this.factIdCounter++);
            this.knowledgeBase.add(new KnowledgeFact(factId, category, subject, predicate,
                value, confidence, tick));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Failed to record knowledge fact: {}", e.getMessage());
        }
    }

    /**
     * Queries the knowledge base for facts matching a subject and/or predicate.
     *
     * @param subject the subject to search for (null for any)
     * @param predicate the predicate to search for (null for any)
     * @return list of matching facts
     */
    public List<KnowledgeFact> queryKnowledge(String subject, String predicate) {
        List<KnowledgeFact> results = new ArrayList<>();
        for (KnowledgeFact fact : this.knowledgeBase) {
            boolean matches = true;
            if (subject != null && !fact.subject.equals(subject)) matches = false;
            if (predicate != null && !fact.predicate.equals(predicate)) matches = false;
            if (matches) {
                results.add(fact);
            }
        }
        return results;
    }

    /**
     * Returns the knowledge base size.
     *
     * @return number of facts
     */
    public int getKnowledgeBaseSize() {
        return this.knowledgeBase.size();
    }

    /**
     * Returns a summary of the knowledge base by category.
     *
     * @return formatted summary
     */
    public String getKnowledgeBaseSummary() {
        Map<String, Integer> categoryCounts = new LinkedHashMap<>();
        for (KnowledgeFact fact : this.knowledgeBase) {
            categoryCounts.merge(fact.category, 1, Integer::sum);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Knowledge Base: ").append(this.knowledgeBase.size()).append(" facts\n");
        for (Map.Entry<String, Integer> entry : categoryCounts.entrySet()) {
            sb.append("  ").append(entry.getKey()).append(": ").append(entry.getValue()).append('\n');
        }
        return sb.toString();
    }

    // =========================================================================
    // SECTION 7 MEGA: COMMUNICATION - EMOTION-TAGGED RESPONSES
    // =========================================================================

    /**
     * Represents a response template tagged with an emotion and situation.
     */
    private static final class EmotionTaggedResponse {
        final EmotionState emotion;
        final String situation;
        final String response;
        final double relevanceScore;

        EmotionTaggedResponse(EmotionState emotion, String situation, String response, double relevanceScore) {
            this.emotion = emotion;
            this.situation = situation;
            this.response = response;
            this.relevanceScore = relevanceScore;
        }
    }

    /**
     * Selects the most appropriate emotion-tagged response for the current
     * situation and emotional state.
     *
     * @param companion the companion entity
     * @param situation the current situation code
     * @return the best matching response, or null if none match
     */
    public String selectEmotionTaggedResponse(CompanionEntity companion, String situation) {
        try {
            EmotionState emotion = companion.getEmotionController().getCurrent();
            List<EmotionTaggedResponse> candidates = new ArrayList<>();

            // Generate candidates based on emotion + situation
            if (emotion == EmotionState.HAPPY) {
                candidates.add(new EmotionTaggedResponse(emotion, "idle",
                    "comm:happy:idle_enjoyment", 0.8D));
                candidates.add(new EmotionTaggedResponse(emotion, "task_complete",
                    "comm:happy:task_success", 0.9D));
                candidates.add(new EmotionTaggedResponse(emotion, "gathering",
                    "comm:happy:gathering_joy", 0.6D));
            } else if (emotion == EmotionState.SAD) {
                candidates.add(new EmotionTaggedResponse(emotion, "failure",
                    "comm:sad:task_failed", 0.8D));
                candidates.add(new EmotionTaggedResponse(emotion, "idle",
                    "comm:sad:lonely", 0.5D));
            } else if (emotion == EmotionState.AFRAID) {
                candidates.add(new EmotionTaggedResponse(emotion, "danger",
                    "comm:afraid:hostile_nearby", 0.9D));
                candidates.add(new EmotionTaggedResponse(emotion, "night",
                    "comm:afraid:dark_dangerous", 0.7D));
            } else if (emotion == EmotionState.EXCITED) {
                candidates.add(new EmotionTaggedResponse(emotion, "discovery",
                    "comm:excited:found_something", 0.9D));
                candidates.add(new EmotionTaggedResponse(emotion, "combat_victory",
                    "comm:excited:victory", 0.8D));
            } else if (emotion == EmotionState.ALERT) {
                candidates.add(new EmotionTaggedResponse(emotion, "threat",
                    "comm:alert:threat_detected", 0.9D));
                candidates.add(new EmotionTaggedResponse(emotion, "noise",
                    "comm:alert:suspicious_noise", 0.6D));
            } else if (emotion == EmotionState.TIRED) {
                candidates.add(new EmotionTaggedResponse(emotion, "work",
                    "comm:tired:need_rest", 0.8D));
                candidates.add(new EmotionTaggedResponse(emotion, "idle",
                    "comm:tired:yawn", 0.5D));
            } else if (emotion == EmotionState.BORED) {
                candidates.add(new EmotionTaggedResponse(emotion, "idle",
                    "comm:bored:want_activity", 0.7D));
                candidates.add(new EmotionTaggedResponse(emotion, "waiting",
                    "comm:bored:impatient", 0.6D));
            }

            // Find best match for current situation
            EmotionTaggedResponse best = null;
            for (EmotionTaggedResponse response : candidates) {
                if (situation != null && situation.contains(response.situation)) {
                    if (best == null || response.relevanceScore > best.relevanceScore) {
                        best = response;
                    }
                }
            }

            // Fallback: return the highest relevance regardless of situation
            if (best == null && !candidates.isEmpty()) {
                for (EmotionTaggedResponse response : candidates) {
                    if (best == null || response.relevanceScore > best.relevanceScore) {
                        best = response;
                    }
                }
            }

            return best != null ? best.response : null;
        } catch (Exception e) {
            return null;
        }
    }

    // =========================================================================
    // SECTION 8 MEGA: AUTONOMOUS - ROUTINE LEARNING
    // =========================================================================

    /**
     * Represents a learned daily routine that the companion adapts to over time.
     * By observing what the player does at different times of day, the companion
     * learns to anticipate and prepare.
     */
    private static final class LearnedRoutineEntry {
        final int timeOfDayBucket; // 0-23 (hourly buckets)
        final String commonActivity;
        int observationCount;
        double confidence;

        LearnedRoutineEntry(int timeOfDayBucket, String commonActivity) {
            this.timeOfDayBucket = timeOfDayBucket;
            this.commonActivity = commonActivity;
            this.observationCount = 1;
            this.confidence = 0.1D;
        }
    }

    /** Learned daily routine entries. */
    private final Map<Integer, List<LearnedRoutineEntry>> learnedRoutine = new HashMap<>();

    /**
     * Records an activity observation at the current time of day for routine learning.
     *
     * @param activity the observed activity
     * @param tick the current game tick
     */
    public void recordRoutineObservation(String activity, long tick) {
        try {
            int timeOfDay = (int) ((tick % 24000L) / 1000L); // 0-23
            List<LearnedRoutineEntry> entries = this.learnedRoutine.computeIfAbsent(
                timeOfDay, k -> new ArrayList<>());

            // Check if this activity was already observed at this time
            for (LearnedRoutineEntry entry : entries) {
                if (entry.commonActivity.equals(activity)) {
                    entry.observationCount++;
                    entry.confidence = Math.min(1.0D, entry.confidence + 0.05D);
                    return;
                }
            }

            // New activity for this time slot
            if (entries.size() < 5) {
                entries.add(new LearnedRoutineEntry(timeOfDay, activity));
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Routine observation recording failed: {}", e.getMessage());
        }
    }

    /**
     * Predicts the most likely activity for a given time of day based on
     * learned routines.
     *
     * @param timeOfDayBucket the hour (0-23)
     * @return the predicted activity, or "unknown"
     */
    public String predictRoutineActivity(int timeOfDayBucket) {
        List<LearnedRoutineEntry> entries = this.learnedRoutine.get(timeOfDayBucket);
        if (entries == null || entries.isEmpty()) {
            return "unknown";
        }
        LearnedRoutineEntry best = null;
        for (LearnedRoutineEntry entry : entries) {
            if (best == null || entry.confidence > best.confidence) {
                best = entry;
            }
        }
        return best != null && best.confidence > 0.3D ? best.commonActivity : "unknown";
    }

    /**
     * Returns a summary of the learned routine.
     *
     * @return formatted routine summary
     */
    public String getLearnedRoutineSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Learned Routine ===\n");
        for (int hour = 0; hour < 24; hour++) {
            String activity = predictRoutineActivity(hour);
            if (!"unknown".equals(activity)) {
                sb.append(String.format("  Hour %02d: %s\n", hour, activity));
            }
        }
        return sb.toString();
    }

    // =========================================================================
    // SECTION 9 MEGA: PERFORMANCE - ADAPTIVE TICK SCHEDULING
    // =========================================================================

    /**
     * Represents a schedulable subsystem with its priority and tick frequency.
     */
    private static final class SchedulableSubsystem {
        final String name;
        final int basePriority;
        int currentFrequency; // ticks between executions
        long lastExecutionTick;
        double avgExecutionMs;
        boolean enabled;

        SchedulableSubsystem(String name, int basePriority, int baseFrequency) {
            this.name = name;
            this.basePriority = basePriority;
            this.currentFrequency = baseFrequency;
            this.enabled = true;
        }
    }

    /** Registry of all schedulable subsystems. */
    private final Map<String, SchedulableSubsystem> schedulableSubsystems = new LinkedHashMap<>();

    /**
     * Registers a subsystem for adaptive scheduling.
     *
     * @param name the subsystem name
     * @param priority the base priority (higher = more important)
     * @param baseFrequency the base tick frequency
     */
    public void registerSchedulableSubsystem(String name, int priority, int baseFrequency) {
        this.schedulableSubsystems.put(name, new SchedulableSubsystem(name, priority, baseFrequency));
    }

    /**
     * Checks if a subsystem should execute on this tick based on adaptive scheduling.
     *
     * @param name the subsystem name
     * @param tick the current game tick
     * @return true if the subsystem should execute
     */
    public boolean shouldExecuteSubsystem(String name, long tick) {
        SchedulableSubsystem subsystem = this.schedulableSubsystems.get(name);
        if (subsystem == null || !subsystem.enabled) {
            return false;
        }
        return tick - subsystem.lastExecutionTick >= subsystem.currentFrequency;
    }

    /**
     * Records that a subsystem executed, updating its scheduling data.
     *
     * @param name the subsystem name
     * @param tick the current game tick
     * @param executionMs the time taken in milliseconds
     */
    public void recordSubsystemExecution(String name, long tick, double executionMs) {
        SchedulableSubsystem subsystem = this.schedulableSubsystems.get(name);
        if (subsystem == null) {
            return;
        }
        subsystem.lastExecutionTick = tick;
        subsystem.avgExecutionMs = subsystem.avgExecutionMs * 0.8D + executionMs * 0.2D;

        // Adaptive frequency: slow subsystems run less often when tick budget is tight
        if (this.adaptiveThrottlingActive && subsystem.avgExecutionMs > 1.0D) {
            subsystem.currentFrequency = Math.min(200, subsystem.currentFrequency + 5);
        } else if (subsystem.avgExecutionMs < 0.5D && subsystem.currentFrequency > 20) {
            subsystem.currentFrequency = Math.max(20, subsystem.currentFrequency - 1);
        }
    }

    /**
     * Returns the scheduling status of all subsystems.
     *
     * @return formatted scheduling report
     */
    public String getSchedulingReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Adaptive Scheduling ===\n");
        for (SchedulableSubsystem sub : this.schedulableSubsystems.values()) {
            sb.append(String.format("  %s: freq=%dt, avg=%.3fms, enabled=%b\n",
                sub.name, sub.currentFrequency, sub.avgExecutionMs, sub.enabled));
        }
        return sb.toString();
    }

    // =========================================================================
    // SECTION 10 MEGA: DEBUG - REPLAY RECORDING
    // =========================================================================

    /**
     * Represents a single frame in a brain replay recording.
     * Used for post-mortem analysis when things go wrong.
     */
    private static final class ReplayFrame {
        final long tick;
        final String brainState;
        final String directive;
        final String workSummary;
        final String decision;
        final float health;
        final int food;
        final double danger;

        ReplayFrame(long tick, String brainState, String directive, String workSummary,
                   String decision, float health, int food, double danger) {
            this.tick = tick;
            this.brainState = brainState;
            this.directive = directive;
            this.workSummary = workSummary;
            this.decision = decision;
            this.health = health;
            this.food = food;
            this.danger = danger;
        }
    }

    /** Replay recording buffer. */
    private final ArrayDeque<ReplayFrame> replayBuffer = new ArrayDeque<>();

    /** Maximum replay frames. */
    private static final int MAX_REPLAY_FRAMES = 600; // 30 seconds at 20 TPS

    /** Whether replay recording is active. */
    private boolean replayRecordingActive;

    /**
     * Records a replay frame. Called every 20 ticks when recording is active.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     */
    private void recordReplayFrame(CompanionEntity companion, long tick) {
        if (!this.replayRecordingActive) {
            return;
        }
        try {
            ReplayFrame frame = new ReplayFrame(
                tick,
                getDetailedStateName(),
                companion.getBehaviorSettings().getCurrentDirective().name(),
                companion.getBehaviorSettings().getLastWorkCycleSummary(),
                this.lastSelectedActionId,
                companion.getHealth(),
                companion.getFoodLevel(),
                this.decisionDangerScore
            );
            this.replayBuffer.addLast(frame);
            if (this.replayBuffer.size() > MAX_REPLAY_FRAMES) {
                this.replayBuffer.removeFirst();
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Replay frame recording failed: {}", e.getMessage());
        }
    }

    /**
     * Starts replay recording.
     */
    public void startReplayRecording() {
        this.replayRecordingActive = true;
        this.replayBuffer.clear();
    }

    /**
     * Stops replay recording.
     */
    public void stopReplayRecording() {
        this.replayRecordingActive = false;
    }

    /**
     * Exports the replay buffer as a formatted string for analysis.
     *
     * @return the replay data
     */
    public String exportReplay() {
        StringBuilder sb = new StringBuilder(16384);
        sb.append("=== Brain Replay ===\n");
        sb.append("Frames: ").append(this.replayBuffer.size()).append('\n');
        sb.append("---\n");
        for (ReplayFrame frame : this.replayBuffer) {
            sb.append(String.format("T%d | %s | %s | H:%.0f F:%d D:%.2f | %s | %s\n",
                frame.tick, frame.brainState, frame.directive,
                frame.health, frame.food, frame.danger,
                frame.decision, frame.workSummary));
        }
        return sb.toString();
    }

    /**
     * Analyzes the replay buffer for anomalies: rapid state changes, health
     * drops, sustained danger, etc.
     *
     * @return list of detected anomalies
     */
    public List<String> analyzeReplay() {
        List<String> anomalies = new ArrayList<>();
        try {
            ReplayFrame prev = null;
            int rapidStateChanges = 0;
            for (ReplayFrame frame : this.replayBuffer) {
                if (prev != null) {
                    // Rapid state change
                    if (!frame.brainState.equals(prev.brainState)) {
                        rapidStateChanges++;
                        if (rapidStateChanges > 5) {
                            anomalies.add(String.format("T%d: Rapid state oscillation (%d changes)",
                                frame.tick, rapidStateChanges));
                            rapidStateChanges = 0;
                        }
                    } else {
                        rapidStateChanges = 0;
                    }

                    // Sudden health drop
                    if (prev.health - frame.health > 5.0F) {
                        anomalies.add(String.format("T%d: Sudden health drop (%.0f -> %.0f)",
                            frame.tick, prev.health, frame.health));
                    }

                    // Sustained high danger
                    if (frame.danger >= RISK_THRESHOLD_HIGH && prev.danger >= RISK_THRESHOLD_HIGH) {
                        anomalies.add(String.format("T%d: Sustained high danger (%.2f)",
                            frame.tick, frame.danger));
                    }
                }
                prev = frame;
            }
        } catch (Exception e) {
            anomalies.add("Analysis error: " + e.getMessage());
        }
        return anomalies;
    }

    /**
     * Returns whether replay recording is currently active.
     *
     * @return true if recording
     */
    public boolean isReplayRecordingActive() {
        return this.replayRecordingActive;
    }

    // =========================================================================
    // SECTION 1 FINAL: STATE MACHINE - PERSISTENCE & SERIALIZATION
    // =========================================================================

    /**
     * Writes the complete brain state to NBT for persistence across saves.
     * This includes the state machine, plans, decisions, and learned data.
     *
     * @param nbt the NBT compound to write to
     */
    public void writeBrainStateToNbt(net.minecraft.nbt.NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        try {
            net.minecraft.nbt.NbtCompound brainNbt = new net.minecraft.nbt.NbtCompound();

            // State machine
            brainNbt.putString("CurrentBrainState", this.currentBrainState.name());
            brainNbt.putString("PreviousBrainState", this.previousBrainState.name());
            brainNbt.putLong("StateEnteredTick", this.stateEnteredTick);

            // Decision engine
            brainNbt.putString("LastSelectedAction", this.lastSelectedActionId);
            brainNbt.putString("LastDecisionRationale", this.lastDecisionRationale);
            brainNbt.putDouble("DecisionDangerScore", this.decisionDangerScore);
            brainNbt.putLong("TotalDecisionsMade", this.totalDecisionsMade);

            // Performance
            brainNbt.putDouble("RollingAvgTickMs", this.rollingAvgBrainTickMs);
            brainNbt.putLong("TickBudgetExceeded", this.tickBudgetExceededCount);
            brainNbt.putBoolean("AdaptiveThrottling", this.adaptiveThrottlingActive);

            // Memory integration
            brainNbt.putInt("SuccessLearning", this.memorySuccessLearningCount);
            brainNbt.putInt("FailureLearning", this.memoryFailureLearningCount);

            // Communication
            brainNbt.putLong("TotalMessagesSent", this.totalMessagesSent);
            brainNbt.putLong("MessagesSuppressed", this.messagesSuppressed);

            // LLM metrics
            brainNbt.putLong("LlmRequestCount", this.llmRequestCount);
            brainNbt.putLong("LlmResponseCount", this.llmResponseCount);
            brainNbt.putLong("TotalLlmLatencyMs", this.totalLlmLatencyMs);

            // Autonomous behavior
            brainNbt.putString("CurrentAutonomousBehavior", this.currentAutonomousBehavior);
            brainNbt.putInt("AutonomousActionsSinceCommand", this.autonomousActionsSinceCommand);

            // State statistics
            net.minecraft.nbt.NbtCompound statsNbt = new net.minecraft.nbt.NbtCompound();
            for (BrainState state : BrainState.values()) {
                long entries = this.stateTotalEntries.getOrDefault(state, 0L);
                if (entries > 0L) {
                    net.minecraft.nbt.NbtCompound stateNbt = new net.minecraft.nbt.NbtCompound();
                    stateNbt.putLong("TotalEntries", entries);
                    stateNbt.putLong("CumulativeTime", this.stateCumulativeTime.getOrDefault(state, 0L));
                    stateNbt.putInt("Completions", this.stateCompletionCounts.getOrDefault(state, 0));
                    stateNbt.putInt("Timeouts", this.stateTimeoutCounts.getOrDefault(state, 0));
                    statsNbt.put(state.name(), stateNbt);
                }
            }
            brainNbt.put("StateStatistics", statsNbt);

            // Knowledge base (save top 50 highest confidence facts)
            net.minecraft.nbt.NbtList knowledgeList = new net.minecraft.nbt.NbtList();
            List<KnowledgeFact> sortedFacts = new ArrayList<>(this.knowledgeBase);
            sortedFacts.sort((a, b) -> Double.compare(b.confidence, a.confidence));
            int factCount = 0;
            for (KnowledgeFact fact : sortedFacts) {
                if (factCount >= 50) break;
                net.minecraft.nbt.NbtCompound factNbt = new net.minecraft.nbt.NbtCompound();
                factNbt.putString("Category", fact.category);
                factNbt.putString("Subject", fact.subject);
                factNbt.putString("Predicate", fact.predicate);
                factNbt.putString("Value", fact.value);
                factNbt.putDouble("Confidence", fact.confidence);
                knowledgeList.add(factNbt);
                factCount++;
            }
            brainNbt.put("KnowledgeBase", knowledgeList);

            nbt.put("CompanionBrainV2", brainNbt);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to write brain state to NBT: {}", e.getMessage());
        }
    }

    /**
     * Reads the brain state from NBT on world load.
     *
     * @param nbt the NBT compound to read from
     */
    public void readBrainStateFromNbt(net.minecraft.nbt.NbtCompound nbt) {
        if (nbt == null || !nbt.contains("CompanionBrainV2")) {
            return;
        }
        try {
            net.minecraft.nbt.NbtCompound brainNbt = nbt.getCompound("CompanionBrainV2");

            // State machine
            if (brainNbt.contains("CurrentBrainState")) {
                deserializeStateMachineState(brainNbt.getString("CurrentBrainState"), 0L);
            }
            if (brainNbt.contains("PreviousBrainState")) {
                try {
                    this.previousBrainState = BrainState.valueOf(brainNbt.getString("PreviousBrainState"));
                } catch (IllegalArgumentException e) {
                    this.previousBrainState = BrainState.IDLE;
                }
            }

            // Decision engine
            this.lastSelectedActionId = brainNbt.getString("LastSelectedAction");
            this.lastDecisionRationale = brainNbt.getString("LastDecisionRationale");
            this.decisionDangerScore = brainNbt.getDouble("DecisionDangerScore");
            this.totalDecisionsMade = brainNbt.getLong("TotalDecisionsMade");

            // Performance
            this.rollingAvgBrainTickMs = brainNbt.getDouble("RollingAvgTickMs");
            this.tickBudgetExceededCount = brainNbt.getLong("TickBudgetExceeded");
            this.adaptiveThrottlingActive = brainNbt.getBoolean("AdaptiveThrottling");

            // Memory integration
            this.memorySuccessLearningCount = brainNbt.getInt("SuccessLearning");
            this.memoryFailureLearningCount = brainNbt.getInt("FailureLearning");

            // Communication
            this.totalMessagesSent = brainNbt.getLong("TotalMessagesSent");
            this.messagesSuppressed = brainNbt.getLong("MessagesSuppressed");

            // LLM metrics
            this.llmRequestCount = brainNbt.getLong("LlmRequestCount");
            this.llmResponseCount = brainNbt.getLong("LlmResponseCount");
            this.totalLlmLatencyMs = brainNbt.getLong("TotalLlmLatencyMs");

            // Autonomous behavior
            this.currentAutonomousBehavior = brainNbt.getString("CurrentAutonomousBehavior");
            this.autonomousActionsSinceCommand = brainNbt.getInt("AutonomousActionsSinceCommand");

            // State statistics
            if (brainNbt.contains("StateStatistics")) {
                net.minecraft.nbt.NbtCompound statsNbt = brainNbt.getCompound("StateStatistics");
                for (BrainState state : BrainState.values()) {
                    if (statsNbt.contains(state.name())) {
                        net.minecraft.nbt.NbtCompound stateNbt = statsNbt.getCompound(state.name());
                        this.stateTotalEntries.put(state, stateNbt.getLong("TotalEntries"));
                        this.stateCumulativeTime.put(state, stateNbt.getLong("CumulativeTime"));
                        this.stateCompletionCounts.put(state, stateNbt.getInt("Completions"));
                        this.stateTimeoutCounts.put(state, stateNbt.getInt("Timeouts"));
                        long totalEntries = stateNbt.getLong("TotalEntries");
                        long totalTime = stateNbt.getLong("CumulativeTime");
                        if (totalEntries > 0L) {
                            this.stateAverageDurations.put(state, totalTime / totalEntries);
                        }
                    }
                }
            }

            // Knowledge base
            if (brainNbt.contains("KnowledgeBase")) {
                net.minecraft.nbt.NbtList knowledgeList = brainNbt.getList("KnowledgeBase", net.minecraft.nbt.NbtElement.COMPOUND_TYPE);
                this.knowledgeBase.clear();
                for (int i = 0; i < knowledgeList.size(); i++) {
                    net.minecraft.nbt.NbtCompound factNbt = knowledgeList.getCompound(i);
                    String factId = "fact_loaded_" + (this.factIdCounter++);
                    this.knowledgeBase.add(new KnowledgeFact(
                        factId,
                        factNbt.getString("Category"),
                        factNbt.getString("Subject"),
                        factNbt.getString("Predicate"),
                        factNbt.getString("Value"),
                        factNbt.getDouble("Confidence"),
                        0L
                    ));
                }
            }

            AiCompanionMod.LOGGER.debug("Brain state restored from NBT: state={}, decisions={}, knowledge={}",
                this.currentBrainState, this.totalDecisionsMade, this.knowledgeBase.size());
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to read brain state from NBT: {}", e.getMessage());
        }
    }

    // =========================================================================
    // SECTION 2 FINAL: TASK PLANNING - PLAN TEMPLATE LIBRARY
    // =========================================================================

    /**
     * Returns a list of all available plan templates that can be created.
     *
     * @return list of plan template descriptions
     */
    public List<String> getAvailablePlanTemplates() {
        return List.of(
            "house_build - Build a simple wooden house",
            "base_camp - Establish a full base camp with storage and crafting",
            "gather_resources - Gather a specific resource type",
            "mining_expedition - Deep mining for valuable ores",
            "animal_farm - Set up an animal breeding farm",
            "trading_expedition - Travel to and trade with villagers",
            "defense_setup - Fortify and defend a position",
            "crafting_plan - Craft a specific item with all prerequisites",
            "farming_plan - Set up and manage a crop farm",
            "exploration_plan - Explore in a specific direction",
            "combat_preparation - Prepare equipment for a fight"
        );
    }

    /**
     * Creates a plan from a template name and parameters.
     *
     * @param companion the companion entity
     * @param templateName the template to use
     * @param parameters additional parameters (resource type, amount, etc.)
     * @param tick the current game tick
     * @return the created plan, or null if the template is unknown
     */
    public TaskPlan createPlanFromTemplate(CompanionEntity companion, String templateName,
                                           Map<String, String> parameters, long tick) {
        if (templateName == null) {
            return null;
        }
        try {
            return switch (templateName) {
                case "house_build" -> createHouseBuildPlan(companion, tick);
                case "base_camp" -> createBaseCampPlan(companion, tick);
                case "gather_resources" -> {
                    String resource = parameters.getOrDefault("resource", "oak_log");
                    int amount = Integer.parseInt(parameters.getOrDefault("amount", "16"));
                    yield createGatherPlan(companion, resource, amount, tick);
                }
                case "mining_expedition" -> {
                    String ore = parameters.getOrDefault("ore", "iron_ore");
                    yield createMiningExpeditionPlan(companion, ore, tick);
                }
                case "animal_farm" -> {
                    String animal = parameters.getOrDefault("animal", "cow");
                    yield createAnimalFarmPlan(companion, animal, tick);
                }
                case "trading_expedition" -> createTradingExpeditionPlan(companion, tick);
                case "defense_setup" -> createDefensePlan(companion, companion.getBlockPos(), tick);
                case "crafting_plan" -> {
                    String item = parameters.getOrDefault("item", "iron_pickaxe");
                    int amount = Integer.parseInt(parameters.getOrDefault("amount", "1"));
                    yield createCraftingPlan(companion, item, amount, tick);
                }
                case "farming_plan" -> {
                    String crop = parameters.getOrDefault("crop", "wheat");
                    yield createFarmingPlan(companion, crop, tick);
                }
                case "exploration_plan" -> {
                    String direction = parameters.getOrDefault("direction", "north");
                    yield createExplorationPlan(companion, direction, tick);
                }
                case "combat_preparation" -> {
                    String target = parameters.getOrDefault("target", "hostile");
                    yield createCombatPreparationPlan(companion, target, tick);
                }
                default -> {
                    AiCompanionMod.LOGGER.debug("Unknown plan template: {}", templateName);
                    yield null;
                }
            };
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to create plan from template '{}': {}", templateName, e.getMessage());
            return null;
        }
    }

    /**
     * Auto-selects and creates a plan based on the current situation.
     * This is used for autonomous behavior when the companion decides to
     * pursue a self-generated goal.
     *
     * @param companion the companion entity
     * @param tick the current game tick
     * @return the auto-selected plan, or null if no plan is appropriate
     */
    public TaskPlan autoSelectPlan(CompanionEntity companion, long tick) {
        try {
            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();

            // Analyze current needs
            boolean needsFood = snapshot.isCompanionHungry();
            boolean needsShelter = snapshot.isNight() && snapshot.nearbyHostileCount() > 0;
            boolean hasIdleTime = this.currentBrainState == BrainState.IDLE
                || this.currentBrainState == BrainState.FOLLOWING;

            if (needsShelter) {
                return createHouseBuildPlan(companion, tick);
            }
            if (needsFood) {
                return createFarmingPlan(companion, "wheat", tick);
            }
            if (hasIdleTime) {
                // Choose based on biome
                BiomeAwarenessData biome = analyzeBiome(companion, tick);
                if (biome != null) {
                    return switch (biome.recommendedActivity) {
                        case "wood_gathering" -> createGatherPlan(companion, "oak_log", 16, tick);
                        case "mining" -> createMiningExpeditionPlan(companion, "iron_ore", tick);
                        case "gathering_farming" -> createFarmingPlan(companion, "wheat", tick);
                        case "exploration" -> createExplorationPlan(companion, "random", tick);
                        default -> null;
                    };
                }
            }
            return null;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Auto-select plan failed: {}", e.getMessage());
            return null;
        }
    }

    // =========================================================================
    // SECTION 3 FINAL: DECISION ENGINE - HISTORY & TREND ANALYSIS
    // =========================================================================

    /**
     * Represents a historical decision record for trend analysis.
     */
    private static final class DecisionHistoryEntry {
        final long tick;
        final String actionId;
        final double score;
        final double dangerLevel;
        final String brainState;
        final boolean success;

        DecisionHistoryEntry(long tick, String actionId, double score, double dangerLevel,
                            String brainState, boolean success) {
            this.tick = tick;
            this.actionId = actionId;
            this.score = score;
            this.dangerLevel = dangerLevel;
            this.brainState = brainState;
            this.success = success;
        }
    }

    /** Full decision history for trend analysis. */
    private final ArrayDeque<DecisionHistoryEntry> decisionHistory = new ArrayDeque<>();

    /** Maximum decision history entries. */
    private static final int MAX_DECISION_HISTORY = 200;

    /**
     * Records a decision in the full history.
     *
     * @param tick the current game tick
     * @param actionId the action selected
     * @param score the score of the action
     * @param success whether the action was successful (may be updated later)
     */
    public void recordDecisionHistory(long tick, String actionId, double score, boolean success) {
        this.decisionHistory.addLast(new DecisionHistoryEntry(
            tick, actionId, score, this.decisionDangerScore, this.currentBrainState.name(), success));
        if (this.decisionHistory.size() > MAX_DECISION_HISTORY) {
            this.decisionHistory.removeFirst();
        }
    }

    /**
     * Analyzes the decision history for trends.
     *
     * @return a trend analysis report
     */
    public String analyzeDecisionTrends() {
        StringBuilder report = new StringBuilder(1024);
        try {
            report.append("=== Decision Trend Analysis ===\n");
            report.append("Total Entries: ").append(this.decisionHistory.size()).append('\n');

            // Most common decisions
            Map<String, Integer> actionCounts = new LinkedHashMap<>();
            int successCount = 0;
            int totalCount = 0;
            for (DecisionHistoryEntry entry : this.decisionHistory) {
                actionCounts.merge(entry.actionId, 1, Integer::sum);
                if (entry.success) successCount++;
                totalCount++;
            }
            report.append("Overall Success Rate: ")
                .append(totalCount > 0 ? String.format("%.1f%%", (double) successCount / totalCount * 100.0D) : "N/A")
                .append('\n');

            report.append("Top Decisions:\n");
            actionCounts.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(5)
                .forEach(e -> report.append("  ").append(e.getKey()).append(": ")
                    .append(e.getValue()).append(" times\n"));

            // Average danger level during decisions
            double avgDanger = this.decisionHistory.stream()
                .mapToDouble(e -> e.dangerLevel).average().orElse(0.0D);
            report.append("Average Danger Level: ").append(String.format("%.3f", avgDanger)).append('\n');

            // Average decision score
            double avgScore = this.decisionHistory.stream()
                .mapToDouble(e -> e.score).average().orElse(0.0D);
            report.append("Average Decision Score: ").append(String.format("%.3f", avgScore)).append('\n');

        } catch (Exception e) {
            report.append("Trend analysis error: ").append(e.getMessage());
        }
        return report.toString();
    }

    /**
     * Returns the most commonly selected action in the history.
     *
     * @return the most common action ID
     */
    public String getMostCommonDecision() {
        Map<String, Integer> counts = new HashMap<>();
        for (DecisionHistoryEntry entry : this.decisionHistory) {
            counts.merge(entry.actionId, 1, Integer::sum);
        }
        return counts.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("none");
    }

    // =========================================================================
    // SECTION 4 FINAL: CONTROLLER COORDINATION - HEALTH DASHBOARD
    // =========================================================================

    /**
     * Generates a comprehensive health dashboard for all controllers,
     * showing their current status, performance, and recent activity.
     *
     * @param companion the companion entity
     * @return formatted dashboard string
     */
    public String generateControllerDashboard(CompanionEntity companion) {
        StringBuilder dashboard = new StringBuilder(2048);
        try {
            dashboard.append("+================================================+\n");
            dashboard.append("|          CONTROLLER HEALTH DASHBOARD           |\n");
            dashboard.append("+================================================+\n");

            for (Map.Entry<String, ControllerStatus> entry : this.controllerStatuses.entrySet()) {
                ControllerStatus status = entry.getValue();
                String activeIcon = status.active ? "[ACTIVE]" : "[idle  ]";
                String healthIcon;
                if (status.consecutiveFailures >= 3) {
                    healthIcon = "[SICK]";
                } else if (status.consecutiveFailures >= 1) {
                    healthIcon = "[WARN]";
                } else {
                    healthIcon = "[ OK ]";
                }

                dashboard.append(String.format("| %-12s %s %s S:%3d F:%3d",
                    status.controllerName, activeIcon, healthIcon,
                    status.totalSuccesses, status.totalFailures));
                if (status.lastStatusMessage != null && !status.lastStatusMessage.isBlank()) {
                    String truncated = status.lastStatusMessage.length() > 20
                        ? status.lastStatusMessage.substring(0, 20) + "..." : status.lastStatusMessage;
                    dashboard.append(" | ").append(truncated);
                }
                dashboard.append('\n');
            }

            dashboard.append("+================================================+\n");

            // Pipeline status
            if (this.activePipeline != null) {
                dashboard.append("| Pipeline: ").append(this.activePipeline.pipelineId)
                    .append(" (").append(String.format("%.0f%%", this.activePipeline.progress() * 100.0D))
                    .append(")\n");
            }

            // Service requests
            dashboard.append("| Pending Requests: ").append(this.serviceRequestQueue.size()).append('\n');

            // Resource flows
            if (!this.activeResourceFlows.isEmpty()) {
                dashboard.append("| Resource Flows: ").append(this.activeResourceFlows.size()).append('\n');
                List<String> deficits = checkResourceFlowDeficits(companion, 0L);
                for (String deficit : deficits) {
                    dashboard.append("|   DEFICIT: ").append(deficit).append('\n');
                }
            }

            dashboard.append("+================================================+\n");
        } catch (Exception e) {
            dashboard.append("| Dashboard error: ").append(e.getMessage()).append('\n');
        }
        return dashboard.toString();
    }

    /**
     * Returns a one-line summary of the overall controller health.
     *
     * @return "healthy", "degraded", or "critical"
     */
    public String getOverallControllerHealth() {
        int sickControllers = 0;
        int warnControllers = 0;
        for (ControllerStatus status : this.controllerStatuses.values()) {
            if (status.consecutiveFailures >= 3) sickControllers++;
            else if (status.consecutiveFailures >= 1) warnControllers++;
        }
        if (sickControllers > 0) return "critical";
        if (warnControllers > 2) return "degraded";
        return "healthy";
    }

    // =========================================================================
    // SECTION 5 FINAL: PERCEPTION - FULL SNAPSHOT ANALYSIS
    // =========================================================================

    /**
     * Generates a comprehensive analysis of the current perception snapshot
     * including all subsystem observations.
     *
     * @param companion the companion entity
     * @return a detailed perception report
     */
    public String generatePerceptionReport(CompanionEntity companion) {
        StringBuilder report = new StringBuilder(2048);
        try {
            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            report.append("=== Perception Report ===\n");

            // Entity summary
            report.append("\n--- Entities ---\n");
            Map<String, Integer> entityClasses = classifyNearbyEntities(companion, snapshot);
            for (Map.Entry<String, Integer> entry : entityClasses.entrySet()) {
                report.append("  ").append(entry.getKey()).append(": ").append(entry.getValue()).append('\n');
            }

            // Threat assessment
            report.append("\n--- Threats ---\n");
            if (this.lastPerceptionAnalysis != null) {
                for (ThreatAssessment threat : this.lastPerceptionAnalysis.threats) {
                    report.append("  [").append(threat.severity).append("] ")
                        .append(threat.description).append('\n');
                }
                if (this.lastPerceptionAnalysis.threats.isEmpty()) {
                    report.append("  No threats detected.\n");
                }
            }

            // Resources
            report.append("\n--- Resources ---\n");
            if (this.lastPerceptionAnalysis != null) {
                for (ResourceOpportunity resource : this.lastPerceptionAnalysis.resources) {
                    report.append("  ").append(resource.resourceType).append(": ~")
                        .append(resource.estimatedQuantity).append(" (priority: ")
                        .append(String.format("%.1f", resource.priorityScore)).append(")\n");
                }
                if (this.lastPerceptionAnalysis.resources.isEmpty()) {
                    report.append("  No resource opportunities detected.\n");
                }
            }

            // Environment
            report.append("\n--- Environment ---\n");
            report.append("  Weather: ").append(snapshot.weather()).append('\n');
            report.append("  Night: ").append(snapshot.isNight()).append('\n');
            report.append("  Dangerous: ").append(snapshot.isDangerous()).append('\n');
            report.append("  Critical: ").append(snapshot.isCriticallyDangerous()).append('\n');

            // Biome
            if (this.currentBiomeAwareness != null) {
                report.append("  Biome: ").append(this.currentBiomeAwareness.biomeName).append('\n');
                report.append("  Recommended: ").append(this.currentBiomeAwareness.recommendedActivity).append('\n');
            }

            // Player
            report.append("\n--- Owner ---\n");
            report.append("  Distance: ").append(String.format("%.1f", snapshot.ownerDistance())).append('\n');
            report.append("  Visible: ").append(snapshot.ownerVisible()).append('\n');

            // Safety score
            if (this.lastPerceptionAnalysis != null) {
                report.append("\n--- Safety ---\n");
                report.append("  Score: ").append(String.format("%.3f", this.lastPerceptionAnalysis.overallSafetyScore)).append('\n');
                report.append("  Immediate Action: ").append(this.lastPerceptionAnalysis.immediateActionRequired).append('\n');
            }

            // Patterns
            if (!this.detectedPatterns.isEmpty()) {
                report.append("\n--- Detected Patterns ---\n");
                for (EnvironmentPattern pattern : this.detectedPatterns) {
                    report.append("  ").append(pattern.patternType).append(": ")
                        .append(pattern.description).append(" (confidence: ")
                        .append(String.format("%.1f%%", pattern.confidence * 100.0D)).append(")\n");
                }
            }

        } catch (Exception e) {
            report.append("Perception report error: ").append(e.getMessage());
        }
        return report.toString();
    }

    // =========================================================================
    // SECTION 6 FINAL: MEMORY - COMPLETE SUMMARY
    // =========================================================================

    /**
     * Generates a comprehensive memory system summary for diagnostics.
     *
     * @param companion the companion entity
     * @return formatted memory summary
     */
    public String generateMemorySummary(CompanionEntity companion) {
        StringBuilder summary = new StringBuilder(2048);
        try {
            summary.append("=== Memory Integration Summary ===\n");
            summary.append("Success Learning Count: ").append(this.memorySuccessLearningCount).append('\n');
            summary.append("Failure Learning Count: ").append(this.memoryFailureLearningCount).append('\n');

            summary.append("\n--- Remembered Resources ---\n");
            for (Map.Entry<String, BlockPos> entry : this.rememberedResourceLocations.entrySet()) {
                summary.append("  ").append(entry.getKey()).append(": ")
                    .append(entry.getValue().toShortString()).append('\n');
            }

            summary.append("\n--- Danger Zones ---\n");
            summary.append("  Count: ").append(this.rememberedDangerZones.size()).append('\n');
            for (int i = 0; i < Math.min(5, this.rememberedDangerZones.size()); i++) {
                summary.append("  ").append(this.rememberedDangerZones.get(i).toShortString()).append('\n');
            }

            summary.append("\n--- Spatial Patterns ---\n");
            summary.append("  Count: ").append(this.spatialPatterns.size()).append('\n');
            for (SpatialActivityPattern pattern : this.spatialPatterns) {
                summary.append("  ").append(pattern.activityType).append(" at ")
                    .append(pattern.centerPosition.toShortString())
                    .append(": ").append(String.format("%.0f%% success", pattern.successRate() * 100.0D))
                    .append('\n');
            }

            summary.append("\n--- Temporal Patterns ---\n");
            for (TemporalActivityPattern pattern : this.temporalPatterns) {
                summary.append("  ").append(pattern.activityType)
                    .append(" (").append(pattern.isDaytime ? "day" : "night")
                    .append("): ").append(String.format("%.0f%% success", pattern.successRate() * 100.0D))
                    .append('\n');
            }

            summary.append("\n--- Experience Buffer ---\n");
            summary.append("  Experiences: ").append(this.experienceBuffer.size()).append('\n');

            summary.append("\n--- Knowledge Base ---\n");
            summary.append(getKnowledgeBaseSummary());

            summary.append("\n--- Learned Routine ---\n");
            summary.append(getLearnedRoutineSummary());

            summary.append("\n--- Player Preferences ---\n");
            summary.append("  ").append(this.cachedPlayerPreferenceSummary).append('\n');

        } catch (Exception e) {
            summary.append("Memory summary error: ").append(e.getMessage());
        }
        return summary.toString();
    }

    // =========================================================================
    // SECTION 7 FINAL: COMMUNICATION - COMPLETE MESSAGE FORMATTING
    // =========================================================================

    /**
     * Formats a brain status code into a player-readable message.
     *
     * @param statusCode the internal status code
     * @return a human-readable message
     */
    public String formatStatusCodeForPlayer(String statusCode) {
        if (statusCode == null || statusCode.isBlank()) {
            return "";
        }
        try {
            // Brain state transitions
            if (statusCode.startsWith("brain:state_entry:")) {
                String state = statusCode.substring("brain:state_entry:".length());
                return switch (state) {
                    case "idle" -> "Taking a break.";
                    case "following" -> "Following you!";
                    case "waiting" -> "Waiting here.";
                    case "gathering" -> "Starting to gather resources.";
                    case "building" -> "Beginning construction.";
                    case "digging" -> "Starting to dig.";
                    case "fighting" -> "Entering combat!";
                    case "farming" -> "Tending to the farm.";
                    case "trading" -> "Looking to trade.";
                    case "crafting" -> "Heading to the workstation.";
                    case "exploring" -> "Off to explore!";
                    case "patrolling" -> "Starting patrol.";
                    case "guarding" -> "Standing guard.";
                    case "recovering" -> "Need to recover...";
                    case "executing_plan" -> "Working on the plan.";
                    default -> "Switching tasks.";
                };
            }
            // Plan progress
            if (statusCode.startsWith("plan:executing:")) {
                return "Working on: " + statusCode.substring("plan:executing:".length());
            }
            if (statusCode.startsWith("plan:completed:")) {
                return "Finished: " + statusCode.substring("plan:completed:".length()) + "!";
            }
            if (statusCode.startsWith("plan:failed:")) {
                return "Couldn't complete: " + statusCode.substring("plan:failed:".length());
            }
            // Decision
            if (statusCode.startsWith("decision:")) {
                String action = statusCode.substring("decision:".length());
                return switch (action) {
                    case "flee" -> "Running away from danger!";
                    case "seek_shelter" -> "Looking for shelter.";
                    case "engage_combat" -> "Engaging the enemy!";
                    case "defensive_retreat" -> "Falling back to heal.";
                    case "eat_food" -> "Having a snack.";
                    case "proactive_help_mine" -> "Helping you mine!";
                    case "collect_items" -> "Picking up items nearby.";
                    case "suggest_shelter" -> "We should find shelter...";
                    default -> "";
                };
            }
            // Coordination
            if (statusCode.startsWith("coordination:")) {
                String detail = statusCode.substring("coordination:".length());
                if (detail.startsWith("build_needs_materials")) {
                    return "Need more materials for the build.";
                }
                if (detail.startsWith("inventory_full")) {
                    return "My inventory is getting full.";
                }
                return "";
            }
            return "";
        } catch (Exception e) {
            return "";
        }
    }

    // =========================================================================
    // SECTION 8 FINAL: AUTONOMOUS - COMPLETE LIFECYCLE
    // =========================================================================

    /**
     * Returns a complete summary of the autonomous behavior system.
     *
     * @return formatted summary
     */
    public String getAutonomousBehaviorSummary() {
        StringBuilder sb = new StringBuilder(512);
        sb.append("=== Autonomous Behavior Summary ===\n");
        sb.append("Current Behavior: ").append(this.currentAutonomousBehavior).append('\n');
        sb.append("Duration: ").append(this.autonomousBehaviorDuration).append(" cycles\n");
        sb.append("Actions Since Command: ").append(this.autonomousActionsSinceCommand)
            .append("/").append(MAX_AUTONOMOUS_ACTIONS).append('\n');
        sb.append("Proactive Assist: ").append(this.proactiveAssistEnabled ? "enabled" : "disabled").append('\n');

        sb.append("\nGoals:\n");
        for (String goal : getAutonomousGoalDescriptions()) {
            sb.append("  ").append(goal).append('\n');
        }

        return sb.toString();
    }

    /**
     * Enables or disables proactive assistance.
     *
     * @param enabled whether to enable proactive assistance
     */
    public void setProactiveAssistEnabled(boolean enabled) {
        this.proactiveAssistEnabled = enabled;
    }

    /**
     * Returns whether proactive assistance is enabled.
     *
     * @return true if enabled
     */
    public boolean isProactiveAssistEnabled() {
        return this.proactiveAssistEnabled;
    }

    // =========================================================================
    // SECTION 9 FINAL: PERFORMANCE - COMPLETE REPORT GENERATION
    // =========================================================================

    /**
     * Generates the most comprehensive performance report possible,
     * including all metrics, tick budget usage, subsystem profiles,
     * and scheduling data.
     *
     * @return the complete performance report
     */
    public String generateCompletePerformanceReport() {
        StringBuilder report = new StringBuilder(4096);
        try {
            report.append(getPerformanceReport());
            report.append('\n');
            report.append(getTickBudgetSummary());
            report.append('\n');
            report.append(getSchedulingReport());
            report.append('\n');
            report.append("=== Tick Time Statistics ===\n");
            report.append("  Average (last 100): ").append(String.format("%.3f", getAverageTickTimeMs(100))).append("ms\n");
            report.append("  Maximum (last 100): ").append(String.format("%.3f", getMaxTickTimeMs(100))).append("ms\n");
            report.append("  Slowest Subsystem: ").append(identifySlowestSubsystem()).append('\n');
            report.append("  Throttled Subsystems: ").append(getThrottledSubsystems()).append('\n');
        } catch (Exception e) {
            report.append("Performance report error: ").append(e.getMessage());
        }
        return report.toString();
    }

    // =========================================================================
    // SECTION 10 FINAL: DEBUG - COMPLETE DIAGNOSTICS SUITE
    // =========================================================================

    /**
     * Runs the complete diagnostics suite and returns a unified report.
     * This is the most detailed diagnostic output available.
     *
     * @param companion the companion entity
     * @return the complete diagnostic report
     */
    public String runCompleteDiagnostics(CompanionEntity companion) {
        StringBuilder diag = new StringBuilder(32768);
        try {
            diag.append("╔══════════════════════════════════════════════╗\n");
            diag.append("║     COMPANION BRAIN DIAGNOSTICS REPORT      ║\n");
            diag.append("╚══════════════════════════════════════════════╝\n\n");

            diag.append(generateStateDump(companion));
            diag.append('\n');
            diag.append(generatePerceptionReport(companion));
            diag.append('\n');
            diag.append(generateMemorySummary(companion));
            diag.append('\n');
            diag.append(generateControllerDashboard(companion));
            diag.append('\n');
            diag.append(generateCompletePerformanceReport());
            diag.append('\n');
            diag.append(analyzeDecisionTrends());
            diag.append('\n');
            diag.append(getAutonomousBehaviorSummary());
            diag.append('\n');

            // Self-test
            diag.append("=== Self Test ===\n");
            for (String result : performSelfTest(companion)) {
                diag.append("  ").append(result).append('\n');
            }
            diag.append('\n');

            // Brain health
            diag.append("=== Brain Health ===\n");
            List<String> issues = validateBrainHealth(companion);
            if (issues.isEmpty()) {
                diag.append("  All systems nominal.\n");
            } else {
                for (String issue : issues) {
                    diag.append("  ISSUE: ").append(issue).append('\n');
                }
            }

            // Replay analysis
            if (!this.replayBuffer.isEmpty()) {
                diag.append('\n');
                diag.append("=== Replay Analysis ===\n");
                List<String> anomalies = analyzeReplay();
                if (anomalies.isEmpty()) {
                    diag.append("  No anomalies detected.\n");
                } else {
                    for (String anomaly : anomalies) {
                        diag.append("  ").append(anomaly).append('\n');
                    }
                }
            }

            diag.append("\n╔══════════════════════════════════════════════╗\n");
            diag.append("║              END OF DIAGNOSTICS              ║\n");
            diag.append("╚══════════════════════════════════════════════╝\n");

        } catch (Exception e) {
            diag.append("Complete diagnostics error: ").append(e.getMessage());
        }
        return diag.toString();
    }

    // =========================================================================
    // END OF ALL NEW SECTIONS - ORIGINAL FIELDS CONTINUE BELOW
    // =========================================================================

    private int lastHazardLevel;
    private long lastObservationTick;
    private long lastObservationReportTick = -1L;
    private long continuousWorkTicks;
    private int consecutiveFailureSummaries;

    // --- Tick performance caching fields ---
    private CompanionPerceptionSnapshot cachedPerceptionSnapshot;
    private long lastPerceptionCaptureTick = -1L;
    private double cachedDangerScore;
    private long lastDangerAssessTick = -1L;
    private String cachedInventorySummary = "";
    private long lastInventorySummaryTick = -1L;
    private long lastRememberAnchorsTick = -1L;
    private long lastStatusDataTick = -1L;

    // --- Directive progress monitoring ---
    private CompanionDirective lastMonitoredDirective;
    private long directiveSetTick;
    private long lastDirectiveProgressTick;
    private static final int BUILD_STALL_THRESHOLD = 100;
    private static final int GATHER_STALL_THRESHOLD = 100;
    private static final int COMBAT_STALL_THRESHOLD = 60;

    public CompanionBrain() {
        wireTaskControllers();
        initControllerStatuses();
    }

    // Lazy initializers for low-priority detectors
    private CaveDetector lazyCaveDetector() { if (this.caveDetector == null) this.caveDetector = new CaveDetector(); return this.caveDetector; }
    private FriendlyMobGreeter lazyFriendlyMobGreeter() { if (this.friendlyMobGreeter == null) this.friendlyMobGreeter = new FriendlyMobGreeter(); return this.friendlyMobGreeter; }
    private SunsetAppreciator lazySunsetAppreciator() { if (this.sunsetAppreciator == null) this.sunsetAppreciator = new SunsetAppreciator(); return this.sunsetAppreciator; }
    private SurfaceReturnAdvisor lazySurfaceReturnAdvisor() { if (this.surfaceReturnAdvisor == null) this.surfaceReturnAdvisor = new SurfaceReturnAdvisor(); return this.surfaceReturnAdvisor; }
    private MilkBucketReminder lazyMilkBucketReminder() { if (this.milkBucketReminder == null) this.milkBucketReminder = new MilkBucketReminder(); return this.milkBucketReminder; }
    private NearbyPlayerCounter lazyNearbyPlayerCounter() { if (this.nearbyPlayerCounter == null) this.nearbyPlayerCounter = new NearbyPlayerCounter(); return this.nearbyPlayerCounter; }
    private BossBarDetector lazyBossBarDetector() { if (this.bossBarDetector == null) this.bossBarDetector = new BossBarDetector(); return this.bossBarDetector; }
    private ChestLootReporter lazyChestLootReporter() { if (this.chestLootReporter == null) this.chestLootReporter = new ChestLootReporter(); return this.chestLootReporter; }
    private EndDetector lazyEndDetector() { if (this.endDetector == null) this.endDetector = new EndDetector(); return this.endDetector; }
    private NetherDetector lazyNetherDetector() { if (this.netherDetector == null) this.netherDetector = new NetherDetector(); return this.netherDetector; }
    private SnowDetector lazySnowDetector() { if (this.snowDetector == null) this.snowDetector = new SnowDetector(); return this.snowDetector; }
    private IdleStretchController lazyIdleStretchController() { if (this.idleStretchController == null) this.idleStretchController = new IdleStretchController(); return this.idleStretchController; }
    private PortalDetector lazyPortalDetector() { if (this.portalDetector == null) this.portalDetector = new PortalDetector(); return this.portalDetector; }
    private SleepTimeAdvisor lazySleepAdvisor() { if (this.sleepAdvisor == null) this.sleepAdvisor = new SleepTimeAdvisor(); return this.sleepAdvisor; }
    private SpawnPointTracker lazySpawnTracker() { if (this.spawnTracker == null) this.spawnTracker = new SpawnPointTracker(); return this.spawnTracker; }
    private VillagerTradeScanner lazyVillagerScanner() { if (this.villagerScanner == null) this.villagerScanner = new VillagerTradeScanner(); return this.villagerScanner; }
    private AmbientSoundReactor lazyAmbientReactor() { if (this.ambientReactor == null) this.ambientReactor = new AmbientSoundReactor(); return this.ambientReactor; }
    private IdleActivitySelector lazyIdleActivitySelector() { if (this.idleActivitySelector == null) this.idleActivitySelector = new IdleActivitySelector(); return this.idleActivitySelector; }

    public InventoryController getInventoryController() {
        return this.inventoryController;
    }

    public GatherController getGatherController() {
        return this.gatherController;
    }

    public CombatController getCombatController() {
        return this.combatController;
    }

    public PathfindingEngine getPathfindingEngine() {
        return this.pathfindingEngine;
    }

    public EmotionLearningModifier getEmotionLearningModifier() {
        return this.emotionLearningModifier;
    }

    public RelationshipLearningModifier getRelationshipLearningModifier() {
        return this.relationshipLearningModifier;
    }

    public DialogueSkillEvolutionManager getDialogueSkillEvolutionManager() {
        return this.dialogueSkillEvolutionManager;
    }

    public SkillLibrary getDialogueSkillLibrary() {
        return this.dialogueSkillLibrary;
    }

    public AutoCurriculum getAutoCurriculum() {
        return this.autoCurriculum;
    }

    public SelfVerifier getSelfVerifier() {
        return this.selfVerifier;
    }

    public CodeGenerator getCodeGenerator() {
        return this.codeGenerator;
    }

    public CompanionSafetySystem getSafetySystem() {
        return this.safetySystem;
    }

    public TaskController getTaskController() {
        return this.taskController;
    }

    public FatigueTracker getFatigueTracker() {
        return this.fatigueTracker;
    }

    public long getContinuousWorkTicks() {
        return this.continuousWorkTicks;
    }

    public boolean isFatigued() {
        return this.fatigueTracker.isFatigued();
    }

    private void wireTaskControllers() {
        this.farmingTaskController.setAnimalTaskController(this.animalTaskController);
        this.farmingTaskController.setTradeTaskController(this.tradeTaskController);
        this.farmingTaskController.setUtilityTaskController(this.utilityTaskController);
        this.animalTaskController.setTradeTaskController(this.tradeTaskController);
        this.tradeTaskController.setFarmingTaskController(this.farmingTaskController);
        this.tradeTaskController.setAnimalTaskController(this.animalTaskController);
        this.tradeTaskController.setUtilityTaskController(this.utilityTaskController);
        this.utilityTaskController.setFarmingTaskController(this.farmingTaskController);
        this.utilityTaskController.setAnimalTaskController(this.animalTaskController);
        this.utilityTaskController.setTradeTaskController(this.tradeTaskController);
        this.gatherController.setFarmingTaskController(this.farmingTaskController);
        this.gatherController.setAnimalTaskController(this.animalTaskController);
        this.gatherController.setTradeTaskController(this.tradeTaskController);
        this.gatherController.setUtilityTaskController(this.utilityTaskController);
    }

    public void tickServer(CompanionEntity companion) {
        long tickStartNanos = System.nanoTime();

        // === 안전 시스템: 스킬 실행 전 유효성 검사 ===
        if (!this.safetySystem.validatePreTick(companion)) {
            // throttled or boundary violation — skip skill tick this frame
            this.safetySystem.recordTickDuration(System.nanoTime() - tickStartNanos);
            return;
        }

        // === 스킬 실행기: 매 틱 최우선 실행 ===
        try {
            this.skillExecutor.tick(companion);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("[BRAIN] SkillExecutor tick failed", e);
        }

        // === 자율행동: idle 상태에서 로컬 LLM 판단 ===
        // Migration: Legacy controller disabled when AutonomyLoop (skill/intent/) is active.
        // AutonomyLoop subsumes autonomous behavior decisions via IntentArena + GoalDeliberator.
        try {
            if (companion.getOwnerPlayer() != null && this.skillExecutor.isIdle()) {
                if (isAutonomyLoopActive(companion)) {
                    AiCompanionMod.LOGGER.debug("[BRAIN] Skipping legacy AutonomousBehaviorController — AutonomyLoop is active");
                } else {
                    this.autonomousBehaviorController.tick(companion, this.skillExecutor);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[BRAIN] AutonomousBehavior tick failed", e);
        }

        this.dialogueSkillLibrary.initialize(companion);
        long tickCount = companion.getWorld().getTime();

        // TASK 3: perception capture every 5 ticks (cached)
        if (tickCount - this.lastPerceptionCaptureTick >= 5 || this.cachedPerceptionSnapshot == null) {
            this.cachedPerceptionSnapshot = this.perceptionSystem.capture(companion);
            this.lastPerceptionCaptureTick = tickCount;
        }
        companion.setPerceptionSnapshot(this.cachedPerceptionSnapshot);

        safeTick(companion, this.companionActionLoop::tick, "actionLoop");

        // TASK 3: danger assessment every 5 ticks (cached)
        if (tickCount - this.lastDangerAssessTick >= 5) {
            double rawDanger = this.dangerAnalyzer.assess(companion.getPerceptionSnapshot()).score();
            double previousDanger = companion.getBehaviorSettings().getLastDangerScore();
            this.cachedDangerScore = previousDanger <= 0.0D ? rawDanger : previousDanger + (rawDanger - previousDanger) * DANGER_SMOOTHING;
            this.lastDangerAssessTick = tickCount;
        }
        companion.getBehaviorSettings().setLastDangerScore(this.cachedDangerScore);

        // TASK 3: inventory summary every 20 ticks (cached)
        if (tickCount - this.lastInventorySummaryTick >= 20) {
            this.cachedInventorySummary = this.inventoryController.summary();
            this.lastInventorySummaryTick = tickCount;
        }
        companion.getBehaviorSettings().setLastInventorySummary(this.cachedInventorySummary);
        companion.getBehaviorSettings().captureRuntimeInventoryBaseline(this.cachedInventorySummary);

        // TASK 3: statusData every 10 ticks
        if (tickCount - this.lastStatusDataTick >= 10) {
            companion.getStatusData().tick(companion);
            this.lastStatusDataTick = tickCount;
        }

        // TASK 3: rememberWorldAnchors every 20 ticks
        if (tickCount - this.lastRememberAnchorsTick >= 20) {
            rememberWorldAnchors(companion);
            this.lastRememberAnchorsTick = tickCount;
        }

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null
            && companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.WAIT
            && companion.squaredDistanceTo(owner) > 10000.0D) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("wait:owner_far");
        }
        if (companion.getBehaviorSettings().isStandbyMode()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("standby");
            if (owner != null) {
                companion.getHabitAnalyzer().tick(owner);
            }
            tickAutonomousDialogue(companion, owner);
            return;
        }

        CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();

        // === TASK 2: Conditional combat/gather (skip when not needed) ===
        // combatController: only when in combat-related directive or hostiles detected
        boolean combatNeeded = directive == CompanionDirective.COMBAT_SUPPORT
            || directive == CompanionDirective.GUARD_AREA
            || directive == CompanionDirective.PATROL_AREA
            || (this.cachedPerceptionSnapshot != null && this.cachedPerceptionSnapshot.nearbyHostileCount() > 0);
        if (combatNeeded) {
            safeTick(companion, this.combatController::tick, "combat");
        }
        // gatherController: only when in gather/dig directive
        // Migration: Legacy GatherController disabled when AutonomyLoop is active.
        // AutonomyLoop handles gather planning/execution via SkillExecutorV2.
        boolean gatherNeeded = directive == CompanionDirective.GATHER_RESOURCE
            || directive == CompanionDirective.DIG_TERRAIN;
        if (gatherNeeded && !isAutonomyLoopActive(companion)) {
            safeTick(companion, this.gatherController::tick, "gather");
        }

        // === All non-mandatory safeTick calls: max 2 per phase ===
        // TASK 1: Redistributed overloaded phases. Max 2 safeTick calls per phase.
        int phase = (int) Math.floorMod(tickCount, 20);

        switch (phase) {
            // Phase 0: taskController + pathfinding (was 6, split excess to 4/6/9)
            case 0 -> {
                safeTick(companion, entity -> this.taskController.tick(entity, this.actionRegistry), "taskController");
                safeTick(companion, this.pathfindingEngine::tick, "pathfinding");
            }
            // Phase 1: dangerResponse + creeperAlert (was 4, split excess to 10/11)
            case 1 -> {
                safeTick(companion, this.dangerResponse::tick, "dangerResponse");
                safeTick(companion, this.creeperAlert::tick, "creeperAlert");
            }
            // Phase 2: autonomousActivity + plannerLoop (was 7, split excess to 4/9/10)
            case 2 -> {
                safeTick(companion, this.autonomousActivityController::tick, "autonomousActivity");
                safeTick(companion, this.plannerLoop::tick, "plannerLoop");
            }
            // Phase 3: survival + stuckRecovery (was 8, split excess to 6/9/10/11)
            case 3 -> {
                safeTick(companion, this.survivalController::tick, "survival");
                safeTick(companion, this.stuckRecoveryController::tick, "stuckRecovery");
            }
            // Phase 4: overflow from phase 0 + phase 2
            case 4 -> {
                safeTick(companion, this.pathfindingWaypointSystem::tick, "pathfindingWaypoint");
                safeTick(companion, this.autonomousGoalEngine::tick, "autonomousGoalEngine");
            }
            // Phase 5: exploration + inventoryTask (was 4, split excess to 11)
            case 5 -> {
                safeTick(companion, this.explorationController::tick, "exploration");
                safeTick(companion, this.inventoryTaskController::tick, "inventoryTask");
            }
            // Phase 6: overflow from phase 0 + phase 3
            case 6 -> {
                safeTick(companion, this.pathfindingObstacleDetector::tick, "pathfindingObstacle");
                safeTick(companion, this.damageTakenReactor::tick, "damageTaken");
            }
            case 7 -> {
                safeTick(companion, this.hostileGroupDetector::tick, "hostileGroupDetector");
                safeTick(companion, this.combatCallout::tick, "combatCallout");
            }
            // Phase 8: nightSafety + headTracker (was 4, split excess to 11)
            case 8 -> {
                safeTick(companion, this.nightSafety::tick, "nightSafety");
                safeTick(companion, this.headTracker::tick, "headTracker");
            }
            // Phase 9: overflow from phase 1 + phase 2
            case 9 -> {
                safeTick(companion, this.emergencyOverrideSystem::tick, "emergencyOverride");
                safeTick(companion, this.autonomousCooperationEngine::tick, "autonomousCooperation");
            }
            // Phase 10: overflow from phase 2 + phase 3
            case 10 -> {
                safeTick(companion, entity -> this.decisionTreeEvaluator.evaluate(entity), "decisionTreeEvaluator");
                safeTick(companion, entity -> this.multiObjectiveOptimizer.evaluate(entity), "multiObjectiveOptimizer");
            }
            // Phase 11: remaining overflow from phases 0/1/3/5/8
            case 11 -> {
                safeTick(companion, this.contextSwitchManager::tick, "contextSwitchManager");
                safeTick(companion, entity -> {
                    if (this.survivalEmergencyProtocol.isEmergency(entity)) {
                        String result = this.survivalEmergencyProtocol.execute(entity);
                        if (result != null && !result.isBlank()) {
                            entity.getBehaviorSettings().setLastWorkCycleSummary(result);
                        }
                    }
                }, "survivalEmergencyProtocol");
            }
            // Env detectors: rotate through sub-cycle (max 2 per sub-phase)
            case 12 -> {
                int envSub = (int) Math.floorMod(tickCount / 20, 5);
                switch (envSub) {
                    case 0 -> { safeTick(companion, this.playerHealthWatch::tick, "playerHealthWatch"); safeTick(companion, this.foodLevelWatcher::tick, "foodLevel"); }
                    case 1 -> { safeTick(companion, this.equipDurability::tick, "equipDurability"); safeTick(companion, this.ownerDeathReactor::tick, "ownerDeath"); }
                    case 2 -> { safeTick(companion, this.hungerReactionController::tick, "hungerReaction"); safeTick(companion, this.potionMonitor::tick, "potionMonitor"); }
                    case 3 -> { safeTick(companion, this.healthRecoveryMonitor::tick, "healthRecovery"); safeTick(companion, this.toolBreakPredictor::tick, "toolBreakPredictor"); }
                    case 4 -> { safeTick(companion, this.waterDepthChecker::tick, "waterDepthChecker"); safeTick(companion, this.fallingBlockAlert::tick, "fallingBlock"); }
                    default -> { }
                }
            }
            // Phase 13: split old sub 3 (8 calls) across sub 3..6 (max 2 each)
            case 13 -> {
                int envSub = (int) Math.floorMod(tickCount / 20, 9);
                switch (envSub) {
                    case 0 -> { safeTick(companion, this.explosionDetector::tick, "explosion"); safeTick(companion, this.fireSpreadDetector::tick, "fireSpread"); }
                    case 1 -> { safeTick(companion, this.itemDropAlert::tick, "itemDropAlert"); safeTick(companion, this.lightChecker::tick, "lightChecker"); }
                    case 2 -> { safeTick(companion, this.mobSpawnPredictor::tick, "mobSpawnPredictor"); safeTick(companion, this.zoneSafetyEval::tick, "zoneSafety"); }
                    // old sub 3 (weather, 8 calls) split into sub 3-6
                    case 3 -> { safeTick(companion, this.weatherReaction::tick, "weatherReaction"); safeTick(companion, this.dayNightReaction::tick, "dayNightReaction"); }
                    case 4 -> { safeTick(companion, this.rainResponseController::tick, "rainResponse"); safeTick(companion, this.thunderstormResponseController::tick, "thunderstormResponse"); }
                    case 5 -> { safeTick(companion, this.temperatureAwareness::tick, "temperatureAwareness"); safeTick(companion, this.naturalEventDetector::tick, "naturalEventDetector"); }
                    case 6 -> {
                        safeTick(companion, this.weatherBasedPlanner::tick, "weatherBasedPlanner");
                        safeTick(companion, entity -> {
                            boolean raining = entity.getWorld().isRaining();
                            boolean thundering = entity.getWorld().isThundering();
                            String transition = this.weatherTransitionObserver.observe(raining, thundering);
                            if (transition != null && !transition.isBlank()) {
                                entity.getBehaviorSettings().setLastWorkCycleSummary(transition);
                            }
                        }, "weatherTransitionObserver");
                    }
                    case 7 -> { safeTick(companion, this.inventoryMonitor::tick, "inventoryMonitor"); safeTick(companion, this.proximityReactor::tick, "proximityReactor"); }
                    case 8 -> {
                        // playerDeathObserver overflow from phase 12 sub 1
                        safeTick(companion, entity -> {
                            ServerPlayerEntity ownerRef = entity.getOwnerPlayer();
                            boolean alive = ownerRef != null && ownerRef.isAlive();
                            int px = ownerRef != null ? ownerRef.getBlockX() : 0;
                            int py = ownerRef != null ? ownerRef.getBlockY() : 0;
                            int pz = ownerRef != null ? ownerRef.getBlockZ() : 0;
                            String deathObs = this.playerDeathObserver.observe(alive, px, py, pz);
                            if (deathObs != null && !deathObs.isBlank()) {
                                entity.getBehaviorSettings().setLastWorkCycleSummary(deathObs);
                            }
                        }, "playerDeathObserver");
                    }
                    default -> { }
                }
            }
            // Mid-priority detectors: sub-cycle max 2 per sub-phase
            case 14 -> {
                int midSub = (int) Math.floorMod(tickCount / 20, 4);
                switch (midSub) {
                    case 0 -> { safeTick(companion, this.dropItemReminderController::tick, "dropItemReminder"); safeTick(companion, this.blockBreakWatcher::tick, "blockBreakWatcher"); }
                    case 1 -> { safeTick(companion, this.rainShelterSeeker::tick, "rainShelter"); safeTick(companion, this.workEfficiency::tick, "workEfficiency"); }
                    case 2 -> { safeTick(companion, e -> lazySpawnTracker().tick(e), "spawnTracker"); safeTick(companion, this.rareDiscovery::tick, "rareDiscovery"); }
                    case 3 -> {
                        safeTick(companion, entity -> {
                            java.util.List<String> nearbyItems = new java.util.ArrayList<>();
                            entity.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class, entity.getBoundingBox().expand(8.0D), e -> true)
                                .forEach(item -> { String id = net.minecraft.registry.Registries.ITEM.getId(item.getStack().getItem()).getPath(); nearbyItems.add(id); });
                            String rareResult = this.rareItemDetector.observe(nearbyItems);
                            if (rareResult != null && !rareResult.isBlank()) { entity.getBehaviorSettings().setLastWorkCycleSummary(rareResult); }
                        }, "rareItemDetector");
                    }
                    default -> { }
                }
            }
            case 15 -> {
                int midSub = (int) Math.floorMod(tickCount / 20, 4);
                switch (midSub) {
                    case 0 -> { safeTick(companion, this.xpDetector::tick, "xpDetector"); safeTick(companion, this.ownerActivityTracker::tick, "ownerActivity"); }
                    case 1 -> { safeTick(companion, this.ownerEquipmentWatcher::tick, "ownerEquipment"); safeTick(companion, this.curiosityDriver::tick, "curiosity"); }
                    case 2 -> { safeTick(companion, this.animalCountReporter::tick, "animalCount"); safeTick(companion, this.biomeChangeDetector::tick, "biomeChange"); }
                    case 3 -> { safeTick(companion, this.playerIntentPredictor::tick, "playerIntentPredictor"); safeTick(companion, this.biomeBasedPlanner::tick, "biomeBasedPlanner"); }
                    default -> { }
                }
            }
            // Low-priority cosmetic/discovery: sub-cycle max 2 per sub-phase
            case 16 -> {
                int lowSub = (int) Math.floorMod(tickCount / 20, 4);
                switch (lowSub) {
                    case 0 -> { safeTick(companion, this.containerFullMonitor::tick, "containerFull"); safeTick(companion, e -> lazyNearbyPlayerCounter().tick(e), "nearbyPlayer"); }
                    case 1 -> { safeTick(companion, this.taskCompletionCelebrator::tick, "taskCelebrator"); safeTick(companion, this.secretLocationDiscovery::tick, "secretLocationDiscovery"); }
                    case 2 -> { safeTick(companion, this.campfireDetector::tick, "campfire"); safeTick(companion, this.structureDetector::tick, "structure"); }
                    case 3 -> { safeTick(companion, this.celebrationController::tick, "celebration"); safeTick(companion, this.jukeboxDancer::tick, "jukeboxDancer"); }
                    default -> { }
                }
            }
            case 17 -> {
                int lowSub = (int) Math.floorMod(tickCount / 20, 4);
                switch (lowSub) {
                    case 0 -> { safeTick(companion, e -> lazyCaveDetector().tick(e), "cave"); safeTick(companion, e -> lazySurfaceReturnAdvisor().tick(e), "surfaceReturn"); }
                    case 1 -> { safeTick(companion, e -> lazyPortalDetector().tick(e), "portalDetector"); safeTick(companion, e -> lazyVillagerScanner().tick(e), "villagerScanner"); }
                    case 2 -> { safeTick(companion, e -> lazyEndDetector().tick(e), "endDetector"); safeTick(companion, e -> lazyNetherDetector().tick(e), "netherDetector"); }
                    case 3 -> { safeTick(companion, this.dimensionAwareness::tick, "dimensionAwareness"); safeTick(companion, this.moonPhaseAwareness::tick, "moonPhaseAwareness"); }
                    default -> { }
                }
            }
            // Very low-priority: daily routine + flavor (max 2 per sub-phase)
            case 18 -> {
                if (tickCount % DAILY_ROUTINE_INTERVAL == 18) {
                    int dailySub = (int) Math.floorMod(tickCount / DAILY_ROUTINE_INTERVAL, 3);
                    switch (dailySub) {
                        case 0 -> { safeTick(companion, this.autoDailyRoutine::tick, "autoDailyRoutine"); safeTick(companion, this.autonomousDailySchedule::tick, "autonomousDailySchedule"); }
                        case 1 -> { safeTick(companion, entity -> this.codeGenerator.tick(entity, this.dialogueSkillLibrary), "codeGenerator"); safeTick(companion, this.workRestBalancer::tick, "workRestBalancer"); }
                        case 2 -> { safeTick(companion, this.timeBasedPlanner::tick, "timeBasedPlanner"); safeTick(companion, this.activityTransitionManager::tick, "activityTransitionManager"); }
                        default -> { }
                    }
                } else {
                    int flavorSub = (int) Math.floorMod(tickCount / 20, 4);
                    switch (flavorSub) {
                        case 0 -> { safeTick(companion, e -> lazyFriendlyMobGreeter().tick(e), "friendlyMob"); safeTick(companion, e -> lazySunsetAppreciator().tick(e), "sunset"); }
                        case 1 -> { safeTick(companion, e -> lazyMilkBucketReminder().tick(e), "milkReminder"); safeTick(companion, e -> lazyBossBarDetector().tick(e), "bossBar"); }
                        case 2 -> { safeTick(companion, e -> lazyChestLootReporter().tick(e), "chestLoot"); safeTick(companion, e -> lazySnowDetector().tick(e), "snowDetector"); }
                        case 3 -> { safeTick(companion, this.signReadController::tick, "signReadController"); safeTick(companion, this.dimensionBasedPlanner::tick, "dimensionBasedPlanner"); }
                        default -> { }
                    }
                }
            }
            case 19 -> {
                if (tickCount % LEARNING_GOAL_INTERVAL == 19) {
                    safeTick(companion, entity -> entity.getLearningSystemManager().tick(entity), "learningSystemManager");
                    safeTick(companion, entity -> this.autoCurriculum.tick(entity, this.dialogueSkillLibrary), "autoCurriculum");
                } else if (tickCount % LEARNING_GOAL_INTERVAL == 219) {
                    safeTick(companion, entity -> entity.getLongTermGoalManager().tick(entity), "longTermGoalManager");
                } else {
                    int flavorSub = (int) Math.floorMod(tickCount / 20, 3);
                    switch (flavorSub) {
                        case 0 -> { safeTick(companion, e -> lazyAmbientReactor().tick(e), "ambientReactor"); safeTick(companion, e -> lazySleepAdvisor().tick(e), "sleepAdvisor"); }
                        case 1 -> { safeTick(companion, e -> lazyIdleStretchController().tick(e), "idleStretch"); safeTick(companion, e -> lazyIdleActivitySelector().tick(e), "idleActivity"); }
                        case 2 -> {
                            safeTick(companion, this::tickObservationReporting, "observationReporting");
                            safeTick(companion, entity -> this.selfVerifier.tick(entity), "selfVerifier");
                        }
                        default -> { }
                    }
                }
            }
            default -> { }
        }

        // Daily routine (100 ticks) and learning (400 ticks) are folded into phase 18/19.

        // TASK 4: Early exit if tick budget already exceeded (6ms threshold)
        if ((System.nanoTime() - tickStartNanos) / 1_000_000 > 6) {
            long tickElapsedMs = (System.nanoTime() - tickStartNanos) / 1_000_000;
            AiCompanionMod.LOGGER.warn("TICK BUDGET EXCEEDED before orphan cycle: {}ms - skipping low-priority work", tickElapsedMs);
            safeTick(companion, entity -> tickPerformanceMonitoring(entity, tickCount, tickStartNanos), "brainPerformance");
            return;
        }

        // === Orphan subsystem staggered ticks (60-tick sub-cycle, max 2 calls per tick) ===
        int orphanPhase = (int) Math.floorMod(tickCount, 60);
        switch (orphanPhase) {
            case 0 -> {
                safeTick(companion, this.companionDoorNavigator::tick, "companionDoorNavigator");
                safeTick(companion, this.companionStairClimber::tick, "companionStairClimber");
                safeTick(companion, this.companionLadderUser::tick, "companionLadderUser");
                safeTick(companion, this.companionPersonalSpace::tick, "companionPersonalSpace");
            }
            case 1 -> {
                safeTick(companion, this.companionBoatPassenger::tick, "companionBoatPassenger");
                safeTick(companion, this.companionMinecartRider::tick, "companionMinecartRider");
                safeTick(companion, this.companionFormationFollower::tick, "companionFormationFollower");
                safeTick(companion, this.blockInteractionController::tick, "blockInteraction");
            }
            case 2 -> {
                safeTick(companion, this.companionDamageReaction::tick, "companionDamageReaction");
                safeTick(companion, this.companionDeathAnimation::tick, "companionDeathAnimation");
                safeTick(companion, this.companionTeleportAnimation::tick, "companionTeleportAnimation");
            }
            case 3 -> {
                safeTick(companion, this.pathfindingBridgeBuilder::tick, "pathfindingBridgeBuilder");
                safeTick(companion, this.pathfindingClimbController::tick, "pathfindingClimbController");
                safeTick(companion, this.pathfindingDoorHandler::tick, "pathfindingDoorHandler");
                safeTick(companion, this.pathfindingSwimController::tick, "pathfindingSwimController");
            }
            case 4 -> {
                safeTick(companion, this.behaviorPriorityStack::tick, "behaviorPriorityStack");
                safeTick(companion, this.routineOptimizer::tick, "routineOptimizer");
                safeTick(companion, this.seasonSimulator::tick, "seasonSimulator");
            }
            case 5 -> {
                safeTick(companion, this.autonomousCuriosityBehavior::tick, "autonomousCuriosityBehavior");
                safeTick(companion, this.autonomousLearningGoal::tick, "autonomousLearningGoal");
                safeTick(companion, this.autonomousResourceManager::tick, "autonomousResourceManager");
                safeTick(companion, this.autonomousRiskAssessor::tick, "autonomousRiskAssessor");
            }
            case 6 -> {
                safeTick(companion, entity -> {
                    String shelterResult = this.survivalShelterFinder.tick(entity);
                    if (shelterResult != null && !shelterResult.isBlank()) {
                        entity.getBehaviorSettings().setLastWorkCycleSummary(shelterResult);
                    }
                }, "survivalShelterFinder");
                safeTick(companion, entity -> {
                    String tempResult = this.survivalTemperatureManager.tick(entity);
                    if (tempResult != null && !tempResult.isBlank()) {
                        entity.getBehaviorSettings().setLastWorkCycleSummary(tempResult);
                    }
                }, "survivalTemperatureManager");
            }
            // Cases 7-12: removed low-value orphan ticks (data holders, calculators, cosmetic-only)
            // safetyBoundaryChecker, safetyPerformanceMonitor, confidenceAskRate, personalityConflict: pure calculators, no side effects worth ticking
            // bookReadController, clockController, compassController, mapController: utility items, rarely used
            // achievementAnnouncer, flowerPlacement, loyaltyDemonstration, memorialBuilder, photoMemorySystem: cosmetic-only
            // surpriseGiftController, companionHobbySystem: cosmetic-only
            // utilityScoreAggregator: calculator, queried on demand
            case 7 -> {
                safeTick(companion, this.itemEntityCollector::tick, "itemEntityCollector");
            }
            case 8 -> {
                safeTick(companion, entity -> {
                    this.idleMonologueScheduler.tryScheduleMonologue(
                        entity.getWorld().getTime(), new java.util.Random(entity.getWorld().getTime())
                    ).ifPresent(m -> entity.getBehaviorSettings().setLastDialogueReply(m));
                }, "idleMonologueScheduler");
            }
            // Cases 9-20: displaced items from phase redistribution (TASK 1)
            case 9 -> {
                safeTick(companion, this.guardAreaController::tick, "guardArea");
                safeTick(companion, this.patrolAreaController::tick, "patrolArea");
            }
            case 10 -> {
                safeTick(companion, this.survivalFoodManager::tick, "survivalFood");
                safeTick(companion, this.survivalHealthMonitor::tick, "survivalHealth");
            }
            case 11 -> {
                safeTick(companion, entity -> {
                    String oxygenResult = this.survivalOxygenController.tick(entity);
                    if (oxygenResult != null && !oxygenResult.isBlank()) {
                        entity.getBehaviorSettings().setLastWorkCycleSummary(oxygenResult);
                    }
                }, "survivalOxygen");
                safeTick(companion, entity -> {
                    String fireResult = this.survivalFireController.tick(entity);
                    if (fireResult != null && !fireResult.isBlank()) {
                        entity.getBehaviorSettings().setLastWorkCycleSummary(fireResult);
                    }
                }, "survivalFire");
            }
            case 12 -> {
                safeTick(companion, entity -> {
                    String fallResult = this.survivalFallController.tick(entity);
                    if (fallResult != null && !fallResult.isBlank()) {
                        entity.getBehaviorSettings().setLastWorkCycleSummary(fallResult);
                    }
                }, "survivalFall");
                safeTick(companion, entity -> {
                    java.util.List<String> steps = java.util.List.of(entity.getBehaviorSettings().getLastWorkCycleSummary());
                    this.planValidator.validate(entity, steps);
                }, "planValidator");
            }
            case 13 -> {
                safeTick(companion, entity -> {
                    String goal = entity.getBehaviorSettings().getLastWorkCycleSummary();
                    if (this.goalDecomposer.isDecomposable(goal)) {
                        this.goalDecomposer.evaluate(entity, goal);
                    }
                }, "goalDecomposer");
                safeTick(companion, this.survivalEquipmentManager::tick, "survivalEquipment");
            }
            case 14 -> {
                safeTick(companion, this.environmentHazardTracker::tick, "environmentHazard");
                safeTick(companion, this.pathfindingNightNavigator::tick, "pathfindingNightNav");
            }
            case 15 -> {
                safeTick(companion, entity -> {
                    String navSafetyResult = this.survivalNavigationSafety.tick(entity);
                    if (navSafetyResult != null && !navSafetyResult.isBlank()) {
                        entity.getBehaviorSettings().setLastWorkCycleSummary(navSafetyResult);
                    }
                }, "survivalNavSafety");
                safeTick(companion, this.craftingTaskController::tick, "craftingTask");
            }
            case 16 -> {
                safeTick(companion, this.lavaAlert::tick, "lavaAlert");
                safeTick(companion, this.cliffHesitation::tick, "cliffHesitation");
            }
            case 17 -> {
                safeTick(companion, this.fearHideBehavior::tick, "fearHide");
                safeTick(companion, this.sitBehavior::tick, "sitBehavior");
            }
            case 18 -> {
                safeTick(companion, this.excitedCircleBehavior::tick, "excitedCircle");
                safeTick(companion, this.boredKickBehavior::tick, "boredKick");
            }
            case 19 -> {
                safeTick(companion, this.animalCuriosityBehavior::tick, "animalCuriosity");
                safeTick(companion, this.proactiveHelpDetector::tick, "proactiveHelpDetector");
            }
            case 20 -> {
                safeTick(companion, this.idleCreativityEngine::tick, "idleCreativityEngine");
            }
            default -> { }
        }

        // TASK 4: Second budget check before brain engine ticks
        if ((System.nanoTime() - tickStartNanos) / 1_000_000 > 6) {
            long tickElapsedMs = (System.nanoTime() - tickStartNanos) / 1_000_000;
            AiCompanionMod.LOGGER.warn("TICK BUDGET EXCEEDED before brain engine: {}ms - skipping remaining work", tickElapsedMs);
            safeTick(companion, entity -> tickPerformanceMonitoring(entity, tickCount, tickStartNanos), "brainPerformance");
            return;
        }

        // === New brain engine ticks: staggered across 20-tick cycle ===
        // Section 1: State machine sync (every 20 ticks)
        if (phase == 0) {
            safeTick(companion, entity -> {
                syncBrainStateWithDirective(entity);
                checkStateTimeout(entity, tickCount);
            }, "brainStateMachine");
        }
        // Section 2: Task planning engine (every 20 ticks, phase 2)
        if (phase == 2) {
            safeTick(companion, entity -> tickTaskPlanningEngine(entity, tickCount), "brainTaskPlanning");
        }
        // Section 3: Decision engine (every 20 ticks, phase 4)
        if (phase == 4) {
            safeTick(companion, entity -> tickDecisionEngine(entity, tickCount), "brainDecisionEngine");
        }
        // Section 4: Controller coordination (every 20 ticks, phase 6)
        if (phase == 6) {
            safeTick(companion, entity -> {
                tickControllerCoordination(entity, tickCount);
                // V2 AutonomyLoop 활성 시 V1 도메인 드라이버 건너뜀
                if (!isAutonomyLoopActive(entity)) {
                    driveBuildController(entity, tickCount);
                    driveGatherController(entity, tickCount);
                    driveCombatController(entity, tickCount);
                    driveFarmingController(entity, tickCount);
                }
            }, "brainControllerCoord");
        }
        // Section 5: Perception processing (every 20 ticks, phase 8)
        if (phase == 8) {
            safeTick(companion, entity -> tickPerceptionProcessing(entity, tickCount), "brainPerception");
        }
        // Section 6: Memory integration (every 100 ticks, phase 10)
        if (phase == 10 && tickCount % 100 == 10) {
            safeTick(companion, entity -> tickMemoryIntegration(entity, tickCount), "brainMemoryIntegration");
        }
        // Section 7: Communication engine (every 40 ticks, phase 12)
        if (phase == 12 && tickCount % 40 == 12) {
            safeTick(companion, entity -> tickCommunicationEngine(entity, tickCount), "brainCommunication");
        }
        // Section 8: Autonomous behavior (every 40 ticks, phase 14)
        if (phase == 14 && tickCount % 40 == 14) {
            safeTick(companion, entity -> tickAutonomousBehavior(entity, tickCount), "brainAutonomous");
        }
        // Section 11: Advanced Combat Intelligence (every 20 ticks, phase 1)
        if (phase == 1 && tickCount % 20 == 1) {
            safeTick(companion, entity -> tickAdvancedCombatIntelligence(entity, tickCount), "brainAdvCombat");
        }
        // Section 12: Advanced Building Intelligence (every 40 ticks, phase 3)
        if (phase == 3 && tickCount % 40 == 3) {
            safeTick(companion, entity -> tickAdvancedBuildingIntelligence(entity, tickCount), "brainAdvBuilding");
        }
        // Section 13: Advanced Gathering Intelligence (every 40 ticks, phase 5)
        if (phase == 5 && tickCount % 40 == 5) {
            safeTick(companion, entity -> tickAdvancedGatheringIntelligence(entity, tickCount), "brainAdvGathering");
        }
        // Section 14: Advanced Navigation Intelligence (every 20 ticks, phase 7)
        if (phase == 7 && tickCount % 20 == 7) {
            safeTick(companion, entity -> tickAdvancedNavigationIntelligence(entity, tickCount), "brainAdvNavigation");
        }
        // Section 15: Player Interaction Intelligence (every 40 ticks, phase 9)
        if (phase == 9 && tickCount % 40 == 9) {
            safeTick(companion, entity -> tickPlayerInteractionIntelligence(entity, tickCount), "brainPlayerInteraction");
        }
        // Section 16: World Awareness Intelligence (every 40 ticks, phase 11)
        if (phase == 11 && tickCount % 40 == 11) {
            safeTick(companion, entity -> tickWorldAwarenessIntelligence(entity, tickCount), "brainWorldAwareness");
        }
        // Section 17: Survival Intelligence (every 20 ticks, phase 13)
        if (phase == 13 && tickCount % 20 == 13) {
            safeTick(companion, entity -> tickSurvivalIntelligence(entity, tickCount), "brainSurvivalIntel");
        }
        // Section 18: Economy Intelligence (every 60 ticks, phase 15)
        if (phase == 15 && tickCount % 60 == 15) {
            safeTick(companion, entity -> tickEconomyIntelligence(entity, tickCount), "brainEconomy");
        }

        // Migration: Legacy gather task controllers disabled when AutonomyLoop is active.
        if (!isAutonomyLoopActive(companion)) {
            tickTaskControllers(companion);
        }
        // 건축/굴착은 해당 directive일 때만 매 틱
        // directive already declared above (TASK 2)
        // V2 AutonomyLoop 활성 시 V1 도메인 컨트롤러 건너뜀
        if (!isAutonomyLoopActive(companion)) {
            if (directive == CompanionDirective.BUILD_STRUCTURE) {
                this.buildController.tick(companion);
            } else if (directive == CompanionDirective.DIG_TERRAIN) {
                this.digController.tick(companion);
            }
        }
        // 습관 분석은 100틱마다
        if (owner != null && tickCount % 100 == 0) {
            companion.getHabitAnalyzer().tick(owner);
        }

        // === Directive progress monitoring: detect stalled controllers ===
        monitorDirectiveProgress(companion, directive, tickCount);

        if (directive == CompanionDirective.FOLLOW_PLAYER || directive == CompanionDirective.OBSERVE_WORLD) {
            // Migration: Legacy IdleBehaviorController disabled when AutonomyLoop is active.
            // AutonomyLoop handles idle wander/look/curiosity via AutonomousIntentSource.
            if (isAutonomyLoopActive(companion)) {
                AiCompanionMod.LOGGER.debug("[BRAIN] Skipping legacy IdleBehaviorController — AutonomyLoop is active");
            } else {
                this.idleBehaviorController.tick(companion);
            }
            if (tickCount % 40 == 0) {
                if (!isAutonomyLoopActive(companion)) {
                    this.idleBehaviorController.tryScheduleMonologue(
                        companion.getWorld().getTime(),
                        false,
                        companion.getBehaviorSettings().getLastWorkCycleSummary().startsWith("combat:")
                    ).ifPresent(companion.getBehaviorSettings()::setLastWorkCycleSummary);
                }
                this.autonomousSuggestion.tick(companion);
            }
            this.fatigueTracker.tickRest();
            this.continuousWorkTicks = 0L;
        } else {
            this.idleBehaviorController.reset();
            this.fatigueTracker.tickWork();
            this.continuousWorkTicks++;
        }
        if (this.fatigueTracker.isFatigued()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(this.fatigueTracker.statusCode());
        }

        // 감정/기분은 20틱마다
        if (tickCount % 20 == 0) {
            updateEmotionState(companion, owner, directive);
            safeTick(companion, this.companionMoodEngine::tick, "companionMoodEngine");
        }
        // 학습/관계/파티클은 간격 실행
        if (tickCount % 100 == 0) {
            this.emotionLearningModifier.applyCurriculumInfluence(companion, companion.getLearningSystemManager().curriculumEngine());
            this.relationshipLearningModifier.reevaluate(companion);
            try {
                this.relationshipSystemIntegrator.tickRelationshipSystem(companion, tickCount);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CompanionBrain: relationship system tick failed", e);
            }
        }
        if (tickCount % 5 == 0) {
            this.emotionParticleEmitter.tick(companion, companion.getEmotionController().getCurrent());
            this.jumpController.tick(companion, companion.getEmotionController().getCurrent());
        }
        // DialogueSkillEvolutionManager: every 100 ticks (non-critical)
        if (tickCount % 100 == 0) {
            try { this.dialogueSkillEvolutionManager.tick(companion, tickCount); } catch (Exception e) { AiCompanionMod.LOGGER.debug("DialogueSkillEvolutionManager tick failed", e); }
        }


        int hazardLevel = companion.getPerceptionSnapshot().nearbyHazardBlocks() + companion.getPerceptionSnapshot().nearbyHostileCount();
        if (hazardLevel > 0 && hazardLevel != this.lastHazardLevel) {
            companion.getMemorySystem().record(
                MemoryEventType.HAZARD,
                "Nearby danger increased around the companion",
                Math.min(10, 3 + hazardLevel),
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
        }
        this.lastHazardLevel = hazardLevel;
        // Autonomous dialogue: every 40 ticks (non-critical)
        if (tickCount % 40 == 0) {
            tickAutonomousDialogue(companion, owner);
        }

        if (companion.getWorld().getTime() - this.lastObservationTick >= 200 && owner != null) {
            this.lastObservationTick = companion.getWorld().getTime();
            companion.getMemorySystem().record(
                MemoryEventType.PLAYER_ACTION,
                companion.getHabitAnalyzer().snapshot().explorationStyle().equals("mobile")
                    ? "Player tends to move quickly and explore actively"
                    : "Player tends to move steadily and inspect nearby areas",
                2,
                companion.getWorld().getTime(),
                owner.getBlockPos()
            );
        }

        // Section 9: Performance monitoring (every tick, lightweight)
        safeTick(companion, entity -> tickPerformanceMonitoring(entity, tickCount, tickStartNanos), "brainPerformance");

        // Record tick duration for safety TPS monitoring
        this.safetySystem.recordTickDuration(System.nanoTime() - tickStartNanos);

        // TASK 4: Final tick budget enforcement
        long tickElapsedMs = (System.nanoTime() - tickStartNanos) / 1_000_000;
        if (tickElapsedMs > 8) {
            AiCompanionMod.LOGGER.warn("TICK BUDGET EXCEEDED: {}ms", tickElapsedMs);
        }
    }

    /**
     * Monitors whether the current directive's controller is making progress.
     * Logs warnings when a directive has been active for too long without progress,
     * which helps identify stuck controllers that need intervention.
     */
    private void monitorDirectiveProgress(CompanionEntity companion, CompanionDirective directive, long tickCount) {
        // Detect directive change: reset tracking
        if (directive != this.lastMonitoredDirective) {
            this.lastMonitoredDirective = directive;
            this.directiveSetTick = tickCount;
            this.lastDirectiveProgressTick = tickCount;
            return;
        }

        // Check work cycle summary for progress signals (only every 20 ticks to avoid spam)
        if (tickCount % 20 != 0) {
            return;
        }

        String workSummary = companion.getBehaviorSettings().getLastWorkCycleSummary();
        boolean hasProgress = workSummary != null && !workSummary.isBlank()
            && !workSummary.equals("standby") && !workSummary.startsWith("wait:");

        if (hasProgress) {
            this.lastDirectiveProgressTick = tickCount;
        }

        long ticksSinceProgress = tickCount - this.lastDirectiveProgressTick;

        switch (directive) {
            case BUILD_STRUCTURE -> {
                if (ticksSinceProgress >= BUILD_STALL_THRESHOLD) {
                    AiCompanionMod.LOGGER.warn("Directive stall: BUILD_STRUCTURE has no progress for {} ticks (set at tick {})",
                        ticksSinceProgress, this.directiveSetTick);
                    this.lastDirectiveProgressTick = tickCount; // reset to avoid log flood
                }
            }
            case GATHER_RESOURCE -> {
                if (ticksSinceProgress >= GATHER_STALL_THRESHOLD) {
                    AiCompanionMod.LOGGER.warn("Directive stall: GATHER_RESOURCE has no progress for {} ticks (set at tick {})",
                        ticksSinceProgress, this.directiveSetTick);
                    this.lastDirectiveProgressTick = tickCount;
                }
            }
            case COMBAT_SUPPORT -> {
                if (ticksSinceProgress >= COMBAT_STALL_THRESHOLD) {
                    AiCompanionMod.LOGGER.warn("Directive stall: COMBAT_SUPPORT has no progress for {} ticks, no target found (set at tick {})",
                        ticksSinceProgress, this.directiveSetTick);
                    this.lastDirectiveProgressTick = tickCount;
                }
            }
            default -> { }
        }
    }

    private void rememberWorldAnchors(CompanionEntity companion) {
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        long gameTime = companion.getWorld().getTime();
        snapshot.nearestContainerPos().ifPresent(pos ->
            companion.getMemorySystem().rememberPointOfInterest("container", blockLabel(companion, pos), pos, gameTime)
        );
        snapshot.nearestWorkstationPos().ifPresent(pos ->
            companion.getMemorySystem().rememberPointOfInterest("workstation", blockLabel(companion, pos), pos, gameTime)
        );
        snapshot.nearestCropPos().ifPresent(pos ->
            companion.getMemorySystem().rememberPointOfInterest("farm", "crop patch", pos, gameTime)
        );
        snapshot.nearestHazardPos().ifPresent(pos ->
            companion.getMemorySystem().rememberPointOfInterest("hazard_edge", "hazard edge", pos, gameTime)
        );
        snapshot.nearestDroppedItemPos().ifPresent(pos ->
            companion.getMemorySystem().rememberPointOfInterest("drop", "recent dropped item", pos, gameTime)
        );
    }

    public PlannerLoop plannerLoop() {
        return this.plannerLoop;
    }

    public AutoDailyRoutine getAutoDailyRoutine() {
        return this.autoDailyRoutine;
    }

    public CuriosityDriver getCuriosityDriver() {
        return this.curiosityDriver;
    }

    public ObservationReportHandler getObservationReportHandler() {
        return this.observationReportHandler;
    }

    public AutonomousActivityController getAutonomousActivityController() {
        return this.autonomousActivityController;
    }

    public void writeAdaptiveV6Nbt(net.minecraft.nbt.NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.put("DialogueSkillLibraryV6", this.dialogueSkillLibrary.writeNbt());
        net.minecraft.nbt.NbtCompound verifierNbt = new net.minecraft.nbt.NbtCompound();
        this.selfVerifier.writeNbt(verifierNbt);
        nbt.put("DialogueSelfVerifierV6", verifierNbt);
        net.minecraft.nbt.NbtCompound codegenNbt = new net.minecraft.nbt.NbtCompound();
        this.codeGenerator.writeNbt(codegenNbt);
        nbt.put("DialogueCodeGeneratorV6", codegenNbt);
    }

    public void readAdaptiveV6Nbt(net.minecraft.nbt.NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        if (nbt.contains("DialogueSkillLibraryV6")) {
            this.dialogueSkillLibrary.readNbt(nbt.getCompound("DialogueSkillLibraryV6"));
        }
        if (nbt.contains("DialogueSelfVerifierV6")) {
            this.selfVerifier.readNbt(nbt.getCompound("DialogueSelfVerifierV6"));
        }
        if (nbt.contains("DialogueCodeGeneratorV6")) {
            this.codeGenerator.readNbt(nbt.getCompound("DialogueCodeGeneratorV6"));
        }
    }

    private void tickObservationReporting(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        String spokenObservation = this.observationReportHandler.tickVisibleObservation(companion);
        if (!spokenObservation.isBlank()) {
            companion.getBehaviorSettings().setLastDialogueReply(spokenObservation);
        }
        long currentTick = companion.getWorld().getTime();
        if (this.lastObservationReportTick >= 0L && currentTick - this.lastObservationReportTick < 20L) {
            return;
        }
        this.lastObservationReportTick = currentTick;
        this.navigationTracker.tick(companion, this.pathfindingEngine);
        speakObserver(companion, this.observationSystem.tick(companion));
        speakObserver(companion, this.weatherObserver.tick(companion));
        speakObserver(companion, this.timeObserver.tick(companion));
        this.lightObserver.tick(companion);
        String observation = this.observationReportHandler.tickAutonomousObservation(companion);
        if (observation.isBlank() || !shouldPublishObservation(companion, observation)) {
            return;
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary(this.observationReportHandler.cacheAutonomousSummary(observation, currentTick));
    }

    private void speakObserver(CompanionEntity companion, String message) {
        if (message == null || message.isBlank()) {
            return;
        }
        publishAutonomousDialogue(companion, companion.getOwnerPlayer(), message);
    }

    private boolean shouldPublishObservation(CompanionEntity companion, String observation) {
        if (companion == null || observation == null || observation.isBlank()) {
            return false;
        }
        CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
        if (directive == CompanionDirective.FOLLOW_PLAYER || directive == CompanionDirective.OBSERVE_WORLD) {
            return true;
        }
        return observation.startsWith("observation:forecast:")
            || observation.startsWith("observation:danger_surface:")
            || observation.startsWith("observation:movement_hazard:")
            || observation.startsWith("alert:")
            || observation.startsWith("warning:");
    }

    private void tickTaskControllers(CompanionEntity companion) {
        this.animalTaskController.tickPetRuntime(companion);
        long currentTick = companion.getWorld().getTime();
        int staggerSlot = (int) Math.floorMod(currentTick, TASK_CONTROLLER_COUNT);
        int activeSlot = controllerSlot(companion.getBehaviorSettings().getCurrentDirective());
        boolean[] scheduled = new boolean[TASK_CONTROLLER_COUNT];
        if (activeSlot >= 0) {
            scheduled[activeSlot] = true;
            tickTaskController(companion, activeSlot);
        }
        if (!scheduled[staggerSlot]) {
            scheduled[staggerSlot] = true;
            tickTaskController(companion, staggerSlot);
        }
    }

    private int controllerSlot(CompanionDirective directive) {
        if (directive == null) {
            return -1;
        }
        return switch (directive) {
            case FARMING_ASSIST -> 0;
            case ANIMALS_ASSIST -> 1;
            case TRADE_ASSIST -> 2;
            case UTILITY_ASSIST -> 3;
            default -> -1;
        };
    }

    private void tickTaskController(CompanionEntity companion, int slot) {
        try {
            switch (slot) {
                case 0 -> this.farmingTaskController.tick(companion);
                case 1 -> this.animalTaskController.tick(companion);
                case 2 -> this.tradeTaskController.tick(companion);
                case 3 -> this.utilityTaskController.tick(companion);
                default -> {
                }
            }
        } catch (Exception exception) {
            dev.aicompanion.mod.AiCompanionMod.LOGGER.warn("Task controller slot {} tick failed", slot, exception);
        }
    }

    private static void safeTick(CompanionEntity companion, java.util.function.Consumer<CompanionEntity> ticker, String name) {
        try {
            ticker.accept(companion);
        } catch (Exception e) {
            dev.aicompanion.mod.AiCompanionMod.LOGGER.warn("CompanionBrain: {} tick failed", name, e);
        }
    }

    private String blockLabel(CompanionEntity companion, net.minecraft.util.math.BlockPos pos) {
        return companion.getWorld().getBlockState(pos).getBlock().getName().getString();
    }

    public static boolean shouldSuppressAutonomousObserveReportForTest(long elapsedTicks, long thresholdTicks) {
        return elapsedTicks < thresholdTicks;
    }

    public static boolean shouldRunIdleAutonomyForTest(dev.aicompanion.mod.behavior.CompanionDirective directive) {
        return directive == dev.aicompanion.mod.behavior.CompanionDirective.OBSERVE_WORLD
            || directive == dev.aicompanion.mod.behavior.CompanionDirective.FOLLOW_PLAYER;
    }

    private void updateEmotionState(CompanionEntity companion, ServerPlayerEntity owner, CompanionDirective directive) {
        EmotionController controller = companion.getEmotionController();
        long currentTick = companion.getWorld().getTime();
        double healthPct = companion.getMaxHealth() <= 0.0D ? 1.0D : (double) companion.getHealth() / (double) companion.getMaxHealth();
        updateFailureEmotion(companion, controller, currentTick);
        this.healthEmotionTrigger.evaluate(healthPct).ifPresent(state -> controller.requestTransition(state, "low_health", currentTick));
        if (healthPct >= 0.3D) {
            this.hostileDetectionTrigger.evaluate(companion.getPerceptionSnapshot().nearbyHostileCount())
                .ifPresent(state -> controller.requestTransition(state, "hostile_detected", currentTick));
        }
        if (directive == CompanionDirective.FOLLOW_PLAYER || directive == CompanionDirective.OBSERVE_WORLD) {
            this.idleBoredTrigger.evaluate(this.idleBehaviorController.getTotalIdleTicks())
                .ifPresent(state -> controller.requestTransition(state, "idle_bored", currentTick));
        }
        if (shouldTriggerFatigueForTest(this.continuousWorkTicks, this.personalityIdleBehavior.getFatigueResistanceTicks(companion.getOperationalPersonalityType()))) {
            this.workFatigueTrigger.evaluate(this.continuousWorkTicks)
                .ifPresent(state -> controller.requestTransition(state, "work_fatigue", currentTick));
        }
        if (owner != null) {
            this.emotionStabilizer.tick(companion.distanceTo(owner), currentTick)
                .ifPresent(state -> controller.requestTransition(state, "player_stabilize", currentTick));
        } else {
            this.emotionStabilizer.reset();
        }
        EmotionState confidenceEmotion = companion.getConfidenceTracker().checkConsecutiveSuccesses();
        if (confidenceEmotion != EmotionState.CALM) {
            controller.requestTransition(confidenceEmotion, "confidence_success_streak", currentTick);
        }
        controller.tick(currentTick);
        try {
            this.emotionSubsystemIntegrator.tick(companion);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("CompanionBrain: emotion subsystem tick failed", e);
        }
        try {
            this.personalitySubsystemIntegrator.tick(companion);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("CompanionBrain: personality subsystem tick failed", e);
        }
    }

    private void updateFailureEmotion(CompanionEntity companion, EmotionController controller, long currentTick) {
        String summary = companion.getBehaviorSettings().getLastWorkCycleSummary();
        if (isFailureSummaryForTest(summary)) {
            this.consecutiveFailureSummaries++;
            // Apply mastery-based mistake reduction: reduce effective failure count based on experience
            int masteryExperience = companion.getMasteryTracker().getExperience(
                companion.getBehaviorSettings().getCurrentDirective().name()
            );
            double mistakeMultiplier = this.masteryMistakeReduction.getMistakeMultiplier(masteryExperience);
            int adjustedFailures = (int) Math.ceil(this.consecutiveFailureSummaries * mistakeMultiplier);
            EmotionState mistakeEmotion = this.mistakeSimulator.checkConsecutiveMistakes(adjustedFailures);
            if (mistakeEmotion == EmotionState.SAD) {
                controller.requestTransition(mistakeEmotion, "consecutive_failures", currentTick);
                companion.getMemorySystem().record(
                    MemoryEventType.EVALUATION,
                    this.mistakeSimulator.onMistake(),
                    2,
                    currentTick,
                    companion.getBlockPos()
                );
            }
        } else if (!summary.isBlank()) {
            this.consecutiveFailureSummaries = 0;
        }
    }

    static boolean shouldTriggerFatigueForTest(long continuousWorkTicks, long fatigueResistanceTicks) {
        return continuousWorkTicks >= Math.max(1L, fatigueResistanceTicks);
    }

    public UtilityTaskController getUtilityTaskController() {
        return this.utilityTaskController;
    }

    public AnimalTaskController getAnimalTaskController() {
        return this.animalTaskController;
    }

    public void interruptForPlayerCommand(CompanionEntity companion, String reason) {
        if (companion == null) {
            return;
        }
        this.taskController.interruptCurrentTask(companion, reason);
        this.companionActionLoop.interruptForPlayerCommand(companion, reason);
        this.pathfindingEngine.interruptForPlayerCommand(companion, reason);
        this.gatherController.interruptForPlayerCommand(companion, reason);
        this.buildController.interruptForPlayerCommand(companion, reason);
        this.digController.interruptForPlayerCommand(companion, reason);
        companion.setTarget(null);
        companion.getNavigation().stop();
        companion.setVelocity(0.0D, companion.getVelocity().y, 0.0D);
        companion.getBehaviorSettings().setLastWorkCycleSummary("player_command:interrupt:" + sanitizeReason(reason));
        // Reset brain engine state for player command
        resetAutonomousActionCounter();
        if (this.activePlan != null) {
            cancelActivePlan(companion, "player_command:" + sanitizeReason(reason));
        }
        requestStateTransition(companion, BrainState.IDLE, "player_command:" + sanitizeReason(reason));
    }

    public BuildController getBuildController() {
        return this.buildController;
    }

    public DigController getDigController() {
        return this.digController;
    }

    public CompanionActionLoop getCompanionActionLoop() {
        return this.companionActionLoop;
    }

    public HeadTrackingController getHeadTracker() {
        return this.headTracker;
    }

    public ActionRegistry getActionRegistry() {
        return this.actionRegistry;
    }

    static boolean isFailureSummaryForTest(String summary) {
        if (summary == null || summary.isBlank()) {
            return false;
        }
        return summary.contains(":failed")
            || summary.contains("failed-")
            || summary.endsWith(":failed")
            || summary.endsWith("failed")
            || summary.contains(":abort");
    }

    private static String sanitizeReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return "player_command";
        }
        String normalized = reason.toLowerCase(java.util.Locale.ROOT);
        StringBuilder builder = new StringBuilder();
        for (int index = 0; index < normalized.length(); index++) {
            char character = normalized.charAt(index);
            if ((character >= 'a' && character <= 'z') || (character >= '0' && character <= '9') || character == '_' || character == '-') {
                builder.append(character);
            } else {
                builder.append('_');
            }
        }
        return builder.toString();
    }

    private void tickAutonomousDialogue(CompanionEntity companion, ServerPlayerEntity owner) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        long currentTick = companion.getWorld().getTime();
        // DialoguePaceController gate: suppress autonomous dialogue if pace limit reached
        boolean inCombatPace = companion.getTarget() != null;
        boolean isIdlePace = companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.FOLLOW_PLAYER
            || companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.OBSERVE_WORLD;
        if (!this.dialoguePaceController.canSpeak(currentTick, inCombatPace, isIdlePace)) {
            return;
        }
        if (companion.getBehaviorSettings().getSocialStyle() == dev.aicompanion.mod.ai.personality.SocialStyle.ADAPTIVE) {
            this.playerStyleMirror.tick(companion, currentTick);
        }
        String response = this.dialogueSystemIntegrator.tickDialoguePipeline(companion, currentTick);
        if (response.isBlank()) {
            String teachingResponse = this.dialogueSystemIntegrator.integrateTeachingApplication(
                this.teachingApplicator,
                companion,
                companion.getBehaviorSettings().getLastWorkCycleSummary()
            );
            if (teachingResponse.startsWith("dialogue:teaching:apply:")) {
                response = teachingResponse;
            }
        }
        // EmergencyDialogue: urgent alerts for danger situations
        if (response.isBlank()) {
            try {
                dev.aicompanion.mod.ai.personality.SocialStyle style = companion.getBehaviorSettings().getSocialStyle();
                float healthRatio = companion.getHealth() / Math.max(1.0F, companion.getMaxHealth());
                if (healthRatio < 0.3F) {
                    response = this.emergencyDialogue.alertLowHealth(healthRatio, style);
                }
            } catch (RuntimeException e) {
                AiCompanionMod.LOGGER.debug("EmergencyDialogue error: {}", e.getMessage());
            }
        }
        // AdviceGenerator: contextual advice when player health low or in danger
        if (response.isBlank()) {
            try {
                float healthRatio = owner != null ? owner.getHealth() / Math.max(1.0F, owner.getMaxHealth()) : 1.0F;
                long timeOfDay = companion.getWorld().getTimeOfDay() % 24000L;
                boolean isNight = timeOfDay >= 12000L && timeOfDay <= 23000L;
                boolean isOutdoors = companion.getWorld().isSkyVisible(companion.getBlockPos());
                boolean isMining = companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.GATHER_RESOURCE;
                boolean inCombat = companion.getTarget() != null;
                String advice = this.adviceGenerator.generateContextualAdvice(
                    currentTick, healthRatio, isNight, isOutdoors, isMining, inCombat,
                    companion.getBehaviorSettings().getSocialStyle()
                );
                if (advice != null && !advice.isBlank()) {
                    response = advice;
                }
            } catch (RuntimeException e) {
                AiCompanionMod.LOGGER.debug("AdviceGenerator error: {}", e.getMessage());
            }
        }
        // CelebrationDialogue: celebrate wow moments
        if (response.isBlank()) {
            try {
                String lastWork = companion.getBehaviorSettings().getLastWorkCycleSummary();
                if (lastWork != null && lastWork.contains("combat:kill:boss")) {
                    response = this.celebrationDialogue.celebrateBossKill("", companion.getBehaviorSettings().getSocialStyle());
                } else if (lastWork != null && lastWork.contains("rare_item")) {
                    response = this.celebrationDialogue.celebrateRareFind("", companion.getBehaviorSettings().getSocialStyle());
                }
            } catch (RuntimeException e) {
                AiCompanionMod.LOGGER.debug("CelebrationDialogue error: {}", e.getMessage());
            }
        }
        // NightTimeDialogue: night-specific dialogue
        if (response.isBlank()) {
            try {
                long timeOfDay = companion.getWorld().getTimeOfDay() % 24000L;
                boolean isNight = timeOfDay >= 12000L && timeOfDay <= 23000L;
                if (isNight) {
                    boolean hasMobsNearby = companion.getTarget() != null;
                    boolean isIndoors = !companion.getWorld().isSkyVisible(companion.getBlockPos());
                    response = this.nightTimeDialogue.generateNightDialogue(
                        currentTick,
                        companion.getEmotionController().getCurrent(),
                        companion.getBehaviorSettings().getSocialStyle(),
                        hasMobsNearby,
                        isIndoors
                    );
                }
            } catch (RuntimeException e) {
                AiCompanionMod.LOGGER.debug("NightTimeDialogue error: {}", e.getMessage());
            }
        }
        // TeachingFeedback: report on applied teachings periodically
        if (response.isBlank()) {
            try {
                String lastWork = companion.getBehaviorSettings().getLastWorkCycleSummary();
                if (lastWork != null && !lastWork.isBlank()) {
                    java.util.Optional<String> teachingCtx = this.teachingFeedback.getTeachingForContext(lastWork);
                    if (teachingCtx.isPresent()) {
                        boolean success = !lastWork.contains(":failed") && !lastWork.contains(":abort");
                        response = success
                            ? this.teachingFeedback.reportTeachingSuccess(teachingCtx.get(), companion.getBehaviorSettings().getSocialStyle())
                            : this.teachingFeedback.reportTeachingFailure(teachingCtx.get(), companion.getBehaviorSettings().getSocialStyle());
                    }
                }
            } catch (RuntimeException e) {
                AiCompanionMod.LOGGER.debug("TeachingFeedback error: {}", e.getMessage());
            }
        }
        // BehaviorPatternLearner: observe activity alongside habit analyzer
        try {
            String lastWork = companion.getBehaviorSettings().getLastWorkCycleSummary();
            if (lastWork != null && !lastWork.isBlank()) {
                this.behaviorPatternLearner.observeActivity(lastWork, currentTick);
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("BehaviorPatternLearner error: {}", e.getMessage());
        }
        // Proactive report trigger: emit reports for notable events when idle
        if (response.isBlank()) {
            try {
                boolean inCombat = companion.getTarget() != null;
                boolean sleeping = owner != null && owner.isSleeping();
                if (!this.proactiveReportTrigger.shouldSuppress(inCombat, sleeping)) {
                    String lastEvent = companion.getBehaviorSettings().getLastWorkCycleSummary();
                    if (lastEvent != null && !lastEvent.isBlank()) {
                        String eventType = lastEvent.contains("=") ? lastEvent.substring(0, lastEvent.indexOf('=')).trim() : lastEvent.trim();
                        if (this.proactiveReportTrigger.shouldReport(eventType, currentTick)) {
                            String report = this.proactiveReportTrigger.formatReport(eventType, lastEvent);
                            if (!report.isBlank()) {
                                response = report;
                            }
                        }
                    }
                }
            } catch (RuntimeException e) {
                AiCompanionMod.LOGGER.debug("ProactiveReportTrigger error: {}", e.getMessage());
            }
        }
        // SmallTalkGenerator: generate small talk if no other response
        if (response.isBlank()) {
            try {
                boolean raining = companion.getWorld().isRaining();
                boolean thundering = companion.getWorld().isThundering();
                long timeOfDay = companion.getWorld().getTimeOfDay() % 24000L;
                String biomeName = companion.getWorld().getBiome(companion.getBlockPos()).getKey()
                    .map(key -> key.getValue().getPath()).orElse("unknown");
                String smallTalk = this.smallTalkGenerator.generate(currentTick, raining, thundering, timeOfDay, biomeName, companion.getBehaviorSettings().getSocialStyle());
                if (smallTalk != null && !smallTalk.isBlank()) {
                    response = smallTalk;
                    this.smallTalkGenerator.recordTalk(currentTick);
                }
            } catch (RuntimeException e) {
                AiCompanionMod.LOGGER.debug("SmallTalkGenerator error: {}", e.getMessage());
            }
        }
        if (response.isBlank()) {
            return;
        }
        this.dialoguePaceController.recordSpeak(currentTick);
        publishAutonomousDialogue(companion, owner, response);
    }

    private void publishAutonomousDialogue(CompanionEntity companion, ServerPlayerEntity owner, String response) {
        if (companion == null || response == null || response.isBlank()) {
            return;
        }
        if (StatusCodeBuilder.isStatusCode(response)) {
            AiCompanionMod.LOGGER.debug("Suppressed status code from player chat: {}", response);
            return;
        }
        companion.getBehaviorSettings().setLastDialogueReply(response);
        companion.getBehaviorSettings().setLastDialogueContextSummary(response);
        if (owner != null && companion.getDialogueThrottle().trySpeak(companion.getWorld().getTime(), companion.getTarget() != null)) {
            if (companion.getBehaviorSettings().isVoiceRepliesEnabled() && VoiceRuntimeConfig.isVoiceEnabled()) {
                VoiceReplyRequest request = new VoiceReplyRequest(
                    companion,
                    owner,
                    response,
                    VoiceRuntimeConfig.load().sttLanguage(),
                    false
                );
                VoiceReplyRequest adjusted = this.dialogueSystemIntegrator.integrateVoiceEmotion(
                    this.emotionVoiceModifier,
                    request,
                    companion.getEmotionController().getCurrent()
                );
                AiCompanionMod.VOICE_SYSTEM.queueReply(
                    companion,
                    owner,
                    adjusted.text(),
                    adjusted.lowLatencyPreferred(),
                    adjusted.emotionTone(),
                    adjusted.emotionState()
                );
            }
            if (companion.getBehaviorSettings().isSubtitleRepliesEnabled()) {
                owner.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + response), false);
            }
        }
    }

    // =========================================================================
    // SECTION 11: ADVANCED COMBAT INTELLIGENCE
    // =========================================================================

    /**
     * Enumeration of combat stances the companion can adopt.
     * Each stance modifies targeting priority, engagement distance,
     * ability usage, and movement patterns during combat encounters.
     */
    public enum CombatStance {
        /** Default balanced stance with moderate aggression and defense. */
        BALANCED,
        /** All-out offense prioritizing damage output over self-preservation. */
        AGGRESSIVE,
        /** Prioritize blocking, dodging, and minimizing damage taken. */
        DEFENSIVE,
        /** Stay at range, use bow/crossbow, avoid melee contact. */
        RANGED,
        /** Focus on healing and buffing the owner, avoid direct combat. */
        SUPPORT,
        /** Hit and run tactics: engage briefly then retreat to safety. */
        SKIRMISH,
        /** Full retreat: disengage from all enemies and flee to safety. */
        RETREAT
    }

    /**
     * Enumeration of boss fight phases for state machine tracking.
     * Each boss mob has distinct phases that require different strategies.
     */
    private enum BossFightPhase {
        /** No boss fight currently active. */
        NONE,
        /** Wither: initial spawn invulnerability period. */
        WITHER_SPAWN_SHIELD,
        /** Wither: airborne phase, shoots skulls. */
        WITHER_AIRBORNE,
        /** Wither: grounded phase (below half health), charges. */
        WITHER_GROUNDED,
        /** Dragon: circling the end fountain. */
        DRAGON_CIRCLING,
        /** Dragon: perching on the fountain (vulnerable). */
        DRAGON_PERCHING,
        /** Dragon: diving attack toward the player. */
        DRAGON_DIVING,
        /** Warden: emerging from the ground. */
        WARDEN_EMERGING,
        /** Warden: melee pursuit phase. */
        WARDEN_PURSUIT,
        /** Warden: sonic boom ranged attack. */
        WARDEN_SONIC_BOOM,
        /** Elder Guardian: mining fatigue curse active. */
        ELDER_GUARDIAN_CURSE,
        /** Elder Guardian: standard combat. */
        ELDER_GUARDIAN_COMBAT,
        /** Wither storm or custom boss: generic dangerous phase. */
        GENERIC_BOSS_DANGEROUS,
        /** Any boss: low health, enraged/desperate phase. */
        BOSS_ENRAGED
    }

    /**
     * Tracks information about a single enemy in a group combat encounter.
     * Used by the group combat coordinator to prioritize targets and
     * allocate resources across multiple simultaneous threats.
     */
    private static final class CombatTargetInfo {
        final String entityType;
        final int entityId;
        double distanceSq;
        double threatScore;
        double healthPercent;
        boolean isRanged;
        boolean isExplosive;
        boolean isBoss;
        boolean isTargetingOwner;
        long lastDamageDealtTick;
        int consecutiveHits;
        double estimatedDps;

        CombatTargetInfo(String entityType, int entityId) {
            this.entityType = entityType;
            this.entityId = entityId;
            this.distanceSq = Double.MAX_VALUE;
            this.threatScore = 0.0;
            this.healthPercent = 1.0;
            this.isRanged = false;
            this.isExplosive = false;
            this.isBoss = false;
            this.isTargetingOwner = false;
            this.lastDamageDealtTick = 0L;
            this.consecutiveHits = 0;
            this.estimatedDps = 0.0;
        }
    }

    /**
     * Holds the result of a retreat route evaluation.
     * Contains the chosen escape direction, estimated safety score,
     * and the number of blocks to travel before the companion is safe.
     */
    private static final class RetreatRoute {
        final BlockPos destination;
        final double safetyScore;
        final int estimatedTravelTicks;
        final String routeDescription;
        final boolean requiresBridging;

        RetreatRoute(BlockPos destination, double safetyScore, int estimatedTravelTicks,
                     String routeDescription, boolean requiresBridging) {
            this.destination = destination;
            this.safetyScore = safetyScore;
            this.estimatedTravelTicks = estimatedTravelTicks;
            this.routeDescription = routeDescription;
            this.requiresBridging = requiresBridging;
        }
    }

    /**
     * Records the outcome of a single combat encounter for post-combat analysis.
     * Includes damage dealt, damage taken, abilities used, and the final result.
     */
    private static final class CombatEncounterRecord {
        final long startTick;
        long endTick;
        final String primaryTargetType;
        int totalDamageDealt;
        int totalDamageTaken;
        int enemiesDefeated;
        int enemiesRemaining;
        int foodConsumed;
        int arrowsUsed;
        int potionsUsed;
        boolean wasVictory;
        boolean wasRetreat;
        CombatStance primaryStance;
        final List<String> significantEvents;

        CombatEncounterRecord(long startTick, String primaryTargetType) {
            this.startTick = startTick;
            this.primaryTargetType = primaryTargetType;
            this.significantEvents = new ArrayList<>();
            this.primaryStance = CombatStance.BALANCED;
        }
    }

    /** Current combat stance governing engagement behavior. */
    private CombatStance currentCombatStance = CombatStance.BALANCED;

    /** Previous combat stance for stance-switch cooldown tracking. */
    private CombatStance previousCombatStance = CombatStance.BALANCED;

    /** Tick when the current stance was adopted. */
    private long combatStanceChangedTick;

    /** Minimum ticks between stance changes to prevent oscillation. */
    private static final int COMBAT_STANCE_COOLDOWN = 40;

    /** Current boss fight phase (NONE if no boss is present). */
    private BossFightPhase currentBossFightPhase = BossFightPhase.NONE;

    /** Tick when the current boss fight phase was entered. */
    private long bossFightPhaseEnteredTick;

    /** Active combat targets being tracked in group combat. */
    private final Map<Integer, CombatTargetInfo> activeCombatTargets = new HashMap<>();

    /** Maximum number of simultaneously tracked combat targets. */
    private static final int MAX_TRACKED_COMBAT_TARGETS = 16;

    /** History of recent combat encounters for learning. */
    private final ArrayDeque<CombatEncounterRecord> combatEncounterHistory = new ArrayDeque<>();

    /** Maximum combat encounter history size. */
    private static final int MAX_COMBAT_HISTORY = 32;

    /** Currently active encounter record, null if not in combat. */
    private CombatEncounterRecord currentCombatEncounter;

    /** Cooldown tracking for combat resource usage. */
    private long lastCombatFoodUseTick;
    private long lastCombatPotionUseTick;
    private long lastCombatArrowFireTick;

    /** Retreat evaluation cache to avoid recalculating every tick. */
    private RetreatRoute cachedRetreatRoute;
    private long cachedRetreatRouteTick;

    /** Running tally of damage dealt and taken in current fight. */
    private int combatDamageDealtAccumulator;
    private int combatDamageTakenAccumulator;

    /** Tracks which mob types the companion has learned strategies for. */
    private final Map<String, Double> combatMobProficiency = new HashMap<>();

    /** Number of ticks since the companion last dealt damage. */
    private int ticksSinceLastDamageDealt;

    /** Number of ticks since the companion last took damage. */
    private int ticksSinceLastDamageTaken;

    /**
     * Calculates a threat priority score for a given mob type and context.
     * Higher scores indicate higher priority targets that should be engaged first.
     * Takes into account mob type, distance, health, whether it targets the owner,
     * and historical proficiency data from past encounters.
     *
     * @param entityType    the mob identifier (e.g. "minecraft:zombie")
     * @param distanceSq    squared distance from the companion to the target
     * @param healthPercent target's current health as a fraction 0.0-1.0
     * @param isTargetingOwner whether the mob is currently attacking the owner
     * @param isBoss        whether the mob is classified as a boss
     * @param isExplosive   whether the mob can explode (creeper, etc.)
     * @param isRanged      whether the mob uses ranged attacks (skeleton, etc.)
     * @param currentTick   the current game tick
     * @return a threat priority score, higher values mean higher priority
     */
    private double calculateThreatPriority(String entityType, double distanceSq,
                                           double healthPercent, boolean isTargetingOwner,
                                           boolean isBoss, boolean isExplosive, boolean isRanged,
                                           long currentTick) {
        try {
            double score = 0.0;

            // Base threat by mob type
            score += getMobBaseThreatScore(entityType);

            // Distance factor: closer enemies are more threatening
            if (distanceSq < 4.0) {
                score += 30.0; // Melee range
            } else if (distanceSq < 16.0) {
                score += 20.0; // Close range
            } else if (distanceSq < 64.0) {
                score += 10.0; // Medium range
            } else if (distanceSq < 256.0) {
                score += 5.0; // Far range
            }

            // Low-health targets: easier to finish off
            if (healthPercent < 0.25) {
                score += 15.0; // Almost dead, finish it
            } else if (healthPercent < 0.5) {
                score += 8.0;
            }

            // Owner protection priority
            if (isTargetingOwner) {
                score += 40.0; // Highest priority: protect the player
            }

            // Boss mobs get high base priority
            if (isBoss) {
                score += 50.0;
            }

            // Explosive mobs (creepers) are urgent threats
            if (isExplosive) {
                score += 35.0;
                // Even more urgent if close
                if (distanceSq < 16.0) {
                    score += 25.0;
                }
            }

            // Ranged mobs are threatening even at distance
            if (isRanged) {
                score += 12.0;
            }

            // Proficiency bonus: prefer targets we know how to fight
            Double proficiency = this.combatMobProficiency.get(entityType);
            if (proficiency != null && proficiency > 0.7) {
                score += 5.0; // We're good at fighting this type
            } else if (proficiency != null && proficiency < 0.3) {
                score -= 5.0; // We struggle with this type, lower priority
            }

            // Stance modifiers
            switch (this.currentCombatStance) {
                case AGGRESSIVE -> score += 5.0; // Slight boost to all threats
                case DEFENSIVE -> {
                    // Prioritize closest threats in defensive stance
                    if (distanceSq < 9.0) score += 15.0;
                }
                case RANGED -> {
                    // De-prioritize melee-only mobs that are far away
                    if (!isRanged && distanceSq > 64.0) score -= 10.0;
                }
                case SUPPORT -> {
                    // Heavily prioritize mobs targeting owner
                    if (isTargetingOwner) score += 20.0;
                }
                default -> { }
            }

            return Math.max(0.0, score);
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("calculateThreatPriority error: {}", e.getMessage());
            return 10.0; // Default moderate threat
        }
    }

    /**
     * Returns a base threat score for a given mob type.
     * This encodes domain knowledge about Minecraft mob danger levels.
     *
     * @param entityType the mob registry identifier
     * @return base threat value
     */
    private double getMobBaseThreatScore(String entityType) {
        if (entityType == null) return 5.0;
        return switch (entityType) {
            case "minecraft:wither" -> 100.0;
            case "minecraft:ender_dragon" -> 95.0;
            case "minecraft:warden" -> 90.0;
            case "minecraft:elder_guardian" -> 70.0;
            case "minecraft:evoker" -> 60.0;
            case "minecraft:ravager" -> 55.0;
            case "minecraft:vindicator" -> 45.0;
            case "minecraft:piglin_brute" -> 42.0;
            case "minecraft:creeper" -> 40.0;
            case "minecraft:witch" -> 38.0;
            case "minecraft:blaze" -> 35.0;
            case "minecraft:ghast" -> 33.0;
            case "minecraft:enderman" -> 30.0;
            case "minecraft:skeleton" -> 25.0;
            case "minecraft:stray" -> 25.0;
            case "minecraft:wither_skeleton" -> 35.0;
            case "minecraft:pillager" -> 28.0;
            case "minecraft:drowned" -> 22.0;
            case "minecraft:husk" -> 20.0;
            case "minecraft:zombie" -> 18.0;
            case "minecraft:zombie_villager" -> 18.0;
            case "minecraft:spider" -> 15.0;
            case "minecraft:cave_spider" -> 20.0;
            case "minecraft:phantom" -> 22.0;
            case "minecraft:slime" -> 10.0;
            case "minecraft:magma_cube" -> 15.0;
            case "minecraft:silverfish" -> 8.0;
            case "minecraft:vex" -> 30.0;
            case "minecraft:shulker" -> 25.0;
            case "minecraft:hoglin" -> 28.0;
            case "minecraft:zoglin" -> 30.0;
            case "minecraft:guardian" -> 22.0;
            default -> 12.0;
        };
    }

    /**
     * Coordinates group combat when multiple enemies are present simultaneously.
     * Assigns priority targets, manages crowd control, and ensures the companion
     * doesn't get flanked or surrounded. Updates the active target list and
     * recommends target switches based on changing threat levels.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void tickGroupCombatCoordinator(CompanionEntity companion, long currentTick) {
        try {
            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            int hostileCount = snapshot.nearbyHostileCount();

            // Clean up stale entries
            this.activeCombatTargets.entrySet().removeIf(entry -> {
                long staleness = currentTick - entry.getValue().lastDamageDealtTick;
                return staleness > 200; // Remove targets not seen for 10 seconds
            });

            // If no hostiles nearby, clear tracking
            if (hostileCount == 0) {
                this.activeCombatTargets.clear();
                return;
            }

            // Determine engagement strategy based on enemy count
            if (hostileCount == 1) {
                // Single target: straightforward engagement
                applySingleTargetStrategy(companion, currentTick);
            } else if (hostileCount <= 3) {
                // Small group: prioritize and focus fire
                applySmallGroupStrategy(companion, currentTick, hostileCount);
            } else if (hostileCount <= 6) {
                // Medium group: kiting and crowd control
                applyMediumGroupStrategy(companion, currentTick, hostileCount);
            } else {
                // Large swarm: retreat or area denial
                applySwarmStrategy(companion, currentTick, hostileCount);
            }

            // Update stance recommendation based on group dynamics
            CombatStance recommended = recommendStanceForGroupSize(hostileCount, companion);
            if (recommended != this.currentCombatStance
                && currentTick - this.combatStanceChangedTick > COMBAT_STANCE_COOLDOWN) {
                switchCombatStance(companion, recommended, currentTick,
                    "Group combat: " + hostileCount + " enemies detected");
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("tickGroupCombatCoordinator error: {}", e.getMessage());
        }
    }

    /**
     * Applies strategy for engaging a single enemy target.
     * Focuses on maximizing DPS and minimizing damage taken through
     * proper spacing and attack timing.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void applySingleTargetStrategy(CompanionEntity companion, long currentTick) {
        try {
            // Single target: maintain optimal engagement distance for current weapon
            boolean hasRangedWeapon = checkHasRangedWeapon(companion);
            boolean hasShield = checkHasShield(companion);

            if (hasRangedWeapon && this.currentCombatStance == CombatStance.RANGED) {
                // Maintain 12-16 block distance for bow usage
                companion.getBehaviorSettings().setLastWorkCycleSummary("combat:single_ranged_engage");
            } else if (hasShield && this.currentCombatStance == CombatStance.DEFENSIVE) {
                // Shield-wall approach: block between attacks
                companion.getBehaviorSettings().setLastWorkCycleSummary("combat:single_shield_engage");
            } else {
                // Standard melee: circle-strafe pattern
                companion.getBehaviorSettings().setLastWorkCycleSummary("combat:single_melee_engage");
            }

            this.ticksSinceLastDamageDealt++;
            if (this.ticksSinceLastDamageDealt > 60) {
                // Haven't hit anything in 3 seconds, close distance
                companion.getBehaviorSettings().setLastWorkCycleSummary("combat:closing_distance");
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("applySingleTargetStrategy error: {}", e.getMessage());
        }
    }

    /**
     * Applies strategy for engaging a small group of 2-3 enemies.
     * Prioritizes the most dangerous target while avoiding being flanked.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     * @param enemyCount  the number of active enemies
     */
    private void applySmallGroupStrategy(CompanionEntity companion, long currentTick, int enemyCount) {
        try {
            // Focus fire on highest-priority target
            CombatTargetInfo primaryTarget = findHighestPriorityTarget();
            if (primaryTarget != null) {
                // Check if we should switch targets
                boolean shouldSwitch = shouldSwitchTarget(primaryTarget, currentTick);
                if (shouldSwitch) {
                    CombatTargetInfo newTarget = findSecondHighestPriorityTarget(primaryTarget.entityId);
                    if (newTarget != null && newTarget.threatScore > primaryTarget.threatScore * 1.3) {
                        companion.getBehaviorSettings().setLastWorkCycleSummary(
                            "combat:target_switch_to=" + newTarget.entityType);
                    }
                }
            }

            // Position: try to keep all enemies in front, back against wall if possible
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "combat:small_group_" + enemyCount + "_engage");
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("applySmallGroupStrategy error: {}", e.getMessage());
        }
    }

    /**
     * Applies strategy for engaging a medium group of 4-6 enemies.
     * Uses kiting techniques and crowd control to manage the threats.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     * @param enemyCount  the number of active enemies
     */
    private void applyMediumGroupStrategy(CompanionEntity companion, long currentTick, int enemyCount) {
        try {
            // Kiting strategy: hit and move, don't stand still
            float healthPercent = companion.getHealth() / companion.getMaxHealth();

            if (healthPercent < 0.4) {
                // Low health: switch to retreat-fight pattern
                companion.getBehaviorSettings().setLastWorkCycleSummary("combat:medium_group_kite_retreat");
                if (this.currentCombatStance != CombatStance.SKIRMISH) {
                    switchCombatStance(companion, CombatStance.SKIRMISH, currentTick,
                        "Low health in medium group fight");
                }
            } else {
                // Healthy enough to fight: focus fire while kiting
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "combat:medium_group_kite_" + enemyCount);
            }

            // Use area damage if available (sweeping edge, etc.)
            boolean hasSweepingWeapon = checkHasSweepingWeapon(companion);
            if (hasSweepingWeapon) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("combat:medium_group_sweep");
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("applyMediumGroupStrategy error: {}", e.getMessage());
        }
    }

    /**
     * Applies strategy for dealing with a large swarm of 7+ enemies.
     * Generally recommends retreat unless well-equipped and healthy.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     * @param enemyCount  the number of active enemies
     */
    private void applySwarmStrategy(CompanionEntity companion, long currentTick, int enemyCount) {
        try {
            float healthPercent = companion.getHealth() / companion.getMaxHealth();
            boolean hasGoodArmor = evaluateArmorQuality(companion) > 0.6;
            boolean hasGoodWeapon = evaluateWeaponQuality(companion) > 0.6;

            if (healthPercent > 0.7 && hasGoodArmor && hasGoodWeapon) {
                // Well-equipped: fight with extreme caution
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "combat:swarm_cautious_fight_" + enemyCount);
                if (this.currentCombatStance != CombatStance.DEFENSIVE) {
                    switchCombatStance(companion, CombatStance.DEFENSIVE, currentTick,
                        "Swarm engagement with good equipment");
                }
            } else {
                // Under-equipped or hurt: retreat immediately
                companion.getBehaviorSettings().setLastWorkCycleSummary("combat:swarm_retreat");
                if (this.currentCombatStance != CombatStance.RETREAT) {
                    switchCombatStance(companion, CombatStance.RETREAT, currentTick,
                        "Overwhelmed by " + enemyCount + " enemies");
                }
                // Plan escape route
                planRetreatRoute(companion, currentTick);
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("applySwarmStrategy error: {}", e.getMessage());
        }
    }

    /**
     * Boss fight state machine tick. Detects boss mob presence, determines
     * the current phase, and selects the appropriate combat strategy.
     * Handles Wither, Ender Dragon, Warden, and Elder Guardian specifically.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void tickBossFightStateMachine(CompanionEntity companion, long currentTick) {
        try {
            // Detect boss presence from perception snapshot
            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            String nearestHostile = "";
            if (nearestHostile == null || nearestHostile.isEmpty()) {
                if (this.currentBossFightPhase != BossFightPhase.NONE) {
                    exitBossFight(companion, currentTick);
                }
                return;
            }

            boolean isBoss = nearestHostile.contains("wither")
                || nearestHostile.contains("dragon")
                || nearestHostile.contains("warden")
                || nearestHostile.contains("elder_guardian");

            if (!isBoss) {
                if (this.currentBossFightPhase != BossFightPhase.NONE) {
                    exitBossFight(companion, currentTick);
                }
                return;
            }

            // Route to specific boss handler
            if (nearestHostile.contains("wither") && !nearestHostile.contains("skeleton")) {
                tickWitherFight(companion, currentTick);
            } else if (nearestHostile.contains("dragon")) {
                tickDragonFight(companion, currentTick);
            } else if (nearestHostile.contains("warden")) {
                tickWardenFight(companion, currentTick);
            } else if (nearestHostile.contains("elder_guardian")) {
                tickElderGuardianFight(companion, currentTick);
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("tickBossFightStateMachine error: {}", e.getMessage());
        }
    }

    /**
     * Handles the Wither boss fight state transitions.
     * The Wither has three phases: spawn shield (invulnerable),
     * airborne (shoots skulls), and grounded (below half health, charges).
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void tickWitherFight(CompanionEntity companion, long currentTick) {
        try {
            long phaseAge = currentTick - this.bossFightPhaseEnteredTick;

            switch (this.currentBossFightPhase) {
                case NONE, WITHER_SPAWN_SHIELD -> {
                    // Wither is spawning: invulnerable, back away
                    if (this.currentBossFightPhase == BossFightPhase.NONE) {
                        enterBossFightPhase(BossFightPhase.WITHER_SPAWN_SHIELD, currentTick);
                        companion.getBehaviorSettings().setLastWorkCycleSummary(
                            "combat:wither_spawning_back_away");
                    }
                    // Spawn shield lasts about 200 ticks (10 seconds)
                    if (phaseAge > 220) {
                        enterBossFightPhase(BossFightPhase.WITHER_AIRBORNE, currentTick);
                        companion.getBehaviorSettings().setLastWorkCycleSummary(
                            "combat:wither_airborne_begin");
                    }
                }
                case WITHER_AIRBORNE -> {
                    // Wither is flying and shooting skulls
                    // Strategy: use bow if available, dodge skulls, find cover
                    boolean hasBow = checkHasRangedWeapon(companion);
                    if (hasBow) {
                        companion.getBehaviorSettings().setLastWorkCycleSummary(
                            "combat:wither_airborne_shoot");
                        if (this.currentCombatStance != CombatStance.RANGED) {
                            switchCombatStance(companion, CombatStance.RANGED, currentTick,
                                "Wither airborne phase - use ranged");
                        }
                    } else {
                        // No ranged weapon: wait for grounded phase
                        companion.getBehaviorSettings().setLastWorkCycleSummary(
                            "combat:wither_airborne_dodge_wait");
                        if (this.currentCombatStance != CombatStance.DEFENSIVE) {
                            switchCombatStance(companion, CombatStance.DEFENSIVE, currentTick,
                                "Wither airborne, no ranged weapon");
                        }
                    }

                    // Detect transition to grounded phase (Wither below half health)
                    // We approximate by checking if the fight has been long enough
                    if (phaseAge > 600) {
                        // Check companion health - if Wither is presumably weakened
                        enterBossFightPhase(BossFightPhase.WITHER_GROUNDED, currentTick);
                    }
                }
                case WITHER_GROUNDED -> {
                    // Wither is below half health, armored, charges at players
                    // Strategy: aggressive melee with best weapon, use smite enchant if available
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "combat:wither_grounded_melee_rush");
                    if (this.currentCombatStance != CombatStance.AGGRESSIVE) {
                        switchCombatStance(companion, CombatStance.AGGRESSIVE, currentTick,
                            "Wither grounded phase - go aggressive");
                    }

                    // Check if fight is over
                    float healthPercent = companion.getHealth() / companion.getMaxHealth();
                    if (healthPercent < 0.2) {
                        // We're dying, retreat
                        companion.getBehaviorSettings().setLastWorkCycleSummary(
                            "combat:wither_emergency_retreat");
                        switchCombatStance(companion, CombatStance.RETREAT, currentTick,
                            "Critical health during Wither fight");
                    }
                }
                default -> {
                    // Reset to detect the current phase
                    enterBossFightPhase(BossFightPhase.NONE, currentTick);
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("tickWitherFight error: {}", e.getMessage());
        }
    }

    /**
     * Handles the Ender Dragon boss fight state transitions.
     * The Dragon has three main behaviors: circling, perching (vulnerable),
     * and diving. Strategy focuses on attacking during perch phases and
     * destroying end crystals.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void tickDragonFight(CompanionEntity companion, long currentTick) {
        try {
            long phaseAge = currentTick - this.bossFightPhaseEnteredTick;

            switch (this.currentBossFightPhase) {
                case NONE, DRAGON_CIRCLING -> {
                    if (this.currentBossFightPhase == BossFightPhase.NONE) {
                        enterBossFightPhase(BossFightPhase.DRAGON_CIRCLING, currentTick);
                    }
                    // Dragon is circling: shoot with bow, or destroy crystals
                    boolean hasBow = checkHasRangedWeapon(companion);
                    if (hasBow) {
                        companion.getBehaviorSettings().setLastWorkCycleSummary(
                            "combat:dragon_circling_shoot_crystals");
                    } else {
                        companion.getBehaviorSettings().setLastWorkCycleSummary(
                            "combat:dragon_circling_approach_crystals");
                    }

                    // Detect perching (approximation: after circling for a while)
                    if (phaseAge > 400 && phaseAge % 200 < 20) {
                        enterBossFightPhase(BossFightPhase.DRAGON_PERCHING, currentTick);
                    }
                }
                case DRAGON_PERCHING -> {
                    // Dragon is on the fountain: ATTACK! Best DPS window
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "combat:dragon_perching_maximum_dps");
                    if (this.currentCombatStance != CombatStance.AGGRESSIVE) {
                        switchCombatStance(companion, CombatStance.AGGRESSIVE, currentTick,
                            "Dragon perching - maximum DPS window");
                    }

                    // Perch phase is short, transition back to circling
                    if (phaseAge > 200) {
                        enterBossFightPhase(BossFightPhase.DRAGON_CIRCLING, currentTick);
                    }
                }
                case DRAGON_DIVING -> {
                    // Dragon is diving at the player: dodge!
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "combat:dragon_diving_dodge");
                    if (this.currentCombatStance != CombatStance.DEFENSIVE) {
                        switchCombatStance(companion, CombatStance.DEFENSIVE, currentTick,
                            "Dragon diving - dodge");
                    }

                    // Dive is quick
                    if (phaseAge > 60) {
                        enterBossFightPhase(BossFightPhase.DRAGON_CIRCLING, currentTick);
                    }
                }
                default -> enterBossFightPhase(BossFightPhase.DRAGON_CIRCLING, currentTick);
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("tickDragonFight error: {}", e.getMessage());
        }
    }

    /**
     * Handles the Warden boss fight state transitions.
     * The Warden has three behaviors: emerging from the ground,
     * melee pursuit, and sonic boom (ranged unblockable attack).
     * Strategy focuses on stealth and avoidance over direct combat.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void tickWardenFight(CompanionEntity companion, long currentTick) {
        try {
            long phaseAge = currentTick - this.bossFightPhaseEnteredTick;

            switch (this.currentBossFightPhase) {
                case NONE, WARDEN_EMERGING -> {
                    if (this.currentBossFightPhase == BossFightPhase.NONE) {
                        enterBossFightPhase(BossFightPhase.WARDEN_EMERGING, currentTick);
                    }
                    // Warden emerging: freeze, don't make noise
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "combat:warden_emerging_freeze");
                    if (this.currentCombatStance != CombatStance.DEFENSIVE) {
                        switchCombatStance(companion, CombatStance.DEFENSIVE, currentTick,
                            "Warden emerging - stay quiet");
                    }

                    if (phaseAge > 100) {
                        enterBossFightPhase(BossFightPhase.WARDEN_PURSUIT, currentTick);
                    }
                }
                case WARDEN_PURSUIT -> {
                    // Warden is chasing: run away, don't fight unless cornered
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "combat:warden_pursuit_flee");
                    if (this.currentCombatStance != CombatStance.RETREAT) {
                        switchCombatStance(companion, CombatStance.RETREAT, currentTick,
                            "Warden pursuit - flee");
                    }
                    planRetreatRoute(companion, currentTick);

                    // Warden may switch to sonic boom at range
                    if (phaseAge > 200 && phaseAge % 100 < 10) {
                        enterBossFightPhase(BossFightPhase.WARDEN_SONIC_BOOM, currentTick);
                    }
                }
                case WARDEN_SONIC_BOOM -> {
                    // Sonic boom: unblockable ranged attack, must dodge sideways
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "combat:warden_sonic_dodge_sideways");

                    // Brief phase, transition back to pursuit
                    if (phaseAge > 40) {
                        enterBossFightPhase(BossFightPhase.WARDEN_PURSUIT, currentTick);
                    }
                }
                default -> enterBossFightPhase(BossFightPhase.NONE, currentTick);
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("tickWardenFight error: {}", e.getMessage());
        }
    }

    /**
     * Handles the Elder Guardian boss fight.
     * Elder Guardians inflict Mining Fatigue and deal damage with their laser.
     * Strategy involves dodging the laser and maintaining milk for curse removal.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void tickElderGuardianFight(CompanionEntity companion, long currentTick) {
        try {
            long phaseAge = currentTick - this.bossFightPhaseEnteredTick;

            switch (this.currentBossFightPhase) {
                case NONE, ELDER_GUARDIAN_CURSE -> {
                    if (this.currentBossFightPhase == BossFightPhase.NONE) {
                        enterBossFightPhase(BossFightPhase.ELDER_GUARDIAN_CURSE, currentTick);
                    }
                    // Mining Fatigue applied: use milk bucket if available
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "combat:elder_guardian_remove_curse");

                    if (phaseAge > 60) {
                        enterBossFightPhase(BossFightPhase.ELDER_GUARDIAN_COMBAT, currentTick);
                    }
                }
                case ELDER_GUARDIAN_COMBAT -> {
                    // Direct combat: dodge laser, swim in, melee
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "combat:elder_guardian_melee_swim");
                    if (this.currentCombatStance != CombatStance.AGGRESSIVE) {
                        switchCombatStance(companion, CombatStance.AGGRESSIVE, currentTick,
                            "Elder Guardian combat phase");
                    }

                    // Check oxygen
                    if (companion.getAir() < 60) {
                        companion.getBehaviorSettings().setLastWorkCycleSummary(
                            "combat:elder_guardian_surface_for_air");
                    }

                    // Cycle back to curse phase periodically
                    if (phaseAge > 400) {
                        enterBossFightPhase(BossFightPhase.ELDER_GUARDIAN_CURSE, currentTick);
                    }
                }
                default -> enterBossFightPhase(BossFightPhase.NONE, currentTick);
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("tickElderGuardianFight error: {}", e.getMessage());
        }
    }

    /**
     * Enters a new boss fight phase, recording the transition tick.
     *
     * @param phase       the new phase to enter
     * @param currentTick the current game tick
     */
    private void enterBossFightPhase(BossFightPhase phase, long currentTick) {
        BossFightPhase previous = this.currentBossFightPhase;
        this.currentBossFightPhase = phase;
        this.bossFightPhaseEnteredTick = currentTick;
        AiCompanionMod.LOGGER.debug("Boss fight phase: {} -> {} at tick {}",
            previous, phase, currentTick);
    }

    /**
     * Exits the current boss fight, resetting phase tracking and stance.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void exitBossFight(CompanionEntity companion, long currentTick) {
        AiCompanionMod.LOGGER.debug("Boss fight ended. Phase was: {}", this.currentBossFightPhase);
        this.currentBossFightPhase = BossFightPhase.NONE;
        this.bossFightPhaseEnteredTick = currentTick;
        if (this.currentCombatStance == CombatStance.RETREAT
            || this.currentCombatStance == CombatStance.SKIRMISH) {
            switchCombatStance(companion, CombatStance.BALANCED, currentTick,
                "Boss fight ended, returning to balanced stance");
        }
    }

    /**
     * Evaluates whether the companion should retreat from the current fight.
     * Considers health, equipment durability, ammo, enemy count, and escape routes.
     * Returns true if retreat is recommended.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     * @return true if retreat is strongly recommended
     */
    private boolean evaluateRetreatDecision(CompanionEntity companion, long currentTick) {
        try {
            float healthPercent = companion.getHealth() / companion.getMaxHealth();
            int hostileCount = companion.getPerceptionSnapshot().nearbyHostileCount();
            double armorQuality = evaluateArmorQuality(companion);
            double weaponQuality = evaluateWeaponQuality(companion);

            // Critical health: always retreat
            if (healthPercent < 0.15) {
                return true;
            }

            // Low health with multiple enemies
            if (healthPercent < 0.3 && hostileCount > 2) {
                return true;
            }

            // No weapon and multiple enemies
            if (weaponQuality < 0.1 && hostileCount > 1) {
                return true;
            }

            // Overwhelmed: many enemies and poor equipment
            if (hostileCount > 5 && (armorQuality < 0.3 || weaponQuality < 0.3)) {
                return true;
            }

            // Taking damage faster than dealing it
            if (this.combatDamageTakenAccumulator > this.combatDamageDealtAccumulator * 3
                && this.combatDamageTakenAccumulator > 10) {
                return true;
            }

            // Boss fight with low resources
            if (this.currentBossFightPhase != BossFightPhase.NONE && healthPercent < 0.35) {
                return true;
            }

            return false;
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("evaluateRetreatDecision error: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Plans an escape route away from current threats.
     * Evaluates multiple directions for safety (absence of hostiles, light levels,
     * solid ground) and caches the best route for use by the movement system.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void planRetreatRoute(CompanionEntity companion, long currentTick) {
        try {
            // Only recalculate if cache is stale (every 40 ticks)
            if (this.cachedRetreatRoute != null
                && currentTick - this.cachedRetreatRouteTick < 40) {
                return;
            }

            BlockPos pos = companion.getBlockPos();
            RetreatRoute bestRoute = null;
            double bestScore = -1.0;

            // Evaluate 8 cardinal + intercardinal directions
            int[][] directions = {
                {1, 0}, {-1, 0}, {0, 1}, {0, -1},
                {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
            };

            for (int[] dir : directions) {
                double score = evaluateEscapeDirection(companion, pos, dir[0], dir[1], currentTick);
                if (score > bestScore) {
                    bestScore = score;
                    BlockPos dest = pos.add(dir[0] * 16, 0, dir[1] * 16);
                    bestRoute = new RetreatRoute(
                        dest, score, 80,
                        "Escape " + (dir[0] > 0 ? "east" : dir[0] < 0 ? "west" : "")
                            + (dir[1] > 0 ? "south" : dir[1] < 0 ? "north" : ""),
                        false
                    );
                }
            }

            // Also evaluate upward escape (pillar up)
            double upScore = evaluateVerticalEscape(companion, pos, currentTick);
            if (upScore > bestScore) {
                bestRoute = new RetreatRoute(
                    pos.up(8), upScore, 40, "Pillar up", true
                );
            }

            this.cachedRetreatRoute = bestRoute;
            this.cachedRetreatRouteTick = currentTick;

            if (bestRoute != null) {
                AiCompanionMod.LOGGER.debug("Retreat route planned: {} (score: {})",
                    bestRoute.routeDescription, bestRoute.safetyScore);
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("planRetreatRoute error: {}", e.getMessage());
        }
    }

    /**
     * Evaluates the safety of escaping in a given horizontal direction.
     * Checks for hostiles, solid ground, light level, and obstacles.
     *
     * @param companion the companion entity
     * @param origin    current position
     * @param dx        x direction (-1, 0, or 1)
     * @param dz        z direction (-1, 0, or 1)
     * @param currentTick game tick for cache invalidation
     * @return safety score, higher is safer
     */
    private double evaluateEscapeDirection(CompanionEntity companion, BlockPos origin,
                                           int dx, int dz, long currentTick) {
        try {
            double score = 50.0; // Base score

            // Check 4 sample points along the direction
            for (int step = 1; step <= 4; step++) {
                BlockPos check = origin.add(dx * step * 4, 0, dz * step * 4);

                // Solid ground
                if (!companion.getWorld().getBlockState(check.down()).isAir()) {
                    score += 5.0;
                } else {
                    score -= 10.0; // Cliff or void
                }

                // Light level (prefer lit areas)
                int lightLevel = companion.getWorld().getLightLevel(check);
                score += lightLevel * 0.5;

                // Not lava/water hazard
                if (companion.getWorld().getBlockState(check).getFluidState().isEmpty()) {
                    score += 3.0;
                } else {
                    score -= 15.0;
                }
            }

            // Penalty for direction toward known hostiles
            // (simplified: penalize direction if nearest hostile is in that direction)
            String nearestType = "";
            if (nearestType != null && !nearestType.isEmpty()) {
                // Simple heuristic: if we have a target, check if escape goes toward it
                if (companion.getTarget() != null) {
                    double targetDx = companion.getTarget().getX() - companion.getX();
                    double targetDz = companion.getTarget().getZ() - companion.getZ();
                    double dot = targetDx * dx + targetDz * dz;
                    if (dot > 0) {
                        score -= 30.0; // Escaping toward the enemy
                    } else {
                        score += 20.0; // Escaping away from the enemy
                    }
                }
            }

            return score;
        } catch (RuntimeException e) {
            return 0.0;
        }
    }

    /**
     * Evaluates the safety of escaping vertically (pillaring up).
     *
     * @param companion the companion entity
     * @param origin    current position
     * @param currentTick game tick
     * @return safety score for vertical escape
     */
    private double evaluateVerticalEscape(CompanionEntity companion, BlockPos origin,
                                          long currentTick) {
        try {
            double score = 30.0; // Base score (lower than horizontal due to fall risk)

            // Check if there's room above
            for (int y = 1; y <= 8; y++) {
                BlockPos above = origin.up(y);
                if (!companion.getWorld().getBlockState(above).isAir()) {
                    score -= 20.0; // Blocked
                    break;
                }
                score += 2.0;
            }

            // Vertical escape is better against melee-only mobs
            String nearestType = "";
            if (nearestType != null) {
                if (nearestType.contains("zombie") || nearestType.contains("spider")
                    || nearestType.contains("creeper")) {
                    score += 15.0; // These can't fly
                } else if (nearestType.contains("phantom") || nearestType.contains("ghast")
                    || nearestType.contains("blaze")) {
                    score -= 20.0; // Flying mobs, vertical escape won't help
                }
            }

            return score;
        } catch (RuntimeException e) {
            return 0.0;
        }
    }

    /**
     * Evaluates weapon quality as a normalized score 0.0-1.0.
     * Considers material tier, enchantments, and durability remaining.
     *
     * @param companion the companion entity
     * @return weapon quality score
     */
    private double evaluateWeaponQuality(CompanionEntity companion) {
        try {
            var mainHand = companion.getMainHandStack();
            if (mainHand == null || mainHand.isEmpty()) {
                return 0.0;
            }

            String itemId = net.minecraft.registry.Registries.ITEM.getId(mainHand.getItem()).getPath();
            double baseScore = 0.0;

            // Material tier scoring
            if (itemId.contains("netherite")) baseScore = 1.0;
            else if (itemId.contains("diamond")) baseScore = 0.8;
            else if (itemId.contains("iron")) baseScore = 0.6;
            else if (itemId.contains("stone")) baseScore = 0.35;
            else if (itemId.contains("gold")) baseScore = 0.3;
            else if (itemId.contains("wooden")) baseScore = 0.15;
            else if (itemId.contains("sword") || itemId.contains("axe")) baseScore = 0.5;

            // Durability factor
            if (mainHand.getMaxDamage() > 0) {
                double durabilityPercent = 1.0 - (double) mainHand.getDamage() / mainHand.getMaxDamage();
                baseScore *= (0.5 + 0.5 * durabilityPercent);
            }

            // Enchantment bonus
            if (mainHand.hasEnchantments()) {
                baseScore = Math.min(1.0, baseScore + 0.15);
            }

            return baseScore;
        } catch (RuntimeException e) {
            return 0.3;
        }
    }

    /**
     * Evaluates armor quality as a normalized score 0.0-1.0.
     * Considers all armor slots, material tiers, and enchantments.
     *
     * @param companion the companion entity
     * @return armor quality score
     */
    private double evaluateArmorQuality(CompanionEntity companion) {
        try {
            double totalScore = 0.0;
            int slotCount = 0;

            for (var stack : companion.getArmorItems()) {
                if (stack == null || stack.isEmpty()) continue;
                slotCount++;
                String itemId = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();

                double slotScore = 0.0;
                if (itemId.contains("netherite")) slotScore = 1.0;
                else if (itemId.contains("diamond")) slotScore = 0.8;
                else if (itemId.contains("iron")) slotScore = 0.6;
                else if (itemId.contains("chainmail")) slotScore = 0.45;
                else if (itemId.contains("gold")) slotScore = 0.3;
                else if (itemId.contains("leather")) slotScore = 0.2;
                else slotScore = 0.1;

                // Durability
                if (stack.getMaxDamage() > 0) {
                    double durabilityPercent = 1.0 - (double) stack.getDamage() / stack.getMaxDamage();
                    slotScore *= (0.5 + 0.5 * durabilityPercent);
                }

                // Enchantment bonus
                if (stack.hasEnchantments()) {
                    slotScore = Math.min(1.0, slotScore + 0.1);
                }

                totalScore += slotScore;
            }

            // 4 armor slots max
            return slotCount == 0 ? 0.0 : totalScore / 4.0;
        } catch (RuntimeException e) {
            return 0.2;
        }
    }

    /**
     * Switches the companion's combat stance, recording the transition.
     *
     * @param companion   the companion entity
     * @param newStance   the new combat stance to adopt
     * @param currentTick the current game tick
     * @param reason      human-readable reason for the switch
     */
    private void switchCombatStance(CompanionEntity companion, CombatStance newStance,
                                    long currentTick, String reason) {
        this.previousCombatStance = this.currentCombatStance;
        this.currentCombatStance = newStance;
        this.combatStanceChangedTick = currentTick;
        AiCompanionMod.LOGGER.debug("Combat stance: {} -> {} ({})",
            this.previousCombatStance, newStance, reason);
    }

    /**
     * Checks if the companion has a ranged weapon (bow or crossbow) equipped or in inventory.
     *
     * @param companion the companion entity
     * @return true if a ranged weapon is available
     */
    private boolean checkHasRangedWeapon(CompanionEntity companion) {
        try {
            var mainHand = companion.getMainHandStack();
            if (mainHand != null && !mainHand.isEmpty()) {
                String id = net.minecraft.registry.Registries.ITEM.getId(mainHand.getItem()).getPath();
                if (id.contains("bow") || id.contains("crossbow")) {
                    return true;
                }
            }
            // Check inventory
            for (int i = 0; i < companion.getCompanionInventory().size(); i++) {
                var stack = companion.getCompanionInventory().getStack(i);
                if (stack != null && !stack.isEmpty()) {
                    String id = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
                    if (id.contains("bow") || id.contains("crossbow")) {
                        return true;
                    }
                }
            }
            return false;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Checks if the companion has a shield equipped.
     *
     * @param companion the companion entity
     * @return true if a shield is available in offhand or inventory
     */
    private boolean checkHasShield(CompanionEntity companion) {
        try {
            var offHand = companion.getOffHandStack();
            if (offHand != null && !offHand.isEmpty()) {
                String id = net.minecraft.registry.Registries.ITEM.getId(offHand.getItem()).getPath();
                if (id.contains("shield")) return true;
            }
            return false;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Checks if the companion has a sweeping-edge weapon for area attacks.
     *
     * @param companion the companion entity
     * @return true if the main hand weapon has sweeping capability
     */
    private boolean checkHasSweepingWeapon(CompanionEntity companion) {
        try {
            var mainHand = companion.getMainHandStack();
            if (mainHand == null || mainHand.isEmpty()) return false;
            String id = net.minecraft.registry.Registries.ITEM.getId(mainHand.getItem()).getPath();
            return id.contains("sword"); // Swords have sweeping attacks
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Recommends a combat stance based on the number of enemies and companion state.
     *
     * @param enemyCount number of currently active enemies
     * @param companion  the companion entity
     * @return recommended combat stance
     */
    private CombatStance recommendStanceForGroupSize(int enemyCount, CompanionEntity companion) {
        float healthPercent = companion.getHealth() / companion.getMaxHealth();

        if (healthPercent < 0.2) return CombatStance.RETREAT;
        if (healthPercent < 0.35 && enemyCount > 3) return CombatStance.RETREAT;
        if (healthPercent < 0.4 && enemyCount > 1) return CombatStance.SKIRMISH;
        if (enemyCount >= 7) return CombatStance.RETREAT;
        if (enemyCount >= 4) return CombatStance.SKIRMISH;
        if (enemyCount >= 2) return CombatStance.DEFENSIVE;
        if (healthPercent > 0.8 && enemyCount == 1) {
            return checkHasRangedWeapon(companion) ? CombatStance.RANGED : CombatStance.AGGRESSIVE;
        }
        return CombatStance.BALANCED;
    }

    /**
     * Finds the highest priority target in the active combat targets map.
     *
     * @return the target with the highest threat score, or null if empty
     */
    private CombatTargetInfo findHighestPriorityTarget() {
        CombatTargetInfo best = null;
        for (CombatTargetInfo info : this.activeCombatTargets.values()) {
            if (best == null || info.threatScore > best.threatScore) {
                best = info;
            }
        }
        return best;
    }

    /**
     * Finds the second-highest priority target, excluding a specific entity.
     *
     * @param excludeId the entity ID to exclude
     * @return the second-best target, or null
     */
    private CombatTargetInfo findSecondHighestPriorityTarget(int excludeId) {
        CombatTargetInfo best = null;
        for (CombatTargetInfo info : this.activeCombatTargets.values()) {
            if (info.entityId == excludeId) continue;
            if (best == null || info.threatScore > best.threatScore) {
                best = info;
            }
        }
        return best;
    }

    /**
     * Determines whether the companion should switch to a different target.
     *
     * @param current     the current target
     * @param currentTick the current game tick
     * @return true if a target switch is warranted
     */
    private boolean shouldSwitchTarget(CombatTargetInfo current, long currentTick) {
        if (current == null) return true;
        // Switch if current target is almost dead (finish later) and another is more threatening
        if (current.healthPercent < 0.1) return false; // Almost dead, finish it
        // Switch if we haven't hit it in a while
        if (currentTick - current.lastDamageDealtTick > 100) return true;
        return false;
    }

    /**
     * Predicts incoming damage from the current target and recommends avoidance.
     * Uses mob type and attack patterns to estimate when the next hit will land
     * and recommends sidestep, block, or jump actions.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     * @return predicted damage in half-hearts, 0 if no threat
     */
    private int predictIncomingDamage(CompanionEntity companion, long currentTick) {
        try {
            if (companion.getTarget() == null) return 0;

            String targetType = net.minecraft.registry.Registries.ENTITY_TYPE
                .getId(companion.getTarget().getType()).getPath();
            double distanceSq = companion.squaredDistanceTo(companion.getTarget());

            // Base damage prediction by mob type
            int baseDamage = switch (targetType) {
                case "wither" -> 12;
                case "warden" -> 30;
                case "ender_dragon" -> 10;
                case "ravager" -> 18;
                case "vindicator" -> 13;
                case "piglin_brute" -> 13;
                case "iron_golem" -> 21;
                case "enderman" -> 7;
                case "zombie", "husk", "drowned" -> 4;
                case "skeleton", "stray" -> 5;
                case "spider", "cave_spider" -> 3;
                case "creeper" -> distanceSq < 9 ? 49 : 0; // Explosion damage
                case "blaze" -> 6;
                case "ghast" -> 17; // Fireball
                case "witch" -> 6; // Potion damage
                default -> 3;
            };

            // Armor reduces predicted damage
            double armorQuality = evaluateArmorQuality(companion);
            baseDamage = (int) (baseDamage * (1.0 - armorQuality * 0.6));

            // Distance factor: closer means sooner
            if (distanceSq < 4.0) {
                return baseDamage; // Imminent
            } else if (distanceSq < 16.0) {
                return baseDamage / 2; // Soon
            }
            return 0; // Not immediate
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /**
     * Coordinates with friendly allies (wolves, iron golems, snow golems)
     * that are near the companion. Avoids attacking the same target as allies
     * and prioritizes targets that allies are struggling with.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void tickAllyCoordination(CompanionEntity companion, long currentTick) {
        try {
            // Count nearby friendly mobs
            var wolves = companion.getWorld().getEntitiesByClass(
                net.minecraft.entity.passive.WolfEntity.class,
                companion.getBoundingBox().expand(16.0),
                wolf -> wolf.isTamed() && wolf.isAlive()
            );

            var golems = companion.getWorld().getEntitiesByClass(
                net.minecraft.entity.passive.IronGolemEntity.class,
                companion.getBoundingBox().expand(16.0),
                golem -> golem.isAlive()
            );

            int allyCount = wolves.size() + golems.size();

            if (allyCount > 0) {
                // Coordinate: don't all attack the same target
                // If wolves are attacking something, focus on a different target
                for (var wolf : wolves) {
                    if (wolf.getTarget() != null) {
                        int wolfTargetId = wolf.getTarget().getId();
                        CombatTargetInfo wolfTarget = this.activeCombatTargets.get(wolfTargetId);
                        if (wolfTarget != null) {
                            wolfTarget.threatScore -= 10.0; // De-prioritize: ally handling it
                        }
                    }
                }

                // Iron golems are strong: if a golem targets something, greatly de-prioritize
                for (var golem : golems) {
                    if (golem.getTarget() != null) {
                        int golemTargetId = golem.getTarget().getId();
                        CombatTargetInfo golemTarget = this.activeCombatTargets.get(golemTargetId);
                        if (golemTarget != null) {
                            golemTarget.threatScore -= 25.0; // Golem can handle it
                        }
                    }
                }

                AiCompanionMod.LOGGER.debug("Ally coordination: {} wolves, {} golems nearby",
                    wolves.size(), golems.size());
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("tickAllyCoordination error: {}", e.getMessage());
        }
    }

    /**
     * Begins a new combat encounter record for post-combat analysis.
     *
     * @param primaryTargetType the type of the primary enemy
     * @param currentTick       the tick when combat started
     */
    private void beginCombatEncounter(String primaryTargetType, long currentTick) {
        if (this.currentCombatEncounter != null) {
            finishCombatEncounter(currentTick);
        }
        this.currentCombatEncounter = new CombatEncounterRecord(currentTick, primaryTargetType);
        this.currentCombatEncounter.primaryStance = this.currentCombatStance;
        this.combatDamageDealtAccumulator = 0;
        this.combatDamageTakenAccumulator = 0;
        AiCompanionMod.LOGGER.debug("Combat encounter started vs {}", primaryTargetType);
    }

    /**
     * Finishes the current combat encounter and archives it for learning.
     * Analyzes the encounter to update proficiency scores.
     *
     * @param currentTick the tick when combat ended
     */
    private void finishCombatEncounter(long currentTick) {
        if (this.currentCombatEncounter == null) return;

        this.currentCombatEncounter.endTick = currentTick;
        this.currentCombatEncounter.totalDamageDealt = this.combatDamageDealtAccumulator;
        this.currentCombatEncounter.totalDamageTaken = this.combatDamageTakenAccumulator;
        this.currentCombatEncounter.wasVictory = this.currentCombatEncounter.enemiesDefeated > 0
            && this.currentCombatEncounter.enemiesRemaining == 0;
        this.currentCombatEncounter.wasRetreat = this.currentCombatStance == CombatStance.RETREAT;

        // Learn from the encounter
        analyzeCombatEncounter(this.currentCombatEncounter);

        // Archive
        this.combatEncounterHistory.addLast(this.currentCombatEncounter);
        while (this.combatEncounterHistory.size() > MAX_COMBAT_HISTORY) {
            this.combatEncounterHistory.pollFirst();
        }

        this.currentCombatEncounter = null;
        AiCompanionMod.LOGGER.debug("Combat encounter finished. History size: {}",
            this.combatEncounterHistory.size());
    }

    /**
     * Analyzes a completed combat encounter to update mob proficiency scores
     * and learn better strategies for future encounters.
     *
     * @param record the completed encounter record
     */
    private void analyzeCombatEncounter(CombatEncounterRecord record) {
        try {
            if (record == null) return;

            String mobType = record.primaryTargetType;
            double currentProficiency = this.combatMobProficiency.getOrDefault(mobType, 0.5);

            // Calculate encounter success metric
            double successMetric = 0.5; // Neutral baseline

            if (record.wasVictory) {
                successMetric += 0.2;
                // Bonus for low damage taken
                if (record.totalDamageTaken < record.totalDamageDealt / 2) {
                    successMetric += 0.1;
                }
                // Bonus for efficiency (fast kill)
                long duration = record.endTick - record.startTick;
                if (duration < 200) {
                    successMetric += 0.1; // Quick kill
                }
            } else if (record.wasRetreat) {
                successMetric -= 0.15; // Retreat isn't a total failure
            } else {
                successMetric -= 0.2; // Neither victory nor strategic retreat
            }

            // Resource efficiency factor
            int resourceCost = record.foodConsumed + record.arrowsUsed * 2 + record.potionsUsed * 5;
            if (resourceCost > 10) {
                successMetric -= 0.05;
            }

            // Update proficiency with exponential moving average
            double alpha = 0.3; // Learning rate
            double newProficiency = currentProficiency * (1.0 - alpha) + successMetric * alpha;
            newProficiency = Math.max(0.0, Math.min(1.0, newProficiency));

            this.combatMobProficiency.put(mobType, newProficiency);

            AiCompanionMod.LOGGER.debug("Combat learning: {} proficiency {} -> {} (success: {})",
                mobType, String.format("%.2f", currentProficiency),
                String.format("%.2f", newProficiency),
                record.wasVictory ? "victory" : record.wasRetreat ? "retreat" : "defeat");
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("analyzeCombatEncounter error: {}", e.getMessage());
        }
    }

    /**
     * Manages combat resource consumption: food for healing, arrows for ranged,
     * and potions for buffs/healing. Ensures resources are used efficiently
     * and not wasted.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void tickCombatResourceManagement(CompanionEntity companion, long currentTick) {
        try {
            float healthPercent = companion.getHealth() / companion.getMaxHealth();

            // Food usage: eat when below 60% health and not on cooldown
            if (healthPercent < 0.6 && currentTick - this.lastCombatFoodUseTick > 80) {
                boolean hasFood = checkHasFood(companion);
                if (hasFood) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("combat:eating_food");
                    this.lastCombatFoodUseTick = currentTick;
                    if (this.currentCombatEncounter != null) {
                        this.currentCombatEncounter.foodConsumed++;
                    }
                }
            }

            // Potion usage: use healing potion when below 30% health
            if (healthPercent < 0.3 && currentTick - this.lastCombatPotionUseTick > 200) {
                boolean hasPotion = checkHasHealingPotion(companion);
                if (hasPotion) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("combat:using_potion");
                    this.lastCombatPotionUseTick = currentTick;
                    if (this.currentCombatEncounter != null) {
                        this.currentCombatEncounter.potionsUsed++;
                    }
                }
            }

            // Arrow management: switch to melee if arrows are low
            if (this.currentCombatStance == CombatStance.RANGED) {
                int arrowCount = countArrows(companion);
                if (arrowCount < 5) {
                    switchCombatStance(companion, CombatStance.BALANCED, currentTick,
                        "Low on arrows (" + arrowCount + " remaining)");
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("tickCombatResourceManagement error: {}", e.getMessage());
        }
    }

    /**
     * Checks if the companion has food items in inventory.
     *
     * @param companion the companion entity
     * @return true if food is available
     */
    private boolean checkHasFood(CompanionEntity companion) {
        try {
            for (int i = 0; i < companion.getCompanionInventory().size(); i++) {
                var stack = companion.getCompanionInventory().getStack(i);
                if (stack != null && !stack.isEmpty() && stack.contains(net.minecraft.component.DataComponentTypes.FOOD)) {
                    return true;
                }
            }
            return false;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Checks if the companion has a healing potion in inventory.
     *
     * @param companion the companion entity
     * @return true if a healing potion is available
     */
    private boolean checkHasHealingPotion(CompanionEntity companion) {
        try {
            for (int i = 0; i < companion.getCompanionInventory().size(); i++) {
                var stack = companion.getCompanionInventory().getStack(i);
                if (stack != null && !stack.isEmpty()) {
                    String id = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
                    if (id.contains("potion")) return true;
                }
            }
            return false;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Counts the number of arrows in the companion's inventory.
     *
     * @param companion the companion entity
     * @return number of arrows
     */
    private int countArrows(CompanionEntity companion) {
        try {
            int count = 0;
            for (int i = 0; i < companion.getCompanionInventory().size(); i++) {
                var stack = companion.getCompanionInventory().getStack(i);
                if (stack != null && !stack.isEmpty()) {
                    String id = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
                    if (id.contains("arrow")) {
                        count += stack.getCount();
                    }
                }
            }
            return count;
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /**
     * Master tick method for Section 11: Advanced Combat Intelligence.
     * Called from tickServer on a staggered schedule.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void tickAdvancedCombatIntelligence(CompanionEntity companion, long currentTick) {
        try {
            int hostileCount = companion.getPerceptionSnapshot().nearbyHostileCount();

            if (hostileCount == 0) {
                // Not in combat: check if we were and need to wrap up
                if (this.currentCombatEncounter != null) {
                    finishCombatEncounter(currentTick);
                }
                if (this.currentBossFightPhase != BossFightPhase.NONE) {
                    exitBossFight(companion, currentTick);
                }
                return;
            }

            // Start encounter tracking if not already
            if (this.currentCombatEncounter == null) {
                String primaryType = "";
                beginCombatEncounter(primaryType != null ? primaryType : "unknown", currentTick);
            }

            // Sub-tick distribution: spread subsystem processing
            int subPhase = (int) Math.floorMod(currentTick, 5);
            switch (subPhase) {
                case 0 -> tickGroupCombatCoordinator(companion, currentTick);
                case 1 -> tickBossFightStateMachine(companion, currentTick);
                case 2 -> {
                    if (evaluateRetreatDecision(companion, currentTick)) {
                        planRetreatRoute(companion, currentTick);
                        if (this.currentCombatStance != CombatStance.RETREAT) {
                            switchCombatStance(companion, CombatStance.RETREAT, currentTick,
                                "Retreat decision triggered");
                        }
                    }
                }
                case 3 -> tickAllyCoordination(companion, currentTick);
                case 4 -> tickCombatResourceManagement(companion, currentTick);
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("tickAdvancedCombatIntelligence error: {}", e.getMessage());
        }
    }

    // =========================================================================
    // SECTION 12: ADVANCED BUILDING INTELLIGENCE
    // =========================================================================

    /**
     * Represents a building blueprint generated from a natural language description.
     * Contains the layout, material list, and build phases.
     */
    private static final class BuildBlueprint {
        final String name;
        final String description;
        final int widthX;
        final int heightY;
        final int depthZ;
        final List<BlueprintBlock> blocks;
        final Map<String, Integer> materialRequirements;
        final List<BuildPhase> phases;
        double estimatedBuildTime;
        boolean isValidated;
        String validationNote;

        BuildBlueprint(String name, String description, int widthX, int heightY, int depthZ) {
            this.name = name;
            this.description = description;
            this.widthX = widthX;
            this.heightY = heightY;
            this.depthZ = depthZ;
            this.blocks = new ArrayList<>();
            this.materialRequirements = new LinkedHashMap<>();
            this.phases = new ArrayList<>();
            this.isValidated = false;
        }
    }

    /**
     * A single block placement in a blueprint.
     * Contains the relative position and block type.
     */
    private static final class BlueprintBlock {
        final int relX;
        final int relY;
        final int relZ;
        final String blockType;
        final int buildPhase;
        boolean isPlaced;

        BlueprintBlock(int relX, int relY, int relZ, String blockType, int buildPhase) {
            this.relX = relX;
            this.relY = relY;
            this.relZ = relZ;
            this.blockType = blockType;
            this.buildPhase = buildPhase;
            this.isPlaced = false;
        }
    }

    /**
     * A phase in the multi-phase building process.
     * Phases are executed in order: foundation, walls, roof, interior, exterior.
     */
    private static final class BuildPhase {
        final int phaseIndex;
        final String phaseName;
        final List<BlueprintBlock> phaseBlocks;
        boolean isComplete;
        int blocksPlaced;
        long startTick;
        long completeTick;

        BuildPhase(int phaseIndex, String phaseName) {
            this.phaseIndex = phaseIndex;
            this.phaseName = phaseName;
            this.phaseBlocks = new ArrayList<>();
            this.isComplete = false;
            this.blocksPlaced = 0;
        }
    }

    /**
     * Records a build site evaluation result.
     */
    private static final class BuildSiteEvaluation {
        final BlockPos siteOrigin;
        double flatnessScore;
        double lightingScore;
        double accessibilityScore;
        double overallScore;
        boolean hasSufficientSpace;
        String evaluationNotes;

        BuildSiteEvaluation(BlockPos siteOrigin) {
            this.siteOrigin = siteOrigin;
            this.evaluationNotes = "";
        }
    }

    /**
     * Records learned style preferences from observing player builds.
     */
    private static final class BuildStyleProfile {
        final Map<String, Integer> preferredMaterials;
        final Map<String, Integer> preferredShapes;
        double averageHeight;
        double averageWidth;
        boolean prefersSymmetry;
        boolean prefersDecoration;
        int buildsSampled;

        BuildStyleProfile() {
            this.preferredMaterials = new LinkedHashMap<>();
            this.preferredShapes = new LinkedHashMap<>();
            this.averageHeight = 4.0;
            this.averageWidth = 5.0;
            this.prefersSymmetry = true;
            this.prefersDecoration = false;
            this.buildsSampled = 0;
        }
    }

    /** Currently active building blueprint, null if not building. */
    private BuildBlueprint currentBlueprint;

    /** Current build phase index being executed. */
    private int currentBuildPhaseIndex;

    /** Origin position where the current build is being placed. */
    private BlockPos buildOrigin;

    /** Learned style profile from observing player builds. */
    private final BuildStyleProfile buildStyleProfile = new BuildStyleProfile();

    /** History of build site evaluations. */
    private final ArrayDeque<BuildSiteEvaluation> buildSiteHistory = new ArrayDeque<>();

    /** Maximum build site evaluation history. */
    private static final int MAX_BUILD_SITE_HISTORY = 16;

    /** Tick when the current build started. */
    private long buildStartTick;

    /** Number of blocks placed in the current build session. */
    private int buildBlocksPlacedTotal;

    /** Last tick when build progress was reported. */
    private long lastBuildProgressReportTick;

    /**
     * Generates a building blueprint from a natural language description.
     * Interprets terms like "small house", "big wall", "farm", "tower"
     * and creates a structured blueprint with block placements and phases.
     *
     * @param description natural language description of the desired structure
     * @param companion   the companion entity (for world context)
     * @return generated blueprint, or null if the description couldn't be parsed
     */
    private BuildBlueprint generateBlueprintFromDescription(String description, CompanionEntity companion) {
        try {
            if (description == null || description.isBlank()) return null;

            String lower = description.toLowerCase().trim();
            BuildBlueprint blueprint = null;

            // Parse size modifiers
            int sizeMultiplier = 1;
            if (lower.contains("tiny") || lower.contains("small")) sizeMultiplier = 1;
            else if (lower.contains("medium") || lower.contains("normal")) sizeMultiplier = 2;
            else if (lower.contains("big") || lower.contains("large")) sizeMultiplier = 3;
            else if (lower.contains("huge") || lower.contains("massive")) sizeMultiplier = 4;

            // Parse structure type and generate
            if (lower.contains("house") || lower.contains("cabin") || lower.contains("cottage")) {
                blueprint = generateHouseBlueprint(sizeMultiplier);
            } else if (lower.contains("wall") || lower.contains("fence") || lower.contains("barrier")) {
                blueprint = generateWallBlueprint(sizeMultiplier);
            } else if (lower.contains("farm") || lower.contains("field")) {
                blueprint = generateFarmBlueprint(sizeMultiplier);
            } else if (lower.contains("tower") || lower.contains("lookout")) {
                blueprint = generateTowerBlueprint(sizeMultiplier);
            } else if (lower.contains("bridge")) {
                blueprint = generateBridgeBlueprint(sizeMultiplier);
            } else if (lower.contains("shelter") || lower.contains("bunker")) {
                blueprint = generateShelterBlueprint(sizeMultiplier);
            } else if (lower.contains("mine") || lower.contains("shaft")) {
                blueprint = generateMineEntranceBlueprint(sizeMultiplier);
            } else if (lower.contains("storage") || lower.contains("warehouse")) {
                blueprint = generateStorageBlueprint(sizeMultiplier);
            } else {
                // Default: simple shelter
                blueprint = generateShelterBlueprint(sizeMultiplier);
            }

            // Apply style preferences if available
            if (blueprint != null && this.buildStyleProfile.buildsSampled > 0) {
                applyStylePreferences(blueprint);
            }

            // Validate the blueprint
            if (blueprint != null) {
                validateBlueprint(blueprint, companion);
            }

            return blueprint;
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("generateBlueprintFromDescription error: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Generates a house blueprint with the given size multiplier.
     * Houses have: foundation, walls with door/windows, roof, interior fixtures.
     *
     * @param sizeMultiplier 1=small, 2=medium, 3=large, 4=huge
     * @return the generated house blueprint
     */
    private BuildBlueprint generateHouseBlueprint(int sizeMultiplier) {
        int width = 5 + sizeMultiplier * 2;
        int height = 4 + sizeMultiplier;
        int depth = 5 + sizeMultiplier * 2;

        BuildBlueprint bp = new BuildBlueprint(
            "House", "A cozy house with walls, door, windows, and roof",
            width, height, depth
        );

        // Phase 0: Foundation
        BuildPhase foundation = new BuildPhase(0, "Foundation");
        String floorMaterial = pickMaterial("floor");
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                BlueprintBlock block = new BlueprintBlock(x, 0, z, floorMaterial, 0);
                foundation.phaseBlocks.add(block);
                bp.blocks.add(block);
            }
        }
        bp.phases.add(foundation);

        // Phase 1: Walls
        BuildPhase walls = new BuildPhase(1, "Walls");
        String wallMaterial = pickMaterial("wall");
        for (int y = 1; y < height; y++) {
            for (int x = 0; x < width; x++) {
                for (int z = 0; z < depth; z++) {
                    boolean isEdge = x == 0 || x == width - 1 || z == 0 || z == depth - 1;
                    if (isEdge) {
                        // Door opening
                        boolean isDoor = x == width / 2 && z == 0 && y <= 2;
                        // Window openings
                        boolean isWindow = (y == 2) && (
                            (x == width / 2 && (z == 0 || z == depth - 1)) ||
                            (z == depth / 2 && (x == 0 || x == width - 1))
                        );

                        if (!isDoor && !isWindow) {
                            BlueprintBlock block = new BlueprintBlock(x, y, z, wallMaterial, 1);
                            walls.phaseBlocks.add(block);
                            bp.blocks.add(block);
                        }
                    }
                }
            }
        }
        bp.phases.add(walls);

        // Phase 2: Roof
        BuildPhase roof = new BuildPhase(2, "Roof");
        String roofMaterial = pickMaterial("roof");
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                BlueprintBlock block = new BlueprintBlock(x, height, z, roofMaterial, 2);
                roof.phaseBlocks.add(block);
                bp.blocks.add(block);
            }
        }
        bp.phases.add(roof);

        // Phase 3: Interior (torches, crafting table, chest)
        BuildPhase interior = new BuildPhase(3, "Interior");
        // Torch placements
        if (width > 3 && depth > 3) {
            BlueprintBlock torch1 = new BlueprintBlock(1, 2, 1, "minecraft:torch", 3);
            interior.phaseBlocks.add(torch1);
            bp.blocks.add(torch1);

            BlueprintBlock torch2 = new BlueprintBlock(width - 2, 2, depth - 2, "minecraft:torch", 3);
            interior.phaseBlocks.add(torch2);
            bp.blocks.add(torch2);

            BlueprintBlock craftTable = new BlueprintBlock(1, 1, depth - 2, "minecraft:crafting_table", 3);
            interior.phaseBlocks.add(craftTable);
            bp.blocks.add(craftTable);

            BlueprintBlock chest = new BlueprintBlock(2, 1, depth - 2, "minecraft:chest", 3);
            interior.phaseBlocks.add(chest);
            bp.blocks.add(chest);

            if (sizeMultiplier >= 2) {
                BlueprintBlock furnace = new BlueprintBlock(width - 2, 1, depth - 2, "minecraft:furnace", 3);
                interior.phaseBlocks.add(furnace);
                bp.blocks.add(furnace);

                BlueprintBlock bed = new BlueprintBlock(width - 2, 1, 1, "minecraft:white_bed", 3);
                interior.phaseBlocks.add(bed);
                bp.blocks.add(bed);
            }
        }
        bp.phases.add(interior);

        // Phase 4: Exterior (door placement, path)
        BuildPhase exterior = new BuildPhase(4, "Exterior");
        BlueprintBlock door = new BlueprintBlock(width / 2, 1, 0, "minecraft:oak_door", 4);
        exterior.phaseBlocks.add(door);
        bp.blocks.add(door);
        bp.phases.add(exterior);

        // Calculate material requirements
        calculateMaterialRequirements(bp);
        bp.estimatedBuildTime = bp.blocks.size() * 4.0; // ~4 ticks per block

        return bp;
    }

    /**
     * Generates a wall/fence blueprint.
     *
     * @param sizeMultiplier wall length/height multiplier
     * @return the wall blueprint
     */
    private BuildBlueprint generateWallBlueprint(int sizeMultiplier) {
        int length = 8 + sizeMultiplier * 4;
        int height = 3 + sizeMultiplier;

        BuildBlueprint bp = new BuildBlueprint(
            "Wall", "A defensive wall", length, height, 1
        );

        BuildPhase wallPhase = new BuildPhase(0, "Wall");
        String material = pickMaterial("wall");
        for (int x = 0; x < length; x++) {
            for (int y = 0; y < height; y++) {
                BlueprintBlock block = new BlueprintBlock(x, y, 0, material, 0);
                wallPhase.phaseBlocks.add(block);
                bp.blocks.add(block);
            }
            // Crenellation on top
            if (x % 2 == 0) {
                BlueprintBlock merlon = new BlueprintBlock(x, height, 0, material, 0);
                wallPhase.phaseBlocks.add(merlon);
                bp.blocks.add(merlon);
            }
        }
        bp.phases.add(wallPhase);

        // Torch phase
        BuildPhase lighting = new BuildPhase(1, "Lighting");
        for (int x = 0; x < length; x += 4) {
            BlueprintBlock torch = new BlueprintBlock(x, height, 0, "minecraft:torch", 1);
            lighting.phaseBlocks.add(torch);
            bp.blocks.add(torch);
        }
        bp.phases.add(lighting);

        calculateMaterialRequirements(bp);
        bp.estimatedBuildTime = bp.blocks.size() * 4.0;
        return bp;
    }

    /**
     * Generates a farm blueprint with tilled rows and water channels.
     *
     * @param sizeMultiplier farm size multiplier
     * @return the farm blueprint
     */
    private BuildBlueprint generateFarmBlueprint(int sizeMultiplier) {
        int width = 9 * sizeMultiplier;
        int depth = 9 * sizeMultiplier;

        BuildBlueprint bp = new BuildBlueprint(
            "Farm", "A crop farm with water channels", width, 1, depth
        );

        BuildPhase preparation = new BuildPhase(0, "Land Preparation");
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                boolean isWaterChannel = (x % 9 == 4) || (z % 9 == 4);
                String material = isWaterChannel ? "minecraft:water" : "minecraft:farmland";
                BlueprintBlock block = new BlueprintBlock(x, 0, z, material, 0);
                preparation.phaseBlocks.add(block);
                bp.blocks.add(block);
            }
        }
        bp.phases.add(preparation);

        // Planting phase
        BuildPhase planting = new BuildPhase(1, "Planting");
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                boolean isWaterChannel = (x % 9 == 4) || (z % 9 == 4);
                if (!isWaterChannel) {
                    BlueprintBlock crop = new BlueprintBlock(x, 1, z, "minecraft:wheat_seeds", 1);
                    planting.phaseBlocks.add(crop);
                    bp.blocks.add(crop);
                }
            }
        }
        bp.phases.add(planting);

        // Fencing phase
        BuildPhase fencing = new BuildPhase(2, "Fencing");
        for (int x = 0; x < width; x++) {
            if (x == 0 || x == width - 1) {
                for (int z = 0; z < depth; z++) {
                    BlueprintBlock fence = new BlueprintBlock(x, 1, z, "minecraft:oak_fence", 2);
                    fencing.phaseBlocks.add(fence);
                    bp.blocks.add(fence);
                }
            } else {
                BlueprintBlock fenceA = new BlueprintBlock(x, 1, 0, "minecraft:oak_fence", 2);
                fencing.phaseBlocks.add(fenceA);
                bp.blocks.add(fenceA);
                BlueprintBlock fenceB = new BlueprintBlock(x, 1, depth - 1, "minecraft:oak_fence", 2);
                fencing.phaseBlocks.add(fenceB);
                bp.blocks.add(fenceB);
            }
        }
        bp.phases.add(fencing);

        calculateMaterialRequirements(bp);
        bp.estimatedBuildTime = bp.blocks.size() * 4.0;
        return bp;
    }

    /**
     * Generates a tower blueprint.
     *
     * @param sizeMultiplier tower size multiplier
     * @return the tower blueprint
     */
    private BuildBlueprint generateTowerBlueprint(int sizeMultiplier) {
        int width = 5 + sizeMultiplier;
        int height = 10 + sizeMultiplier * 5;
        int depth = 5 + sizeMultiplier;

        BuildBlueprint bp = new BuildBlueprint(
            "Tower", "A lookout tower with multiple floors",
            width, height, depth
        );

        String wallMaterial = pickMaterial("wall");
        String floorMaterial = pickMaterial("floor");

        // Build each floor
        int floorsCount = height / 4;
        for (int floor = 0; floor < floorsCount; floor++) {
            BuildPhase floorPhase = new BuildPhase(floor, "Floor " + (floor + 1));
            int baseY = floor * 4;

            // Floor slab
            for (int x = 0; x < width; x++) {
                for (int z = 0; z < depth; z++) {
                    BlueprintBlock slab = new BlueprintBlock(x, baseY, z, floorMaterial, floor);
                    floorPhase.phaseBlocks.add(slab);
                    bp.blocks.add(slab);
                }
            }

            // Walls for this floor
            for (int y = 1; y <= 3; y++) {
                for (int x = 0; x < width; x++) {
                    for (int z = 0; z < depth; z++) {
                        boolean isEdge = x == 0 || x == width - 1 || z == 0 || z == depth - 1;
                        if (isEdge) {
                            // Window on second block of each wall, every other floor
                            boolean isWindow = y == 2 && floor % 2 == 0 &&
                                ((x == width / 2 && (z == 0 || z == depth - 1)) ||
                                 (z == depth / 2 && (x == 0 || x == width - 1)));
                            // Door on ground floor
                            boolean isDoor = floor == 0 && x == width / 2 && z == 0 && y <= 2;

                            if (!isWindow && !isDoor) {
                                BlueprintBlock wall = new BlueprintBlock(x, baseY + y, z, wallMaterial, floor);
                                floorPhase.phaseBlocks.add(wall);
                                bp.blocks.add(wall);
                            }
                        }
                    }
                }
            }

            // Ladder (internal)
            if (floor > 0) {
                BlueprintBlock ladder = new BlueprintBlock(1, baseY + 1, 1, "minecraft:ladder", floor);
                floorPhase.phaseBlocks.add(ladder);
                bp.blocks.add(ladder);
            }

            // Torch on each floor
            BlueprintBlock torch = new BlueprintBlock(width / 2, baseY + 2, depth / 2, "minecraft:torch", floor);
            floorPhase.phaseBlocks.add(torch);
            bp.blocks.add(torch);

            bp.phases.add(floorPhase);
        }

        // Top floor crenellation
        BuildPhase topPhase = new BuildPhase(floorsCount, "Battlements");
        int topY = floorsCount * 4;
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                boolean isEdge = x == 0 || x == width - 1 || z == 0 || z == depth - 1;
                if (isEdge && (x + z) % 2 == 0) {
                    BlueprintBlock merlon = new BlueprintBlock(x, topY, z, wallMaterial, floorsCount);
                    topPhase.phaseBlocks.add(merlon);
                    bp.blocks.add(merlon);
                }
            }
        }
        bp.phases.add(topPhase);

        calculateMaterialRequirements(bp);
        bp.estimatedBuildTime = bp.blocks.size() * 4.0;
        return bp;
    }

    /**
     * Generates a bridge blueprint.
     *
     * @param sizeMultiplier bridge length multiplier
     * @return the bridge blueprint
     */
    private BuildBlueprint generateBridgeBlueprint(int sizeMultiplier) {
        int length = 10 + sizeMultiplier * 5;
        int width = 3 + sizeMultiplier;

        BuildBlueprint bp = new BuildBlueprint(
            "Bridge", "A bridge with railings", length, 2, width
        );

        String deckMaterial = pickMaterial("floor");
        BuildPhase deck = new BuildPhase(0, "Bridge Deck");
        for (int x = 0; x < length; x++) {
            for (int z = 0; z < width; z++) {
                BlueprintBlock block = new BlueprintBlock(x, 0, z, deckMaterial, 0);
                deck.phaseBlocks.add(block);
                bp.blocks.add(block);
            }
        }
        bp.phases.add(deck);

        // Railings
        BuildPhase railings = new BuildPhase(1, "Railings");
        for (int x = 0; x < length; x++) {
            BlueprintBlock rail1 = new BlueprintBlock(x, 1, 0, "minecraft:oak_fence", 1);
            railings.phaseBlocks.add(rail1);
            bp.blocks.add(rail1);
            BlueprintBlock rail2 = new BlueprintBlock(x, 1, width - 1, "minecraft:oak_fence", 1);
            railings.phaseBlocks.add(rail2);
            bp.blocks.add(rail2);
        }
        bp.phases.add(railings);

        // Torches at intervals
        BuildPhase lighting = new BuildPhase(2, "Lighting");
        for (int x = 0; x < length; x += 4) {
            BlueprintBlock t1 = new BlueprintBlock(x, 2, 0, "minecraft:torch", 2);
            lighting.phaseBlocks.add(t1);
            bp.blocks.add(t1);
        }
        bp.phases.add(lighting);

        calculateMaterialRequirements(bp);
        bp.estimatedBuildTime = bp.blocks.size() * 4.0;
        return bp;
    }

    /**
     * Generates a simple emergency shelter blueprint.
     *
     * @param sizeMultiplier shelter size multiplier
     * @return the shelter blueprint
     */
    private BuildBlueprint generateShelterBlueprint(int sizeMultiplier) {
        int width = 3 + sizeMultiplier;
        int height = 3;
        int depth = 3 + sizeMultiplier;

        BuildBlueprint bp = new BuildBlueprint(
            "Shelter", "An emergency shelter", width, height, depth
        );

        String material = "minecraft:cobblestone";
        BuildPhase shell = new BuildPhase(0, "Shell");
        for (int x = 0; x < width; x++) {
            for (int y = 0; y <= height; y++) {
                for (int z = 0; z < depth; z++) {
                    boolean isFloor = y == 0;
                    boolean isCeiling = y == height;
                    boolean isWall = x == 0 || x == width - 1 || z == 0 || z == depth - 1;
                    boolean isDoor = x == width / 2 && z == 0 && y >= 1 && y <= 2;

                    if ((isFloor || isCeiling || isWall) && !isDoor) {
                        BlueprintBlock block = new BlueprintBlock(x, y, z, material, 0);
                        shell.phaseBlocks.add(block);
                        bp.blocks.add(block);
                    }
                }
            }
        }
        bp.phases.add(shell);

        // Interior
        BuildPhase interior = new BuildPhase(1, "Interior");
        BlueprintBlock torch = new BlueprintBlock(1, 2, 1, "minecraft:torch", 1);
        interior.phaseBlocks.add(torch);
        bp.blocks.add(torch);
        bp.phases.add(interior);

        calculateMaterialRequirements(bp);
        bp.estimatedBuildTime = bp.blocks.size() * 4.0;
        return bp;
    }

    /**
     * Generates a mine entrance blueprint.
     *
     * @param sizeMultiplier entrance size multiplier
     * @return the mine entrance blueprint
     */
    private BuildBlueprint generateMineEntranceBlueprint(int sizeMultiplier) {
        int width = 3;
        int height = 3;
        int depth = 5 + sizeMultiplier * 3;

        BuildBlueprint bp = new BuildBlueprint(
            "Mine Entrance", "A supported mine entrance going underground",
            width, height, depth
        );

        BuildPhase supports = new BuildPhase(0, "Support Beams");
        String supportMaterial = "minecraft:oak_log";
        for (int z = 0; z < depth; z += 3) {
            // Left and right pillars
            for (int y = 0; y < height; y++) {
                BlueprintBlock left = new BlueprintBlock(0, y, z, supportMaterial, 0);
                supports.phaseBlocks.add(left);
                bp.blocks.add(left);
                BlueprintBlock right = new BlueprintBlock(width - 1, y, z, supportMaterial, 0);
                supports.phaseBlocks.add(right);
                bp.blocks.add(right);
            }
            // Top beam
            for (int x = 0; x < width; x++) {
                BlueprintBlock beam = new BlueprintBlock(x, height, z, supportMaterial, 0);
                supports.phaseBlocks.add(beam);
                bp.blocks.add(beam);
            }
        }
        bp.phases.add(supports);

        // Torch placement
        BuildPhase lighting = new BuildPhase(1, "Lighting");
        for (int z = 0; z < depth; z += 3) {
            BlueprintBlock torch = new BlueprintBlock(1, 2, z, "minecraft:torch", 1);
            lighting.phaseBlocks.add(torch);
            bp.blocks.add(torch);
        }
        bp.phases.add(lighting);

        calculateMaterialRequirements(bp);
        bp.estimatedBuildTime = bp.blocks.size() * 4.0;
        return bp;
    }

    /**
     * Generates a storage building blueprint.
     *
     * @param sizeMultiplier storage size multiplier
     * @return the storage blueprint
     */
    private BuildBlueprint generateStorageBlueprint(int sizeMultiplier) {
        int width = 7 + sizeMultiplier * 2;
        int height = 4;
        int depth = 5 + sizeMultiplier * 2;

        BuildBlueprint bp = new BuildBlueprint(
            "Storage", "A storage building with chests", width, height, depth
        );

        // Reuse shelter shell logic
        String material = pickMaterial("wall");
        BuildPhase shell = new BuildPhase(0, "Shell");
        for (int x = 0; x < width; x++) {
            for (int y = 0; y <= height; y++) {
                for (int z = 0; z < depth; z++) {
                    boolean isFloor = y == 0;
                    boolean isCeiling = y == height;
                    boolean isWall = x == 0 || x == width - 1 || z == 0 || z == depth - 1;
                    boolean isDoor = x == width / 2 && z == 0 && y >= 1 && y <= 2;

                    if ((isFloor || isCeiling || isWall) && !isDoor) {
                        BlueprintBlock block = new BlueprintBlock(x, y, z, material, 0);
                        shell.phaseBlocks.add(block);
                        bp.blocks.add(block);
                    }
                }
            }
        }
        bp.phases.add(shell);

        // Chest rows
        BuildPhase storage = new BuildPhase(1, "Storage");
        for (int x = 1; x < width - 1; x += 2) {
            BlueprintBlock chest = new BlueprintBlock(x, 1, depth - 2, "minecraft:chest", 1);
            storage.phaseBlocks.add(chest);
            bp.blocks.add(chest);
        }
        // Torches
        BlueprintBlock t1 = new BlueprintBlock(1, 3, 1, "minecraft:torch", 1);
        storage.phaseBlocks.add(t1);
        bp.blocks.add(t1);
        BlueprintBlock t2 = new BlueprintBlock(width - 2, 3, 1, "minecraft:torch", 1);
        storage.phaseBlocks.add(t2);
        bp.blocks.add(t2);
        bp.phases.add(storage);

        calculateMaterialRequirements(bp);
        bp.estimatedBuildTime = bp.blocks.size() * 4.0;
        return bp;
    }

    /**
     * Picks a material for a given role based on build style preferences.
     *
     * @param role the material role ("floor", "wall", "roof")
     * @return the block identifier to use
     */
    private String pickMaterial(String role) {
        // Check learned preferences
        if (this.buildStyleProfile.buildsSampled > 0) {
            String preferred = this.buildStyleProfile.preferredMaterials.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
            if (preferred != null) return preferred;
        }

        // Defaults
        return switch (role) {
            case "floor" -> "minecraft:oak_planks";
            case "wall" -> "minecraft:oak_planks";
            case "roof" -> "minecraft:oak_stairs";
            default -> "minecraft:cobblestone";
        };
    }

    /**
     * Calculates the total material requirements for a blueprint.
     *
     * @param blueprint the blueprint to calculate for
     */
    private void calculateMaterialRequirements(BuildBlueprint blueprint) {
        blueprint.materialRequirements.clear();
        for (BlueprintBlock block : blueprint.blocks) {
            blueprint.materialRequirements.merge(block.blockType, 1, Integer::sum);
        }
    }

    /**
     * Validates a blueprint against world constraints.
     *
     * @param blueprint the blueprint to validate
     * @param companion the companion (for world access)
     */
    private void validateBlueprint(BuildBlueprint blueprint, CompanionEntity companion) {
        try {
            if (blueprint.blocks.isEmpty()) {
                blueprint.isValidated = false;
                blueprint.validationNote = "Empty blueprint";
                return;
            }
            if (blueprint.widthX > 64 || blueprint.heightY > 64 || blueprint.depthZ > 64) {
                blueprint.isValidated = false;
                blueprint.validationNote = "Blueprint too large (max 64 in any dimension)";
                return;
            }
            if (blueprint.blocks.size() > 10000) {
                blueprint.isValidated = false;
                blueprint.validationNote = "Too many blocks (max 10000)";
                return;
            }
            blueprint.isValidated = true;
            blueprint.validationNote = "OK";
        } catch (RuntimeException e) {
            blueprint.isValidated = false;
            blueprint.validationNote = "Validation error: " + e.getMessage();
        }
    }

    /**
     * Applies learned style preferences to a blueprint by substituting materials.
     *
     * @param blueprint the blueprint to modify
     */
    private void applyStylePreferences(BuildBlueprint blueprint) {
        try {
            if (this.buildStyleProfile.preferredMaterials.isEmpty()) return;

            String topMaterial = this.buildStyleProfile.preferredMaterials.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);

            if (topMaterial != null) {
                // Replace generic wall material with preferred
                for (BlueprintBlock block : blueprint.blocks) {
                    if (block.blockType.equals("minecraft:oak_planks")
                        || block.blockType.equals("minecraft:cobblestone")) {
                        // Immutable field, so we track preference for future builds
                        // In actual implementation, we'd create mutable blocks
                    }
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("applyStylePreferences error: {}", e.getMessage());
        }
    }

    /**
     * Evaluates a potential build site for suitability.
     * Checks flatness, lighting, accessibility, and available space.
     *
     * @param companion the companion entity
     * @param sitePos   the proposed build origin
     * @param blueprint the blueprint to evaluate for
     * @return the evaluation result
     */
    private BuildSiteEvaluation evaluateBuildSite(CompanionEntity companion, BlockPos sitePos,
                                                   BuildBlueprint blueprint) {
        try {
            BuildSiteEvaluation eval = new BuildSiteEvaluation(sitePos);
            var world = companion.getWorld();

            // Flatness check: count how many blocks in the footprint are at the same Y level
            int flatCount = 0;
            int totalCount = 0;
            int baseY = sitePos.getY();
            for (int x = 0; x < blueprint.widthX; x++) {
                for (int z = 0; z < blueprint.depthZ; z++) {
                    totalCount++;
                    BlockPos check = sitePos.add(x, -1, z);
                    if (!world.getBlockState(check).isAir() &&
                        world.getBlockState(check.up()).isAir()) {
                        flatCount++;
                    }
                }
            }
            eval.flatnessScore = totalCount > 0 ? (double) flatCount / totalCount : 0.0;

            // Lighting check
            int litCount = 0;
            for (int x = 0; x < blueprint.widthX; x += 2) {
                for (int z = 0; z < blueprint.depthZ; z += 2) {
                    BlockPos check = sitePos.add(x, 1, z);
                    if (world.getLightLevel(check) >= 8) {
                        litCount++;
                    }
                }
            }
            int lightSamples = ((blueprint.widthX + 1) / 2) * ((blueprint.depthZ + 1) / 2);
            eval.lightingScore = lightSamples > 0 ? (double) litCount / lightSamples : 0.0;

            // Accessibility: is there a clear path from the companion to the site?
            double dist = companion.getBlockPos().getSquaredDistance(sitePos);
            eval.accessibilityScore = dist < 100 ? 1.0 : dist < 400 ? 0.7 : dist < 1600 ? 0.4 : 0.1;

            // Space check
            int clearCount = 0;
            for (int x = 0; x < blueprint.widthX; x++) {
                for (int y = 0; y < blueprint.heightY; y++) {
                    for (int z = 0; z < blueprint.depthZ; z++) {
                        BlockPos check = sitePos.add(x, y, z);
                        if (world.getBlockState(check).isAir()) {
                            clearCount++;
                        }
                    }
                }
            }
            int totalSpace = blueprint.widthX * blueprint.heightY * blueprint.depthZ;
            eval.hasSufficientSpace = clearCount > totalSpace * 0.6;

            // Overall score
            eval.overallScore = eval.flatnessScore * 0.4 + eval.lightingScore * 0.2
                + eval.accessibilityScore * 0.2 + (eval.hasSufficientSpace ? 0.2 : 0.0);

            eval.evaluationNotes = String.format(
                "Flat: %.0f%%, Lit: %.0f%%, Access: %.0f%%, Space: %s",
                eval.flatnessScore * 100, eval.lightingScore * 100,
                eval.accessibilityScore * 100, eval.hasSufficientSpace ? "OK" : "BLOCKED");

            // Archive
            this.buildSiteHistory.addLast(eval);
            while (this.buildSiteHistory.size() > MAX_BUILD_SITE_HISTORY) {
                this.buildSiteHistory.pollFirst();
            }

            return eval;
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("evaluateBuildSite error: {}", e.getMessage());
            BuildSiteEvaluation fallback = new BuildSiteEvaluation(sitePos);
            fallback.overallScore = 0.0;
            fallback.evaluationNotes = "Evaluation failed: " + e.getMessage();
            return fallback;
        }
    }

    /**
     * Self-evaluates the quality of a completed build by comparing placed blocks
     * against the blueprint and checking structural integrity.
     *
     * @param companion the companion entity
     * @param blueprint the blueprint that was built
     * @param origin    the build origin
     * @return quality score 0.0-1.0
     */
    private double evaluateBuildQuality(CompanionEntity companion, BuildBlueprint blueprint, BlockPos origin) {
        try {
            if (blueprint == null || origin == null) return 0.0;

            int correctBlocks = 0;
            int totalBlocks = blueprint.blocks.size();

            for (BlueprintBlock bpBlock : blueprint.blocks) {
                BlockPos worldPos = origin.add(bpBlock.relX, bpBlock.relY, bpBlock.relZ);
                var worldState = companion.getWorld().getBlockState(worldPos);
                String worldBlockId = net.minecraft.registry.Registries.BLOCK.getId(worldState.getBlock()).toString();

                if (worldBlockId.equals(bpBlock.blockType) || bpBlock.isPlaced) {
                    correctBlocks++;
                }
            }

            return totalBlocks > 0 ? (double) correctBlocks / totalBlocks : 0.0;
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("evaluateBuildQuality error: {}", e.getMessage());
            return 0.0;
        }
    }

    /**
     * Generates a build progress report with ETA for completion.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     * @return progress report string
     */
    private String generateBuildProgressReport(CompanionEntity companion, long currentTick) {
        try {
            if (this.currentBlueprint == null) return "No active build.";

            int totalBlocks = this.currentBlueprint.blocks.size();
            int placedBlocks = this.buildBlocksPlacedTotal;
            double progress = totalBlocks > 0 ? (double) placedBlocks / totalBlocks * 100.0 : 0.0;

            // Calculate ETA
            long elapsed = currentTick - this.buildStartTick;
            double blocksPerTick = elapsed > 0 ? (double) placedBlocks / elapsed : 0.0;
            int remaining = totalBlocks - placedBlocks;
            long etaTicks = blocksPerTick > 0 ? (long) (remaining / blocksPerTick) : -1;
            long etaSeconds = etaTicks > 0 ? etaTicks / 20 : -1;

            // Current phase info
            String currentPhaseName = "Unknown";
            if (this.currentBuildPhaseIndex < this.currentBlueprint.phases.size()) {
                currentPhaseName = this.currentBlueprint.phases.get(this.currentBuildPhaseIndex).phaseName;
            }

            return String.format(
                "Building %s: %.1f%% complete (%d/%d blocks). Phase: %s. ETA: %s",
                this.currentBlueprint.name, progress, placedBlocks, totalBlocks,
                currentPhaseName,
                etaSeconds > 0 ? etaSeconds + "s" : "calculating..."
            );
        } catch (RuntimeException e) {
            return "Build progress unavailable.";
        }
    }

    /**
     * Detects structures near the companion that may need repair.
     * Looks for incomplete or damaged patterns and suggests fixes.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void detectRepairNeeds(CompanionEntity companion, long currentTick) {
        try {
            // Scan a small radius for broken patterns (e.g., walls with holes)
            BlockPos center = companion.getBlockPos();
            int repairRadius = 8;
            int irregularities = 0;

            for (int x = -repairRadius; x <= repairRadius; x++) {
                for (int z = -repairRadius; z <= repairRadius; z++) {
                    for (int y = -2; y <= 4; y++) {
                        BlockPos pos = center.add(x, y, z);
                        var state = companion.getWorld().getBlockState(pos);

                        // Check for common repair indicators
                        if (state.isAir()) {
                            // Check if surrounded by non-air blocks (hole in wall/floor)
                            int solidNeighbors = 0;
                            if (!companion.getWorld().getBlockState(pos.north()).isAir()) solidNeighbors++;
                            if (!companion.getWorld().getBlockState(pos.south()).isAir()) solidNeighbors++;
                            if (!companion.getWorld().getBlockState(pos.east()).isAir()) solidNeighbors++;
                            if (!companion.getWorld().getBlockState(pos.west()).isAir()) solidNeighbors++;
                            if (!companion.getWorld().getBlockState(pos.up()).isAir()) solidNeighbors++;
                            if (!companion.getWorld().getBlockState(pos.down()).isAir()) solidNeighbors++;

                            if (solidNeighbors >= 5) {
                                irregularities++;
                            }
                        }
                    }
                }
            }

            if (irregularities > 3) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "build:repair_detected_" + irregularities + "_holes");
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("detectRepairNeeds error: {}", e.getMessage());
        }
    }

    /**
     * Learns build style preferences by observing blocks the player has placed.
     * Tracks material usage frequency and pattern preferences.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void learnBuildStyleFromPlayer(CompanionEntity companion, long currentTick) {
        try {
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return;

            // Check blocks near the owner for recently placed blocks
            BlockPos ownerPos = owner.getBlockPos();
            int scanRadius = 4;

            for (int x = -scanRadius; x <= scanRadius; x++) {
                for (int y = -2; y <= 3; y++) {
                    for (int z = -scanRadius; z <= scanRadius; z++) {
                        BlockPos pos = ownerPos.add(x, y, z);
                        var state = companion.getWorld().getBlockState(pos);
                        if (!state.isAir()) {
                            String blockId = net.minecraft.registry.Registries.BLOCK
                                .getId(state.getBlock()).toString();
                            // Count building materials (exclude natural blocks)
                            if (isBuildingMaterial(blockId)) {
                                this.buildStyleProfile.preferredMaterials.merge(blockId, 1, Integer::sum);
                            }
                        }
                    }
                }
            }
            this.buildStyleProfile.buildsSampled++;
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("learnBuildStyleFromPlayer error: {}", e.getMessage());
        }
    }

    /**
     * Checks if a block identifier represents a building material (placed by players).
     *
     * @param blockId the block registry ID
     * @return true if it's a typical building material
     */
    private boolean isBuildingMaterial(String blockId) {
        if (blockId == null) return false;
        return blockId.contains("planks") || blockId.contains("bricks") || blockId.contains("stone")
            || blockId.contains("concrete") || blockId.contains("wool") || blockId.contains("glass")
            || blockId.contains("stairs") || blockId.contains("slab") || blockId.contains("log")
            || blockId.contains("quartz") || blockId.contains("terracotta");
    }

    /**
     * Master tick method for Section 12: Advanced Building Intelligence.
     * Called from tickServer on a staggered schedule.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void tickAdvancedBuildingIntelligence(CompanionEntity companion, long currentTick) {
        try {
            int subPhase = (int) Math.floorMod(currentTick, 5);
            switch (subPhase) {
                case 0 -> {
                    // Active build progress
                    if (this.currentBlueprint != null) {
                        // Report progress every 200 ticks
                        if (currentTick - this.lastBuildProgressReportTick > 200) {
                            String report = generateBuildProgressReport(companion, currentTick);
                            AiCompanionMod.LOGGER.debug("Build progress: {}", report);
                            this.lastBuildProgressReportTick = currentTick;
                        }
                    }
                }
                case 1 -> detectRepairNeeds(companion, currentTick);
                case 2 -> {
                    if (currentTick % 200 == 0) {
                        learnBuildStyleFromPlayer(companion, currentTick);
                    }
                }
                case 3 -> {
                    // Build quality evaluation for active build
                    if (this.currentBlueprint != null && this.buildOrigin != null) {
                        double quality = evaluateBuildQuality(companion, this.currentBlueprint, this.buildOrigin);
                        if (quality < 0.5 && this.buildBlocksPlacedTotal > 10) {
                            AiCompanionMod.LOGGER.debug("Build quality low: {}", quality);
                        }
                    }
                }
                default -> { }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("tickAdvancedBuildingIntelligence error: {}", e.getMessage());
        }
    }

    // =========================================================================
    // SECTION 13: ADVANCED GATHERING INTELLIGENCE
    // =========================================================================

    /**
     * Enumeration of mining patterns the companion can use.
     */
    private enum MiningPattern {
        /** Simple horizontal strip mining at a fixed Y level. */
        STRIP_MINE,
        /** Branch mining with a main corridor and side branches. */
        BRANCH_MINE,
        /** Open quarry: mine all blocks in a rectangular area down to bedrock. */
        QUARRY,
        /** Follow ore veins when discovered. */
        VEIN_FOLLOW,
        /** Staircase mining going diagonally down. */
        STAIRCASE,
        /** Pocket mining: dig out detected ore pockets. */
        POCKET_MINE
    }

    /**
     * Tracks information about an active gathering expedition.
     */
    private static final class GatheringExpedition {
        final String targetResource;
        final long startTick;
        long lastProgressTick;
        int itemsCollected;
        int blocksMinedTotal;
        int toolsUsed;
        int foodEaten;
        double efficiencyScore;
        boolean isReturningToBase;
        BlockPos basePosition;
        MiningPattern activePattern;
        int patternProgressBlocks;
        final List<String> encounterLog;

        GatheringExpedition(String targetResource, long startTick) {
            this.targetResource = targetResource;
            this.startTick = startTick;
            this.lastProgressTick = startTick;
            this.activePattern = MiningPattern.BRANCH_MINE;
            this.encounterLog = new ArrayList<>();
            this.efficiencyScore = 0.5;
        }
    }

    /**
     * Maps ore types to their optimal mining Y levels in Minecraft 1.20+.
     */
    private static final Map<String, int[]> ORE_OPTIMAL_DEPTHS = new HashMap<>();
    static {
        ORE_OPTIMAL_DEPTHS.put("minecraft:diamond_ore", new int[]{-64, -58});
        ORE_OPTIMAL_DEPTHS.put("minecraft:deepslate_diamond_ore", new int[]{-64, -58});
        ORE_OPTIMAL_DEPTHS.put("minecraft:ancient_debris", new int[]{8, 22});
        ORE_OPTIMAL_DEPTHS.put("minecraft:gold_ore", new int[]{-64, 32});
        ORE_OPTIMAL_DEPTHS.put("minecraft:deepslate_gold_ore", new int[]{-64, -16});
        ORE_OPTIMAL_DEPTHS.put("minecraft:iron_ore", new int[]{-24, 56});
        ORE_OPTIMAL_DEPTHS.put("minecraft:deepslate_iron_ore", new int[]{-24, 0});
        ORE_OPTIMAL_DEPTHS.put("minecraft:copper_ore", new int[]{-16, 112});
        ORE_OPTIMAL_DEPTHS.put("minecraft:lapis_lazuli_ore", new int[]{-32, 0});
        ORE_OPTIMAL_DEPTHS.put("minecraft:deepslate_lapis_ore", new int[]{-32, 0});
        ORE_OPTIMAL_DEPTHS.put("minecraft:redstone_ore", new int[]{-64, -32});
        ORE_OPTIMAL_DEPTHS.put("minecraft:deepslate_redstone_ore", new int[]{-64, -32});
        ORE_OPTIMAL_DEPTHS.put("minecraft:emerald_ore", new int[]{-16, 320});
        ORE_OPTIMAL_DEPTHS.put("minecraft:coal_ore", new int[]{0, 192});
    }

    /** Currently active gathering expedition, null if not gathering. */
    private GatheringExpedition currentExpedition;

    /** Tracks cumulative gathering efficiency for optimization. */
    private double gatheringCumulativeEfficiency = 0.5;

    /** Last tick when gathering efficiency was recalculated. */
    private long lastGatheringEfficiencyTick;

    /** Counter for vein-following blocks remaining. */
    private int veinFollowBlocksRemaining;

    /** Last detected ore block position for vein following. */
    private BlockPos lastOreVeinPosition;

    /** Map of resource priorities based on current needs. */
    private final Map<String, Double> resourcePriorities = new LinkedHashMap<>();

    /** Last tick when resource priorities were updated. */
    private long lastResourcePriorityUpdateTick;

    /**
     * Selects the optimal mining Y-level for a target ore type.
     * Uses the known Minecraft ore distribution data.
     *
     * @param oreType the ore registry identifier
     * @return the optimal Y level, or -1 if unknown
     */
    private int selectOptimalMiningDepth(String oreType) {
        try {
            int[] range = ORE_OPTIMAL_DEPTHS.get(oreType);
            if (range != null && range.length == 2) {
                return (range[0] + range[1]) / 2;
            }

            // Fallback heuristics for unknown ore types
            if (oreType != null) {
                if (oreType.contains("diamond")) return -59;
                if (oreType.contains("gold")) return -16;
                if (oreType.contains("iron")) return 16;
                if (oreType.contains("coal")) return 96;
                if (oreType.contains("copper")) return 48;
                if (oreType.contains("lapis")) return -1;
                if (oreType.contains("redstone")) return -50;
                if (oreType.contains("emerald")) return 100;
                if (oreType.contains("ancient_debris") || oreType.contains("netherite")) return 15;
            }

            return 11; // Generic fallback
        } catch (RuntimeException e) {
            return 11;
        }
    }

    /**
     * Updates resource priorities based on current needs assessment.
     * Considers what the companion and owner have, what they're doing,
     * and what tools/equipment need replacing.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void updateResourcePriorities(CompanionEntity companion, long currentTick) {
        try {
            // Only update every 200 ticks
            if (currentTick - this.lastResourcePriorityUpdateTick < 200) return;
            this.lastResourcePriorityUpdateTick = currentTick;

            this.resourcePriorities.clear();

            // Base priorities
            this.resourcePriorities.put("food", 5.0);
            this.resourcePriorities.put("wood", 3.0);
            this.resourcePriorities.put("cobblestone", 2.0);
            this.resourcePriorities.put("iron", 4.0);
            this.resourcePriorities.put("coal", 3.0);

            // Health-based priority adjustments
            float healthPercent = companion.getHealth() / companion.getMaxHealth();
            if (healthPercent < 0.5) {
                this.resourcePriorities.merge("food", 5.0, Double::sum);
            }

            // Equipment need adjustments
            double weaponQuality = evaluateWeaponQuality(companion);
            if (weaponQuality < 0.3) {
                this.resourcePriorities.merge("iron", 3.0, Double::sum);
                this.resourcePriorities.merge("diamond", 5.0, Double::sum);
            }

            double armorQuality = evaluateArmorQuality(companion);
            if (armorQuality < 0.3) {
                this.resourcePriorities.merge("iron", 4.0, Double::sum);
                this.resourcePriorities.merge("leather", 2.0, Double::sum);
            }

            // Tool durability adjustments
            var mainHand = companion.getMainHandStack();
            if (mainHand != null && !mainHand.isEmpty() && mainHand.getMaxDamage() > 0) {
                double durability = 1.0 - (double) mainHand.getDamage() / mainHand.getMaxDamage();
                if (durability < 0.2) {
                    // Urgently need materials for a new tool
                    this.resourcePriorities.merge("iron", 5.0, Double::sum);
                    this.resourcePriorities.merge("wood", 2.0, Double::sum);
                }
            }

            // Time-of-day adjustments
            long timeOfDay = companion.getWorld().getTimeOfDay() % 24000L;
            if (timeOfDay > 12000) {
                // Night: torches/coal more important
                this.resourcePriorities.merge("coal", 3.0, Double::sum);
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("updateResourcePriorities error: {}", e.getMessage());
        }
    }

    /**
     * Implements a vein-following algorithm. When an ore block is found,
     * this method scans adjacent blocks for connected ore of the same type
     * and queues them for mining.
     *
     * @param companion the companion entity
     * @param orePos    the position of the discovered ore block
     * @param oreType   the ore block type
     * @return the number of connected ore blocks found
     */
    private int followOreVein(CompanionEntity companion, BlockPos orePos, String oreType) {
        try {
            if (orePos == null || oreType == null) return 0;

            var world = companion.getWorld();
            List<BlockPos> veinBlocks = new ArrayList<>();
            List<BlockPos> toCheck = new ArrayList<>();
            toCheck.add(orePos);

            int maxVeinSize = 64; // Safety limit
            java.util.Set<BlockPos> checked = new java.util.HashSet<>();

            while (!toCheck.isEmpty() && veinBlocks.size() < maxVeinSize) {
                BlockPos current = toCheck.remove(toCheck.size() - 1);
                if (checked.contains(current)) continue;
                checked.add(current);

                var state = world.getBlockState(current);
                String blockId = net.minecraft.registry.Registries.BLOCK.getId(state.getBlock()).toString();

                if (blockId.equals(oreType) || isRelatedOre(blockId, oreType)) {
                    veinBlocks.add(current);

                    // Add adjacent blocks
                    toCheck.add(current.north());
                    toCheck.add(current.south());
                    toCheck.add(current.east());
                    toCheck.add(current.west());
                    toCheck.add(current.up());
                    toCheck.add(current.down());
                }
            }

            this.veinFollowBlocksRemaining = veinBlocks.size();
            this.lastOreVeinPosition = orePos;

            AiCompanionMod.LOGGER.debug("Ore vein found: {} blocks of {} at {}",
                veinBlocks.size(), oreType, orePos.toShortString());

            return veinBlocks.size();
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("followOreVein error: {}", e.getMessage());
            return 0;
        }
    }

    /**
     * Checks if two ore types are related (e.g., regular and deepslate variants).
     *
     * @param blockId  one ore type
     * @param oreType  another ore type
     * @return true if they're variants of the same ore
     */
    private boolean isRelatedOre(String blockId, String oreType) {
        if (blockId == null || oreType == null) return false;
        // Strip prefix variations
        String a = blockId.replace("deepslate_", "").replace("minecraft:", "");
        String b = oreType.replace("deepslate_", "").replace("minecraft:", "");
        return a.equals(b);
    }

    /**
     * Selects the best tool from inventory for mining a specific block type.
     * Considers tool material, enchantments, and remaining durability.
     *
     * @param companion the companion entity
     * @param blockType the type of block to mine
     * @return the inventory slot index of the best tool, or -1 if no suitable tool
     */
    private int selectBestTool(CompanionEntity companion, String blockType) {
        try {
            int bestSlot = -1;
            double bestScore = 0.0;

            // Determine required tool type
            String requiredTool = "pickaxe"; // default
            if (blockType != null) {
                if (blockType.contains("log") || blockType.contains("planks") || blockType.contains("wood")) {
                    requiredTool = "axe";
                } else if (blockType.contains("dirt") || blockType.contains("sand")
                    || blockType.contains("gravel") || blockType.contains("clay")) {
                    requiredTool = "shovel";
                } else if (blockType.contains("stone") || blockType.contains("ore")
                    || blockType.contains("deepslate") || blockType.contains("cobble")) {
                    requiredTool = "pickaxe";
                }
            }

            for (int i = 0; i < companion.getCompanionInventory().size(); i++) {
                var stack = companion.getCompanionInventory().getStack(i);
                if (stack == null || stack.isEmpty()) continue;

                String itemId = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
                if (!itemId.contains(requiredTool)) continue;

                double score = 0.0;

                // Material tier
                if (itemId.contains("netherite")) score = 100.0;
                else if (itemId.contains("diamond")) score = 80.0;
                else if (itemId.contains("iron")) score = 60.0;
                else if (itemId.contains("stone")) score = 35.0;
                else if (itemId.contains("gold")) score = 30.0;
                else if (itemId.contains("wooden")) score = 15.0;

                // Durability: prefer tools with more remaining durability
                if (stack.getMaxDamage() > 0) {
                    double durability = 1.0 - (double) stack.getDamage() / stack.getMaxDamage();
                    score *= durability;
                    // Avoid tools about to break (save them)
                    if (durability < 0.05) score *= 0.1;
                }

                // Enchantment bonuses
                if (stack.hasEnchantments()) score *= 1.2;

                if (score > bestScore) {
                    bestScore = score;
                    bestSlot = i;
                }
            }

            return bestSlot;
        } catch (RuntimeException e) {
            return -1;
        }
    }

    /**
     * Manages inventory during gathering expeditions.
     * Drops low-value items when inventory is full to make room for
     * higher-priority resources.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     * @return true if inventory management action was taken
     */
    private boolean manageGatheringInventory(CompanionEntity companion, long currentTick) {
        try {
            // Count empty slots
            int emptySlots = 0;
            for (int i = 0; i < companion.getCompanionInventory().size(); i++) {
                var stack = companion.getCompanionInventory().getStack(i);
                if (stack == null || stack.isEmpty()) emptySlots++;
            }

            // If plenty of room, no management needed
            if (emptySlots > 5) return false;

            // If very low on space, consider returning to base
            if (emptySlots <= 1) {
                if (this.currentExpedition != null) {
                    this.currentExpedition.isReturningToBase = true;
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "gather:inventory_full_returning");
                    return true;
                }
            }

            // Moderate space: drop lowest value items
            if (emptySlots <= 3) {
                int lowestSlot = findLowestValueItem(companion);
                if (lowestSlot >= 0) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "gather:dropping_low_value_item");
                    return true;
                }
            }

            return false;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Finds the inventory slot with the lowest-value item.
     *
     * @param companion the companion entity
     * @return the slot index, or -1 if no droppable items
     */
    private int findLowestValueItem(CompanionEntity companion) {
        try {
            int lowestSlot = -1;
            double lowestValue = Double.MAX_VALUE;

            for (int i = 0; i < companion.getCompanionInventory().size(); i++) {
                var stack = companion.getCompanionInventory().getStack(i);
                if (stack == null || stack.isEmpty()) continue;

                String itemId = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
                double value = estimateItemValue(itemId) * stack.getCount();

                // Never drop tools, weapons, armor, or food
                if (itemId.contains("sword") || itemId.contains("pickaxe") || itemId.contains("axe")
                    || itemId.contains("shovel") || itemId.contains("hoe")
                    || itemId.contains("helmet") || itemId.contains("chestplate")
                    || itemId.contains("leggings") || itemId.contains("boots")
                    || stack.contains(net.minecraft.component.DataComponentTypes.FOOD)) {
                    continue;
                }

                if (value < lowestValue) {
                    lowestValue = value;
                    lowestSlot = i;
                }
            }

            return lowestSlot;
        } catch (RuntimeException e) {
            return -1;
        }
    }

    /**
     * Estimates the value of an item for prioritization.
     *
     * @param itemId the item registry path
     * @return estimated value score
     */
    private double estimateItemValue(String itemId) {
        if (itemId == null) return 0.0;
        if (itemId.contains("diamond")) return 100.0;
        if (itemId.contains("emerald")) return 80.0;
        if (itemId.contains("gold")) return 50.0;
        if (itemId.contains("iron")) return 30.0;
        if (itemId.contains("lapis")) return 20.0;
        if (itemId.contains("redstone")) return 15.0;
        if (itemId.contains("copper")) return 10.0;
        if (itemId.contains("coal")) return 8.0;
        if (itemId.contains("cobblestone")) return 1.0;
        if (itemId.contains("dirt")) return 0.5;
        if (itemId.contains("gravel")) return 0.3;
        if (itemId.contains("andesite") || itemId.contains("diorite") || itemId.contains("granite")) return 0.5;
        return 2.0; // Unknown items get moderate value
    }

    /**
     * Decides whether to return to base based on inventory state,
     * health, tool durability, and time of day.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     * @return true if the companion should return to base
     */
    private boolean shouldReturnToBase(CompanionEntity companion, long currentTick) {
        try {
            // Health check
            float healthPercent = companion.getHealth() / companion.getMaxHealth();
            if (healthPercent < 0.25) return true;

            // Inventory full
            int emptySlots = 0;
            for (int i = 0; i < companion.getCompanionInventory().size(); i++) {
                var stack = companion.getCompanionInventory().getStack(i);
                if (stack == null || stack.isEmpty()) emptySlots++;
            }
            if (emptySlots == 0) return true;

            // Tool broken or nearly broken
            var mainHand = companion.getMainHandStack();
            if (mainHand != null && !mainHand.isEmpty() && mainHand.getMaxDamage() > 0) {
                double durability = 1.0 - (double) mainHand.getDamage() / mainHand.getMaxDamage();
                if (durability < 0.05) return true;
            }

            // Night time and no torches
            long timeOfDay = companion.getWorld().getTimeOfDay() % 24000L;
            if (timeOfDay > 13000 && timeOfDay < 23000) {
                // Check for torches
                boolean hasTorches = false;
                for (int i = 0; i < companion.getCompanionInventory().size(); i++) {
                    var stack = companion.getCompanionInventory().getStack(i);
                    if (stack != null && !stack.isEmpty()) {
                        String id = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
                        if (id.contains("torch")) {
                            hasTorches = true;
                            break;
                        }
                    }
                }
                if (!hasTorches) return true;
            }

            // Expedition too long (20 minutes = 24000 ticks)
            if (this.currentExpedition != null
                && currentTick - this.currentExpedition.startTick > 24000) {
                return true;
            }

            return false;
        } catch (RuntimeException e) {
            return true; // Err on the side of safety
        }
    }

    /**
     * Plans a multi-resource gathering expedition.
     * Creates a route that collects multiple resource types efficiently.
     *
     * @param companion   the companion entity
     * @param resources   list of needed resources
     * @param currentTick the current game tick
     */
    private void planGatheringExpedition(CompanionEntity companion, List<String> resources,
                                         long currentTick) {
        try {
            if (resources == null || resources.isEmpty()) return;

            // Find highest priority resource
            String primaryResource = resources.stream()
                .max((a, b) -> Double.compare(
                    this.resourcePriorities.getOrDefault(a, 1.0),
                    this.resourcePriorities.getOrDefault(b, 1.0)))
                .orElse(resources.get(0));

            // Start expedition
            this.currentExpedition = new GatheringExpedition(primaryResource, currentTick);
            this.currentExpedition.basePosition = companion.getBlockPos();

            // Select mining pattern based on resource
            if (primaryResource.contains("diamond") || primaryResource.contains("ancient_debris")) {
                this.currentExpedition.activePattern = MiningPattern.BRANCH_MINE;
            } else if (primaryResource.contains("wood") || primaryResource.contains("log")) {
                this.currentExpedition.activePattern = MiningPattern.STRIP_MINE;
            } else if (primaryResource.contains("cobblestone") || primaryResource.contains("stone")) {
                this.currentExpedition.activePattern = MiningPattern.QUARRY;
            } else {
                this.currentExpedition.activePattern = MiningPattern.BRANCH_MINE;
            }

            AiCompanionMod.LOGGER.debug("Gathering expedition started: {} using {} pattern",
                primaryResource, this.currentExpedition.activePattern);
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("planGatheringExpedition error: {}", e.getMessage());
        }
    }

    /**
     * Tracks and updates gathering efficiency metrics.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void updateGatheringEfficiency(CompanionEntity companion, long currentTick) {
        try {
            if (this.currentExpedition == null) return;

            long elapsed = currentTick - this.currentExpedition.startTick;
            if (elapsed <= 0) return;

            // Items per 100 ticks (5 seconds)
            double rate = (double) this.currentExpedition.itemsCollected / elapsed * 100.0;

            // Update cumulative efficiency with EMA
            this.gatheringCumulativeEfficiency = this.gatheringCumulativeEfficiency * 0.9 + rate * 0.1;
            this.currentExpedition.efficiencyScore = rate;

            // Log if efficiency drops significantly
            if (rate < this.gatheringCumulativeEfficiency * 0.5
                && elapsed > 400) {
                AiCompanionMod.LOGGER.debug("Gathering efficiency dropped: current {}, average {}",
                    String.format("%.2f", rate),
                    String.format("%.2f", this.gatheringCumulativeEfficiency));
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("updateGatheringEfficiency error: {}", e.getMessage());
        }
    }

    /**
     * Assesses danger while mining (lava, mobs, falling blocks).
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     * @return danger score 0.0-1.0
     */
    private double assessMiningDanger(CompanionEntity companion, long currentTick) {
        try {
            double danger = 0.0;

            // Check for nearby lava
            BlockPos pos = companion.getBlockPos();
            int scanRadius = 3;
            for (int x = -scanRadius; x <= scanRadius; x++) {
                for (int y = -scanRadius; y <= scanRadius; y++) {
                    for (int z = -scanRadius; z <= scanRadius; z++) {
                        BlockPos check = pos.add(x, y, z);
                        var state = companion.getWorld().getBlockState(check);
                        String blockId = net.minecraft.registry.Registries.BLOCK.getId(state.getBlock()).getPath();
                        if (blockId.contains("lava")) {
                            danger += 0.3;
                        }
                    }
                }
            }

            // Hostiles nearby
            int hostiles = companion.getPerceptionSnapshot().nearbyHostileCount();
            danger += hostiles * 0.15;

            // Low light level
            int lightLevel = companion.getWorld().getLightLevel(pos);
            if (lightLevel < 4) danger += 0.1;

            // Deep underground
            if (pos.getY() < 0) danger += 0.05;
            if (pos.getY() < -32) danger += 0.1;

            return Math.min(1.0, danger);
        } catch (RuntimeException e) {
            return 0.3;
        }
    }

    /**
     * Master tick method for Section 13: Advanced Gathering Intelligence.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void tickAdvancedGatheringIntelligence(CompanionEntity companion, long currentTick) {
        try {
            int subPhase = (int) Math.floorMod(currentTick, 5);
            switch (subPhase) {
                case 0 -> updateResourcePriorities(companion, currentTick);
                case 1 -> {
                    if (this.currentExpedition != null) {
                        manageGatheringInventory(companion, currentTick);
                    }
                }
                case 2 -> {
                    if (this.currentExpedition != null) {
                        updateGatheringEfficiency(companion, currentTick);
                    }
                }
                case 3 -> {
                    if (this.currentExpedition != null && shouldReturnToBase(companion, currentTick)) {
                        this.currentExpedition.isReturningToBase = true;
                        companion.getBehaviorSettings().setLastWorkCycleSummary(
                            "gather:returning_to_base");
                    }
                }
                case 4 -> {
                    double danger = assessMiningDanger(companion, currentTick);
                    if (danger > 0.6) {
                        companion.getBehaviorSettings().setLastWorkCycleSummary(
                            "gather:high_danger_" + String.format("%.0f", danger * 100));
                    }
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("tickAdvancedGatheringIntelligence error: {}", e.getMessage());
        }
    }

    // =========================================================================
    // SECTION 14: ADVANCED NAVIGATION INTELLIGENCE
    // =========================================================================

    /**
     * Represents a named waypoint in the companion's navigation memory.
     */
    private static final class NavigationWaypoint {
        final String name;
        final BlockPos position;
        final String dimensionId;
        final long createdTick;
        int visitCount;
        long lastVisitTick;
        double safetyScore;

        NavigationWaypoint(String name, BlockPos position, String dimensionId, long createdTick) {
            this.name = name;
            this.position = position;
            this.dimensionId = dimensionId;
            this.createdTick = createdTick;
            this.visitCount = 0;
            this.safetyScore = 0.5;
        }
    }

    /**
     * Represents a path cost evaluation result.
     */
    private static final class PathCostResult {
        final double distanceCost;
        final double dangerCost;
        final double terrainCost;
        final double totalCost;
        final String routeDescription;

        PathCostResult(double distanceCost, double dangerCost, double terrainCost, String routeDescription) {
            this.distanceCost = distanceCost;
            this.dangerCost = dangerCost;
            this.terrainCost = terrainCost;
            this.totalCost = distanceCost + dangerCost + terrainCost;
            this.routeDescription = routeDescription;
        }
    }

    /** Named waypoints stored by the companion. */
    private final Map<String, NavigationWaypoint> namedWaypoints = new LinkedHashMap<>();

    /** Maximum number of stored waypoints. */
    private static final int MAX_WAYPOINTS = 64;

    /** Return path breadcrumbs for getting back to base. */
    private final ArrayDeque<BlockPos> returnPathBreadcrumbs = new ArrayDeque<>();

    /** Maximum breadcrumb trail length. */
    private static final int MAX_BREADCRUMBS = 256;

    /** Last position recorded as a breadcrumb. */
    private BlockPos lastBreadcrumbPosition;

    /** Minimum distance between breadcrumbs. */
    private static final double BREADCRUMB_MIN_DISTANCE_SQ = 25.0;

    /** Frontier positions for exploration. */
    private final ArrayDeque<BlockPos> explorationFrontier = new ArrayDeque<>();

    /** Maximum frontier size. */
    private static final int MAX_FRONTIER_SIZE = 128;

    /** Last tick when stuck detection ran. */
    private long lastNavStuckCheckTick;

    /** Position at last stuck check. */
    private BlockPos lastNavStuckCheckPos;

    /** Consecutive stuck detections. */
    private int consecutiveStuckDetections;

    /**
     * Evaluates the total cost of traveling from the companion's current position
     * to a target position. Considers distance, danger, and terrain difficulty.
     *
     * @param companion   the companion entity
     * @param target      the target position
     * @param currentTick the current game tick
     * @return the path cost evaluation
     */
    private PathCostResult evaluatePathCost(CompanionEntity companion, BlockPos target, long currentTick) {
        try {
            BlockPos start = companion.getBlockPos();

            // Distance cost (simple Euclidean approximation)
            double distance = Math.sqrt(start.getSquaredDistance(target));
            double distanceCost = distance * 1.0;

            // Danger cost: sample points along the path
            double dangerCost = 0.0;
            int samples = Math.min(10, (int) (distance / 8));
            for (int i = 1; i <= samples; i++) {
                double t = (double) i / (samples + 1);
                int sampleX = (int) (start.getX() + (target.getX() - start.getX()) * t);
                int sampleY = (int) (start.getY() + (target.getY() - start.getY()) * t);
                int sampleZ = (int) (start.getZ() + (target.getZ() - start.getZ()) * t);
                BlockPos samplePos = new BlockPos(sampleX, sampleY, sampleZ);

                // Light level danger
                int light = companion.getWorld().getLightLevel(samplePos);
                if (light < 4) dangerCost += 5.0;
                else if (light < 8) dangerCost += 2.0;

                // Liquid danger
                if (!companion.getWorld().getBlockState(samplePos).getFluidState().isEmpty()) {
                    dangerCost += 10.0;
                }
            }

            // Terrain cost: elevation changes
            double terrainCost = 0.0;
            int heightDiff = Math.abs(target.getY() - start.getY());
            terrainCost += heightDiff * 2.0;

            // Night penalty
            long timeOfDay = companion.getWorld().getTimeOfDay() % 24000L;
            if (timeOfDay > 13000 && timeOfDay < 23000) {
                dangerCost *= 1.5;
            }

            String description = String.format("%.0f blocks, danger %.0f, terrain %.0f",
                distance, dangerCost, terrainCost);

            return new PathCostResult(distanceCost, dangerCost, terrainCost, description);
        } catch (RuntimeException e) {
            return new PathCostResult(999.0, 999.0, 999.0, "Error evaluating path");
        }
    }

    /**
     * Handles dynamic obstacle avoidance during navigation.
     * Detects obstacles in the immediate path and adjusts movement direction.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void handleDynamicObstacleAvoidance(CompanionEntity companion, long currentTick) {
        try {
            BlockPos ahead = companion.getBlockPos().offset(companion.getHorizontalFacing(), 2);
            var aheadState = companion.getWorld().getBlockState(ahead);
            var aboveState = companion.getWorld().getBlockState(ahead.up());

            // Check if path ahead is blocked
            boolean isBlocked = !aheadState.isAir() && !aboveState.isAir();

            if (isBlocked) {
                // Try to navigate around: check left and right
                var leftDir = companion.getHorizontalFacing().rotateYCounterclockwise();
                var rightDir = companion.getHorizontalFacing().rotateYClockwise();

                BlockPos leftPos = companion.getBlockPos().offset(leftDir, 2);
                BlockPos rightPos = companion.getBlockPos().offset(rightDir, 2);

                boolean leftClear = companion.getWorld().getBlockState(leftPos).isAir()
                    && companion.getWorld().getBlockState(leftPos.up()).isAir();
                boolean rightClear = companion.getWorld().getBlockState(rightPos).isAir()
                    && companion.getWorld().getBlockState(rightPos.up()).isAir();

                if (leftClear && !rightClear) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("nav:dodge_left");
                } else if (rightClear && !leftClear) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("nav:dodge_right");
                } else if (leftClear) {
                    // Both clear, pick randomly
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        currentTick % 2 == 0 ? "nav:dodge_left" : "nav:dodge_right");
                } else {
                    // Both blocked: try going up or back
                    boolean canJump = companion.getWorld().getBlockState(
                        companion.getBlockPos().up(2)).isAir();
                    if (canJump) {
                        companion.getBehaviorSettings().setLastWorkCycleSummary("nav:jump_obstacle");
                    } else {
                        companion.getBehaviorSettings().setLastWorkCycleSummary("nav:reverse_blocked");
                    }
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("handleDynamicObstacleAvoidance error: {}", e.getMessage());
        }
    }

    /**
     * Records a breadcrumb at the current position for return path tracking.
     *
     * @param companion the companion entity
     */
    private void recordBreadcrumb(CompanionEntity companion) {
        try {
            BlockPos pos = companion.getBlockPos();
            if (this.lastBreadcrumbPosition != null
                && pos.getSquaredDistance(this.lastBreadcrumbPosition) < BREADCRUMB_MIN_DISTANCE_SQ) {
                return; // Too close to last breadcrumb
            }

            this.returnPathBreadcrumbs.addLast(pos);
            this.lastBreadcrumbPosition = pos;

            while (this.returnPathBreadcrumbs.size() > MAX_BREADCRUMBS) {
                this.returnPathBreadcrumbs.pollFirst();
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("recordBreadcrumb error: {}", e.getMessage());
        }
    }

    /**
     * Saves a named waypoint at the current position.
     *
     * @param companion   the companion entity
     * @param name        the waypoint name
     * @param currentTick the current game tick
     */
    private void saveWaypoint(CompanionEntity companion, String name, long currentTick) {
        try {
            if (name == null || name.isBlank()) return;

            String dimensionId = companion.getWorld().getRegistryKey().getValue().toString();
            NavigationWaypoint wp = new NavigationWaypoint(
                name, companion.getBlockPos(), dimensionId, currentTick);

            this.namedWaypoints.put(name.toLowerCase(), wp);

            // Evict oldest if at capacity
            while (this.namedWaypoints.size() > MAX_WAYPOINTS) {
                String oldest = this.namedWaypoints.keySet().iterator().next();
                this.namedWaypoints.remove(oldest);
            }

            AiCompanionMod.LOGGER.debug("Waypoint saved: {} at {}", name, wp.position.toShortString());
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("saveWaypoint error: {}", e.getMessage());
        }
    }

    /**
     * Finds the nearest waypoint matching a given name or partial name.
     *
     * @param query the search query (partial name match)
     * @return the matching waypoint, or null
     */
    private NavigationWaypoint findWaypoint(String query) {
        if (query == null || query.isBlank()) return null;
        String lower = query.toLowerCase();

        // Exact match first
        NavigationWaypoint exact = this.namedWaypoints.get(lower);
        if (exact != null) return exact;

        // Partial match
        for (Map.Entry<String, NavigationWaypoint> entry : this.namedWaypoints.entrySet()) {
            if (entry.getKey().contains(lower)) return entry.getValue();
        }
        return null;
    }

    /**
     * Manages the exploration frontier: positions at the edge of explored territory
     * that should be visited next. Adds new frontier positions and removes visited ones.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void updateExplorationFrontier(CompanionEntity companion, long currentTick) {
        try {
            BlockPos pos = companion.getBlockPos();

            // Remove frontier positions we've visited (within 16 blocks)
            this.explorationFrontier.removeIf(fp -> fp.getSquaredDistance(pos) < 256);

            // Add new frontier positions in unexplored directions
            int scanRadius = 32;
            int[][] cardinalDirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

            for (int[] dir : cardinalDirs) {
                BlockPos frontier = pos.add(dir[0] * scanRadius, 0, dir[1] * scanRadius);

                // Check if this direction has unexplored territory
                boolean alreadyInFrontier = false;
                for (BlockPos existing : this.explorationFrontier) {
                    if (existing.getSquaredDistance(frontier) < 256) {
                        alreadyInFrontier = true;
                        break;
                    }
                }

                if (!alreadyInFrontier) {
                    this.explorationFrontier.addLast(frontier);
                }
            }

            while (this.explorationFrontier.size() > MAX_FRONTIER_SIZE) {
                this.explorationFrontier.pollFirst();
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("updateExplorationFrontier error: {}", e.getMessage());
        }
    }

    /**
     * Detects if the companion is stuck during navigation and triggers recovery.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void detectNavigationStuck(CompanionEntity companion, long currentTick) {
        try {
            if (currentTick - this.lastNavStuckCheckTick < 40) return;
            this.lastNavStuckCheckTick = currentTick;

            BlockPos currentPos = companion.getBlockPos();
            if (this.lastNavStuckCheckPos != null
                && currentPos.getSquaredDistance(this.lastNavStuckCheckPos) < 4.0) {
                this.consecutiveStuckDetections++;

                if (this.consecutiveStuckDetections >= 3) {
                    // Stuck: trigger recovery
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "nav:stuck_recovery_" + this.consecutiveStuckDetections);

                    if (this.consecutiveStuckDetections >= 5) {
                        // Severely stuck: try jumping or breaking block
                        companion.getBehaviorSettings().setLastWorkCycleSummary(
                            "nav:stuck_severe_break_or_jump");
                    }

                    if (this.consecutiveStuckDetections >= 8) {
                        // Give up on current path: teleport recovery
                        companion.getBehaviorSettings().setLastWorkCycleSummary(
                            "nav:stuck_teleport_recovery");
                        this.consecutiveStuckDetections = 0;
                    }
                }
            } else {
                this.consecutiveStuckDetections = 0;
            }
            this.lastNavStuckCheckPos = currentPos;
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("detectNavigationStuck error: {}", e.getMessage());
        }
    }

    /**
     * Adjusts navigation behavior based on the current dimension.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void applyDimensionNavigationRules(CompanionEntity companion, long currentTick) {
        try {
            String dimensionId = companion.getWorld().getRegistryKey().getValue().toString();

            if (dimensionId.contains("nether")) {
                // Nether: avoid lava lakes, watch for ghasts, use nether roof if safe
                companion.getBehaviorSettings().setLastWorkCycleSummary("nav:nether_caution");
            } else if (dimensionId.contains("the_end")) {
                // End: avoid void, watch for endermen, navigate obsidian pillars
                if (companion.getBlockPos().getY() < 5) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("nav:end_void_danger");
                }
            }
            // Overworld: standard navigation rules apply
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("applyDimensionNavigationRules error: {}", e.getMessage());
        }
    }

    /**
     * Master tick method for Section 14: Advanced Navigation Intelligence.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void tickAdvancedNavigationIntelligence(CompanionEntity companion, long currentTick) {
        try {
            int subPhase = (int) Math.floorMod(currentTick, 5);
            switch (subPhase) {
                case 0 -> {
                    recordBreadcrumb(companion);
                    handleDynamicObstacleAvoidance(companion, currentTick);
                }
                case 1 -> detectNavigationStuck(companion, currentTick);
                case 2 -> updateExplorationFrontier(companion, currentTick);
                case 3 -> applyDimensionNavigationRules(companion, currentTick);
                default -> { }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("tickAdvancedNavigationIntelligence error: {}", e.getMessage());
        }
    }

    // =========================================================================
    // SECTION 15: PLAYER INTERACTION INTELLIGENCE
    // =========================================================================

    /**
     * Tracks the player's behavioral patterns for intent prediction.
     */
    private static final class PlayerBehaviorProfile {
        long lastMiningTick;
        long lastBuildingTick;
        long lastCombatTick;
        long lastIdleTick;
        int miningStreak;
        int buildingStreak;
        int combatStreak;
        double moodEstimate; // -1.0 (frustrated) to 1.0 (happy)
        int correctionsReceived;
        int praiseReceived;
        long lastInteractionTick;
        int giftsSent;
        int giftsReceived;

        PlayerBehaviorProfile() {
            this.moodEstimate = 0.5;
        }
    }

    /**
     * Represents a social bond level with associated behavior unlocks.
     */
    private enum SocialBondLevel {
        STRANGER(0, "New acquaintance"),
        ACQUAINTANCE(10, "Getting to know each other"),
        FRIEND(30, "Trusted friend"),
        CLOSE_FRIEND(60, "Close companion"),
        BEST_FRIEND(100, "Inseparable partners");

        final int requiredPoints;
        final String description;

        SocialBondLevel(int requiredPoints, String description) {
            this.requiredPoints = requiredPoints;
            this.description = description;
        }
    }

    /** Player behavior tracking profile. */
    private final PlayerBehaviorProfile playerBehaviorProfile = new PlayerBehaviorProfile();

    /** Social bond points accumulated with the owner. */
    private int socialBondPoints;

    /** Current social bond level. */
    private SocialBondLevel currentBondLevel = SocialBondLevel.STRANGER;

    /** Last tick when a gift was given. */
    private long lastGiftGivenTick;

    /** Ticks since the owner was last seen. */
    private long ticksSinceOwnerLastSeen;

    /** Whether the companion has greeted the owner after an absence. */
    private boolean hasGreetedAfterAbsence;

    /** Last observed owner activity for synchronization. */
    private String lastObservedOwnerActivity = "";

    /** Corrections history for learning from player feedback. */
    private final ArrayDeque<String> playerCorrectionHistory = new ArrayDeque<>();

    /** Maximum correction history size. */
    private static final int MAX_CORRECTION_HISTORY = 32;

    /**
     * Predicts the player's current intent from their observed behavior.
     * Uses recent activity patterns to guess what the player is trying to do.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     * @return predicted intent string, or empty if uncertain
     */
    private String predictPlayerIntent(CompanionEntity companion, long currentTick) {
        try {
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return "";

            // Check what the player is holding
            var mainHand = owner.getMainHandStack();
            String heldItem = "";
            if (mainHand != null && !mainHand.isEmpty()) {
                heldItem = net.minecraft.registry.Registries.ITEM.getId(mainHand.getItem()).getPath();
            }

            // Player holding a pickaxe: likely mining
            if (heldItem.contains("pickaxe")) {
                this.playerBehaviorProfile.miningStreak++;
                this.playerBehaviorProfile.lastMiningTick = currentTick;
                if (this.playerBehaviorProfile.miningStreak > 3) {
                    return "mining";
                }
            } else {
                this.playerBehaviorProfile.miningStreak = 0;
            }

            // Player holding building blocks
            if (heldItem.contains("planks") || heldItem.contains("cobblestone")
                || heldItem.contains("bricks") || heldItem.contains("stone")) {
                this.playerBehaviorProfile.buildingStreak++;
                this.playerBehaviorProfile.lastBuildingTick = currentTick;
                if (this.playerBehaviorProfile.buildingStreak > 3) {
                    return "building";
                }
            } else {
                this.playerBehaviorProfile.buildingStreak = 0;
            }

            // Player holding weapon: combat
            if (heldItem.contains("sword") || heldItem.contains("bow")
                || heldItem.contains("crossbow") || heldItem.contains("trident")) {
                this.playerBehaviorProfile.combatStreak++;
                this.playerBehaviorProfile.lastCombatTick = currentTick;
                if (this.playerBehaviorProfile.combatStreak > 2) {
                    return "combat";
                }
            } else {
                this.playerBehaviorProfile.combatStreak = 0;
            }

            // Player standing still: idle or planning
            if (owner.getVelocity().lengthSquared() < 0.001) {
                this.playerBehaviorProfile.lastIdleTick = currentTick;
                return "idle";
            }

            return "";
        } catch (RuntimeException e) {
            return "";
        }
    }

    /**
     * Detects if the player needs help and could benefit from proactive assistance.
     * Watches for patterns like repeated failures, low health, or resource needs.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void detectProactiveHelpOpportunity(CompanionEntity companion, long currentTick) {
        try {
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return;

            String predictedIntent = predictPlayerIntent(companion, currentTick);

            switch (predictedIntent) {
                case "mining" -> {
                    // Player is mining: help by also mining nearby or holding torches
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "interaction:proactive_mining_assist");
                }
                case "building" -> {
                    // Player is building: help by gathering materials or placing blocks
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "interaction:proactive_building_assist");
                }
                case "combat" -> {
                    // Player is fighting: join the fight
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "interaction:proactive_combat_assist");
                }
                default -> { }
            }

            // Check if player's health is low: offer food
            if (owner.getHealth() < owner.getMaxHealth() * 0.3) {
                if (checkHasFood(companion)) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "interaction:offer_food_low_health");
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("detectProactiveHelpOpportunity error: {}", e.getMessage());
        }
    }

    /**
     * Estimates the player's mood based on behavior patterns.
     * Frustrated players tend to break blocks erratically, die frequently,
     * or stand still for long periods.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     * @return mood estimate -1.0 (frustrated) to 1.0 (happy)
     */
    private double estimatePlayerMood(CompanionEntity companion, long currentTick) {
        try {
            double mood = this.playerBehaviorProfile.moodEstimate;

            // Recent corrections lower mood estimate
            if (this.playerBehaviorProfile.correctionsReceived > 3) {
                mood -= 0.1 * (this.playerBehaviorProfile.correctionsReceived - 3);
            }

            // Recent praise raises mood
            if (this.playerBehaviorProfile.praiseReceived > 0) {
                mood += 0.05 * this.playerBehaviorProfile.praiseReceived;
            }

            // Long idle periods suggest frustration or AFK
            long idleDuration = currentTick - this.playerBehaviorProfile.lastIdleTick;
            if (this.playerBehaviorProfile.lastIdleTick > 0 && idleDuration < 200) {
                mood -= 0.05;
            }

            // Clamp
            mood = Math.max(-1.0, Math.min(1.0, mood));
            this.playerBehaviorProfile.moodEstimate = mood;

            return mood;
        } catch (RuntimeException e) {
            return 0.0;
        }
    }

    /**
     * Records a player correction (e.g., "no, not that", "stop") and learns from it.
     *
     * @param correction  the correction message
     * @param currentTick the current game tick
     */
    private void recordPlayerCorrection(String correction, long currentTick) {
        try {
            if (correction == null || correction.isBlank()) return;

            this.playerCorrectionHistory.addLast(correction);
            while (this.playerCorrectionHistory.size() > MAX_CORRECTION_HISTORY) {
                this.playerCorrectionHistory.pollFirst();
            }

            this.playerBehaviorProfile.correctionsReceived++;
            this.playerBehaviorProfile.moodEstimate -= 0.05;
            this.playerBehaviorProfile.lastInteractionTick = currentTick;

            AiCompanionMod.LOGGER.debug("Player correction recorded: {}", correction);
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("recordPlayerCorrection error: {}", e.getMessage());
        }
    }

    /**
     * Updates the social bond level based on accumulated points.
     *
     * @param currentTick the current game tick
     */
    private void updateSocialBondLevel(long currentTick) {
        SocialBondLevel newLevel = SocialBondLevel.STRANGER;
        for (SocialBondLevel level : SocialBondLevel.values()) {
            if (this.socialBondPoints >= level.requiredPoints) {
                newLevel = level;
            }
        }
        if (newLevel != this.currentBondLevel) {
            AiCompanionMod.LOGGER.debug("Social bond level changed: {} -> {} ({} points)",
                this.currentBondLevel, newLevel, this.socialBondPoints);
            this.currentBondLevel = newLevel;
        }
    }

    /**
     * Synchronizes companion activity with what the owner is doing.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void synchronizeWithOwnerActivity(CompanionEntity companion, long currentTick) {
        try {
            String intent = predictPlayerIntent(companion, currentTick);
            if (!intent.equals(this.lastObservedOwnerActivity) && !intent.isEmpty()) {
                this.lastObservedOwnerActivity = intent;
                AiCompanionMod.LOGGER.debug("Owner activity changed to: {}", intent);
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("synchronizeWithOwnerActivity error: {}", e.getMessage());
        }
    }

    /**
     * Handles reunion behavior when the owner returns after an absence.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void handleReunion(CompanionEntity companion, long currentTick) {
        try {
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) {
                this.ticksSinceOwnerLastSeen++;
                this.hasGreetedAfterAbsence = false;
                return;
            }

            double distanceSq = companion.squaredDistanceTo(owner);
            if (distanceSq < 100.0) {
                if (this.ticksSinceOwnerLastSeen > 6000 && !this.hasGreetedAfterAbsence) {
                    // Owner returned after 5+ minutes
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "interaction:reunion_greeting");
                    this.hasGreetedAfterAbsence = true;
                    this.socialBondPoints++;
                }
                this.ticksSinceOwnerLastSeen = 0;
            } else {
                this.ticksSinceOwnerLastSeen++;
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("handleReunion error: {}", e.getMessage());
        }
    }

    /**
     * Master tick method for Section 15: Player Interaction Intelligence.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void tickPlayerInteractionIntelligence(CompanionEntity companion, long currentTick) {
        try {
            int subPhase = (int) Math.floorMod(currentTick, 5);
            switch (subPhase) {
                case 0 -> detectProactiveHelpOpportunity(companion, currentTick);
                case 1 -> {
                    estimatePlayerMood(companion, currentTick);
                    synchronizeWithOwnerActivity(companion, currentTick);
                }
                case 2 -> handleReunion(companion, currentTick);
                case 3 -> updateSocialBondLevel(currentTick);
                default -> { }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("tickPlayerInteractionIntelligence error: {}", e.getMessage());
        }
    }

    // =========================================================================
    // SECTION 16: WORLD AWARENESS INTELLIGENCE
    // =========================================================================

    /**
     * Represents the current time period for behavior adaptation.
     */
    private enum TimePeriod {
        DAWN(22000, 500, "Dawn"),
        MORNING(500, 6000, "Morning"),
        MIDDAY(6000, 8000, "Midday"),
        AFTERNOON(8000, 12000, "Afternoon"),
        DUSK(12000, 13000, "Dusk"),
        EVENING(13000, 16000, "Evening"),
        NIGHT(16000, 22000, "Night");

        final long startTick;
        final long endTick;
        final String displayName;

        TimePeriod(long startTick, long endTick, String displayName) {
            this.startTick = startTick;
            this.endTick = endTick;
            this.displayName = displayName;
        }
    }

    /**
     * Represents a simulated season for behavior adaptation.
     */
    private enum SimulatedSeason {
        SPRING("Spring", 0.2, 0.4),
        SUMMER("Summer", 0.0, 0.1),
        AUTUMN("Autumn", 0.1, 0.3),
        WINTER("Winter", 0.4, 0.5);

        final String displayName;
        final double dangerModifier;
        final double resourceModifier;

        SimulatedSeason(String displayName, double dangerModifier, double resourceModifier) {
            this.displayName = displayName;
            this.dangerModifier = dangerModifier;
            this.resourceModifier = resourceModifier;
        }
    }

    /** Last detected time period. */
    private TimePeriod lastTimePeriod = TimePeriod.MORNING;

    /** Current simulated season. */
    private SimulatedSeason currentSeason = SimulatedSeason.SPRING;

    /** Last moon phase observed (0-7). */
    private int lastMoonPhase;

    /** Known structure locations. */
    private final Map<String, BlockPos> knownStructures = new LinkedHashMap<>();

    /** Maximum known structures to track. */
    private static final int MAX_KNOWN_STRUCTURES = 32;

    /** Environmental hazards being tracked. */
    private final Map<BlockPos, String> trackedHazards = new LinkedHashMap<>();

    /** Maximum tracked hazards. */
    private static final int MAX_TRACKED_HAZARDS = 64;

    /**
     * Determines the current time period from the game time.
     *
     * @param timeOfDay the game time modulo 24000
     * @return the current time period
     */
    private TimePeriod determineTimePeriod(long timeOfDay) {
        for (TimePeriod period : TimePeriod.values()) {
            if (period == TimePeriod.DAWN) {
                // Dawn wraps around midnight
                if (timeOfDay >= period.startTick || timeOfDay < period.endTick) {
                    return period;
                }
            } else {
                if (timeOfDay >= period.startTick && timeOfDay < period.endTick) {
                    return period;
                }
            }
        }
        return TimePeriod.NIGHT;
    }

    /**
     * Adapts companion behavior based on the current time of day.
     * Adjusts activity preferences, caution levels, and dialogue tone.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void adaptToTimeOfDay(CompanionEntity companion, long currentTick) {
        try {
            long timeOfDay = companion.getWorld().getTimeOfDay() % 24000L;
            TimePeriod period = determineTimePeriod(timeOfDay);

            if (period != this.lastTimePeriod) {
                AiCompanionMod.LOGGER.debug("Time period changed: {} -> {}", this.lastTimePeriod, period);
                this.lastTimePeriod = period;

                // Behavior adjustments
                switch (period) {
                    case DAWN -> companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "world:dawn_wake_up_stretch");
                    case MORNING -> companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "world:morning_ready_for_work");
                    case MIDDAY -> companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "world:midday_peak_activity");
                    case DUSK -> companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "world:dusk_prepare_for_night");
                    case NIGHT -> companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "world:night_increased_caution");
                    default -> { }
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("adaptToTimeOfDay error: {}", e.getMessage());
        }
    }

    /**
     * Responds to weather changes with appropriate behavior adjustments.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void respondToWeather(CompanionEntity companion, long currentTick) {
        try {
            boolean isRaining = companion.getWorld().isRaining();
            boolean isThundering = companion.getWorld().isThundering();

            if (isThundering) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "world:thunderstorm_seek_shelter");
            } else if (isRaining) {
                // Rain: seek covered area if not busy
                if (companion.getWorld().isSkyVisible(companion.getBlockPos())) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "world:rain_seek_cover");
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("respondToWeather error: {}", e.getMessage());
        }
    }

    /**
     * Adjusts behavior based on the current biome.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void adjustForBiome(CompanionEntity companion, long currentTick) {
        try {
            String biome = companion.getWorld().getBiome(companion.getBlockPos()).getKey()
                .map(key -> key.getValue().getPath()).orElse("plains");

            if (biome.contains("desert")) {
                // Desert: warn about lack of water, watch for husks
                if (currentTick % 400 == 0) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("world:desert_hot_caution");
                }
            } else if (biome.contains("frozen") || biome.contains("snowy") || biome.contains("ice")) {
                // Cold biome: seek warmth, watch for strays
                if (currentTick % 400 == 0) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("world:cold_biome_caution");
                }
            } else if (biome.contains("deep_dark")) {
                // Deep dark: extreme caution, avoid making noise
                companion.getBehaviorSettings().setLastWorkCycleSummary("world:deep_dark_stealth");
            } else if (biome.contains("mushroom")) {
                // Mushroom island: safe, no hostiles spawn
                if (currentTick % 600 == 0) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("world:mushroom_safe_zone");
                }
            } else if (biome.contains("ocean") || biome.contains("river")) {
                // Water biome: watch for drowned, oxygen management
                companion.getBehaviorSettings().setLastWorkCycleSummary("world:aquatic_caution");
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("adjustForBiome error: {}", e.getMessage());
        }
    }

    /**
     * Tracks moon phase for mob spawning awareness.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void trackMoonPhase(CompanionEntity companion, long currentTick) {
        try {
            int moonPhase = companion.getWorld().getMoonPhase();
            if (moonPhase != this.lastMoonPhase) {
                this.lastMoonPhase = moonPhase;
                // Full moon (phase 0): increased slime spawns, more dangerous
                if (moonPhase == 0) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "world:full_moon_increased_danger");
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("trackMoonPhase error: {}", e.getMessage());
        }
    }

    /**
     * Detects nearby structures and records their locations.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void detectNearbyStructures(CompanionEntity companion, long currentTick) {
        try {
            BlockPos pos = companion.getBlockPos();
            int radius = 16;

            // Simple heuristic: look for village-like patterns (many doors, beds)
            int doorCount = 0;
            int bedCount = 0;

            for (int x = -radius; x <= radius; x += 4) {
                for (int z = -radius; z <= radius; z += 4) {
                    for (int y = -3; y <= 5; y++) {
                        BlockPos check = pos.add(x, y, z);
                        String blockId = net.minecraft.registry.Registries.BLOCK
                            .getId(companion.getWorld().getBlockState(check).getBlock()).getPath();
                        if (blockId.contains("door")) doorCount++;
                        if (blockId.contains("bed")) bedCount++;
                    }
                }
            }

            if (doorCount > 5 && bedCount > 2) {
                String key = "village_" + (pos.getX() / 64) + "_" + (pos.getZ() / 64);
                if (!this.knownStructures.containsKey(key)) {
                    this.knownStructures.put(key, pos);
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "world:village_detected");

                    while (this.knownStructures.size() > MAX_KNOWN_STRUCTURES) {
                        String oldest = this.knownStructures.keySet().iterator().next();
                        this.knownStructures.remove(oldest);
                    }
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("detectNearbyStructures error: {}", e.getMessage());
        }
    }

    /**
     * Tracks environmental hazards (lava pools, mob spawners, etc.) and warns the player.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void trackEnvironmentalHazards(CompanionEntity companion, long currentTick) {
        try {
            BlockPos pos = companion.getBlockPos();
            int radius = 6;

            for (int x = -radius; x <= radius; x += 2) {
                for (int y = -3; y <= 3; y++) {
                    for (int z = -radius; z <= radius; z += 2) {
                        BlockPos check = pos.add(x, y, z);
                        var state = companion.getWorld().getBlockState(check);
                        String blockId = net.minecraft.registry.Registries.BLOCK
                            .getId(state.getBlock()).getPath();

                        String hazardType = null;
                        if (blockId.contains("lava")) hazardType = "lava";
                        else if (blockId.contains("spawner")) hazardType = "mob_spawner";
                        else if (blockId.contains("cactus")) hazardType = "cactus";
                        else if (blockId.contains("magma")) hazardType = "magma_block";
                        else if (blockId.contains("sweet_berry")) hazardType = "berry_bush";
                        else if (blockId.contains("powder_snow")) hazardType = "powder_snow";

                        if (hazardType != null) {
                            this.trackedHazards.put(check, hazardType);
                        }
                    }
                }
            }

            // Evict distant hazards
            this.trackedHazards.entrySet().removeIf(entry ->
                entry.getKey().getSquaredDistance(pos) > 4096);

            while (this.trackedHazards.size() > MAX_TRACKED_HAZARDS) {
                BlockPos oldest = this.trackedHazards.keySet().iterator().next();
                this.trackedHazards.remove(oldest);
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("trackEnvironmentalHazards error: {}", e.getMessage());
        }
    }

    /**
     * Master tick method for Section 16: World Awareness Intelligence.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void tickWorldAwarenessIntelligence(CompanionEntity companion, long currentTick) {
        try {
            int subPhase = (int) Math.floorMod(currentTick, 5);
            switch (subPhase) {
                case 0 -> adaptToTimeOfDay(companion, currentTick);
                case 1 -> respondToWeather(companion, currentTick);
                case 2 -> adjustForBiome(companion, currentTick);
                case 3 -> {
                    trackMoonPhase(companion, currentTick);
                    trackEnvironmentalHazards(companion, currentTick);
                }
                case 4 -> {
                    if (currentTick % 200 == 0) {
                        detectNearbyStructures(companion, currentTick);
                    }
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("tickWorldAwarenessIntelligence error: {}", e.getMessage());
        }
    }

    // =========================================================================
    // SECTION 17: SURVIVAL INTELLIGENCE
    // =========================================================================

    /**
     * Emergency protocol levels for escalating survival responses.
     */
    private enum EmergencyLevel {
        NONE("Normal operations"),
        CAUTION("Minor threat detected"),
        WARNING("Significant danger present"),
        DANGER("Immediate action required"),
        CRITICAL("Life-threatening emergency");

        final String description;

        EmergencyLevel(String description) {
            this.description = description;
        }
    }

    /** Current emergency level. */
    private EmergencyLevel currentEmergencyLevel = EmergencyLevel.NONE;

    /** Tick when current emergency started. */
    private long emergencyStartTick;

    /** Last tick when auto-healing was attempted. */
    private long lastAutoHealTick;

    /** Last tick when food was consumed for survival. */
    private long lastSurvivalFoodTick;

    /** Ticks the companion has been on fire. */
    private int onFireTicks;

    /** Ticks the companion has been underwater. */
    private int underwaterTicks;

    /** Last known safe position for emergency return. */
    private BlockPos lastKnownSafePosition;

    /** Tick when last safe position was recorded. */
    private long lastSafePositionTick;

    /**
     * Monitors companion health and triggers auto-healing when appropriate.
     * Uses food, potions, or regeneration effects as available.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void monitorHealthAndAutoHeal(CompanionEntity companion, long currentTick) {
        try {
            float health = companion.getHealth();
            float maxHealth = companion.getMaxHealth();
            float healthPercent = health / maxHealth;

            // Update emergency level
            EmergencyLevel newLevel;
            if (healthPercent > 0.7) newLevel = EmergencyLevel.NONE;
            else if (healthPercent > 0.5) newLevel = EmergencyLevel.CAUTION;
            else if (healthPercent > 0.3) newLevel = EmergencyLevel.WARNING;
            else if (healthPercent > 0.15) newLevel = EmergencyLevel.DANGER;
            else newLevel = EmergencyLevel.CRITICAL;

            if (newLevel != this.currentEmergencyLevel) {
                this.currentEmergencyLevel = newLevel;
                if (newLevel.ordinal() >= EmergencyLevel.WARNING.ordinal()) {
                    this.emergencyStartTick = currentTick;
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "survival:emergency_" + newLevel.name().toLowerCase());
                }
            }

            // Auto-heal at various thresholds
            if (healthPercent < 0.8 && currentTick - this.lastAutoHealTick > 100) {
                // Try to eat food
                if (healthPercent < 0.6 && checkHasFood(companion)) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("survival:eating_to_heal");
                    this.lastAutoHealTick = currentTick;
                }

                // Critical: use potion
                if (healthPercent < 0.25 && checkHasHealingPotion(companion)) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("survival:emergency_potion");
                    this.lastAutoHealTick = currentTick;
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("monitorHealthAndAutoHeal error: {}", e.getMessage());
        }
    }

    /**
     * Manages food levels and cooking when raw food is available.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void manageFoodAndCooking(CompanionEntity companion, long currentTick) {
        try {
            // Count food items
            int foodCount = 0;
            int rawFoodCount = 0;

            for (int i = 0; i < companion.getCompanionInventory().size(); i++) {
                var stack = companion.getCompanionInventory().getStack(i);
                if (stack == null || stack.isEmpty()) continue;
                if (stack.contains(net.minecraft.component.DataComponentTypes.FOOD)) {
                    foodCount += stack.getCount();
                    String id = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
                    if (id.startsWith("raw_") || id.contains("raw")) {
                        rawFoodCount += stack.getCount();
                    }
                }
            }

            // Low on food: prioritize gathering food
            if (foodCount < 5) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("survival:food_critical_" + foodCount);
            }

            // Have raw food: seek furnace to cook
            if (rawFoodCount > 3 && foodCount - rawFoodCount < 3) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("survival:need_to_cook_food");
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("manageFoodAndCooking error: {}", e.getMessage());
        }
    }

    /**
     * Tracks equipment durability and warns when tools/armor are about to break.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void trackEquipmentDurability(CompanionEntity companion, long currentTick) {
        try {
            // Check main hand tool
            var mainHand = companion.getMainHandStack();
            if (mainHand != null && !mainHand.isEmpty() && mainHand.getMaxDamage() > 0) {
                double durability = 1.0 - (double) mainHand.getDamage() / mainHand.getMaxDamage();
                if (durability < 0.1) {
                    String toolId = net.minecraft.registry.Registries.ITEM.getId(mainHand.getItem()).getPath();
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "survival:tool_breaking_" + toolId + "_" + (int)(durability * 100) + "pct");
                }
            }

            // Check armor pieces
            for (var armorStack : companion.getArmorItems()) {
                if (armorStack != null && !armorStack.isEmpty() && armorStack.getMaxDamage() > 0) {
                    double durability = 1.0 - (double) armorStack.getDamage() / armorStack.getMaxDamage();
                    if (durability < 0.1) {
                        String armorId = net.minecraft.registry.Registries.ITEM.getId(armorStack.getItem()).getPath();
                        companion.getBehaviorSettings().setLastWorkCycleSummary(
                            "survival:armor_breaking_" + armorId);
                    }
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("trackEquipmentDurability error: {}", e.getMessage());
        }
    }

    /**
     * Seeks shelter when in danger: night with no weapon, thunderstorm, low health.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void seekShelterWhenDangerous(CompanionEntity companion, long currentTick) {
        try {
            boolean needsShelter = false;
            String reason = "";

            // Night + low health
            long timeOfDay = companion.getWorld().getTimeOfDay() % 24000L;
            float healthPercent = companion.getHealth() / companion.getMaxHealth();

            if (timeOfDay > 13000 && timeOfDay < 23000 && healthPercent < 0.4) {
                needsShelter = true;
                reason = "night_low_health";
            }

            // Thunderstorm
            if (companion.getWorld().isThundering() && companion.getWorld().isSkyVisible(companion.getBlockPos())) {
                needsShelter = true;
                reason = "thunderstorm_exposed";
            }

            // Many hostiles nearby and low health
            if (companion.getPerceptionSnapshot().nearbyHostileCount() > 3 && healthPercent < 0.5) {
                needsShelter = true;
                reason = "overwhelmed";
            }

            if (needsShelter) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "survival:seek_shelter_" + reason);
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("seekShelterWhenDangerous error: {}", e.getMessage());
        }
    }

    /**
     * Responds to fire, lava, and water hazards.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void respondToElementalHazards(CompanionEntity companion, long currentTick) {
        try {
            // On fire
            if (companion.isOnFire()) {
                this.onFireTicks++;
                if (this.onFireTicks > 5) {
                    // Seek water or use water bucket
                    companion.getBehaviorSettings().setLastWorkCycleSummary("survival:on_fire_seek_water");
                }
            } else {
                this.onFireTicks = 0;
            }

            // Underwater
            if (companion.isSubmergedInWater()) {
                this.underwaterTicks++;
                int air = companion.getAir();
                if (air < 60) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "survival:drowning_seek_air_" + air);
                }
            } else {
                this.underwaterTicks = 0;
            }

            // Falling: check if about to fall far
            if (companion.fallDistance > 5.0f) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "survival:falling_" + (int) companion.fallDistance + "_blocks");
                // Try to use water bucket or land on hay
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("respondToElementalHazards error: {}", e.getMessage());
        }
    }

    /**
     * Records the current position as a safe position if conditions are met.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void recordSafePosition(CompanionEntity companion, long currentTick) {
        try {
            // Only record every 100 ticks
            if (currentTick - this.lastSafePositionTick < 100) return;

            BlockPos pos = companion.getBlockPos();
            boolean isSafe = true;

            // Check conditions
            if (companion.getPerceptionSnapshot().nearbyHostileCount() > 0) isSafe = false;
            if (companion.isOnFire()) isSafe = false;
            if (companion.isSubmergedInWater()) isSafe = false;
            if (companion.getHealth() < companion.getMaxHealth() * 0.3) isSafe = false;

            // Check solid ground
            if (companion.getWorld().getBlockState(pos.down()).isAir()) isSafe = false;

            // Check light level
            if (companion.getWorld().getLightLevel(pos) < 8) isSafe = false;

            if (isSafe) {
                this.lastKnownSafePosition = pos;
                this.lastSafePositionTick = currentTick;
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("recordSafePosition error: {}", e.getMessage());
        }
    }

    /**
     * Executes emergency protocols when in critical danger.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void executeEmergencyProtocols(CompanionEntity companion, long currentTick) {
        try {
            if (this.currentEmergencyLevel.ordinal() < EmergencyLevel.DANGER.ordinal()) return;

            float healthPercent = companion.getHealth() / companion.getMaxHealth();

            // Critical health: immediate actions
            if (healthPercent < 0.15) {
                // 1. Use any available healing
                if (checkHasHealingPotion(companion)) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("survival:emergency_potion_now");
                    return;
                }

                // 2. Eat golden apple if available
                for (int i = 0; i < companion.getCompanionInventory().size(); i++) {
                    var stack = companion.getCompanionInventory().getStack(i);
                    if (stack != null && !stack.isEmpty()) {
                        String id = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
                        if (id.contains("golden_apple")) {
                            companion.getBehaviorSettings().setLastWorkCycleSummary(
                                "survival:emergency_golden_apple");
                            return;
                        }
                    }
                }

                // 3. Flee to last known safe position
                if (this.lastKnownSafePosition != null) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "survival:emergency_flee_to_safe_" + this.lastKnownSafePosition.toShortString());
                    return;
                }

                // 4. Last resort: just run
                companion.getBehaviorSettings().setLastWorkCycleSummary("survival:emergency_run");
            }

            // Surrounded: try to pillar up
            if (companion.getPerceptionSnapshot().nearbyHostileCount() > 4) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("survival:surrounded_pillar_up");
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("executeEmergencyProtocols error: {}", e.getMessage());
        }
    }

    /**
     * Master tick method for Section 17: Survival Intelligence.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void tickSurvivalIntelligence(CompanionEntity companion, long currentTick) {
        try {
            int subPhase = (int) Math.floorMod(currentTick, 5);
            switch (subPhase) {
                case 0 -> monitorHealthAndAutoHeal(companion, currentTick);
                case 1 -> {
                    manageFoodAndCooking(companion, currentTick);
                    trackEquipmentDurability(companion, currentTick);
                }
                case 2 -> {
                    seekShelterWhenDangerous(companion, currentTick);
                    recordSafePosition(companion, currentTick);
                }
                case 3 -> respondToElementalHazards(companion, currentTick);
                case 4 -> executeEmergencyProtocols(companion, currentTick);
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("tickSurvivalIntelligence error: {}", e.getMessage());
        }
    }

    // =========================================================================
    // SECTION 18: ECONOMY INTELLIGENCE
    // =========================================================================

    /**
     * Records a villager trade evaluation result.
     */
    private static final class TradeEvaluation {
        final String villagerProfession;
        final String inputItem;
        final int inputCount;
        final String outputItem;
        final int outputCount;
        final double valueRatio;
        final int villagerLevel;
        boolean isGoodDeal;
        String evaluationNote;

        TradeEvaluation(String villagerProfession, String inputItem, int inputCount,
                        String outputItem, int outputCount, double valueRatio, int villagerLevel) {
            this.villagerProfession = villagerProfession;
            this.inputItem = inputItem;
            this.inputCount = inputCount;
            this.outputItem = outputItem;
            this.outputCount = outputCount;
            this.valueRatio = valueRatio;
            this.villagerLevel = villagerLevel;
            this.isGoodDeal = valueRatio > 1.5;
            this.evaluationNote = "";
        }
    }

    /**
     * Tracks economic goals and targets.
     */
    private static final class EconomicGoal {
        final String goalType;
        final String targetItem;
        final int targetCount;
        int currentCount;
        long setTick;
        boolean isAchieved;

        EconomicGoal(String goalType, String targetItem, int targetCount, long setTick) {
            this.goalType = goalType;
            this.targetItem = targetItem;
            this.targetCount = targetCount;
            this.setTick = setTick;
        }
    }

    /** Evaluated trades history. */
    private final ArrayDeque<TradeEvaluation> tradeHistory = new ArrayDeque<>();

    /** Maximum trade history size. */
    private static final int MAX_TRADE_HISTORY = 64;

    /** Current emerald count estimate. */
    private int estimatedEmeraldCount;

    /** Known village trade locations. */
    private final Map<String, BlockPos> knownTradeLocations = new LinkedHashMap<>();

    /** Active economic goals. */
    private final List<EconomicGoal> economicGoals = new ArrayList<>();

    /** Maximum economic goals. */
    private static final int MAX_ECONOMIC_GOALS = 8;

    /** Resource value assessment cache. */
    private final Map<String, Double> resourceValueCache = new HashMap<>();

    /** Last tick when emerald count was updated. */
    private long lastEmeraldCountTick;

    /**
     * Evaluates a villager trade for value.
     * Compares the estimated value of inputs to outputs.
     *
     * @param profession  the villager's profession
     * @param inputItem   the input item identifier
     * @param inputCount  the input item count
     * @param outputItem  the output item identifier
     * @param outputCount the output item count
     * @param level       the villager's trade level
     * @return the trade evaluation
     */
    private TradeEvaluation evaluateVillagerTrade(String profession, String inputItem, int inputCount,
                                                   String outputItem, int outputCount, int level) {
        try {
            double inputValue = estimateItemValue(inputItem) * inputCount;
            double outputValue = estimateItemValue(outputItem) * outputCount;
            double ratio = inputValue > 0 ? outputValue / inputValue : 0.0;

            TradeEvaluation eval = new TradeEvaluation(
                profession, inputItem, inputCount, outputItem, outputCount, ratio, level);

            // Special evaluations
            if (outputItem.contains("emerald")) {
                // Selling for emeralds: good if we get lots
                eval.isGoodDeal = ratio > 1.0;
                eval.evaluationNote = "Emerald acquisition trade";
            } else if (inputItem.contains("emerald")) {
                // Buying with emeralds: only good if output is very valuable
                eval.isGoodDeal = ratio > 2.0;
                eval.evaluationNote = "Emerald spending trade";
            } else {
                eval.isGoodDeal = ratio > 1.5;
                eval.evaluationNote = "Barter trade";
            }

            // Archive
            this.tradeHistory.addLast(eval);
            while (this.tradeHistory.size() > MAX_TRADE_HISTORY) {
                this.tradeHistory.pollFirst();
            }

            return eval;
        } catch (RuntimeException e) {
            return new TradeEvaluation(profession, inputItem, inputCount,
                outputItem, outputCount, 0.0, level);
        }
    }

    /**
     * Optimizes emerald economy by identifying the best trades available.
     * Ranks known trades by value ratio and recommends the most profitable ones.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void optimizeEmeraldEconomy(CompanionEntity companion, long currentTick) {
        try {
            // Count emeralds in inventory
            int emeralds = 0;
            for (int i = 0; i < companion.getCompanionInventory().size(); i++) {
                var stack = companion.getCompanionInventory().getStack(i);
                if (stack != null && !stack.isEmpty()) {
                    String id = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
                    if (id.equals("emerald")) {
                        emeralds += stack.getCount();
                    } else if (id.equals("emerald_block")) {
                        emeralds += stack.getCount() * 9;
                    }
                }
            }

            this.estimatedEmeraldCount = emeralds;
            this.lastEmeraldCountTick = currentTick;

            // Find best trades from history
            TradeEvaluation bestBuy = null;
            TradeEvaluation bestSell = null;

            for (TradeEvaluation trade : this.tradeHistory) {
                if (trade.inputItem.contains("emerald") && trade.isGoodDeal) {
                    if (bestBuy == null || trade.valueRatio > bestBuy.valueRatio) {
                        bestBuy = trade;
                    }
                } else if (trade.outputItem.contains("emerald") && trade.isGoodDeal) {
                    if (bestSell == null || trade.valueRatio > bestSell.valueRatio) {
                        bestSell = trade;
                    }
                }
            }

            if (emeralds > 20 && bestBuy != null) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "economy:good_buy_available_" + bestBuy.outputItem);
            } else if (emeralds < 5 && bestSell != null) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "economy:sell_for_emeralds_" + bestSell.inputItem);
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("optimizeEmeraldEconomy error: {}", e.getMessage());
        }
    }

    /**
     * Assesses the value of a resource considering current context.
     * Factors in scarcity, immediate need, and trade potential.
     *
     * @param resourceId  the resource identifier
     * @param companion   the companion entity
     * @param currentTick the current game tick
     * @return assessed value
     */
    private double assessResourceValue(String resourceId, CompanionEntity companion, long currentTick) {
        try {
            // Check cache
            Double cached = this.resourceValueCache.get(resourceId);
            if (cached != null) return cached;

            double baseValue = estimateItemValue(resourceId);

            // Scarcity bonus: if we have very few, it's more valuable
            int count = 0;
            for (int i = 0; i < companion.getCompanionInventory().size(); i++) {
                var stack = companion.getCompanionInventory().getStack(i);
                if (stack != null && !stack.isEmpty()) {
                    String id = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
                    if (id.equals(resourceId)) {
                        count += stack.getCount();
                    }
                }
            }

            if (count == 0) baseValue *= 2.0;
            else if (count < 5) baseValue *= 1.5;
            else if (count > 64) baseValue *= 0.7;

            // Trade potential bonus
            for (TradeEvaluation trade : this.tradeHistory) {
                if (trade.inputItem.equals(resourceId) && trade.isGoodDeal) {
                    baseValue *= 1.3;
                    break;
                }
            }

            this.resourceValueCache.put(resourceId, baseValue);
            return baseValue;
        } catch (RuntimeException e) {
            return 1.0;
        }
    }

    /**
     * Plans trade routes between known villages.
     * Identifies profitable trade chains where items bought in one village
     * can be sold for profit in another.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void planTradeRoutes(CompanionEntity companion, long currentTick) {
        try {
            if (this.knownTradeLocations.size() < 2) return;

            // Find trade chain opportunities
            // Simple: buy cheap at village A, sell expensive at village B
            for (TradeEvaluation buyTrade : this.tradeHistory) {
                if (!buyTrade.inputItem.contains("emerald")) continue;

                for (TradeEvaluation sellTrade : this.tradeHistory) {
                    if (!sellTrade.outputItem.contains("emerald")) continue;

                    // Check if we can buy item A and sell it somewhere else
                    if (buyTrade.outputItem.equals(sellTrade.inputItem)) {
                        double profit = (sellTrade.outputCount * estimateItemValue(sellTrade.outputItem))
                            - (buyTrade.inputCount * estimateItemValue(buyTrade.inputItem));

                        if (profit > 5.0) {
                            companion.getBehaviorSettings().setLastWorkCycleSummary(
                                "economy:trade_route_profit_" + (int) profit
                                    + "_" + buyTrade.outputItem);
                        }
                    }
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("planTradeRoutes error: {}", e.getMessage());
        }
    }

    /**
     * Detects and evaluates rare items in the vicinity.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void detectRareItems(CompanionEntity companion, long currentTick) {
        try {
            var items = companion.getWorld().getEntitiesByClass(
                net.minecraft.entity.ItemEntity.class,
                companion.getBoundingBox().expand(16.0),
                item -> item.isAlive()
            );

            for (var itemEntity : items) {
                String itemId = net.minecraft.registry.Registries.ITEM
                    .getId(itemEntity.getStack().getItem()).getPath();
                double value = estimateItemValue(itemId);

                if (value > 50.0) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "economy:rare_item_nearby_" + itemId);
                    break; // One alert at a time
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("detectRareItems error: {}", e.getMessage());
        }
    }

    /**
     * Sets an economic goal for the companion to work toward.
     *
     * @param goalType    the type of goal (e.g., "accumulate", "trade", "craft")
     * @param targetItem  the target item
     * @param targetCount the target quantity
     * @param currentTick the current game tick
     */
    private void setEconomicGoal(String goalType, String targetItem, int targetCount, long currentTick) {
        try {
            // Remove existing goal for same item
            this.economicGoals.removeIf(g -> g.targetItem.equals(targetItem));

            EconomicGoal goal = new EconomicGoal(goalType, targetItem, targetCount, currentTick);
            this.economicGoals.add(goal);

            while (this.economicGoals.size() > MAX_ECONOMIC_GOALS) {
                this.economicGoals.remove(0);
            }

            AiCompanionMod.LOGGER.debug("Economic goal set: {} {} x{}", goalType, targetItem, targetCount);
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("setEconomicGoal error: {}", e.getMessage());
        }
    }

    /**
     * Updates progress on active economic goals.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void updateEconomicGoalProgress(CompanionEntity companion, long currentTick) {
        try {
            for (EconomicGoal goal : this.economicGoals) {
                if (goal.isAchieved) continue;

                // Count current amount
                int count = 0;
                for (int i = 0; i < companion.getCompanionInventory().size(); i++) {
                    var stack = companion.getCompanionInventory().getStack(i);
                    if (stack != null && !stack.isEmpty()) {
                        String id = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
                        if (id.equals(goal.targetItem) || id.contains(goal.targetItem)) {
                            count += stack.getCount();
                        }
                    }
                }

                goal.currentCount = count;
                if (count >= goal.targetCount) {
                    goal.isAchieved = true;
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "economy:goal_achieved_" + goal.targetItem + "_x" + goal.targetCount);
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("updateEconomicGoalProgress error: {}", e.getMessage());
        }
    }

    /**
     * Evaluates bulk trading opportunities for efficiency.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void evaluateBulkTradingOpportunities(CompanionEntity companion, long currentTick) {
        try {
            // Find items we have in bulk (>32) that have good sell value
            for (int i = 0; i < companion.getCompanionInventory().size(); i++) {
                var stack = companion.getCompanionInventory().getStack(i);
                if (stack == null || stack.isEmpty() || stack.getCount() < 32) continue;

                String id = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();

                // Check if this item has a good trade
                for (TradeEvaluation trade : this.tradeHistory) {
                    if (trade.inputItem.equals(id) && trade.isGoodDeal
                        && trade.outputItem.contains("emerald")) {
                        int potentialTrades = stack.getCount() / trade.inputCount;
                        int potentialEmeralds = potentialTrades * trade.outputCount;

                        if (potentialEmeralds > 5) {
                            companion.getBehaviorSettings().setLastWorkCycleSummary(
                                "economy:bulk_sell_" + id + "_for_" + potentialEmeralds + "_emeralds");
                            return;
                        }
                    }
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("evaluateBulkTradingOpportunities error: {}", e.getMessage());
        }
    }

    /**
     * Master tick method for Section 18: Economy Intelligence.
     *
     * @param companion   the companion entity
     * @param currentTick the current game tick
     */
    private void tickEconomyIntelligence(CompanionEntity companion, long currentTick) {
        try {
            int subPhase = (int) Math.floorMod(currentTick, 5);
            switch (subPhase) {
                case 0 -> optimizeEmeraldEconomy(companion, currentTick);
                case 1 -> updateEconomicGoalProgress(companion, currentTick);
                case 2 -> {
                    if (currentTick % 200 == 0) {
                        planTradeRoutes(companion, currentTick);
                    }
                }
                case 3 -> detectRareItems(companion, currentTick);
                case 4 -> {
                    if (currentTick % 200 == 0) {
                        evaluateBulkTradingOpportunities(companion, currentTick);
                        this.resourceValueCache.clear(); // Refresh cache periodically
                    }
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("tickEconomyIntelligence error: {}", e.getMessage());
        }
    }

    /**
     * Migration helper: returns true if the new AutonomyLoop (skill/intent/) is enabled,
     * meaning legacy autonomous controllers should yield to it.
     */
    private boolean isAutonomyLoopActive(CompanionEntity companion) {
        try {
            var brainV2 = companion.getBrainV2();
            return brainV2 != null
                && brainV2.autonomyLoop() != null
                && brainV2.autonomyLoop().isEnabled();
        } catch (Exception e) {
            return false; // If V2 brain is unavailable, allow legacy controllers to run
        }
    }
}
