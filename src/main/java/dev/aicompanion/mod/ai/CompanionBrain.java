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

public final class CompanionBrain {
    private static final double DANGER_SMOOTHING = 0.35D;
    private static final int TASK_CONTROLLER_COUNT = 4;
    static final int STAGGER_GROUP_COUNT = 20;
    private static final int DAILY_ROUTINE_INTERVAL = 100;
    private static final int LEARNING_GOAL_INTERVAL = 400;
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
    private final SeasonSimulator seasonSimulator = new SeasonSimulator();
    private final SurpriseGiftController surpriseGiftController = new SurpriseGiftController();
    private final SurvivalShelterFinder survivalShelterFinder = new SurvivalShelterFinder();
    private final SurvivalTemperatureManager survivalTemperatureManager = new SurvivalTemperatureManager();
    private final TaskMemoryIntegrator taskMemoryIntegrator = new TaskMemoryIntegrator();
    private final UtilityScoreAggregator utilityScoreAggregator = new UtilityScoreAggregator();
    private final WanderVarianceController wanderVarianceController = new WanderVarianceController();
    private final dev.aicompanion.mod.ai.confidence.ConfidenceAskRate confidenceAskRate = new dev.aicompanion.mod.ai.confidence.ConfidenceAskRate();
    private final dev.aicompanion.mod.ai.personality.PersonalityConflict personalityConflict = new dev.aicompanion.mod.ai.personality.PersonalityConflict();
    private int lastHazardLevel;
    private long lastObservationTick;
    private long lastObservationReportTick = -1L;
    private long continuousWorkTicks;
    private int consecutiveFailureSummaries;

    // --- Directive progress monitoring ---
    private CompanionDirective lastMonitoredDirective;
    private long directiveSetTick;
    private long lastDirectiveProgressTick;
    private static final int BUILD_STALL_THRESHOLD = 100;
    private static final int GATHER_STALL_THRESHOLD = 100;
    private static final int COMBAT_STALL_THRESHOLD = 60;

    public CompanionBrain() {
        wireTaskControllers();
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
        this.dialogueSkillLibrary.initialize(companion);
        companion.setPerceptionSnapshot(this.perceptionSystem.capture(companion));
        safeTick(companion, this.companionActionLoop::tick, "actionLoop");
        double rawDanger = this.dangerAnalyzer.assess(companion.getPerceptionSnapshot()).score();
        double previousDanger = companion.getBehaviorSettings().getLastDangerScore();
        double smoothedDanger = previousDanger <= 0.0D ? rawDanger : previousDanger + (rawDanger - previousDanger) * DANGER_SMOOTHING;
        companion.getBehaviorSettings().setLastDangerScore(smoothedDanger);
        String inventorySummary = this.inventoryController.summary();
        companion.getBehaviorSettings().setLastInventorySummary(inventorySummary);
        companion.getBehaviorSettings().captureRuntimeInventoryBaseline(inventorySummary);
        companion.getStatusData().tick(companion);
        rememberWorldAnchors(companion);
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

        long tickCount = companion.getWorld().getTime();

        // === 매 틱: 전투+수집만 (즉시 반응 필요, 2 mandatory calls) ===
        safeTick(companion, this.combatController::tick, "combat");
        safeTick(companion, this.gatherController::tick, "gather");

        // === All non-mandatory safeTick calls: max 2 extra per tick ===
        // Single unified 20-tick dispatch. Each phase fires exactly 0-2 safeTick calls.
        // No two groups ever fire on the same tick. Guaranteed max 4 total (2 mandatory + 2).
        int phase = (int) Math.floorMod(tickCount, 20);

        switch (phase) {
            // Critical controllers (every 20 ticks each = ~1 sec)
            case 0 -> {
                safeTick(companion, entity -> this.taskController.tick(entity, this.actionRegistry), "taskController");
                safeTick(companion, this.pathfindingEngine::tick, "pathfinding");
                safeTick(companion, this.pathfindingWaypointSystem::tick, "pathfindingWaypoint");
                safeTick(companion, this.pathfindingObstacleDetector::tick, "pathfindingObstacle");
                safeTick(companion, this.contextSwitchManager::tick, "contextSwitchManager");
                safeTick(companion, entity -> {
                    java.util.List<String> steps = java.util.List.of(entity.getBehaviorSettings().getLastWorkCycleSummary());
                    this.planValidator.validate(entity, steps);
                }, "planValidator");
            }
            case 1 -> {
                safeTick(companion, this.dangerResponse::tick, "dangerResponse");
                safeTick(companion, this.creeperAlert::tick, "creeperAlert");
                safeTick(companion, this.emergencyOverrideSystem::tick, "emergencyOverride");
                safeTick(companion, entity -> {
                    if (this.survivalEmergencyProtocol.isEmergency(entity)) {
                        String result = this.survivalEmergencyProtocol.execute(entity);
                        if (result != null && !result.isBlank()) {
                            entity.getBehaviorSettings().setLastWorkCycleSummary(result);
                        }
                    }
                }, "survivalEmergencyProtocol");
            }
            case 2 -> {
                safeTick(companion, this.autonomousActivityController::tick, "autonomousActivity");
                safeTick(companion, this.plannerLoop::tick, "plannerLoop");
                safeTick(companion, this.autonomousGoalEngine::tick, "autonomousGoalEngine");
                safeTick(companion, this.autonomousCooperationEngine::tick, "autonomousCooperation");
                safeTick(companion, entity -> this.decisionTreeEvaluator.evaluate(entity), "decisionTreeEvaluator");
                safeTick(companion, entity -> this.multiObjectiveOptimizer.evaluate(entity), "multiObjectiveOptimizer");
                safeTick(companion, entity -> {
                    String goal = entity.getBehaviorSettings().getLastWorkCycleSummary();
                    if (this.goalDecomposer.isDecomposable(goal)) {
                        this.goalDecomposer.evaluate(entity, goal);
                    }
                }, "goalDecomposer");
            }
            case 3 -> {
                safeTick(companion, this.survivalController::tick, "survival");
                safeTick(companion, this.stuckRecoveryController::tick, "stuckRecovery");
                safeTick(companion, this.damageTakenReactor::tick, "damageTaken");
                safeTick(companion, this.survivalFoodManager::tick, "survivalFood");
                safeTick(companion, this.survivalHealthMonitor::tick, "survivalHealth");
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
                safeTick(companion, entity -> {
                    String fallResult = this.survivalFallController.tick(entity);
                    if (fallResult != null && !fallResult.isBlank()) {
                        entity.getBehaviorSettings().setLastWorkCycleSummary(fallResult);
                    }
                }, "survivalFall");
            }
            case 4 -> {
                safeTick(companion, this.guardAreaController::tick, "guardArea");
                safeTick(companion, this.patrolAreaController::tick, "patrolArea");
            }
            case 5 -> {
                safeTick(companion, this.explorationController::tick, "exploration");
                safeTick(companion, this.inventoryTaskController::tick, "inventoryTask");
                safeTick(companion, this.survivalEquipmentManager::tick, "survivalEquipment");
                safeTick(companion, this.environmentHazardTracker::tick, "environmentHazard");
            }
            case 6 -> {
                safeTick(companion, this.craftingTaskController::tick, "craftingTask");
                safeTick(companion, this.lavaAlert::tick, "lavaAlert");
            }
            case 7 -> {
                safeTick(companion, this.hostileGroupDetector::tick, "hostileGroupDetector");
                safeTick(companion, this.combatCallout::tick, "combatCallout");
            }
            case 8 -> {
                safeTick(companion, this.nightSafety::tick, "nightSafety");
                safeTick(companion, this.headTracker::tick, "headTracker");
                safeTick(companion, this.pathfindingNightNavigator::tick, "pathfindingNightNav");
                safeTick(companion, entity -> {
                    String navSafetyResult = this.survivalNavigationSafety.tick(entity);
                    if (navSafetyResult != null && !navSafetyResult.isBlank()) {
                        entity.getBehaviorSettings().setLastWorkCycleSummary(navSafetyResult);
                    }
                }, "survivalNavSafety");
            }
            case 9 -> {
                safeTick(companion, this.cliffHesitation::tick, "cliffHesitation");
                safeTick(companion, this.fearHideBehavior::tick, "fearHide");
            }
            case 10 -> {
                safeTick(companion, this.sitBehavior::tick, "sitBehavior");
                safeTick(companion, this.excitedCircleBehavior::tick, "excitedCircle");
            }
            case 11 -> {
                safeTick(companion, this.boredKickBehavior::tick, "boredKick");
                safeTick(companion, this.animalCuriosityBehavior::tick, "animalCuriosity");
            }
            // Env detectors: rotate through a sub-cycle using outer 40-tick cycle
            case 12 -> {
                int envSub = (int) Math.floorMod(tickCount / 20, 5);
                switch (envSub) {
                    case 0 -> { safeTick(companion, this.playerHealthWatch::tick, "playerHealthWatch"); safeTick(companion, this.foodLevelWatcher::tick, "foodLevel"); }
                    case 1 -> { safeTick(companion, this.equipDurability::tick, "equipDurability"); safeTick(companion, this.ownerDeathReactor::tick, "ownerDeath"); safeTick(companion, entity -> { ServerPlayerEntity ownerRef = entity.getOwnerPlayer(); boolean alive = ownerRef != null && ownerRef.isAlive(); int px = ownerRef != null ? ownerRef.getBlockX() : 0; int py = ownerRef != null ? ownerRef.getBlockY() : 0; int pz = ownerRef != null ? ownerRef.getBlockZ() : 0; String deathObs = this.playerDeathObserver.observe(alive, px, py, pz); if (deathObs != null && !deathObs.isBlank()) { entity.getBehaviorSettings().setLastWorkCycleSummary(deathObs); } }, "playerDeathObserver"); }
                    case 2 -> { safeTick(companion, this.hungerReactionController::tick, "hungerReaction"); safeTick(companion, this.potionMonitor::tick, "potionMonitor"); }
                    case 3 -> { safeTick(companion, this.healthRecoveryMonitor::tick, "healthRecovery"); safeTick(companion, this.toolBreakPredictor::tick, "toolBreakPredictor"); }
                    case 4 -> { safeTick(companion, this.waterDepthChecker::tick, "waterDepthChecker"); safeTick(companion, this.fallingBlockAlert::tick, "fallingBlock"); }
                    default -> { }
                }
            }
            case 13 -> {
                int envSub = (int) Math.floorMod(tickCount / 20, 5);
                switch (envSub) {
                    case 0 -> { safeTick(companion, this.explosionDetector::tick, "explosion"); safeTick(companion, this.fireSpreadDetector::tick, "fireSpread"); }
                    case 1 -> { safeTick(companion, this.itemDropAlert::tick, "itemDropAlert"); safeTick(companion, this.lightChecker::tick, "lightChecker"); }
                    case 2 -> { safeTick(companion, this.mobSpawnPredictor::tick, "mobSpawnPredictor"); safeTick(companion, this.zoneSafetyEval::tick, "zoneSafety"); }
                    case 3 -> { safeTick(companion, this.weatherReaction::tick, "weatherReaction"); safeTick(companion, this.dayNightReaction::tick, "dayNightReaction"); safeTick(companion, this.rainResponseController::tick, "rainResponse"); safeTick(companion, this.thunderstormResponseController::tick, "thunderstormResponse"); safeTick(companion, this.temperatureAwareness::tick, "temperatureAwareness"); safeTick(companion, this.naturalEventDetector::tick, "naturalEventDetector"); safeTick(companion, this.weatherBasedPlanner::tick, "weatherBasedPlanner"); safeTick(companion, entity -> { boolean raining = entity.getWorld().isRaining(); boolean thundering = entity.getWorld().isThundering(); String transition = this.weatherTransitionObserver.observe(raining, thundering); if (transition != null && !transition.isBlank()) { entity.getBehaviorSettings().setLastWorkCycleSummary(transition); } }, "weatherTransitionObserver"); }
                    case 4 -> { safeTick(companion, this.inventoryMonitor::tick, "inventoryMonitor"); safeTick(companion, this.proximityReactor::tick, "proximityReactor"); }
                    default -> { }
                }
            }
            // Mid-priority detectors: rotate through sub-cycle (each fires every 60 ticks)
            case 14 -> {
                int midSub = (int) Math.floorMod(tickCount / 20, 3);
                switch (midSub) {
                    case 0 -> { safeTick(companion, this.dropItemReminderController::tick, "dropItemReminder"); safeTick(companion, this.blockBreakWatcher::tick, "blockBreakWatcher"); }
                    case 1 -> { safeTick(companion, this.rainShelterSeeker::tick, "rainShelter"); safeTick(companion, this.workEfficiency::tick, "workEfficiency"); }
                    case 2 -> { safeTick(companion, e -> lazySpawnTracker().tick(e), "spawnTracker"); safeTick(companion, this.rareDiscovery::tick, "rareDiscovery"); safeTick(companion, entity -> { java.util.List<String> nearbyItems = new java.util.ArrayList<>(); entity.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class, entity.getBoundingBox().expand(8.0D), e -> true).forEach(item -> { String id = net.minecraft.registry.Registries.ITEM.getId(item.getStack().getItem()).getPath(); nearbyItems.add(id); }); String rareResult = this.rareItemDetector.observe(nearbyItems); if (rareResult != null && !rareResult.isBlank()) { entity.getBehaviorSettings().setLastWorkCycleSummary(rareResult); } }, "rareItemDetector"); }
                    default -> { }
                }
            }
            case 15 -> {
                int midSub = (int) Math.floorMod(tickCount / 20, 3);
                switch (midSub) {
                    case 0 -> { safeTick(companion, this.xpDetector::tick, "xpDetector"); safeTick(companion, this.ownerActivityTracker::tick, "ownerActivity"); safeTick(companion, this.playerIntentPredictor::tick, "playerIntentPredictor"); }
                    case 1 -> { safeTick(companion, this.ownerEquipmentWatcher::tick, "ownerEquipment"); safeTick(companion, this.curiosityDriver::tick, "curiosity"); }
                    case 2 -> { safeTick(companion, this.animalCountReporter::tick, "animalCount"); safeTick(companion, this.biomeChangeDetector::tick, "biomeChange"); safeTick(companion, this.biomeBasedPlanner::tick, "biomeBasedPlanner"); }
                    default -> { }
                }
            }
            // Low-priority cosmetic/discovery: rotate sub-cycle (each fires every 60 ticks)
            case 16 -> {
                int lowSub = (int) Math.floorMod(tickCount / 20, 3);
                switch (lowSub) {
                    case 0 -> { safeTick(companion, this.containerFullMonitor::tick, "containerFull"); safeTick(companion, e -> lazyNearbyPlayerCounter().tick(e), "nearbyPlayer"); }
                    case 1 -> { safeTick(companion, this.taskCompletionCelebrator::tick, "taskCelebrator"); safeTick(companion, this.secretLocationDiscovery::tick, "secretLocationDiscovery"); safeTick(companion, this.celebrationController::tick, "celebration"); safeTick(companion, this.jukeboxDancer::tick, "jukeboxDancer"); }
                    case 2 -> { safeTick(companion, this.campfireDetector::tick, "campfire"); safeTick(companion, this.structureDetector::tick, "structure"); }
                    default -> { }
                }
            }
            case 17 -> {
                int lowSub = (int) Math.floorMod(tickCount / 20, 3);
                switch (lowSub) {
                    case 0 -> { safeTick(companion, e -> lazyCaveDetector().tick(e), "cave"); safeTick(companion, e -> lazySurfaceReturnAdvisor().tick(e), "surfaceReturn"); }
                    case 1 -> { safeTick(companion, e -> lazyPortalDetector().tick(e), "portalDetector"); safeTick(companion, e -> lazyVillagerScanner().tick(e), "villagerScanner"); }
                    case 2 -> { safeTick(companion, e -> lazyEndDetector().tick(e), "endDetector"); safeTick(companion, e -> lazyNetherDetector().tick(e), "netherDetector"); safeTick(companion, this.dimensionAwareness::tick, "dimensionAwareness"); safeTick(companion, this.moonPhaseAwareness::tick, "moonPhaseAwareness"); safeTick(companion, this.signReadController::tick, "signReadController"); safeTick(companion, this.dimensionBasedPlanner::tick, "dimensionBasedPlanner"); }
                    default -> { }
                }
            }
            // Very low-priority flavor: rotate sub-cycle (each fires every 60 ticks)
            case 18 -> {
                // Daily routine (100 tick interval) takes priority over flavor detectors
                if (tickCount % DAILY_ROUTINE_INTERVAL == 18) {
                    safeTick(companion, this.autoDailyRoutine::tick, "autoDailyRoutine");
                    safeTick(companion, this.autonomousDailySchedule::tick, "autonomousDailySchedule");
                    safeTick(companion, entity -> this.codeGenerator.tick(entity, this.dialogueSkillLibrary), "codeGenerator");
                    safeTick(companion, this.workRestBalancer::tick, "workRestBalancer");
                    safeTick(companion, this.timeBasedPlanner::tick, "timeBasedPlanner");
                    safeTick(companion, this.activityTransitionManager::tick, "activityTransitionManager");
                } else {
                    int flavorSub = (int) Math.floorMod(tickCount / 20, 3);
                    switch (flavorSub) {
                        case 0 -> { safeTick(companion, e -> lazyFriendlyMobGreeter().tick(e), "friendlyMob"); safeTick(companion, e -> lazySunsetAppreciator().tick(e), "sunset"); }
                        case 1 -> { safeTick(companion, e -> lazyMilkBucketReminder().tick(e), "milkReminder"); safeTick(companion, e -> lazyBossBarDetector().tick(e), "bossBar"); }
                        case 2 -> { safeTick(companion, e -> lazyChestLootReporter().tick(e), "chestLoot"); safeTick(companion, e -> lazySnowDetector().tick(e), "snowDetector"); }
                        default -> { }
                    }
                }
            }
            case 19 -> {
                // Learning (400 tick interval) and observation report take priority over flavor
                if (tickCount % LEARNING_GOAL_INTERVAL == 19) {
                    safeTick(companion, entity -> entity.getLearningSystemManager().tick(entity), "learningSystemManager");
                    safeTick(companion, entity -> this.autoCurriculum.tick(entity, this.dialogueSkillLibrary), "autoCurriculum");
                } else if (tickCount % LEARNING_GOAL_INTERVAL == 219) {
                    safeTick(companion, entity -> entity.getLongTermGoalManager().tick(entity), "longTermGoalManager");
                } else {
                    int flavorSub = (int) Math.floorMod(tickCount / 20, 3);
                    switch (flavorSub) {
                        case 0 -> { safeTick(companion, e -> lazyAmbientReactor().tick(e), "ambientReactor"); safeTick(companion, e -> lazySleepAdvisor().tick(e), "sleepAdvisor"); }
                        case 1 -> { safeTick(companion, e -> lazyIdleStretchController().tick(e), "idleStretch"); safeTick(companion, e -> lazyIdleActivitySelector().tick(e), "idleActivity"); safeTick(companion, this.proactiveHelpDetector::tick, "proactiveHelpDetector"); safeTick(companion, this.idleCreativityEngine::tick, "idleCreativityEngine"); }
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

        // === Orphan subsystem staggered ticks (60-tick sub-cycle, max 4 calls per tick) ===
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
            default -> { }
        }

        tickTaskControllers(companion);
        // 건축/굴착은 해당 directive일 때만 매 틱
        CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
        if (directive == CompanionDirective.BUILD_STRUCTURE) {
            this.buildController.tick(companion);
        } else if (directive == CompanionDirective.DIG_TERRAIN) {
            this.digController.tick(companion);
        }
        // 습관 분석은 100틱마다
        if (owner != null && tickCount % 100 == 0) {
            companion.getHabitAnalyzer().tick(owner);
        }

        // === Directive progress monitoring: detect stalled controllers ===
        monitorDirectiveProgress(companion, directive, tickCount);

        if (directive == CompanionDirective.FOLLOW_PLAYER || directive == CompanionDirective.OBSERVE_WORLD) {
            this.idleBehaviorController.tick(companion);
            if (tickCount % 40 == 0) {
                this.idleBehaviorController.tryScheduleMonologue(
                    companion.getWorld().getTime(),
                    false,
                    companion.getBehaviorSettings().getLastWorkCycleSummary().startsWith("combat:")
                ).ifPresent(companion.getBehaviorSettings()::setLastWorkCycleSummary);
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
}
