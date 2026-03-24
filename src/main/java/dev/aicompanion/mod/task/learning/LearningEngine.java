package dev.aicompanion.mod.task.learning;

import dev.aicompanion.mod.task.event.TaskEventBus;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import net.minecraft.util.math.BlockPos;

public final class LearningEngine {
    public static final int MAX_EXPERIENCE_RECORDS = 500;
    public static final double LEARNING_RATE = 0.1D;
    public static final double DEFAULT_STRATEGY_WEIGHT = 0.5D;
    public static final double DEATH_LEARNING_WEIGHT = 1.0D;
    public static final boolean DEATH_MEMORY_PERMANENT = true;
    public static final double CREEPER_SAFE_DISTANCE = 6.0D;
    public static final double CREEPER_AVOIDANCE_WEIGHT = 0.95D;
    public static final double LAVA_SAFE_DISTANCE = 3.0D;
    public static final int LAVA_LOOK_DOWN_INTERVAL = 5;
    public static final double LAVA_SPEED_REDUCTION = 0.5D;
    public static final double CLIFF_EDGE_MARGIN = 2.0D;
    public static final double FALL_DANGER_HEIGHT = 3.0D;
    public static final double BRIDGE_PRIORITY_BOOST = 0.3D;
    public static final int HUNGER_FOOD_EMERGENCY = 4;
    public static final double FOOD_PRIORITY_PERMANENT_BOOST = 0.2D;
    public static final double SUCCESS_WEIGHT_BOOST = 0.15D;
    public static final double FAILURE_WEIGHT_PENALTY = 0.2D;
    public static final int ALTERNATIVE_SEARCH_DEPTH = 3;
    public static final int DANGER_ZONE_RADIUS = 8;
    public static final double BUILD_QUALITY_THRESHOLD = 0.7D;
    public static final double PATTERN_LEARN_RATE = 0.1D;
    public static final double DANGER_INFLUENCE_RADIUS = 16.0D;
    public static final int DANGER_MAP_MAX_ENTRIES = 100;
    public static final int SAFE_PATH_HISTORY = 30;
    public static final double SAFE_PATH_PREFERENCE = 0.3D;
    public static final int MIN_ENCOUNTERS_FOR_STRATEGY = 3;
    public static final int CONFIDENCE_MIN_EXPERIENCES = 5;
    public static final double HIGH_CONFIDENCE_THRESHOLD = 0.7D;
    public static final double LOW_CONFIDENCE_THRESHOLD = 0.3D;
    public static final long FORGET_THRESHOLD_TICKS = 30L * 24000L;
    public static final double FORGET_DECAY = 0.5D;
    public static final String NBT_KEY_LEARNING = "experience_learning";
    public static final String NBT_KEY_DEATHS = "death_records";
    public static final int LEARNING_TICK_INTERVAL = 40;
    public static final String EVENT_KEY_PREFIX = "learning_event_";
    public static final long ROUTINE_FEEDBACK_INTERVAL = 24000L;
    public static final double DISTANCE_BUCKET_SIZE = 2.0D;
    public static final int OPTIMAL_DISTANCE_HISTORY = 30;
    public static final int RECOVERY_HISTORY = 20;
    public static final double POTION_PREFERENCE_THRESHOLD = 0.6D;
    public static final int COLLECTION_EFFICIENCY_HISTORY = 50;
    public static final double SOCIAL_FEEDBACK_WEIGHT = 0.15D;
    public static final double PRAISE_BOOST = 0.2D;
    public static final double SCOLD_PENALTY = 0.25D;
    public static final int COOP_ROLE_HISTORY = 20;
    public static final double ROLE_ADAPTATION_RATE = 0.2D;
    public static final double NIGHT_DANGER_WEIGHT = 1.5D;
    public static final int WEATHER_BEHAVIOR_HISTORY = 20;
    public static final int INVENTORY_PATTERN_HISTORY = 30;
    public static final double NETHER_EXPERIENCE_WEIGHT = 1.3D;
    public static final double END_EXPERIENCE_WEIGHT = 1.3D;
    public static final long HEALTH_CHECK_INTERVAL = 6000L;
    private static final boolean NULL_DATA_SKIP = true;
    private static final double DEFAULT_CONFIDENCE = 0.5D;
    private static final double DEFAULT_SCORE = 0.0D;
    private static final boolean READ_LOCK_FAIR = true;
    private static final double PATTERN_SIMILARITY_THRESHOLD = 0.8D;
    private static final int LOCK_ACQUISITION_RETRIES = 3;
    private static final int SUCCESS_HISTORY_LIMIT = 200;
    private static final int DEATH_HISTORY_LIMIT = 64;
    private static final int[] MILESTONE_THRESHOLDS = new int[]{10, 25, 50, 100};
    private static final double INITIAL_LEARNING_RATE = 0.2D;
    private static final double MIN_LEARNING_RATE = 0.02D;
    private static final double DECAY_PER_100_EXPERIENCES = 0.02D;

    private final LearningConfig config;
    private final TaskSuccessTracker successTracker;
    private final FailurePatternAnalyzer failurePatternAnalyzer;
    private final PlayerPatternTracker playerPatternTracker;
    private final LearningMemoryBridge learningMemoryBridge;
    private final SafetyLearningTracker safetyLearningTracker;
    private final RewardReinforcer rewardReinforcer;
    private final AlternativeExplorer alternativeExplorer;
    private final MovingAverageTracker movingAverageTracker;
    private final AnomalyDetector anomalyDetector;
    private final EnvironmentRiskTracker environmentRiskTracker;
    private final EnvironmentalLearningTracker environmentalLearningTracker;
    private final BiomeStrategyLearner biomeStrategyLearner;
    private final CombatStyleLearner combatStyleLearner;
    private final MiningEfficiencyLearner miningEfficiencyLearner;
    private final BuildEfficiencyLearner buildEfficiencyLearner;
    private final TradeEfficiencyLearner tradeEfficiencyLearner;
    private final FarmEfficiencyLearner farmEfficiencyLearner;
    private final MovementEfficiencyLearner movementEfficiencyLearner;
    private final ResourceConsumptionLearner resourceConsumptionLearner;
    private final WeatherBehaviorLearner weatherBehaviorLearner;
    private final ActionSequenceLearner actionSequenceLearner;
    private final SuccessPatternExtractor successPatternExtractor;
    private final PatternGeneralizer patternGeneralizer;
    private final ForgettingCurveSimulator forgettingCurveSimulator;
    private final CompetencySelfAssessor competencySelfAssessor;
    private final SkillLevelTracker skillLevelTracker;
    private final SkillRegressionDetector skillRegressionDetector;
    private final SkillConfidenceCalculator skillConfidenceCalculator;
    private final ArrayDeque<ActionOutcome> recentOutcomes = new ArrayDeque<>();
    private final ArrayDeque<ExperienceRecord> experienceRecords = new ArrayDeque<>();
    private final ArrayDeque<DeathRecord> deathRecords = new ArrayDeque<>();
    private final List<SuccessPattern> learnedSuccessPatterns = new ArrayList<>();
    private final List<GeneralizedPattern> generalizedPatterns = new ArrayList<>();
    private final Map<String, Double> skillConfidenceCache = new LinkedHashMap<>();
    private final Map<String, Double> strategyWeights = new LinkedHashMap<>();
    private final Map<Long, Double> dangerMap = new LinkedHashMap<>();
    private final Map<String, Double> safePathScores = new LinkedHashMap<>();
    private final Map<String, Integer> mobEncounterCounts = new LinkedHashMap<>();
    private final Set<String> unlockedMilestones = new LinkedHashSet<>();
    private final TaskEventBus eventBus = new TaskEventBus();
    private final ReadWriteLock stateLock = new ReentrantReadWriteLock(READ_LOCK_FAIR);
    private CompetencySelfAssessor.CompetencyReport lastCompetencyReport =
        new CompetencySelfAssessor.CompetencyReport(0, 0, 0, "learning:competency:overall=novice:avg=0");
    private String lastMilestoneStatus = "learning:milestone:none";
    private long lastLearningTick;

    public LearningEngine() {
        this(
            LearningConfig.defaults(),
            new TaskSuccessTracker(),
            new FailurePatternAnalyzer(),
            new PlayerPatternTracker(),
            new LearningMemoryBridge(),
            new SafetyLearningTracker(),
            new RewardReinforcer(),
            new AlternativeExplorer(),
            new MovingAverageTracker(),
            new AnomalyDetector(),
            new EnvironmentRiskTracker(),
            new EnvironmentalLearningTracker(),
            new BiomeStrategyLearner(),
            new CombatStyleLearner(),
            new MiningEfficiencyLearner(),
            new BuildEfficiencyLearner(),
            new TradeEfficiencyLearner(),
            new FarmEfficiencyLearner(),
            new MovementEfficiencyLearner(),
            new ResourceConsumptionLearner(),
            new WeatherBehaviorLearner(),
            new ActionSequenceLearner(),
            new SuccessPatternExtractor(),
            new PatternGeneralizer(),
            new ForgettingCurveSimulator(),
            new CompetencySelfAssessor(),
            new SkillLevelTracker(),
            new SkillRegressionDetector(),
            new SkillConfidenceCalculator()
        );
    }

    public LearningEngine(
        LearningConfig config,
        TaskSuccessTracker successTracker,
        FailurePatternAnalyzer failurePatternAnalyzer,
        PlayerPatternTracker playerPatternTracker,
        LearningMemoryBridge learningMemoryBridge,
        SafetyLearningTracker safetyLearningTracker,
        RewardReinforcer rewardReinforcer,
        AlternativeExplorer alternativeExplorer,
        MovingAverageTracker movingAverageTracker,
        AnomalyDetector anomalyDetector,
        EnvironmentRiskTracker environmentRiskTracker,
        EnvironmentalLearningTracker environmentalLearningTracker,
        BiomeStrategyLearner biomeStrategyLearner,
        CombatStyleLearner combatStyleLearner,
        MiningEfficiencyLearner miningEfficiencyLearner,
        BuildEfficiencyLearner buildEfficiencyLearner,
        TradeEfficiencyLearner tradeEfficiencyLearner,
        FarmEfficiencyLearner farmEfficiencyLearner,
        MovementEfficiencyLearner movementEfficiencyLearner,
        ResourceConsumptionLearner resourceConsumptionLearner,
        WeatherBehaviorLearner weatherBehaviorLearner,
        ActionSequenceLearner actionSequenceLearner,
        SuccessPatternExtractor successPatternExtractor,
        PatternGeneralizer patternGeneralizer,
        ForgettingCurveSimulator forgettingCurveSimulator,
        CompetencySelfAssessor competencySelfAssessor,
        SkillLevelTracker skillLevelTracker,
        SkillRegressionDetector skillRegressionDetector,
        SkillConfidenceCalculator skillConfidenceCalculator
    ) {
        this.config = config == null ? LearningConfig.defaults() : config;
        this.successTracker = successTracker == null ? new TaskSuccessTracker() : successTracker;
        this.failurePatternAnalyzer = failurePatternAnalyzer == null ? new FailurePatternAnalyzer() : failurePatternAnalyzer;
        this.playerPatternTracker = playerPatternTracker == null ? new PlayerPatternTracker() : playerPatternTracker;
        this.learningMemoryBridge = learningMemoryBridge == null ? new LearningMemoryBridge() : learningMemoryBridge;
        this.safetyLearningTracker = safetyLearningTracker == null ? new SafetyLearningTracker() : safetyLearningTracker;
        this.rewardReinforcer = rewardReinforcer == null ? new RewardReinforcer() : rewardReinforcer;
        this.alternativeExplorer = alternativeExplorer == null ? new AlternativeExplorer() : alternativeExplorer;
        this.movingAverageTracker = movingAverageTracker == null ? new MovingAverageTracker() : movingAverageTracker;
        this.anomalyDetector = anomalyDetector == null ? new AnomalyDetector() : anomalyDetector;
        this.environmentRiskTracker = environmentRiskTracker == null ? new EnvironmentRiskTracker() : environmentRiskTracker;
        this.environmentalLearningTracker = environmentalLearningTracker == null ? new EnvironmentalLearningTracker() : environmentalLearningTracker;
        this.biomeStrategyLearner = biomeStrategyLearner == null ? new BiomeStrategyLearner() : biomeStrategyLearner;
        this.combatStyleLearner = combatStyleLearner == null ? new CombatStyleLearner() : combatStyleLearner;
        this.miningEfficiencyLearner = miningEfficiencyLearner == null ? new MiningEfficiencyLearner() : miningEfficiencyLearner;
        this.buildEfficiencyLearner = buildEfficiencyLearner == null ? new BuildEfficiencyLearner() : buildEfficiencyLearner;
        this.tradeEfficiencyLearner = tradeEfficiencyLearner == null ? new TradeEfficiencyLearner() : tradeEfficiencyLearner;
        this.farmEfficiencyLearner = farmEfficiencyLearner == null ? new FarmEfficiencyLearner() : farmEfficiencyLearner;
        this.movementEfficiencyLearner = movementEfficiencyLearner == null ? new MovementEfficiencyLearner() : movementEfficiencyLearner;
        this.resourceConsumptionLearner = resourceConsumptionLearner == null ? new ResourceConsumptionLearner() : resourceConsumptionLearner;
        this.weatherBehaviorLearner = weatherBehaviorLearner == null ? new WeatherBehaviorLearner() : weatherBehaviorLearner;
        this.actionSequenceLearner = actionSequenceLearner == null ? new ActionSequenceLearner() : actionSequenceLearner;
        this.successPatternExtractor = successPatternExtractor == null ? new SuccessPatternExtractor() : successPatternExtractor;
        this.patternGeneralizer = patternGeneralizer == null ? new PatternGeneralizer() : patternGeneralizer;
        this.forgettingCurveSimulator = forgettingCurveSimulator == null ? new ForgettingCurveSimulator() : forgettingCurveSimulator;
        this.competencySelfAssessor = competencySelfAssessor == null ? new CompetencySelfAssessor() : competencySelfAssessor;
        this.skillLevelTracker = skillLevelTracker == null ? new SkillLevelTracker() : skillLevelTracker;
        this.skillRegressionDetector = skillRegressionDetector == null ? new SkillRegressionDetector() : skillRegressionDetector;
        this.skillConfidenceCalculator = skillConfidenceCalculator == null ? new SkillConfidenceCalculator() : skillConfidenceCalculator;
    }

    public LearningConfig config() {
        return this.config;
    }

    public TaskSuccessTracker successTracker() {
        return this.successTracker;
    }

    public FailurePatternAnalyzer failurePatternAnalyzer() {
        return this.failurePatternAnalyzer;
    }

    public PlayerPatternTracker playerPatternTracker() {
        return this.playerPatternTracker;
    }

    public LearningMemoryBridge learningMemoryBridge() {
        return this.learningMemoryBridge;
    }

    public SafetyLearningTracker safetyLearningTracker() {
        return this.safetyLearningTracker;
    }

    public RewardReinforcer rewardReinforcer() {
        return this.rewardReinforcer;
    }

    public AlternativeExplorer alternativeExplorer() {
        return this.alternativeExplorer;
    }

    public MovingAverageTracker movingAverageTracker() {
        return this.movingAverageTracker;
    }

    public AnomalyDetector anomalyDetector() {
        return this.anomalyDetector;
    }

    public EnvironmentRiskTracker environmentRiskTracker() {
        return this.environmentRiskTracker;
    }

    public EnvironmentalLearningTracker environmentalLearningTracker() {
        return this.environmentalLearningTracker;
    }

    public BiomeStrategyLearner biomeStrategyLearner() {
        return this.biomeStrategyLearner;
    }

    public CombatStyleLearner combatStyleLearner() {
        return this.combatStyleLearner;
    }

    public MiningEfficiencyLearner miningEfficiencyLearner() {
        return this.miningEfficiencyLearner;
    }

    public BuildEfficiencyLearner buildEfficiencyLearner() {
        return this.buildEfficiencyLearner;
    }

    public TradeEfficiencyLearner tradeEfficiencyLearner() {
        return this.tradeEfficiencyLearner;
    }

    public FarmEfficiencyLearner farmEfficiencyLearner() {
        return this.farmEfficiencyLearner;
    }

    public MovementEfficiencyLearner movementEfficiencyLearner() {
        return this.movementEfficiencyLearner;
    }

    public ResourceConsumptionLearner resourceConsumptionLearner() {
        return this.resourceConsumptionLearner;
    }

    public WeatherBehaviorLearner weatherBehaviorLearner() {
        return this.weatherBehaviorLearner;
    }

    public ActionSequenceLearner actionSequenceLearner() {
        return this.actionSequenceLearner;
    }

    public SuccessPatternExtractor successPatternExtractor() {
        return this.successPatternExtractor;
    }

    public PatternGeneralizer patternGeneralizer() {
        return this.patternGeneralizer;
    }

    public ForgettingCurveSimulator forgettingCurveSimulator() {
        return this.forgettingCurveSimulator;
    }

    public CompetencySelfAssessor competencySelfAssessor() {
        return this.competencySelfAssessor;
    }

    public SkillLevelTracker skillLevelTracker() {
        return this.skillLevelTracker;
    }

    public SkillRegressionDetector skillRegressionDetector() {
        return this.skillRegressionDetector;
    }

    public SkillConfidenceCalculator skillConfidenceCalculator() {
        return this.skillConfidenceCalculator;
    }

    public LearningBasedDecider decider() {
        return new LearningBasedDecider(
            this.successTracker,
            this.rewardReinforcer,
            this,
            this.safetyLearningTracker,
            this.environmentalLearningTracker,
            new java.util.Random(0L)
        );
    }

    public String bootstrapStatus() {
        return "learning:engine:ready:modules=16";
    }

    public double safeSuccessRate(String actionId) {
        return withReadLock(() -> {
            if (NULL_DATA_SKIP && (actionId == null || actionId.isBlank())) {
                return DEFAULT_SCORE;
            }
            return this.successTracker.getSuccessRate(actionId);
        }, DEFAULT_SCORE);
    }

    public double confidenceForAction(String actionId) {
        return withReadLock(() -> {
            if (NULL_DATA_SKIP && (actionId == null || actionId.isBlank())) {
                return DEFAULT_CONFIDENCE;
            }
            int samples = this.successTracker.sampleCount(actionId);
            if (samples <= 0) {
                return DEFAULT_CONFIDENCE;
            }
            return Math.min(1.0D, samples / (double) Math.max(1, this.config.maxSamples()));
        }, DEFAULT_CONFIDENCE);
    }

    public void recordTaskResult(String actionId, boolean success) {
        recordActionOutcome(new ActionOutcome(actionId, inferContextKey(actionId), success));
    }

    public void recordActionOutcome(ActionOutcome outcome) {
        withWriteLock(() -> {
            if (outcome == null || (NULL_DATA_SKIP && outcome.actionId().isBlank())) {
                return;
            }
            this.successTracker.recordResult(outcome.actionId(), outcome.success());
            this.movingAverageTracker.recordResult(outcome.actionId(), outcome.success());
            this.actionSequenceLearner.recordOutcome(outcome);
            String skillName = actionFamily(outcome.actionId());
            this.skillLevelTracker.recordOutcome(skillName, outcome.success());
            if (outcome.success()) {
                this.rewardReinforcer.onSuccess(outcome.actionId());
            } else {
                this.rewardReinforcer.onFailure(outcome.actionId());
                this.failurePatternAnalyzer.recordOutcome(outcome);
            }
            rememberOutcome(outcome);
            updateStrategyWeight(outcome.actionId(), outcome.success() ? SUCCESS_WEIGHT_BOOST : -FAILURE_WEIGHT_PENALTY);
            addExperienceRecord(new ExperienceRecord(
                outcome.actionId(),
                skillName,
                outcome.contextKey(),
                outcome.success(),
                outcome.success() ? SUCCESS_WEIGHT_BOOST : FAILURE_WEIGHT_PENALTY,
                0L,
                false,
                ""
            ));
            publishLearningEvent("experience", outcome.actionId(), outcome.contextKey(), 0L);
            maybeUnlockMilestone(skillName, familyAttemptCount(skillName), 0L);
            refreshConfidenceCache();
        });
    }

    public void recordDeathExperience(String cause, BlockPos pos, String equipmentState, String previousAction, int hungerLevel, long gameTick) {
        withWriteLock(() -> {
            String normalizedCause = normalizeCause(cause);
            long safeTick = Math.max(0L, gameTick);
            BlockPos safePos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
            DeathRecord record = new DeathRecord(
                normalizedCause,
                safePos,
                normalize(equipmentState),
                normalize(previousAction),
                DEATH_LEARNING_WEIGHT,
                safeTick,
                DEATH_MEMORY_PERMANENT
            );
            this.deathRecords.addFirst(record);
            while (this.deathRecords.size() > DEATH_HISTORY_LIMIT) {
                this.deathRecords.removeLast();
            }
            addExperienceRecord(new ExperienceRecord(
                normalize(previousAction),
                actionFamily(previousAction),
                normalizedCause,
                false,
                DEATH_LEARNING_WEIGHT,
                safeTick,
                DEATH_MEMORY_PERMANENT,
                "death"
            ));
            rememberDanger(safePos, DEATH_LEARNING_WEIGHT);
            switch (normalizedCause) {
                case "creeper" -> {
                    updateStrategyWeight("fight_creeper", -CREEPER_AVOIDANCE_WEIGHT);
                    updateStrategyWeight("flee_creeper", CREEPER_AVOIDANCE_WEIGHT);
                }
                case "lava" -> {
                    updateStrategyWeight("mine_careful", LAVA_SAFE_DISTANCE * LEARNING_RATE);
                    updateStrategyWeight("move_slow", LAVA_SPEED_REDUCTION);
                }
                case "fall" -> {
                    updateStrategyWeight("bridge_cliff", BRIDGE_PRIORITY_BOOST);
                    updateStrategyWeight("explore_edge", -CLIFF_EDGE_MARGIN * LEARNING_RATE);
                }
                case "hunger" -> {
                    updateStrategyWeight("gather_food", FOOD_PRIORITY_PERMANENT_BOOST);
                    updateStrategyWeight("store_food", FOOD_PRIORITY_PERMANENT_BOOST * 0.5D);
                }
                default -> updateStrategyWeight("survive", LEARNING_RATE);
            }
            if (hungerLevel <= HUNGER_FOOD_EMERGENCY) {
                updateStrategyWeight("gather_food", FOOD_PRIORITY_PERMANENT_BOOST);
            }
            this.safetyLearningTracker.recordSafetyIncident(normalizedCause, actionFamily(previousAction), previousAction, false, DEATH_LEARNING_WEIGHT);
            this.lastMilestoneStatus = "learning:death:cause=" + normalizedCause;
            publishLearningEvent("death", normalizedCause, previousAction, safeTick);
            refreshConfidenceCache();
        });
    }

    public void recordCombatExperience(String enemyType, String style, boolean success, int damageTaken, String weaponType, long gameTick) {
        withWriteLock(() -> {
            String enemy = normalize(enemyType);
            String combatStyle = normalize(style);
            String weapon = normalize(weaponType);
            this.combatStyleLearner.recordCombat(combatStyle.isBlank() ? "default" : combatStyle, enemy, success, damageTaken);
            this.mobEncounterCounts.merge(enemy, 1, Integer::sum);
            String actionId = success ? "fight_" + enemy : "recover_" + enemy;
            addExperienceRecord(new ExperienceRecord(
                actionId,
                "fight",
                weapon,
                success,
                success ? SUCCESS_WEIGHT_BOOST : FAILURE_WEIGHT_PENALTY,
                Math.max(0L, gameTick),
                false,
                combatStyle
            ));
            updateStrategyWeight(actionId, success ? SUCCESS_WEIGHT_BOOST : -FAILURE_WEIGHT_PENALTY);
            updateStrategyWeight("combat_" + enemy, success ? SUCCESS_WEIGHT_BOOST : -FAILURE_WEIGHT_PENALTY);
            this.safetyLearningTracker.recordSafetyIncident(enemy, "combat", combatStyle, success, damageTaken);
            maybeUnlockMilestone("combat_" + enemy, this.mobEncounterCounts.getOrDefault(enemy, 0), gameTick);
        });
    }

    public void recordMiningExperience(String oreType, int depth, String biome, String tool, int miningTicks, boolean success, BlockPos dangerPos, long gameTick) {
        withWriteLock(() -> {
            String ore = normalize(oreType);
            this.miningEfficiencyLearner.recordObservation(ore, depth, normalize(biome), normalize(tool), miningTicks);
            this.biomeStrategyLearner.record(normalize(biome), "mine_" + ore, timeBucket(gameTick), success);
            addExperienceRecord(new ExperienceRecord(
                "mine_" + ore,
                "mine",
                normalize(biome),
                success,
                success ? SUCCESS_WEIGHT_BOOST : FAILURE_WEIGHT_PENALTY,
                Math.max(0L, gameTick),
                false,
                "y=" + depth
            ));
            updateStrategyWeight("mine_" + ore, success ? SUCCESS_WEIGHT_BOOST : -FAILURE_WEIGHT_PENALTY);
            this.environmentalLearningTracker.recordEnvironmentOutcome(biome, "", timeBucket(gameTick), "mine_" + ore, success);
            if (dangerPos != null) {
                rememberDanger(dangerPos, success ? 0.15D : 0.75D);
            }
            maybeUnlockMilestone("mine_" + ore, familyAttemptCount("mine"), gameTick);
        });
    }

    public void recordBuildExperience(String buildType, List<String> order, int durationTicks, double qualityScore, double wasteRate, double reworkRate, long gameTick) {
        withWriteLock(() -> {
            String build = normalize(buildType);
            this.buildEfficiencyLearner.record(build, order == null ? List.of() : order, durationTicks, wasteRate, reworkRate);
            boolean success = qualityScore >= BUILD_QUALITY_THRESHOLD;
            addExperienceRecord(new ExperienceRecord(
                "build_" + build,
                "build",
                String.format(Locale.ROOT, "%.2f", qualityScore),
                success,
                Math.max(PATTERN_LEARN_RATE, qualityScore),
                Math.max(0L, gameTick),
                false,
                build
            ));
            updateStrategyWeight("build_" + build, success ? qualityScore * PATTERN_LEARN_RATE : -PATTERN_LEARN_RATE);
            maybeUnlockMilestone("build", familyAttemptCount("build"), gameTick);
        });
    }

    public void recordFarmExperience(String crop, int yield, int growthTicks, String biome, String weather, long gameTick) {
        withWriteLock(() -> {
            this.farmEfficiencyLearner.record(crop, yield, growthTicks, normalize(biome), normalize(weather));
            this.weatherBehaviorLearner.record(normalize(weather), "farm_" + normalize(crop));
            addExperienceRecord(new ExperienceRecord(
                "farm_" + normalize(crop),
                "farm",
                normalize(biome),
                yield > 0,
                Math.max(LEARNING_RATE, this.farmEfficiencyLearner.getEfficiency(crop)),
                Math.max(0L, gameTick),
                false,
                "yield=" + yield
            ));
            updateStrategyWeight("farm_" + normalize(crop), yield > 0 ? LEARNING_RATE : -LEARNING_RATE);
            this.environmentalLearningTracker.recordEnvironmentOutcome(biome, weather, timeBucket(gameTick), "farm_" + normalize(crop), yield > 0);
        });
    }

    public void recordTradeExperience(String traderId, double profit, long gameTick) {
        withWriteLock(() -> {
            String trader = normalize(traderId);
            this.tradeEfficiencyLearner.record(trader, profit);
            addExperienceRecord(new ExperienceRecord(
                "trade_" + trader,
                "trade",
                timeBucket(gameTick),
                profit >= 0.0D,
                Math.abs(profit),
                Math.max(0L, gameTick),
                false,
                "profit"
            ));
            updateStrategyWeight("trade_" + trader, profit >= 0.0D ? Math.min(SUCCESS_WEIGHT_BOOST, profit) : -FAILURE_WEIGHT_PENALTY);
        });
    }

    public void recordExplorationExperience(String direction, boolean productive, BlockPos pos, String routeId, long durationTicks, long gameTick) {
        withWriteLock(() -> {
            String normalizedDirection = normalize(direction);
            String route = normalize(routeId);
            if (productive) {
                updateStrategyWeight("explore_" + normalizedDirection, SUCCESS_WEIGHT_BOOST);
                if (!route.isBlank()) {
                    rememberSafePath(route, durationTicks);
                }
            } else {
                updateStrategyWeight("explore_" + normalizedDirection, -FAILURE_WEIGHT_PENALTY);
                if (pos != null) {
                    rememberDanger(pos, 0.35D);
                }
            }
            addExperienceRecord(new ExperienceRecord(
                "explore_" + normalizedDirection,
                "explore",
                route,
                productive,
                productive ? SUCCESS_WEIGHT_BOOST : FAILURE_WEIGHT_PENALTY,
                Math.max(0L, gameTick),
                false,
                pos == null ? "" : pos.getX() + "," + pos.getY() + "," + pos.getZ()
            ));
            this.environmentalLearningTracker.recordEnvironmentOutcome(route, "", timeBucket(gameTick), "explore_" + normalizedDirection, productive);
        });
    }

    public void recordEmergencyResponse(String responseType, boolean success, long gameTick) {
        withWriteLock(() -> {
            String response = normalize(responseType);
            addExperienceRecord(new ExperienceRecord(
                "emergency_" + response,
                "emergency",
                "",
                success,
                success ? 0.25D : 0.25D,
                Math.max(0L, gameTick),
                false,
                ""
            ));
            updateStrategyWeight("emergency_" + response, success ? 0.25D : -0.25D);
            maybeUnlockMilestone("emergency", familyAttemptCount("emergency"), gameTick);
        });
    }

    public void recordRecoveryExperience(String method, boolean success, double healthRegained, boolean inCombat, long gameTick) {
        withWriteLock(() -> {
            String recovery = normalize(method);
            if (recovery.isBlank()) {
                return;
            }
            double restored = clamp01(healthRegained / 20.0D);
            addExperienceRecord(new ExperienceRecord(
                "recover_" + recovery,
                "recover",
                inCombat ? "combat" : timeBucket(gameTick),
                success,
                Math.max(LEARNING_RATE, restored),
                Math.max(0L, gameTick),
                false,
                "heal=" + String.format(Locale.ROOT, "%.2f", Math.max(0.0D, healthRegained))
            ));
            updateStrategyWeight("recover_" + recovery, success ? Math.max(LEARNING_RATE, restored) : -FAILURE_WEIGHT_PENALTY);
            maybeUnlockMilestone("recover", familyAttemptCount("recover"), gameTick);
        });
    }

    public void recordCollectionExperience(String resourceType, int amount, long durationTicks, String source, boolean success, long gameTick) {
        withWriteLock(() -> {
            String resource = normalize(resourceType);
            if (resource.isBlank()) {
                return;
            }
            int safeAmount = Math.max(0, amount);
            long safeDuration = Math.max(1L, durationTicks);
            double efficiency = clamp01((safeAmount * 20.0D) / Math.max(20.0D, safeDuration * 4.0D));
            addExperienceRecord(new ExperienceRecord(
                "collect_" + resource,
                "collect",
                normalize(source),
                success,
                Math.max(LEARNING_RATE, efficiency),
                Math.max(0L, gameTick),
                false,
                "amount=" + safeAmount + ":duration=" + safeDuration
            ));
            updateStrategyWeight("collect_" + resource, success ? efficiency : -FAILURE_WEIGHT_PENALTY);
            maybeUnlockMilestone("collect", familyAttemptCount("collect"), gameTick);
        });
    }

    public void recordPlayerFeedback(String actionId, boolean positive, double intensity, long gameTick) {
        withWriteLock(() -> {
            String normalizedAction = normalize(actionId);
            if (normalizedAction.isBlank()) {
                return;
            }
            double safeIntensity = clamp01(intensity);
            addExperienceRecord(new ExperienceRecord(
                "social_" + normalizedAction,
                "social",
                positive ? "praise" : "scold",
                positive,
                Math.max(SOCIAL_FEEDBACK_WEIGHT, safeIntensity),
                Math.max(0L, gameTick),
                false,
                positive ? "praise" : "scold"
            ));
            this.playerPatternTracker.recordPlayerAction((positive ? "praise_" : "scold_") + actionFamily(normalizedAction), gameTick);
            updateStrategyWeight(normalizedAction, positive ? PRAISE_BOOST * safeIntensity : -SCOLD_PENALTY * safeIntensity);
            maybeUnlockMilestone("social", familyAttemptCount("social"), gameTick);
        });
    }

    public void recordCooperativeCombatExperience(
        String enemyType,
        String playerStyle,
        String companionRole,
        boolean success,
        int damageTaken,
        long gameTick
    ) {
        withWriteLock(() -> {
            String enemy = normalize(enemyType);
            String player = normalize(playerStyle);
            String role = normalize(companionRole);
            if (enemy.isBlank() || role.isBlank()) {
                return;
            }
            double roleScore = clamp01((success ? 1.0D : 0.25D) - Math.min(0.75D, Math.max(0, damageTaken) / 24.0D));
            addExperienceRecord(new ExperienceRecord(
                "coop_" + enemy + "_" + role,
                "coop",
                player,
                success,
                Math.max(ROLE_ADAPTATION_RATE, roleScore),
                Math.max(0L, gameTick),
                false,
                "damage=" + Math.max(0, damageTaken)
            ));
            updateStrategyWeight("coop_" + role, success ? ROLE_ADAPTATION_RATE : -ROLE_ADAPTATION_RATE);
            maybeUnlockMilestone("coop", familyAttemptCount("coop"), gameTick);
        });
    }

    public void recordInventoryUsage(String itemId, boolean useful, int amountConsumed, long gameTick) {
        withWriteLock(() -> {
            String item = normalize(itemId);
            if (item.isBlank()) {
                return;
            }
            int safeAmount = Math.max(0, amountConsumed);
            this.resourceConsumptionLearner.record(item, safeAmount);
            addExperienceRecord(new ExperienceRecord(
                "inventory_" + item,
                "inventory",
                useful ? "keep" : "drop",
                useful,
                Math.max(LEARNING_RATE, Math.min(1.0D, safeAmount / 32.0D)),
                Math.max(0L, gameTick),
                false,
                "amount=" + safeAmount
            ));
            updateStrategyWeight("inventory_" + item, useful ? LEARNING_RATE : -FAILURE_WEIGHT_PENALTY * 0.5D);
            maybeUnlockMilestone("inventory", familyAttemptCount("inventory"), gameTick);
        });
    }

    public void recordDimensionSurvivalExperience(String dimensionKey, String threatType, String responseAction, boolean success, long gameTick) {
        withWriteLock(() -> {
            String dimension = normalize(dimensionKey);
            String threat = normalize(threatType);
            String response = normalize(responseAction);
            if (dimension.isBlank() || response.isBlank()) {
                return;
            }
            double weight = "nether".equals(dimension) ? NETHER_EXPERIENCE_WEIGHT : "end".equals(dimension) ? END_EXPERIENCE_WEIGHT : 1.0D;
            addExperienceRecord(new ExperienceRecord(
                "survival_" + dimension + "_" + response,
                "survival",
                threat,
                success,
                weight,
                Math.max(0L, gameTick),
                false,
                dimension
            ));
            updateStrategyWeight("survival_" + dimension + "_" + response, success ? ROLE_ADAPTATION_RATE * weight : -FAILURE_WEIGHT_PENALTY);
            maybeUnlockMilestone("survival", familyAttemptCount("survival"), gameTick);
        });
    }

    public String tick(long gameTime) {
        return processTick(gameTime);
    }

    public List<SuccessPattern> learnedSuccessPatterns() {
        return withReadLock(() -> List.copyOf(this.learnedSuccessPatterns), List.<SuccessPattern>of());
    }

    public List<GeneralizedPattern> generalizedPatterns() {
        return withReadLock(() -> List.copyOf(this.generalizedPatterns), List.<GeneralizedPattern>of());
    }

    public CompetencySelfAssessor.CompetencyReport competencyReport() {
        return withReadLock(() -> this.lastCompetencyReport, this.lastCompetencyReport);
    }

    public double skillConfidence(String skillName) {
        return withReadLock(() -> {
            String normalized = actionFamily(skillName);
            Double cached = this.skillConfidenceCache.get(normalized);
            if (cached != null) {
                return cached;
            }
            return computeSkillConfidence(normalized);
        }, DEFAULT_CONFIDENCE);
    }

    public int experienceCount() {
        return withReadLock(() -> this.experienceRecords.size(), 0);
    }

    public int deathCount(String cause) {
        return withReadLock(() -> (int) this.deathRecords.stream().filter(record -> record.causeKey().equals(normalizeCause(cause))).count(), 0);
    }

    public int totalDeathCount() {
        return withReadLock(() -> this.deathRecords.size(), 0);
    }

    public double strategyWeight(String actionId) {
        return withReadLock(() -> this.strategyWeights.getOrDefault(normalize(actionId), DEFAULT_STRATEGY_WEIGHT), DEFAULT_STRATEGY_WEIGHT);
    }

    public double domainConfidence(String domain) {
        return withReadLock(() -> {
            String family = actionFamily(domain);
            return family.isBlank() ? DEFAULT_CONFIDENCE : computeSkillConfidence(family);
        }, DEFAULT_CONFIDENCE);
    }

    public double actionScoreAdjustment(String actionId) {
        return withReadLock(() -> {
            String normalized = normalize(actionId);
            if (normalized.isBlank()) {
                return 0.0D;
            }
            String family = actionFamily(normalized);
            double actionWeight = this.strategyWeights.getOrDefault(normalized, DEFAULT_STRATEGY_WEIGHT);
            double familyWeight = this.strategyWeights.getOrDefault(family, DEFAULT_STRATEGY_WEIGHT);
            double successRate = this.successTracker.getSuccessRate(normalized);
            double confidence = computeSkillConfidence(family);
            double dangerPenalty = family.equals("explore") || family.equals("mine")
                ? averageDangerPenalty()
                : 0.0D;
            return ((actionWeight * 0.4D) + (familyWeight * 0.2D) + (successRate * 0.25D) + (confidence * 0.15D)) - dangerPenalty;
        }, 0.0D);
    }

    public double routineActionBias(String actionId, long gameTick) {
        return withReadLock(() -> {
            String normalized = normalize(actionId);
            if (normalized.isBlank()) {
                return 0.0D;
            }
            String bucket = timeBucket(gameTick);
            double successWeight = 0.0D;
            double totalWeight = 0.0D;
            for (ExperienceRecord record : this.experienceRecords) {
                if (!bucket.equals(timeBucket(record.gameTick()))) {
                    continue;
                }
                if (!matchesActionOrFamily(normalized, record.actionId(), record.domain())) {
                    continue;
                }
                double weight = Math.max(LEARNING_RATE, record.weight());
                totalWeight += weight;
                if (record.success()) {
                    successWeight += weight;
                }
            }
            if (totalWeight <= 0.0D) {
                return 0.0D;
            }
            double centered = (successWeight / totalWeight) - 0.5D;
            return Math.max(-0.35D, Math.min(0.35D, centered));
        }, 0.0D);
    }

    public double timeRisk(long gameTick) {
        return withReadLock(() -> {
            String bucket = timeBucket(gameTick);
            double totalWeight = 0.0D;
            double riskWeight = 0.0D;
            for (ExperienceRecord record : this.experienceRecords) {
                if (!bucket.equals(timeBucket(record.gameTick()))) {
                    continue;
                }
                double sampleWeight = Math.max(LEARNING_RATE, record.weight());
                totalWeight += sampleWeight;
                if (!record.success() || "death".equals(record.detail()) || record.actionId().startsWith("emergency_")) {
                    riskWeight += sampleWeight * (record.permanent() ? 1.0D : 0.75D);
                }
            }
            for (DeathRecord record : this.deathRecords) {
                if (!bucket.equals(timeBucket(record.gameTick()))) {
                    continue;
                }
                totalWeight += record.weight();
                riskWeight += record.weight();
            }
            return totalWeight <= 0.0D ? 0.0D : clamp01(riskWeight / totalWeight);
        }, 0.0D);
    }

    public double weatherActionBias(String weather, String actionId) {
        return withReadLock(() -> {
            String normalizedAction = normalize(actionId);
            String bestAction = normalize(this.weatherBehaviorLearner.getBestAction(weather));
            if (normalizedAction.isBlank() || bestAction.isBlank()) {
                return 0.0D;
            }
            String family = actionFamily(normalizedAction);
            if (bestAction.equals(normalizedAction)
                || bestAction.equals(family)
                || normalizedAction.startsWith(bestAction)
                || bestAction.startsWith(family)) {
                return SUCCESS_WEIGHT_BOOST;
            }
            return -FAILURE_WEIGHT_PENALTY * 0.5D;
        }, 0.0D);
    }

    public double weatherSurvivalBias(String weather, String actionId, long gameTick) {
        return withReadLock(() -> {
            String normalizedAction = normalize(actionId);
            if (normalizedAction.isBlank()) {
                return 0.0D;
            }
            String bucket = timeBucket(gameTick);
            double learnedBias = this.environmentalLearningTracker.actionBias("plains", weather, bucket, normalizedAction);
            double directBias = weatherActionBias(weather, normalizedAction);
            double severeWeatherBias = isSevereWeather(weather)
                ? safeAction(normalizedAction) ? 0.2D : -0.2D
                : 0.0D;
            return Math.max(-0.35D, Math.min(0.35D, (learnedBias * 0.5D) + (directBias * 0.35D) + severeWeatherBias));
        }, 0.0D);
    }

    public double explorationDirectionBias(String direction) {
        return actionScoreAdjustment("explore_" + normalize(direction));
    }

    public String preferredExploreDirection() {
        return withReadLock(() -> List.of("north", "south", "east", "west").stream()
            .max(java.util.Comparator.comparingDouble(this::explorationDirectionBias))
            .filter(direction -> explorationDirectionBias(direction) > 0.0D)
            .orElse(""), "");
    }

    public double recommendedCombatDistance(String enemyType) {
        return withReadLock(() -> {
            String enemy = normalize(enemyType);
            if (enemy.isBlank()) {
                return DISTANCE_BUCKET_SIZE * 2.0D;
            }
            String style = normalize(this.combatStyleLearner.getBestStyle(enemy));
            String safetyStrategy = normalize(this.safetyLearningTracker.recommendStrategy(enemy));
            double baseDistance = defaultCombatDistance(enemy);
            if (style.contains("bow") || style.contains("crossbow") || style.contains("ranged") || style.contains("kite")) {
                baseDistance += DISTANCE_BUCKET_SIZE * 1.5D;
            } else if (style.contains("shield")) {
                baseDistance += DISTANCE_BUCKET_SIZE * 0.5D;
            } else if (style.contains("axe") || style.contains("sword") || style.contains("melee")) {
                baseDistance -= DISTANCE_BUCKET_SIZE * 0.5D;
            }
            if (safetyStrategy.contains("avoid") || safetyStrategy.contains("backstep") || safetyStrategy.contains("shield")) {
                baseDistance += DISTANCE_BUCKET_SIZE * 0.5D;
            }
            double enemyEffectiveness = this.combatStyleLearner.effectivenessAgainstEnemy(style, enemy);
            double deathPenalty = Math.min(1.5D, deathCount(enemy) * 0.25D);
            double adjusted = baseDistance + ((0.5D - enemyEffectiveness) * DISTANCE_BUCKET_SIZE) + deathPenalty;
            return Math.max(DISTANCE_BUCKET_SIZE, Math.min(DISTANCE_BUCKET_SIZE * 4.0D, adjusted));
        }, DISTANCE_BUCKET_SIZE * 2.0D);
    }

    public String preferredRecoveryAction(double healthRatio, boolean hasPotion, boolean hasFood, boolean inCombat) {
        return withReadLock(() -> {
            LearnedRecoveryStrategy strategy = recoveryStrategySnapshot();
            String learned = normalize(strategy.getBestRecovery());
            if (hasPotion && healthRatio <= POTION_PREFERENCE_THRESHOLD && inCombat) {
                return "potion";
            }
            if ("potion".equals(learned) && hasPotion) {
                return "potion";
            }
            if ("food".equals(learned) && hasFood) {
                return "food";
            }
            if ("wait".equals(learned)) {
                return strategy.choose(hasPotion, hasFood);
            }
            if (!learned.isBlank()) {
                return learned;
            }
            return strategy.choose(hasPotion, hasFood);
        }, hasPotion ? "potion" : hasFood ? "food" : "wait");
    }

    public double resourceCollectionEfficiency(String resourceType) {
        return withReadLock(() -> {
            String resource = normalize(resourceType);
            if (resource.isBlank()) {
                return 0.0D;
            }
            int samples = 0;
            double score = 0.0D;
            for (ExperienceRecord record : this.experienceRecords) {
                if (!record.actionId().equals("collect_" + resource)) {
                    continue;
                }
                score += record.weight() * (record.success() ? 1.0D : 0.25D);
                samples++;
                if (samples >= COLLECTION_EFFICIENCY_HISTORY) {
                    break;
                }
            }
            return samples <= 0 ? 0.0D : clamp01(score / samples);
        }, 0.0D);
    }

    public int resourceBufferTarget(String resourceType) {
        return withReadLock(() -> {
            String resource = normalize(resourceType);
            if (resource.isBlank()) {
                return 4;
            }
            int shortage = Math.max(0, this.resourceConsumptionLearner.predictShortage(resource));
            double efficiency = resourceCollectionEfficiency(resource);
            int base = Math.max(4, shortage);
            double multiplier = 1.0D + Math.max(0.0D, 1.0D - efficiency);
            return Math.max(4, (int) Math.round(base * multiplier));
        }, 4);
    }

    public double socialBias(String actionId) {
        return withReadLock(() -> {
            String normalized = normalize(actionId);
            if (normalized.isBlank()) {
                return 0.0D;
            }
            String family = actionFamily(normalized);
            double weighted = 0.0D;
            double total = 0.0D;
            for (ExperienceRecord record : this.experienceRecords) {
                if (!"social".equals(record.domain())) {
                    continue;
                }
                String socialTarget = normalize(record.actionId().replace("social_", ""));
                if (!socialTarget.equals(normalized) && !actionFamily(socialTarget).equals(family)) {
                    continue;
                }
                double direction = record.success() ? 1.0D : -1.0D;
                weighted += direction * Math.max(SOCIAL_FEEDBACK_WEIGHT, record.weight());
                total += Math.max(SOCIAL_FEEDBACK_WEIGHT, record.weight());
            }
            if (total <= 0.0D) {
                return 0.0D;
            }
            return Math.max(-0.5D, Math.min(0.5D, weighted / total));
        }, 0.0D);
    }

    public String preferredCooperationRole(String enemyType, String playerStyle) {
        return withReadLock(() -> {
            String enemy = normalize(enemyType);
            String normalizedPlayerStyle = normalize(playerStyle);
            Map<String, Double> roleScores = new LinkedHashMap<>();
            int samples = 0;
            for (ExperienceRecord record : this.experienceRecords) {
                if (!"coop".equals(record.domain()) || !record.actionId().startsWith("coop_" + enemy + "_")) {
                    continue;
                }
                if (!normalizedPlayerStyle.isBlank() && !record.contextKey().isBlank() && !record.contextKey().equals(normalizedPlayerStyle)) {
                    continue;
                }
                String role = normalize(record.actionId().substring(("coop_" + enemy + "_").length()));
                double delta = record.success() ? record.weight() : -record.weight();
                roleScores.merge(role, delta, Double::sum);
                samples++;
                if (samples >= COOP_ROLE_HISTORY) {
                    break;
                }
            }
            String learned = roleScores.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("");
            if (!learned.isBlank()) {
                return learned;
            }
            return fallbackCooperationRole(normalizedPlayerStyle);
        }, fallbackCooperationRole(playerStyle));
    }

    public double cooperationBias(String enemyType, String role, String playerStyle) {
        return withReadLock(() -> {
            String preferred = preferredCooperationRole(enemyType, playerStyle);
            String normalizedRole = normalize(role);
            if (preferred.isBlank() || normalizedRole.isBlank()) {
                return 0.0D;
            }
            return preferred.equals(normalizedRole) ? ROLE_ADAPTATION_RATE : -ROLE_ADAPTATION_RATE;
        }, 0.0D);
    }

    public double nightActionBias(String actionId) {
        return withReadLock(() -> {
            String normalized = normalize(actionId);
            if (normalized.isBlank()) {
                return 0.0D;
            }
            double risk = timeRisk(18000L) * NIGHT_DANGER_WEIGHT;
            if (safeAction(normalized)) {
                return Math.min(0.35D, risk * 0.2D);
            }
            return Math.max(-0.35D, -risk * 0.2D);
        }, 0.0D);
    }

    public double inventoryKeepBias(String itemId) {
        return withReadLock(() -> {
            String item = normalize(itemId);
            if (item.isBlank()) {
                return 0.0D;
            }
            LearnedInventoryPolicy policy = inventoryPolicySnapshot();
            double usefulness = policy.shouldKeep(item) ? 0.4D : -0.2D;
            double shortageBias = Math.min(0.6D, this.resourceConsumptionLearner.predictShortage(item) / 64.0D);
            return Math.max(-0.35D, Math.min(0.75D, usefulness + shortageBias));
        }, 0.0D);
    }

    public double dimensionActionBias(String dimensionKey, String actionId) {
        return withReadLock(() -> {
            String dimension = normalize(dimensionKey);
            String normalizedAction = normalize(actionId);
            if (dimension.isBlank() || "overworld".equals(dimension) || normalizedAction.isBlank()) {
                return 0.0D;
            }
            double learned = dimensionLearnedBias(dimension, normalizedAction);
            double fallback = switch (dimension) {
                case "nether" -> safeAction(normalizedAction) ? 0.25D : -0.2D;
                case "end" -> endSafeAction(normalizedAction) ? 0.25D : -0.2D;
                default -> 0.0D;
            };
            return Math.max(-0.35D, Math.min(0.35D, learned + fallback));
        }, 0.0D);
    }

    public double dimensionReadiness(String dimensionKey) {
        return withReadLock(() -> {
            String dimension = normalize(dimensionKey);
            if (dimension.isBlank()) {
                return DEFAULT_CONFIDENCE;
            }
            double returnBias = dimensionActionBias(dimension, "return_home");
            double survivalBias = dimensionActionBias(dimension, "emergency_survival");
            double explorationConfidence = this.domainConfidence("explore");
            return clamp01(0.5D + (returnBias * 0.4D) + (survivalBias * 0.4D) + ((explorationConfidence - 0.5D) * 0.2D));
        }, DEFAULT_CONFIDENCE);
    }

    public double dangerScore(BlockPos pos) {
        return withReadLock(() -> {
            if (pos == null) {
                return 0.0D;
            }
            double score = 0.0D;
            for (Map.Entry<Long, Double> entry : this.dangerMap.entrySet()) {
                BlockPos dangerPos = BlockPos.fromLong(entry.getKey());
                if (dangerPos.isWithinDistance(pos, DANGER_INFLUENCE_RADIUS)) {
                    score = Math.max(score, entry.getValue());
                }
            }
            return score;
        }, 0.0D);
    }

    public String safestPath() {
        return withReadLock(() -> this.safePathScores.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse(""), "");
    }

    public String latestMilestoneStatus() {
        return withReadLock(() -> this.lastMilestoneStatus, "learning:milestone:none");
    }

    public String integrationHealthStatus() {
        return withReadLock(() -> {
            boolean safetyReady = !this.safetyLearningTracker.recommendStrategy("skeleton").isBlank()
                || !this.safetyLearningTracker.recommendStrategy("witch").isBlank()
                || !this.safetyLearningTracker.recommendStrategy("guardian").isBlank();
            boolean environmentReady = !this.environmentalLearningTracker.recommendTask("desert", "clear", "day").isBlank();
            boolean deciderReady = decisionConfidenceSurface() >= 0.0D;
            boolean memoryReady = this.learningMemoryBridge != null;
            boolean recoveryReady = !preferredRecoveryAction(0.4D, true, true, true).isBlank();
            boolean collectionReady = resourceBufferTarget("torch") >= 4;
            boolean socialReady = socialBias("survive") >= -0.5D;
            boolean coopReady = !preferredCooperationRole("skeleton", "melee").isBlank();
            boolean nightReady = Math.abs(nightActionBias("return_home")) >= 0.0D;
            boolean weatherReady = Math.abs(weatherSurvivalBias("thunder", "return_home", 18000L)) >= 0.0D;
            boolean inventoryReady = Math.abs(inventoryKeepBias("torch")) >= 0.0D;
            boolean netherReady = dimensionReadiness("nether") >= 0.0D;
            boolean endReady = dimensionReadiness("end") >= 0.0D;
            return "learning:health:integration:safety="
                + safetyReady
                + ":environment="
                + environmentReady
                + ":decider="
                + deciderReady
                + ":memory="
                + memoryReady
                + ":recovery="
                + recoveryReady
                + ":collection="
                + collectionReady
                + ":social="
                + socialReady
                + ":coop="
                + coopReady
                + ":night="
                + nightReady
                + ":weather="
                + weatherReady
                + ":inventory="
                + inventoryReady
                + ":nether="
                + netherReady
                + ":end="
                + endReady;
        }, "learning:health:integration:safety=false:environment=false:decider=false:memory=false:recovery=false:collection=false:social=false:coop=false:night=false:weather=false:inventory=false:nether=false:end=false");
    }

    public TaskEventBus eventBus() {
        return this.eventBus;
    }

    List<ExperienceRecord> experienceRecordsSnapshot() {
        return List.copyOf(this.experienceRecords);
    }

    List<DeathRecord> deathRecordsSnapshot() {
        return List.copyOf(this.deathRecords);
    }

    Map<String, Double> strategyWeightsSnapshot() {
        return Map.copyOf(this.strategyWeights);
    }

    Map<Long, Double> dangerMapSnapshot() {
        return Map.copyOf(this.dangerMap);
    }

    Map<String, Double> safePathScoresSnapshot() {
        return Map.copyOf(this.safePathScores);
    }

    long lastLearningTick() {
        return this.lastLearningTick;
    }

    void restoreExperienceRecord(ExperienceRecord record) {
        if (record != null) {
            this.experienceRecords.addLast(record);
            while (this.experienceRecords.size() > MAX_EXPERIENCE_RECORDS) {
                this.experienceRecords.removeFirst();
            }
        }
    }

    void restoreDeathRecord(DeathRecord record) {
        if (record != null) {
            this.deathRecords.addLast(record);
            while (this.deathRecords.size() > DEATH_HISTORY_LIMIT) {
                this.deathRecords.removeFirst();
            }
        }
    }

    void restoreStrategyWeight(String key, double weight) {
        if (key != null && !key.isBlank()) {
            this.strategyWeights.put(normalize(key), clampWeight(weight));
        }
    }

    void restoreDangerEntry(long pos, double risk) {
        this.dangerMap.put(pos, clamp01(risk));
        trimDangerMap();
    }

    void restoreSafePathScore(String pathKey, double score) {
        if (pathKey != null && !pathKey.isBlank()) {
            this.safePathScores.put(normalize(pathKey), clampWeight(score));
            trimSafePaths();
        }
    }

    void restoreLastLearningTick(long tick) {
        this.lastLearningTick = Math.max(0L, tick);
    }

    void restoreLastMilestoneStatus(String status) {
        this.lastMilestoneStatus = status == null || status.isBlank() ? "learning:milestone:none" : status;
    }

    void resetExperienceState(boolean keepDeaths) {
        this.recentOutcomes.clear();
        this.experienceRecords.clear();
        if (!keepDeaths) {
            this.deathRecords.clear();
        }
        this.strategyWeights.clear();
        this.dangerMap.clear();
        this.safePathScores.clear();
        this.mobEncounterCounts.clear();
        this.skillConfidenceCache.clear();
        this.learnedSuccessPatterns.clear();
        this.generalizedPatterns.clear();
        this.unlockedMilestones.clear();
        this.skillLevelTracker.resetAll();
        this.lastMilestoneStatus = "learning:milestone:none";
        this.lastLearningTick = 0L;
    }

    void resetSkillState(String skillName) {
        String normalized = normalize(skillName);
        if (normalized.isBlank()) {
            return;
        }
        this.recentOutcomes.removeIf(outcome -> actionFamily(outcome.actionId()).equals(normalized) || outcome.actionId().equals(normalized));
        this.experienceRecords.removeIf(record -> record.domain().equals(normalized) || record.actionId().equals(normalized));
        this.strategyWeights.keySet().removeIf(key -> key.equals(normalized) || actionFamily(key).equals(normalized));
        this.safePathScores.keySet().removeIf(key -> key.startsWith(normalized));
        this.skillConfidenceCache.remove(normalized);
        this.skillLevelTracker.resetSkill(normalized);
        this.lastMilestoneStatus = "learning:reset:skill=" + normalized;
    }

    private double withReadLock(java.util.function.DoubleSupplier supplier, double fallback) {
        for (int attempt = 0; attempt < LOCK_ACQUISITION_RETRIES; attempt++) {
            this.stateLock.readLock().lock();
            try {
                return supplier.getAsDouble();
            } catch (RuntimeException exception) {
                if (attempt + 1 >= LOCK_ACQUISITION_RETRIES) {
                    return fallback;
                }
            } finally {
                this.stateLock.readLock().unlock();
            }
        }
        return fallback;
    }

    private int withReadLock(java.util.function.IntSupplier supplier, int fallback) {
        for (int attempt = 0; attempt < LOCK_ACQUISITION_RETRIES; attempt++) {
            this.stateLock.readLock().lock();
            try {
                return supplier.getAsInt();
            } catch (RuntimeException exception) {
                if (attempt + 1 >= LOCK_ACQUISITION_RETRIES) {
                    return fallback;
                }
            } finally {
                this.stateLock.readLock().unlock();
            }
        }
        return fallback;
    }

    private <T> T withReadLock(java.util.function.Supplier<T> supplier, T fallback) {
        for (int attempt = 0; attempt < LOCK_ACQUISITION_RETRIES; attempt++) {
            this.stateLock.readLock().lock();
            try {
                return supplier.get();
            } catch (RuntimeException exception) {
                if (attempt + 1 >= LOCK_ACQUISITION_RETRIES) {
                    return fallback;
                }
            } finally {
                this.stateLock.readLock().unlock();
            }
        }
        return fallback;
    }

    private void withWriteLock(Runnable action) {
        for (int attempt = 0; attempt < LOCK_ACQUISITION_RETRIES; attempt++) {
            this.stateLock.writeLock().lock();
            try {
                action.run();
                return;
            } catch (RuntimeException exception) {
                if (attempt + 1 >= LOCK_ACQUISITION_RETRIES) {
                    return;
                }
            } finally {
                this.stateLock.writeLock().unlock();
            }
        }
    }

    private String processTick(long gameTime) {
        long safeTick = Math.max(0L, gameTime);
        if (safeTick <= 0L || safeTick == this.lastLearningTick || safeTick % LEARNING_TICK_INTERVAL != 0L) {
            return "learning:tick:idle";
        }
        this.stateLock.writeLock().lock();
        try {
            long elapsed = this.lastLearningTick <= 0L ? LEARNING_TICK_INTERVAL : safeTick - this.lastLearningTick;
            refreshLearnedPatterns();
            refreshGeneralizedPatterns();
            applyForgetting(elapsed, safeTick);
            refreshConfidenceCache();
            this.lastCompetencyReport = this.competencySelfAssessor.selfAssess(
                snapshotSkillLevels(),
                snapshotSuccessRates(),
                new LinkedHashMap<>(this.skillConfidenceCache)
            );
            this.lastLearningTick = safeTick;
            String regression = strongestRegressionSkill();
            return "learning:tick:patterns=" + this.learnedSuccessPatterns.size()
                + ":generalized=" + this.generalizedPatterns.size()
                + ":skills=" + this.skillConfidenceCache.size()
                + ":experience=" + this.experienceRecords.size()
                + ":deaths=" + this.deathRecords.size()
                + ":regression=" + regression;
        } finally {
            this.stateLock.writeLock().unlock();
        }
    }

    private void refreshLearnedPatterns() {
        List<SuccessPattern> extracted = this.successPatternExtractor.extractPatterns(new ArrayList<>(this.recentOutcomes), SuccessPatternExtractor.PATTERN_MIN_OCCURRENCES);
        for (SuccessPattern pattern : extracted) {
            mergePattern(pattern);
        }
    }

    private void refreshGeneralizedPatterns() {
        this.generalizedPatterns.clear();
        this.generalizedPatterns.addAll(this.patternGeneralizer.generalizePatterns(this.learnedSuccessPatterns));
    }

    private void applyForgetting(long elapsedTicks, long currentTick) {
        for (String skillName : this.skillLevelTracker.skillNames()) {
            int currentLevel = this.skillLevelTracker.getSkillLevel(skillName);
            int reinforcements = Math.max(0, familyAttemptCount(skillName));
            int decayedLevel = this.forgettingCurveSimulator.applyForgetting(skillName, currentLevel, elapsedTicks, reinforcements);
            if (decayedLevel != currentLevel) {
                this.skillLevelTracker.applyDecay(skillName, decayedLevel);
            }
        }
        Map<String, Double> adjustedWeights = new LinkedHashMap<>();
        for (Map.Entry<String, Double> entry : this.strategyWeights.entrySet()) {
            double adjusted = entry.getValue();
            if (isStale(entry.getKey(), currentTick)) {
                adjusted *= FORGET_DECAY;
            }
            adjustedWeights.put(entry.getKey(), clampWeight(adjusted));
        }
        this.strategyWeights.clear();
        this.strategyWeights.putAll(adjustedWeights);
    }

    private void refreshConfidenceCache() {
        this.skillConfidenceCache.clear();
        for (String skillName : this.skillLevelTracker.skillNames()) {
            this.skillConfidenceCache.put(skillName, computeSkillConfidence(skillName));
        }
    }

    private double computeSkillConfidence(String skillName) {
        int level = this.skillLevelTracker.getSkillLevel(skillName);
        int attempts = familyAttemptCount(skillName);
        int recentSuccessRate = (int) Math.round(familySuccessRate(skillName) * 100.0D);
        double calculated = this.skillConfidenceCalculator.calculateConfidence(skillName, level, attempts, recentSuccessRate);
        double strategic = this.strategyWeights.getOrDefault(skillName, DEFAULT_STRATEGY_WEIGHT);
        return Math.max(0.0D, Math.min(1.0D, (calculated * 0.8D) + (strategic * 0.2D)));
    }

    private Map<String, Integer> snapshotSkillLevels() {
        Map<String, Integer> snapshot = new LinkedHashMap<>();
        for (String skillName : this.skillLevelTracker.skillNames()) {
            snapshot.put(skillName, this.skillLevelTracker.getSkillLevel(skillName));
        }
        return snapshot;
    }

    private Map<String, Double> snapshotSuccessRates() {
        Map<String, Double> snapshot = new LinkedHashMap<>();
        for (String skillName : this.skillLevelTracker.skillNames()) {
            snapshot.put(skillName, familySuccessRate(skillName));
        }
        return snapshot;
    }

    private void rememberOutcome(ActionOutcome outcome) {
        this.recentOutcomes.addLast(outcome);
        int limit = Math.max(SuccessPatternExtractor.SUCCESS_HISTORY_SIZE, Math.min(this.config.maxSamples(), SUCCESS_HISTORY_LIMIT));
        while (this.recentOutcomes.size() > limit) {
            this.recentOutcomes.removeFirst();
        }
    }

    private void addExperienceRecord(ExperienceRecord record) {
        this.experienceRecords.addFirst(record);
        while (this.experienceRecords.size() > MAX_EXPERIENCE_RECORDS) {
            this.experienceRecords.removeLast();
        }
    }

    private void mergePattern(SuccessPattern candidate) {
        if (candidate == null) {
            return;
        }
        for (int i = 0; i < this.learnedSuccessPatterns.size(); i++) {
            SuccessPattern existing = this.learnedSuccessPatterns.get(i);
            if (similarity(existing, candidate) >= PATTERN_SIMILARITY_THRESHOLD) {
                int blendedOccurrences = (int) Math.round(
                    existing.occurrences() * (1.0D - LEARNING_RATE)
                        + candidate.occurrences() * LEARNING_RATE
                );
                this.learnedSuccessPatterns.set(i, new SuccessPattern(existing.actionFamily(), existing.contextKey(), Math.max(existing.occurrences(), blendedOccurrences)));
                return;
            }
        }
        this.learnedSuccessPatterns.add(candidate);
    }

    private double similarity(SuccessPattern left, SuccessPattern right) {
        if (left == null || right == null) {
            return 0.0D;
        }
        double familyMatch = left.actionFamily().equals(right.actionFamily()) ? 1.0D : 0.0D;
        double contextMatch = left.contextKey().equals(right.contextKey()) ? 1.0D : 0.0D;
        return (familyMatch * 0.7D) + (contextMatch * 0.3D);
    }

    private String inferContextKey(String actionId) {
        if (actionId == null || actionId.isBlank()) {
            return "";
        }
        int split = actionId.indexOf('_');
        return split < 0 || split + 1 >= actionId.length() ? actionId : actionId.substring(split + 1);
    }

    private String actionFamily(String actionId) {
        return this.alternativeExplorer.extractCategory(actionId);
    }

    private int familyAttemptCount(String skillName) {
        int attempts = 0;
        String family = normalize(skillName);
        for (ActionOutcome outcome : this.recentOutcomes) {
            if (outcome != null && actionFamily(outcome.actionId()).equals(family)) {
                attempts++;
            }
        }
        return attempts;
    }

    private double familySuccessRate(String skillName) {
        int attempts = 0;
        int successes = 0;
        String family = normalize(skillName);
        for (ActionOutcome outcome : this.recentOutcomes) {
            if (outcome != null && actionFamily(outcome.actionId()).equals(family)) {
                attempts++;
                if (outcome.success()) {
                    successes++;
                }
            }
        }
        return attempts <= 0 ? DEFAULT_CONFIDENCE : successes / (double) attempts;
    }

    private void updateStrategyWeight(String actionId, double delta) {
        String normalized = normalize(actionId);
        if (normalized.isBlank()) {
            return;
        }
        double rate = adaptiveLearningRate();
        double current = this.strategyWeights.getOrDefault(normalized, DEFAULT_STRATEGY_WEIGHT);
        this.strategyWeights.put(normalized, clampWeight(current + (delta * rate)));
        String family = actionFamily(normalized);
        if (!family.isBlank() && !family.equals(normalized)) {
            double familyCurrent = this.strategyWeights.getOrDefault(family, DEFAULT_STRATEGY_WEIGHT);
            this.strategyWeights.put(family, clampWeight(familyCurrent + (delta * rate * 0.5D)));
        }
    }

    private double adaptiveLearningRate() {
        int hundreds = this.experienceRecords.size() / 100;
        return Math.max(MIN_LEARNING_RATE, INITIAL_LEARNING_RATE - (hundreds * DECAY_PER_100_EXPERIENCES));
    }

    private void rememberDanger(BlockPos pos, double risk) {
        if (pos == null) {
            return;
        }
        this.dangerMap.merge(pos.asLong(), clamp01(risk), Math::max);
        trimDangerMap();
    }

    private void rememberSafePath(String routeId, long durationTicks) {
        String normalized = normalize(routeId);
        if (normalized.isBlank()) {
            return;
        }
        double score = Math.max(0.0D, 1.0D - (Math.max(1L, durationTicks) / 1200.0D));
        double updated = Math.max(this.safePathScores.getOrDefault(normalized, 0.0D), score + SAFE_PATH_PREFERENCE);
        this.safePathScores.put(normalized, clampWeight(updated));
        trimSafePaths();
    }

    private void trimDangerMap() {
        while (this.dangerMap.size() > DANGER_MAP_MAX_ENTRIES) {
            Long firstKey = this.dangerMap.keySet().iterator().next();
            this.dangerMap.remove(firstKey);
        }
    }

    private void trimSafePaths() {
        while (this.safePathScores.size() > SAFE_PATH_HISTORY) {
            String firstKey = this.safePathScores.keySet().iterator().next();
            this.safePathScores.remove(firstKey);
        }
    }

    private void maybeUnlockMilestone(String skillName, int count, long tick) {
        String normalized = normalize(skillName);
        for (int threshold : MILESTONE_THRESHOLDS) {
            if (count < threshold) {
                continue;
            }
            String milestoneKey = normalized + ":" + threshold;
            if (this.unlockedMilestones.add(milestoneKey)) {
                this.lastMilestoneStatus = "learning:milestone:skill=" + normalized + ":threshold=" + threshold;
                publishLearningEvent("milestone", normalized, String.valueOf(threshold), tick);
            }
        }
    }

    private void publishLearningEvent(String type, String taskId, String detail, long tick) {
        this.eventBus.publish(
            EVENT_KEY_PREFIX + normalize(type),
            new TaskEventBus.TaskEvent(normalize(taskId), normalize(detail), Math.max(0L, tick))
        );
    }

    private boolean isStale(String actionId, long currentTick) {
        if (actionId == null || actionId.isBlank()) {
            return false;
        }
        for (ExperienceRecord record : this.experienceRecords) {
            if (record.actionId().equals(actionId) && record.permanent()) {
                return false;
            }
            if (record.actionId().equals(actionId) && currentTick - record.gameTick() <= FORGET_THRESHOLD_TICKS) {
                return false;
            }
        }
        return true;
    }

    private double averageDangerPenalty() {
        if (this.dangerMap.isEmpty()) {
            return 0.0D;
        }
        return Math.min(0.3D, this.dangerMap.values().stream().mapToDouble(Double::doubleValue).average().orElse(0.0D) * 0.3D);
    }

    private String strongestRegressionSkill() {
        return this.skillLevelTracker.skillNames().stream()
            .filter(skill -> this.skillRegressionDetector.detectRegression(skill, this.skillLevelTracker.levelHistory(skill)).isPresent())
            .sorted()
            .findFirst()
            .orElse("none");
    }

    private double decisionConfidenceSurface() {
        return this.decider().decisionConfidence("survive", "", "", "", "creeper");
    }

    private LearnedRecoveryStrategy recoveryStrategySnapshot() {
        LearnedRecoveryStrategy strategy = new LearnedRecoveryStrategy();
        int samples = 0;
        for (ExperienceRecord record : this.experienceRecords) {
            if (!record.actionId().startsWith("recover_")) {
                continue;
            }
            String method = normalize(record.actionId().substring("recover_".length()));
            double healed = extractDouble(record.detail(), "heal=");
            strategy.recordRecovery(method, record.success(), healed);
            samples++;
            if (samples >= RECOVERY_HISTORY) {
                break;
            }
        }
        return strategy;
    }

    private LearnedInventoryPolicy inventoryPolicySnapshot() {
        LearnedInventoryPolicy policy = new LearnedInventoryPolicy();
        int samples = 0;
        for (ExperienceRecord record : this.experienceRecords) {
            if (!record.actionId().startsWith("inventory_")) {
                continue;
            }
            String item = normalize(record.actionId().substring("inventory_".length()));
            policy.recordItemValue(item, record.success());
            samples++;
            if (samples >= INVENTORY_PATTERN_HISTORY) {
                break;
            }
        }
        return policy;
    }

    private static boolean matchesActionOrFamily(String expectedAction, String candidateAction, String candidateDomain) {
        String normalizedExpected = normalize(expectedAction);
        String normalizedCandidateAction = normalize(candidateAction);
        String normalizedDomain = normalize(candidateDomain);
        if (normalizedExpected.isBlank()) {
            return false;
        }
        if (normalizedExpected.equals(normalizedCandidateAction)) {
            return true;
        }
        String family = normalize(normalizedExpected.contains("_")
            ? normalizedExpected.substring(0, normalizedExpected.indexOf('_'))
            : normalizedExpected);
        return family.equals(normalizedDomain) || normalizedCandidateAction.startsWith(family + "_");
    }

    private static double defaultCombatDistance(String enemyType) {
        String enemy = normalize(enemyType);
        if (enemy.contains("creeper") || enemy.contains("skeleton") || enemy.contains("witch") || enemy.contains("warden") || enemy.contains("ghast") || enemy.contains("shulker")) {
            return DISTANCE_BUCKET_SIZE * 3.0D;
        }
        if (enemy.contains("spider") || enemy.contains("zombie") || enemy.contains("slime")) {
            return DISTANCE_BUCKET_SIZE;
        }
        return DISTANCE_BUCKET_SIZE * 2.0D;
    }

    private static boolean safeAction(String actionId) {
        String normalized = normalize(actionId);
        String family = normalized.contains("_") ? normalized.substring(0, normalized.indexOf('_')) : normalized;
        return "return".equals(family)
            || "emergency".equals(family)
            || "recover".equals(family)
            || normalized.contains("survival")
            || normalized.contains("shelter")
            || normalized.contains("store")
            || normalized.contains("craft");
    }

    private static boolean endSafeAction(String actionId) {
        String normalized = normalize(actionId);
        return safeAction(normalized)
            || normalized.contains("ranged")
            || normalized.contains("bow")
            || normalized.contains("look_down")
            || normalized.contains("support");
    }

    private static boolean isSevereWeather(String weather) {
        String normalized = normalize(weather);
        return normalized.contains("thunder") || normalized.contains("storm") || normalized.contains("snow") || normalized.contains("rain");
    }

    private double dimensionLearnedBias(String dimensionKey, String actionId) {
        String dimension = normalize(dimensionKey);
        String normalizedAction = normalize(actionId);
        double weighted = 0.0D;
        double total = 0.0D;
        for (ExperienceRecord record : this.experienceRecords) {
            if (!"survival".equals(record.domain())) {
                continue;
            }
            if (!record.actionId().startsWith("survival_" + dimension + "_")) {
                continue;
            }
            String response = normalize(record.actionId().substring(("survival_" + dimension + "_").length()));
            if (!matchesActionOrFamily(normalizedAction, response, actionFamily(response))) {
                continue;
            }
            double direction = record.success() ? 1.0D : -1.0D;
            weighted += direction * Math.max(LEARNING_RATE, record.weight());
            total += Math.max(LEARNING_RATE, record.weight());
        }
        if (total <= 0.0D) {
            return 0.0D;
        }
        return Math.max(-0.2D, Math.min(0.2D, weighted / total));
    }

    private static String fallbackCooperationRole(String playerStyle) {
        String normalized = normalize(playerStyle);
        if (normalized.contains("bow") || normalized.contains("crossbow") || normalized.contains("ranged")) {
            return "frontline";
        }
        if (normalized.contains("sword") || normalized.contains("axe") || normalized.contains("melee")) {
            return "support";
        }
        return "support";
    }

    private static double extractDouble(String detail, String prefix) {
        String normalizedDetail = detail == null ? "" : detail;
        String normalizedPrefix = prefix == null ? "" : prefix;
        int start = normalizedDetail.indexOf(normalizedPrefix);
        if (start < 0) {
            return 0.0D;
        }
        int valueStart = start + normalizedPrefix.length();
        int end = normalizedDetail.indexOf(':', valueStart);
        String raw = end < 0 ? normalizedDetail.substring(valueStart) : normalizedDetail.substring(valueStart, end);
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException ignored) {
            return 0.0D;
        }
    }

    private static double clamp01(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    private static double clampWeight(double value) {
        return Math.max(-1.0D, Math.min(1.0D, value));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String normalizeCause(String cause) {
        String normalized = normalize(cause);
        if (normalized.contains("creeper")) {
            return "creeper";
        }
        if (normalized.contains("lava") || normalized.contains("fire")) {
            return "lava";
        }
        if (normalized.contains("fall") || normalized.contains("cliff")) {
            return "fall";
        }
        if (normalized.contains("hunger") || normalized.contains("starv")) {
            return "hunger";
        }
        return normalized.isBlank() ? "unknown" : normalized;
    }

    private static String timeBucket(long tick) {
        long wrapped = Math.floorMod(Math.max(0L, tick), 24000L);
        if (wrapped < 4000L) {
            return "dawn";
        }
        if (wrapped < 12000L) {
            return "day";
        }
        if (wrapped < 14000L) {
            return "dusk";
        }
        return "night";
    }

    public record ExperienceRecord(
        String actionId,
        String domain,
        String contextKey,
        boolean success,
        double weight,
        long gameTick,
        boolean permanent,
        String detail
    ) {
        public ExperienceRecord {
            actionId = normalize(actionId);
            domain = normalize(domain);
            contextKey = normalize(contextKey);
            weight = Math.max(0.0D, weight);
            gameTick = Math.max(0L, gameTick);
            detail = normalize(detail);
        }
    }

    public record DeathRecord(
        String causeKey,
        BlockPos pos,
        String equipmentState,
        String previousAction,
        double weight,
        long gameTick,
        boolean permanent
    ) {
        public DeathRecord {
            causeKey = normalizeCause(causeKey);
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
            equipmentState = normalize(equipmentState);
            previousAction = normalize(previousAction);
            weight = Math.max(0.0D, weight);
            gameTick = Math.max(0L, gameTick);
        }
    }
}
