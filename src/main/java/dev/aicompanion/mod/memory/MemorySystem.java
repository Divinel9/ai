package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.build.evolution.BlockPlacement;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.graph.MemoryGraphBuilder;
import dev.aicompanion.mod.memory.importance.ImportanceRecalculator;
import dev.aicompanion.mod.memory.index.ImportanceRanker;
import dev.aicompanion.mod.memory.index.SpatialMemoryIndex;
import dev.aicompanion.mod.memory.index.TemporalMemoryIndex;
import dev.aicompanion.mod.memory.learning.BehaviorSequenceLearner;
import dev.aicompanion.mod.memory.learning.DangerAvoidanceLearner;
import dev.aicompanion.mod.memory.learning.ResourceDepletionLearner;
import dev.aicompanion.mod.memory.learning.SpatialPatternLearner;
import dev.aicompanion.mod.memory.learning.TemporalPatternLearner;
import dev.aicompanion.mod.memory.management.MemoryCleanupScheduler;
import dev.aicompanion.mod.memory.management.MemoryHealthChecker;
import dev.aicompanion.mod.memory.management.TypeCapacityAllocator;
import dev.aicompanion.mod.memory.migration.MemoryMigrator;
import dev.aicompanion.mod.memory.narrative.AchievementTracker;
import dev.aicompanion.mod.memory.narrative.AdventureSummarizer;
import dev.aicompanion.mod.memory.narrative.DiaryGenerator;
import dev.aicompanion.mod.memory.persistence.MemoryNbtSerializer;
import dev.aicompanion.mod.memory.prediction.NextActionPredictor;
import dev.aicompanion.mod.memory.prediction.PlayerRequestPredictor;
import dev.aicompanion.mod.memory.prediction.DangerPredictor;
import dev.aicompanion.mod.memory.prediction.ResourceRecommender;
import dev.aicompanion.mod.memory.prediction.ResourceNeedPredictor;
import dev.aicompanion.mod.memory.query.MemoryQueryBuilder;
import dev.aicompanion.mod.memory.query.NearbyEventFinder;
import dev.aicompanion.mod.memory.report.MemoryGrandReport;
import dev.aicompanion.mod.memory.cleanup.MemoryDeduplicator;
import dev.aicompanion.mod.memory.compression.MemoryCompressor;
import dev.aicompanion.mod.memory.debug.MemoryDumper;
import dev.aicompanion.mod.memory.emotion.EmotionBehaviorModifier;
import dev.aicompanion.mod.memory.emotion.EmotionStateTracker;
import dev.aicompanion.mod.memory.emotion.EmotionTagger;
import dev.aicompanion.mod.memory.sharing.MemoryExchanger;
import dev.aicompanion.mod.memory.sharing.PoiSharer;
import dev.aicompanion.mod.memory.social.PlayerRelationship;
import dev.aicompanion.mod.memory.social.TrustBasedBehavior;
import dev.aicompanion.mod.memory.stats.MemoryStatistics;
import dev.aicompanion.mod.memory.tagging.MemoryTagger;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import dev.aicompanion.mod.AiCompanionMod;

public final class MemorySystem {
    private static final String MEMORIES_KEY = "Memories";
    private static final String POINTS_OF_INTEREST_KEY = "PointsOfInterest";
    private static final String ACTION_OUTCOMES_KEY = "ActionOutcomes";
    private static final String ACTION_COOLDOWNS_KEY = "ActionCooldowns";
    private static final String STRATEGY_VALUES_KEY = "StrategyValues";
    private static final String MEMORY_NBT_VERSION_KEY = "MemoryNbtVersion";
    private static final String FULL_HABIT_PROFILE_KEY = "FullHabitProfile";
    private static final String FULL_PLAYER_FEEDBACK_KEY = "FullPlayerFeedback";
    private static final String LAST_SUGGESTED_ACTION_KEY = "LastSuggestedAction";
    private static final String LAST_SELECTED_STRATEGY_KEY = "LastSelectedStrategy";
    private static final String LAST_PREDICTED_ACTIVITY_KEY = "LastPredictedActivity";
    private static final String LAST_TRACKED_INVENTORY_SUMMARY_KEY = "LastTrackedInventorySummary";
    private static final String LAST_INVENTORY_DELTA_KEY = "LastInventoryDelta";
    private static final String EMOTION_STATE_KEY = "EmotionState";
    private static final String PLAYER_RELATIONSHIP_KEY = "PlayerRelationship";
    private static final String GOAL_STATUS_HISTORY_KEY = "GoalStatusHistory";
    private static final String GOAL_PROGRESS_CACHE_KEY = "GoalProgressCache";
    private static final String ROUTE_CACHE_KEY = "RouteCache";
    private static final String ROUTE_CACHE_HITS_KEY = "RouteCacheHits";
    private static final String ROUTE_CACHE_MISSES_KEY = "RouteCacheMisses";
    private static final String ROUTE_CACHE_INVALIDATIONS_KEY = "RouteCacheInvalidations";
    private static final String PORTAL_POSITIONS_KEY = "PortalPositions";
    private static final String SKILL_LIBRARY_KEY = "SkillLibrary";
    private static final String SKILL_EXECUTION_HISTORY_KEY = "SkillExecutionHistory";
    private static final String CURRICULUM_OBJECTIVES_KEY = "CurriculumObjectives";
    private static final String GENERATED_SKILL_DRAFTS_KEY = "GeneratedSkillDrafts";
    private static final String STAT_KEY_MINING = "mining_stats";
    private static final String STAT_KEY_COMBAT = "combat_stats";
    private static final String STAT_KEY_BUILDING = "building_stats";
    private static final String STATS_NBT_KEY = "MemoryStatistics";
    private static final String CHEST_CATEGORY_PREFIX = "memory:chest:category=";
    private static final String ACTION_KEY_KEY = "ActionKey";
    private static final String COOLDOWN_UNTIL_KEY = "CooldownUntil";
    public static final int MEMORY_NBT_VERSION = 2;
    public static final int MEMORY_INTELLIGENCE_TICK_INTERVAL = 20;
    private static final int MAX_MEMORIES = 500;
    private static final int MAX_OBSERVATION_EVENTS = 100;
    private static final int MAX_ACTION_OUTCOME_EVENTS = 256;
    private static final String ENVIRONMENT_STATUS_PREFIX = "env:";
    private static final String ENVIRONMENT_CHANGE_PREFIX = "env:change:";
    private static final String MISTAKE_STATUS_PREFIX = "mistake:";
    private static final String TEACHING_SUMMARY_PREFIX = "teaching:";
    private static final String POI_DANGER_LABEL_PREFIX = "poi:danger=";
    private static final String POI_RESOURCE_LABEL_PREFIX = "poi:resource=";
    private static final int MAX_POINTS_OF_INTEREST = 24;
    private static final long POI_EXPIRE_TICKS = 36000L;
    private static final long POI_EXPIRE_CHECK_INTERVAL_TICKS = 1200L;
    private static final int BLACKLIST_FAIL_COUNT = 3;
    private static final long GATHER_BLACKLIST_EXPIRE_TICKS = 6000L;
    private static final int VISITED_CHUNK_RESOLUTION = 16;
    private static final int MAX_VISITED_CHUNKS = 256;
    private static final int MAX_TIMELINE_SIZE = 500;
    private static final int ASSOCIATION_RADIUS = 16;
    private static final double DECAY_RATE = 0.99D;
    private static final long TICKS_PER_DAY = 24000L;
    private static final int COMPRESS_THRESHOLD = 20;
    private static final int DEFAULT_CONTEXT_ENTRIES = 10;
    private static final int MAX_STRUCTURE_SNAPSHOTS = 16;
    private static final long FULL_MEMORY_COMPRESSION_AGE_TICKS = 144000L;
    private static final int MAX_SESSIONS = 16;
    private static final int CLEANUP_INTERVAL_TICKS = 1200;
    private static final int DANGER_INDEX_RADIUS = 3;
    private static final double DANGER_DECAY_PER_DAY = 0.1D;
    private static final int MAX_SUCCESS_PATTERNS = 50;
    private static final int MAX_FAILURE_PATTERNS = 50;
    private static final double PATTERN_SIMILARITY_THRESHOLD = 0.6D;
    private static final long SPATIAL_INDEX_REBUILD_INTERVAL = 12000L;
    private static final int RECENT_BUFFER_SIZE = 20;
    private static final int MAX_LISTENERS = 10;
    private static final int MAX_INDEX_SIZE = 1000;
    private static final long EXPIRY_AGE_TICKS = 720000L;
    private static final double EXPIRY_IMPORTANCE_THRESHOLD = 0.2D;
    private static final long BACKUP_INTERVAL = 24000L;
    private static final int MAX_GOAL_STATUS_HISTORY = 32;
    private static final double GOAL_PROGRESS_RECORD_THRESHOLD = 0.05D;
    private static final int MAX_CACHED_ROUTES = 20;
    private static final int ROUTE_MATCH_TOLERANCE = 5;
    private static final int ROUTE_INVALIDATE_RADIUS = 10;
    private static final int AUTO_CACHE_THRESHOLD = 3;
    private static final long ROUTE_EXPIRE_TICKS = 48000L;
    private static final int MAX_TOTAL_WAYPOINTS = 10000;
    private static final int FAVORITE_USE_COUNT = 10;
    private static final double NETHER_SHORTCUT_THRESHOLD = 500.0D;
    private static final int MAX_SKILL_LIBRARY_SIZE = 200;
    private static final int MAX_SKILL_EXECUTION_HISTORY = 100;
    private static final int MAX_CURRICULUM_OBJECTIVES = 24;
    private static final int MAX_GENERATED_SKILL_DRAFTS = 32;
    private static final double SKILL_SUCCESS_ALPHA = 0.3D;
    private static final long CURRICULUM_REVIEW_INTERVAL_TICKS = 1200L;
    private static final int MAX_GENERATED_SKILL_FAILURES = 3;
    private static final int SKILL_SEARCH_LIMIT = 5;
    private static final long DAILY_AGGREGATE_INTERVAL = 24000L;
    private static final int MAX_DAILY_HISTORY = 30;
    private static final int WEEKLY_DAYS = 7;
    private static final int MAX_WEEKLY_HISTORY = 8;
    private static final int DEFAULT_TOP_LIMIT = 5;
    private static final double TREND_THRESHOLD = 0.1D;
    private static final String STATUS_PREFIX = "memory_stats_";
    private static final Set<String> POI_NO_EXPIRE_KINDS = Set.of("shelter", "container", "workstation");
    private static final List<String> MEMORY_INTELLIGENCE_ACTIONS = List.of(
        "gather",
        "explore",
        "farm",
        "deliver",
        "store",
        "build"
    );
    static final double BASE_CONFIDENCE_PER_SIGHTING = 0.2D;
    static final double MIN_CONFIDENCE = 0.1D;
    static final long CONFIDENCE_DECAY_INTERVAL_TICKS = 12000L;
    static final double CONFIDENCE_DECAY_PER_INTERVAL = 0.1D;
    private static final int MAX_ENVIRONMENT_CHANGE_EVENTS = 10;
    private static final Map<String, MemoryEventType> TYPE_ALIASES = Map.ofEntries(
        Map.entry("player_action", MemoryEventType.PLAYER_ACTION),
        Map.entry("command", MemoryEventType.COMMAND),
        Map.entry("hazard", MemoryEventType.HAZARD),
        Map.entry("relationship_change", MemoryEventType.RELATIONSHIP_CHANGE),
        Map.entry("observation", MemoryEventType.OBSERVATION),
        Map.entry("poi", MemoryEventType.POINT_OF_INTEREST),
        Map.entry("point_of_interest", MemoryEventType.POINT_OF_INTEREST),
        Map.entry("action_outcome", MemoryEventType.ACTION_OUTCOME),
        Map.entry("evaluation", MemoryEventType.EVALUATION),
        Map.entry("reflection", MemoryEventType.REFLECTION),
        Map.entry("demonstration", MemoryEventType.DEMONSTRATION)
    );
    private static final Map<String, CompanionSession> ACTIVE_SESSIONS = Collections.synchronizedMap(new LinkedHashMap<>());
    private final List<MemoryEvent> events = Collections.synchronizedList(new ArrayList<>());
    private final List<PointOfInterestMemory> pointsOfInterest = Collections.synchronizedList(new ArrayList<>());
    private final Map<MemoryEventType, List<MemoryEvent>> eventTypeIndex = new EnumMap<>(MemoryEventType.class);
    private final Map<String, ActionOutcomeStats> actionOutcomes = new HashMap<>();
    private final Map<String, Long> actionCooldowns = new HashMap<>();
    private final Map<String, StrategyValueStats> strategyValues = new HashMap<>();
    private final Map<BlockPos, Integer> gatherFailureCount = new HashMap<>();
    private final Map<BlockPos, Long> gatherBlacklist = new HashMap<>();
    private final Map<String, BuiltStructureSnapshot> builtStructures = new HashMap<>();
    private final Set<Long> visitedChunks = new LinkedHashSet<>();
    private final List<TimedEvent> timeline = new ArrayList<>();
    private final Map<String, Map<String, Integer>> associations = new HashMap<>();
    private final Set<String> pinnedMemoryIds = new LinkedHashSet<>();
    private final Map<String, Integer> decayedImportanceByMemoryId = new HashMap<>();
    private final Map<String, Float> scoredImportanceByMemoryId = new HashMap<>();
    private final Map<String, Set<String>> tagsByMemoryId = new HashMap<>();
    private final Map<String, Integer> referenceCountsByMemoryId = new HashMap<>();
    private final Map<ChunkPos, List<MemoryEvent>> dangerZoneIndex = new HashMap<>();
    private final Map<Long, List<MemoryEvent>> spatialIndex = new HashMap<>();
    private final TreeMap<Long, List<MemoryEvent>> timeIndex = new TreeMap<>();
    private final List<PatternMemory> successPatterns = new ArrayList<>();
    private final List<PatternMemory> failurePatterns = new ArrayList<>();
    private final ArrayDeque<MemoryEvent> recentMemories = new ArrayDeque<>();
    private final List<MemoryListener> memoryListeners = new ArrayList<>();
    private final MemoryGraphBuilder memoryGraphBuilder = new MemoryGraphBuilder();
    private final MemoryLinkGraph memoryLinkGraph = new MemoryLinkGraph();
    private final SpatialMemoryIndex spatialMemoryIndex = new SpatialMemoryIndex();
    private final TemporalMemoryIndex temporalMemoryIndex = new TemporalMemoryIndex();
    private final SemanticTagIndex semanticTagIndex = new SemanticTagIndex();
    private final MemoryImportanceScorer memoryImportanceScorer = new MemoryImportanceScorer();
    private final MemoryConsolidator memoryConsolidator = new MemoryConsolidator();
    private final SpatialMemoryHeatmap spatialMemoryHeatmap = new SpatialMemoryHeatmap();
    private final MemoryDecayManager memoryDecayManager = new MemoryDecayManager();
    private final MemoryBehaviorPredictor memoryBehaviorPredictor = new MemoryBehaviorPredictor();
    private final PoiNetworkGraph poiNetworkGraph = new PoiNetworkGraph();
    private final ExperienceSummarizer experienceSummarizer = new ExperienceSummarizer();
    private final MemoryCapacityManager memoryCapacityManager = new MemoryCapacityManager();
    private final MemoryPriorityQueue memoryPriorityQueue = new MemoryPriorityQueue();
    private final MemoryTypeClassifier memoryTypeClassifier = new MemoryTypeClassifier();
    private final MemoryConfidenceScorer memoryConfidenceScorer = new MemoryConfidenceScorer();
    private final MemoryConflictResolver memoryConflictResolver = new MemoryConflictResolver();
    private final MemoryBackupManager memoryBackupManager = new MemoryBackupManager();
    private final MemoryStatsGenerator memoryStatsGenerator = new MemoryStatsGenerator();
    private final MemoryAccessTracker memoryAccessTracker = new MemoryAccessTracker();
    private final MemoryRelevanceScorer memoryRelevanceScorer = new MemoryRelevanceScorer();
    private final MemoryCompressor memoryCompressor = new MemoryCompressor();
    private final MemoryTimeClassifier memoryTimeClassifier = new MemoryTimeClassifier();
    private final MemoryAssociationTrigger memoryAssociationTrigger = new MemoryAssociationTrigger();
    private final PlayerFeedbackLearning playerFeedbackLearning = new PlayerFeedbackLearning();
    private final MemorySubsystemIntegrator memorySubIntegrator = new MemorySubsystemIntegrator();
    private final MemoryForgettingCurve forgettingCurve = new MemoryForgettingCurve();
    private final MemoryFlashbackTrigger flashbackTrigger = new MemoryFlashbackTrigger(this);
    private final MemoryEmotionalTag emotionalTag = new MemoryEmotionalTag();
    private final MemoryAssociationNetwork associationNetwork = new MemoryAssociationNetwork();
    private final MemoryCausalChain causalChain = new MemoryCausalChain();
    private final EmotionStateTracker emotionStateTracker = new EmotionStateTracker();
    private final PlayerRelationship playerRelationship = new PlayerRelationship();
    private final MemoryCleanupScheduler cleanupScheduler = new MemoryCleanupScheduler();
    private final ArrayDeque<String> recentGoalStatuses = new ArrayDeque<>();
    private final Map<String, Double> goalProgressById = new LinkedHashMap<>();
    private final List<CachedRoute> cachedRoutes = new ArrayList<>();
    private final Map<String, Integer> frequentRouteCounter = new LinkedHashMap<>();
    private final Map<String, BlockPos> portalPositions = new LinkedHashMap<>();
    private final Map<String, LearnedSkill> learnedSkills = new LinkedHashMap<>();
    private final ArrayDeque<SkillExecutionRecord> skillExecutionHistory = new ArrayDeque<>();
    private final ArrayDeque<CurriculumObjective> curriculumObjectives = new ArrayDeque<>();
    private final Map<String, GeneratedSkillDraft> generatedSkillDrafts = new LinkedHashMap<>();
    private int routeCacheHits;
    private int routeCacheMisses;
    private int routeCacheInvalidations;
    private HabitProfile learnedHabitProfile = HabitProfile.empty();
    private final Map<String, Integer> lastInventoryDelta = new LinkedHashMap<>();
    private String lastSuggestedAction = "";
    private String lastSelectedStrategy = "";
    private String lastPredictedActivity = "";
    private String lastTrackedInventorySummary = "empty";
    private long lastPoiExpireCheckTime = Long.MIN_VALUE;
    private String lastEnvironmentSnapshot = "";
    private boolean suppressAutoPoiRegistration = false;
    private long lastSessionCleanupTick = Long.MIN_VALUE;
    private long lastSpatialIndexRebuildTick = Long.MIN_VALUE;
    private long lastBackupGameTime = Long.MIN_VALUE;
    private NbtCompound latestBackupSnapshot = new NbtCompound();
    private final Map<String, Integer> miningStats = new LinkedHashMap<>();
    private final Map<String, Integer> combatStats = new LinkedHashMap<>();
    private final Map<String, Integer> buildingStats = new LinkedHashMap<>();
    private final TreeMap<Long, DailyStatSnapshot> dailyStats = new TreeMap<>();
    private final ArrayDeque<WeeklyStatSnapshot> weeklyStats = new ArrayDeque<>();
    private long lastAggregatedDay = Long.MIN_VALUE;
    private int recordsSinceLastPrune;
    private static final int PRUNE_RECORD_INTERVAL = 100;
    private long lastConsolidationTick = Long.MIN_VALUE;
    private static final long CONSOLIDATION_TICK_INTERVAL = 200L;
    private boolean derivedStateDirty;
    private boolean indexDirty;

    public enum DangerType {
        LAVA,
        FALL,
        MOB,
        CREEPER,
        WATER,
        FIRE,
        EXPLOSION,
        UNKNOWN
    }

    private record PatternMemory(String actionType, BlockPos position, Map<String, String> context, String reason, long gameTime, boolean success) {
        private PatternMemory {
            actionType = actionType == null ? "" : actionType;
            position = position == null ? null : position.toImmutable();
            context = context == null ? Map.of() : Map.copyOf(context);
            reason = reason == null ? "" : reason;
        }
    }

    public record TeachingEntry(String topic, String content, BlockPos position, long gameTime, int importance) {
        public TeachingEntry {
            topic = topic == null ? "" : topic;
            content = content == null ? "" : content;
            position = position == null ? BlockPos.ORIGIN : position.toImmutable();
            importance = Math.max(1, importance);
        }
    }

    public record CachedRoute(
        BlockPos start,
        BlockPos end,
        List<BlockPos> waypoints,
        long createdTick,
        int useCount,
        String dimensionId,
        String label,
        double difficulty,
        boolean dangerous,
        boolean nightRoute
    ) {
        public CachedRoute {
            start = start == null ? BlockPos.ORIGIN : start.toImmutable();
            end = end == null ? BlockPos.ORIGIN : end.toImmutable();
            waypoints = waypoints == null ? List.of() : waypoints.stream().filter(java.util.Objects::nonNull).map(BlockPos::toImmutable).toList();
            dimensionId = dimensionId == null ? "unknown" : dimensionId;
            label = label == null ? "" : label;
            difficulty = Math.max(0.0D, difficulty);
        }

        public boolean isFavorite() {
            return this.useCount >= FAVORITE_USE_COUNT;
        }

        public int waypointCount() {
            return this.waypoints.size();
        }
    }

    public record LearnedSkill(
        String name,
        String category,
        String descriptionCode,
        String sourceAction,
        double successRate,
        int version,
        long createdTick,
        long lastUsedTick,
        int usageCount,
        int validationSuccessCount,
        int validationFailureCount,
        Set<String> dependencies
    ) {
        public LearnedSkill {
            name = safePatternToken(name);
            category = safePatternToken(category);
            descriptionCode = safePatternToken(descriptionCode);
            sourceAction = safePatternToken(sourceAction);
            successRate = Math.max(0.0D, Math.min(1.0D, successRate));
            version = Math.max(1, version);
            createdTick = Math.max(0L, createdTick);
            lastUsedTick = Math.max(0L, lastUsedTick);
            usageCount = Math.max(0, usageCount);
            validationSuccessCount = Math.max(0, validationSuccessCount);
            validationFailureCount = Math.max(0, validationFailureCount);
            dependencies = dependencies == null ? Set.of() : dependencies.stream()
                .filter(java.util.Objects::nonNull)
                .map(MemorySystem::safePatternToken)
                .filter(token -> !token.isBlank())
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
            dependencies = Set.copyOf(dependencies);
        }

        public LearnedSkill withExecution(boolean success, long gameTime) {
            double target = success ? 1.0D : 0.0D;
            double updatedRate = (this.successRate * (1.0D - SKILL_SUCCESS_ALPHA)) + (target * SKILL_SUCCESS_ALPHA);
            return new LearnedSkill(
                this.name,
                this.category,
                this.descriptionCode,
                this.sourceAction,
                updatedRate,
                this.version,
                this.createdTick,
                Math.max(this.lastUsedTick, Math.max(0L, gameTime)),
                this.usageCount + 1,
                this.validationSuccessCount,
                this.validationFailureCount,
                this.dependencies
            );
        }

        public LearnedSkill withValidation(boolean success) {
            return new LearnedSkill(
                this.name,
                this.category,
                this.descriptionCode,
                this.sourceAction,
                this.successRate,
                this.version,
                this.createdTick,
                this.lastUsedTick,
                this.usageCount,
                this.validationSuccessCount + (success ? 1 : 0),
                this.validationFailureCount + (success ? 0 : 1),
                this.dependencies
            );
        }

        public LearnedSkill withPromotedVersion(long gameTime) {
            return new LearnedSkill(
                this.name,
                this.category,
                this.descriptionCode,
                this.sourceAction,
                Math.max(0.5D, this.successRate),
                this.version + 1,
                this.createdTick == 0L ? Math.max(0L, gameTime) : this.createdTick,
                Math.max(this.lastUsedTick, Math.max(0L, gameTime)),
                this.usageCount,
                this.validationSuccessCount,
                this.validationFailureCount,
                this.dependencies
            );
        }

        public double effectivenessScore() {
            return this.successRate
                + Math.min(0.25D, this.usageCount / 200.0D)
                + Math.min(0.15D, this.validationSuccessCount / 50.0D)
                - Math.min(0.20D, this.validationFailureCount / 50.0D);
        }
    }

    public record SkillExecutionRecord(
        String skillName,
        String category,
        boolean success,
        long gameTime,
        String statusCode,
        BlockPos position
    ) {
        public SkillExecutionRecord {
            skillName = safePatternToken(skillName);
            category = safePatternToken(category);
            gameTime = Math.max(0L, gameTime);
            statusCode = statusCode == null ? "" : statusCode;
            position = position == null ? null : position.toImmutable();
        }
    }

    public record CurriculumObjective(
        String skillName,
        String category,
        double priority,
        double progress,
        long lastReviewTick,
        String statusCode,
        int retryCount
    ) {
        public CurriculumObjective {
            skillName = safePatternToken(skillName);
            category = safePatternToken(category);
            priority = Math.max(0.0D, priority);
            progress = Math.max(0.0D, Math.min(1.0D, progress));
            lastReviewTick = Math.max(0L, lastReviewTick);
            statusCode = statusCode == null ? "" : statusCode;
            retryCount = Math.max(0, retryCount);
        }
    }

    public record GeneratedSkillDraft(
        String skillName,
        String category,
        String generatedCode,
        String validationStatus,
        long createdTick,
        int validationFailureCount,
        int promotedVersion
    ) {
        public GeneratedSkillDraft {
            skillName = safePatternToken(skillName);
            category = safePatternToken(category);
            generatedCode = generatedCode == null ? "" : generatedCode;
            validationStatus = validationStatus == null ? "" : validationStatus;
            createdTick = Math.max(0L, createdTick);
            validationFailureCount = Math.max(0, validationFailureCount);
            promotedVersion = Math.max(0, promotedVersion);
        }

        public boolean isValid() {
            return this.validationStatus.startsWith("memory:codegen:valid");
        }

        public GeneratedSkillDraft withValidationStatus(String status, boolean success) {
            return new GeneratedSkillDraft(
                this.skillName,
                this.category,
                this.generatedCode,
                status,
                this.createdTick,
                this.validationFailureCount + (success ? 0 : 1),
                this.promotedVersion
            );
        }

        public GeneratedSkillDraft withPromotedVersion(int version) {
            return new GeneratedSkillDraft(
                this.skillName,
                this.category,
                this.generatedCode,
                "memory:codegen:promoted:version=" + Math.max(1, version),
                this.createdTick,
                this.validationFailureCount,
                Math.max(1, version)
            );
        }
    }

    public interface MemoryListener {
        void onMemoryAdded(MemoryEvent event);

        void onMemoryRemoved(MemoryEvent event);
    }

    public void record(MemoryEventType type, String summary, int importance, long gameTime, BlockPos position) {
        MemoryEvent event = storeOrMergeEvent(new MemoryEvent(type, summary, importance, gameTime, position));
        updateRecentMemories(event);
        notifyMemoryAdded(event);
        indexEvent(event);
        this.derivedStateDirty = true;
        linkRecentCause(event);
        updateEmotionForEvent(event);

        // Wire new memory subsystems on record
        try {
            // MemoryEmotionalTag: tag emotions for this event
            this.emotionalTag.tagMemory(event);
        } catch (Exception ignored) { /* non-critical */ }
        try {
            // MemoryAssociationNetwork: add to association graph and link with recent memories
            this.associationNetwork.addMemory(event);
            MemoryEvent previousRecent = this.recentMemories.size() > 1
                ? this.recentMemories.stream().skip(Math.max(0, this.recentMemories.size() - 2)).findFirst().orElse(null)
                : null;
            if (previousRecent != null) {
                this.associationNetwork.linkByProximity(previousRecent, event);
                this.associationNetwork.linkByTemporalProximity(previousRecent, event);
            }
        } catch (Exception ignored) { /* non-critical */ }
        try {
            // MemoryCausalChain: update chains on action outcomes
            if (type == MemoryEventType.ACTION_OUTCOME) {
                this.causalChain.startChain(event);
            }
        } catch (Exception ignored) { /* non-critical */ }
        try {
            // MemoryFlashbackTrigger: check for flashbacks when visiting old locations
            if (position != null) {
                this.flashbackTrigger.triggerByLocation(position, gameTime);
            }
        } catch (Exception ignored) { /* non-critical */ }
        if (type == MemoryEventType.OBSERVATION) {
            pruneObservationEvents();
        } else if (type == MemoryEventType.ACTION_OUTCOME) {
            pruneActionOutcomeEvents();
        }
        this.recordsSinceLastPrune++;
        if (this.recordsSinceLastPrune >= PRUNE_RECORD_INTERVAL) {
            this.recordsSinceLastPrune = 0;
            if (gameTime > 0) decayImportance(gameTime);
            pruneObservationEvents();
            pruneActionOutcomeEvents();
            this.prune();
        }
        maybeExpirePois(gameTime);
        if (type == MemoryEventType.POINT_OF_INTEREST && position != null && summary != null && !this.suppressAutoPoiRegistration) {
            autoRegisterPoiFromRecord(summary, gameTime, position);
        }
        this.suppressAutoPoiRegistration = false;
    }

    private void autoRegisterPoiFromRecord(String summary, long gameTime, BlockPos position) {
        String kind = summary;
        String label = summary;
        if (summary.contains(":")) {
            String[] parts = summary.split(":", 2);
            kind = parts.length > 1 ? parts[1] : parts[0];
            label = kind;
        }
        if (findPoiIndex(kind, position).isEmpty()) {
            this.pointsOfInterest.add(new PointOfInterestMemory(kind, label, position.toImmutable(), gameTime, gameTime, 1));
            prunePois();
        }
    }

    public int countEventsByType(MemoryEventType type) {
        if (type == null) {
            return 0;
        }
        return this.eventTypeIndex.getOrDefault(type, List.of()).size();
    }

    public List<MemoryEvent> findEventsByType(MemoryEventType type, int limit) {
        if (type == null || limit <= 0) {
            return List.of();
        }
        List<MemoryEvent> typeList = this.eventTypeIndex.getOrDefault(type, List.of());
        int start = Math.max(0, typeList.size() - limit);
        List<MemoryEvent> result = new ArrayList<>(typeList.subList(start, typeList.size()));
        result.forEach(this::incrementReference);
        return result;
    }

    public List<MemoryEvent> findRecentEvents(MemoryEventType type, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        if (type != null) {
            return findEventsByType(type, limit);
        }
        return this.events.stream()
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(limit)
            .peek(this::incrementReference)
            .toList();
    }

    public List<MemoryEvent> findByType(String memoryType, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        MemoryEventType resolved = resolveMemoryEventType(memoryType);
        if (resolved == null) {
            return List.of();
        }
        return findEventsByType(resolved, limit);
    }

    public List<MemoryEvent> findRecentEvents(String type, int limit) {
        return findByType(type, limit);
    }

    public void recordVisitedPosition(BlockPos pos) {
        if (pos == null) {
            return;
        }
        this.visitedChunks.add(chunkKey(pos));
        while (this.visitedChunks.size() > MAX_VISITED_CHUNKS) {
            Long oldest = this.visitedChunks.iterator().next();
            this.visitedChunks.remove(oldest);
        }
    }

    public void rememberBuiltStructure(String buildingId, BlockPos origin, List<BlockPlacement> blocks, long gameTime) {
        if (buildingId == null || buildingId.isBlank() || origin == null || blocks == null || blocks.isEmpty()) {
            return;
        }
        this.builtStructures.put(
            normalizeBuiltStructureKey(buildingId),
            new BuiltStructureSnapshot(normalizeBuiltStructureKey(buildingId), origin.toImmutable(), List.copyOf(blocks), gameTime)
        );
        trimBuiltStructures();
    }

    public Optional<BuiltStructureSnapshot> recallBuiltStructure(String buildingId) {
        if (buildingId == null || buildingId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(this.builtStructures.get(normalizeBuiltStructureKey(buildingId)));
    }

    public Optional<String> findLatestBuiltStructureId() {
        return this.builtStructures.values().stream()
            .max(Comparator.comparingLong(BuiltStructureSnapshot::recordedAtGameTime))
            .map(BuiltStructureSnapshot::buildingId);
    }

    public boolean hasVisited(BlockPos pos) {
        if (pos == null) {
            return false;
        }
        return this.visitedChunks.contains(chunkKey(pos));
    }

    public void recordTimedEvent(String type, String detail, long tick) {
        if (type == null || type.isBlank() || detail == null || detail.isBlank()) {
            return;
        }
        this.timeline.add(new TimedEvent(type, detail, tick));
        while (this.timeline.size() > MAX_TIMELINE_SIZE) {
            this.timeline.removeFirst();
        }
    }

    public List<String> getTimeline(int limit) {
        return this.timeline.stream()
            .sorted(Comparator.comparingLong(TimedEvent::tick).reversed())
            .limit(Math.max(1, limit))
            .map(event -> event.type() + "@" + event.tick() + ":" + event.detail())
            .toList();
    }

    public void recordAssociation(String itemA, String itemB, BlockPos pos) {
        if (itemA == null || itemA.isBlank() || itemB == null || itemB.isBlank() || itemA.equals(itemB)) {
            return;
        }
        String left = normalizeAssociationKey(itemA);
        String right = normalizeAssociationKey(itemB);
        this.associations.computeIfAbsent(left, ignored -> new HashMap<>()).merge(right, 1, Integer::sum);
        this.associations.computeIfAbsent(right, ignored -> new HashMap<>()).merge(left, 1, Integer::sum);
    }

    public Map<String, Integer> getAssociations(String item) {
        if (item == null || item.isBlank()) {
            return Map.of();
        }
        return this.associations.getOrDefault(normalizeAssociationKey(item), Map.of()).entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .collect(java.util.stream.Collectors.toMap(
                Map.Entry::getKey,
                Map.Entry::getValue,
                (left, right) -> left,
                java.util.LinkedHashMap::new
            ));
    }

    public void recordEnvironmentStatus(String statusCode, long gameTime, BlockPos position) {
        if (statusCode == null || statusCode.isBlank()) {
            return;
        }
        boolean duplicateRecent = findRecentEvents(MemoryEventType.OBSERVATION, 6).stream()
            .anyMatch(event -> event.summary().equals(statusCode) && gameTime - event.gameTime() <= 40L);
        if (!duplicateRecent) {
            record(MemoryEventType.OBSERVATION, statusCode, 1, gameTime, position);
        }
    }

    public void recordEnvironmentSnapshot(String environmentCode, long gameTime, BlockPos position) {
        if (environmentCode == null || environmentCode.isBlank()) {
            return;
        }
        if (!hasEnvironmentChanged(this.lastEnvironmentSnapshot, environmentCode)) {
            this.lastEnvironmentSnapshot = environmentCode;
            return;
        }
        if (!this.lastEnvironmentSnapshot.isBlank()) {
            record(
                MemoryEventType.OBSERVATION,
                buildEnvironmentChangeSummary(this.lastEnvironmentSnapshot, environmentCode),
                2,
                gameTime,
                position
            );
            pruneEnvironmentChangeEvents();
        }
        this.lastEnvironmentSnapshot = environmentCode;
    }

    public void recordMistakeStatus(String statusCode, long gameTime, BlockPos position) {
        if (statusCode == null || statusCode.isBlank()) {
            return;
        }
        record(MemoryEventType.OBSERVATION, statusCode, 2, gameTime, position);
    }

    public boolean hasEnvironmentChanged(String previousEnvCode, String currentEnvCode) {
        if (currentEnvCode == null || currentEnvCode.isBlank()) {
            return false;
        }
        return previousEnvCode == null || previousEnvCode.isBlank() || !previousEnvCode.equals(currentEnvCode);
    }

    public List<MemoryEvent> findRecentEnvironmentChanges(int limit) {
        if (limit <= 0) {
            return List.of();
        }
        return this.events.stream()
            .filter(event -> event.type() == MemoryEventType.OBSERVATION)
            .filter(event -> isEnvironmentChangeSummary(event.summary()))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(limit)
            .toList();
    }

    public List<String> findRecentMistakeStatuses(int limit) {
        if (limit <= 0) {
            return List.of();
        }
        return this.events.stream()
            .filter(event -> event.type() == MemoryEventType.OBSERVATION)
            .filter(event -> event.summary().startsWith(MISTAKE_STATUS_PREFIX))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(limit)
            .map(MemoryEvent::summary)
            .toList();
    }

    public Optional<String> findLatestObservationSummaryWithPrefix(String prefix, long currentGameTime, long maxAgeTicks) {
        if (prefix == null || prefix.isBlank() || maxAgeTicks < 0L) {
            return Optional.empty();
        }
        return this.events.stream()
            .filter(event -> event.type() == MemoryEventType.OBSERVATION)
            .filter(event -> event.summary().startsWith(prefix))
            .filter(event -> currentGameTime - event.gameTime() <= maxAgeTicks)
            .max(Comparator.comparingLong(MemoryEvent::gameTime))
            .map(MemoryEvent::summary);
    }

    public boolean hasRecentObservationSummaryWithPrefix(String prefix, long currentGameTime, long maxAgeTicks) {
        return findLatestObservationSummaryWithPrefix(prefix, currentGameTime, maxAgeTicks).isPresent();
    }

    public Optional<String> findLatestEnvironmentStatus(String prefix, long currentGameTime, long maxAgeTicks) {
        String effectivePrefix = prefix == null || prefix.isBlank() ? ENVIRONMENT_STATUS_PREFIX : prefix;
        return findLatestObservationSummaryWithPrefix(effectivePrefix, currentGameTime, maxAgeTicks)
            .filter(summary -> summary.startsWith(ENVIRONMENT_STATUS_PREFIX) && !isEnvironmentChangeSummary(summary));
    }

    public List<String> findRecentEnvironmentStatuses(long currentGameTime, long maxAgeTicks, int limit) {
        if (limit <= 0 || maxAgeTicks < 0L) {
            return List.of();
        }
        return this.events.stream()
            .filter(event -> event.type() == MemoryEventType.OBSERVATION)
            .filter(event -> event.summary().startsWith(ENVIRONMENT_STATUS_PREFIX))
            .filter(event -> !isEnvironmentChangeSummary(event.summary()))
            .filter(event -> currentGameTime - event.gameTime() <= maxAgeTicks)
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .map(MemoryEvent::summary)
            .distinct()
            .limit(limit)
            .toList();
    }

    public Set<String> snapshotRecentEnvironmentStatusSet(long currentGameTime, long maxAgeTicks, int limit) {
        return new LinkedHashSet<>(findRecentEnvironmentStatuses(currentGameTime, maxAgeTicks, limit));
    }

    public List<MemoryEvent> snapshot() {
        return List.copyOf(this.events);
    }

    public List<PointOfInterestMemory> snapshotPointsOfInterest() {
        return List.copyOf(this.pointsOfInterest);
    }

    public List<PointOfInterestMemory> findPointsOfInterest(String kind) {
        return this.pointsOfInterest.stream()
            .filter(poi -> poi.kind().equals(kind))
            .sorted(Comparator.comparingLong(PointOfInterestMemory::lastSeenGameTime).reversed())
            .toList();
    }

    public void rememberChestCategory(BlockPos chestPos, String category, long gameTime) {
        if (chestPos == null || category == null || category.isBlank()) {
            return;
        }
        String normalized = normalizeAssociationKey(category);
        rememberPointOfInterest("container", CHEST_CATEGORY_PREFIX + normalized, chestPos, gameTime);
        record(MemoryEventType.EVALUATION, CHEST_CATEGORY_PREFIX + normalized + ":pos=" + formatPos(chestPos), 1, gameTime, chestPos);
    }

    public Optional<String> findChestCategory(BlockPos chestPos) {
        if (chestPos == null) {
            return Optional.empty();
        }
        return this.pointsOfInterest.stream()
            .filter(poi -> poi.kind().equals("container"))
            .filter(poi -> poi.position().equals(chestPos))
            .sorted(Comparator.comparingLong(PointOfInterestMemory::lastSeenGameTime).reversed())
            .map(PointOfInterestMemory::label)
            .filter(label -> label.startsWith(CHEST_CATEGORY_PREFIX))
            .map(label -> label.substring(CHEST_CATEGORY_PREFIX.length()))
            .findFirst();
    }

    public List<BlockPos> findKnownChestsByCategory(String category, BlockPos origin, double radius) {
        if (category == null || category.isBlank()) {
            return List.of();
        }
        String normalized = normalizeAssociationKey(category);
        return this.pointsOfInterest.stream()
            .filter(poi -> poi.kind().equals("container"))
            .filter(poi -> poi.label().equals(CHEST_CATEGORY_PREFIX + normalized))
            .filter(poi -> origin == null || horizontalDistance(poi.position(), origin) <= radius)
            .sorted(origin == null
                ? Comparator.comparingLong(PointOfInterestMemory::lastSeenGameTime).reversed()
                : Comparator.comparingDouble((PointOfInterestMemory poi) -> horizontalDistance(poi.position(), origin))
                    .thenComparing(Comparator.comparingLong(PointOfInterestMemory::lastSeenGameTime).reversed()))
            .map(poi -> poi.position().toImmutable())
            .toList();
    }

    public List<BlockPos> findKnownResourcePositions(String resourceLabel, BlockPos origin, double radius) {
        if (resourceLabel == null || resourceLabel.isBlank()) {
            return List.of();
        }
        String normalized = normalizeAssociationKey(resourceLabel);
        return this.pointsOfInterest.stream()
            .filter(poi -> poi.kind().equals("resource"))
            .filter(poi -> normalizeAssociationKey(poi.label()).contains(normalized))
            .filter(poi -> origin == null || horizontalDistance(poi.position(), origin) <= radius)
            .sorted(origin == null
                ? Comparator.comparingLong(PointOfInterestMemory::lastSeenGameTime).reversed()
                : Comparator.comparingDouble((PointOfInterestMemory poi) -> horizontalDistance(poi.position(), origin))
                    .thenComparing(Comparator.comparingLong(PointOfInterestMemory::lastSeenGameTime).reversed()))
            .map(poi -> poi.position().toImmutable())
            .toList();
    }

    public void rememberResourcePoint(String resourceLabel, BlockPos position, long gameTime) {
        if (resourceLabel == null || resourceLabel.isBlank() || position == null) {
            return;
        }
        rememberPointOfInterest("resource", normalizeAssociationKey(resourceLabel), position, gameTime);
        tagPOIResource(position, resourceLabel);
    }

    public void cacheRoute(BlockPos start, BlockPos end, List<BlockPos> waypoints) {
        cacheRoute(start, end, waypoints, "unknown", "", 0.0D, false, false);
    }

    public void cacheRoute(
        BlockPos start,
        BlockPos end,
        List<BlockPos> waypoints,
        String dimensionId,
        String label,
        double difficulty,
        boolean dangerous,
        boolean nightRoute
    ) {
        if (start == null || end == null) {
            return;
        }
        List<BlockPos> normalizedWaypoints = normalizeRouteWaypoints(start, end, waypoints);
        if (normalizedWaypoints.isEmpty()) {
            return;
        }
        String routeKey = routeKey(start, end, dimensionId);
        this.frequentRouteCounter.merge(routeKey, 1, Integer::sum);
        if (this.frequentRouteCounter.get(routeKey) < AUTO_CACHE_THRESHOLD && findExistingRouteIndex(start, end, dimensionId).isEmpty()) {
            return;
        }
        CachedRoute route = new CachedRoute(
            start,
            end,
            normalizedWaypoints,
            latestGameTime(),
            findExistingRouteIndex(start, end, dimensionId)
                .map(index -> this.cachedRoutes.get(index).useCount())
                .orElse(0),
            normalizeDimensionId(dimensionId),
            normalizeRouteLabel(start, end, label),
            difficulty,
            dangerous,
            nightRoute
        );
        findExistingRouteIndex(start, end, dimensionId).ifPresentOrElse(
            index -> this.cachedRoutes.set(index, route),
            () -> this.cachedRoutes.add(route)
        );
        trimRouteCache();
    }

    public Optional<CachedRoute> getCachedRoute(BlockPos start, BlockPos end) {
        return getCachedRoute(start, end, "unknown", false);
    }

    public Optional<CachedRoute> getCachedRoute(BlockPos start, BlockPos end, String dimensionId) {
        return getCachedRoute(start, end, dimensionId, false);
    }

    public Optional<CachedRoute> getCachedRoute(BlockPos start, BlockPos end, String dimensionId, boolean preferNightRoute) {
        if (start == null || end == null) {
            this.routeCacheMisses++;
            return Optional.empty();
        }
        pruneExpiredRoutes(latestGameTime());
        Optional<CachedRoute> match = this.cachedRoutes.stream()
            .filter(route -> normalizeDimensionId(dimensionId).equals(route.dimensionId()))
            .filter(route -> route.start().isWithinDistance(start, ROUTE_MATCH_TOLERANCE))
            .filter(route -> route.end().isWithinDistance(end, ROUTE_MATCH_TOLERANCE))
            .sorted(Comparator
                .comparingInt((CachedRoute route) -> preferNightRoute && route.nightRoute() ? 1 : 0)
                .reversed()
                .thenComparingInt(route -> route.isFavorite() ? 1 : 0)
                .reversed()
                .thenComparingInt(CachedRoute::useCount)
                .reversed()
                .thenComparingLong(CachedRoute::createdTick)
                .reversed())
            .findFirst();
        if (match.isEmpty()) {
            this.routeCacheMisses++;
            return Optional.empty();
        }
        this.routeCacheHits++;
        CachedRoute cached = match.get();
        CachedRoute updated = new CachedRoute(
            cached.start(),
            cached.end(),
            cached.waypoints(),
            latestGameTime(),
            cached.useCount() + 1,
            cached.dimensionId(),
            cached.label(),
            cached.difficulty(),
            cached.dangerous(),
            cached.nightRoute()
        );
        findExistingRouteIndex(cached.start(), cached.end(), cached.dimensionId()).ifPresent(index -> this.cachedRoutes.set(index, updated));
        return Optional.of(updated);
    }

    public void invalidateRoute(BlockPos near) {
        if (near == null) {
            return;
        }
        int before = this.cachedRoutes.size();
        this.cachedRoutes.removeIf(route ->
            route.start().isWithinDistance(near, ROUTE_INVALIDATE_RADIUS)
                || route.end().isWithinDistance(near, ROUTE_INVALIDATE_RADIUS)
                || route.waypoints().stream().anyMatch(waypoint -> waypoint.isWithinDistance(near, ROUTE_INVALIDATE_RADIUS))
        );
        if (this.cachedRoutes.size() != before) {
            this.routeCacheInvalidations += before - this.cachedRoutes.size();
        }
    }

    public void onBlockChanged(BlockPos near) {
        invalidateRoute(near);
    }

    public String getRouteCacheStats() {
        int totalWaypoints = this.cachedRoutes.stream().mapToInt(CachedRoute::waypointCount).sum();
        int requestCount = this.routeCacheHits + this.routeCacheMisses;
        double hitRate = requestCount <= 0 ? 0.0D : (double) this.routeCacheHits / (double) requestCount;
        double avgLength = this.cachedRoutes.isEmpty()
            ? 0.0D
            : this.cachedRoutes.stream().mapToInt(CachedRoute::waypointCount).average().orElse(0.0D);
        return "memory:route_cache:routes=" + this.cachedRoutes.size()
            + ":favorites=" + this.cachedRoutes.stream().filter(CachedRoute::isFavorite).count()
            + ":waypoints=" + totalWaypoints
            + ":hit_rate=" + String.format(java.util.Locale.ROOT, "%.2f", hitRate)
            + ":avg_length=" + String.format(java.util.Locale.ROOT, "%.1f", avgLength)
            + ":invalidations=" + this.routeCacheInvalidations;
    }

    public String getRouteCacheSummary() {
        return getRouteCacheStats();
    }

    public void recordRouteDifficulty(BlockPos start, BlockPos end, String dimensionId, int stuckCount) {
        if (start == null || end == null) {
            return;
        }
        findExistingRouteIndex(start, end, dimensionId).ifPresent(index -> {
            CachedRoute route = this.cachedRoutes.get(index);
            this.cachedRoutes.set(index, new CachedRoute(
                route.start(),
                route.end(),
                route.waypoints(),
                route.createdTick(),
                route.useCount(),
                route.dimensionId(),
                route.label(),
                Math.max(route.difficulty(), stuckCount),
                route.dangerous(),
                route.nightRoute()
            ));
        });
    }

    public void optimizeRoute(BlockPos start, BlockPos end, String dimensionId, List<BlockPos> candidateWaypoints) {
        if (start == null || end == null || candidateWaypoints == null || candidateWaypoints.isEmpty()) {
            return;
        }
        findExistingRouteIndex(start, end, dimensionId).ifPresent(index -> {
            CachedRoute existing = this.cachedRoutes.get(index);
            List<BlockPos> normalizedCandidate = normalizeRouteWaypoints(start, end, candidateWaypoints);
            if (!normalizedCandidate.isEmpty() && normalizedCandidate.size() < existing.waypointCount()) {
                this.cachedRoutes.set(index, new CachedRoute(
                    existing.start(),
                    existing.end(),
                    normalizedCandidate,
                    latestGameTime(),
                    existing.useCount(),
                    existing.dimensionId(),
                    existing.label(),
                    existing.difficulty(),
                    existing.dangerous(),
                    existing.nightRoute()
                ));
            }
        });
    }

    public void rememberPortalPosition(String dimensionId, BlockPos pos) {
        if (dimensionId == null || dimensionId.isBlank() || pos == null) {
            return;
        }
        this.portalPositions.put(normalizeDimensionId(dimensionId), pos.toImmutable());
        rememberPointOfInterest("portal", normalizeDimensionId(dimensionId), pos, latestGameTime());
    }

    public Optional<BlockPos> findPortalPosition(String dimensionId) {
        if (dimensionId == null || dimensionId.isBlank()) {
            return Optional.empty();
        }
        BlockPos pos = this.portalPositions.get(normalizeDimensionId(dimensionId));
        return pos == null ? Optional.empty() : Optional.of(pos.toImmutable());
    }

    public void recordGoalStatus(String goalId, String statusCode, long gameTime, BlockPos position) {
        String normalizedGoalId = safePatternToken(goalId);
        String normalizedStatus = safePatternToken(statusCode);
        if (normalizedStatus.isBlank()) {
            return;
        }
        String summary = "memory:goal_status:id="
            + (normalizedGoalId.isBlank() ? "goal" : normalizedGoalId)
            + ":status="
            + normalizedStatus;
        rememberGoalStatus(summary);
        boolean duplicateRecent = this.events.stream()
            .filter(event -> event.type() == MemoryEventType.EVALUATION)
            .filter(event -> summary.equals(event.summary()))
            .anyMatch(event -> Math.max(0L, gameTime - event.gameTime()) <= 200L);
        if (!duplicateRecent) {
            record(MemoryEventType.EVALUATION, summary, 2, gameTime, position);
        }
    }

    public void recordGoalProgress(String goalId, String target, double progress, long gameTime, BlockPos position) {
        String normalizedGoalId = safePatternToken(goalId);
        if (normalizedGoalId.isBlank()) {
            return;
        }
        double clampedProgress = Math.max(0.0D, Math.min(1.0D, progress));
        Double previous = this.goalProgressById.put(normalizedGoalId, clampedProgress);
        if (previous != null && Math.abs(clampedProgress - previous) < GOAL_PROGRESS_RECORD_THRESHOLD && clampedProgress < 1.0D) {
            return;
        }
        String normalizedTarget = safePatternToken(target);
        String summary = "memory:goal_progress:id="
            + normalizedGoalId
            + ":target="
            + (normalizedTarget.isBlank() ? "goal" : normalizedTarget)
            + ":progress="
            + String.format(java.util.Locale.ROOT, "%.2f", clampedProgress);
        rememberGoalStatus(summary);
        record(MemoryEventType.EVALUATION, summary, clampedProgress >= 1.0D ? 3 : 2, gameTime, position);
    }

    public List<String> recentGoalStatuses(int limit) {
        if (limit <= 0) {
            return List.of();
        }
        return this.recentGoalStatuses.stream()
            .limit(limit)
            .toList();
    }

    public Map<String, Double> snapshotGoalProgress() {
        return Map.copyOf(this.goalProgressById);
    }

    public String summarizeGoalMemory(int limit) {
        return recentGoalStatuses(limit).stream()
            .reduce((left, right) -> left + "|" + right)
            .orElse("");
    }

    public void recordMiningStat(Block block, int count) {
        if (block == null || count <= 0) {
            return;
        }
        String key = net.minecraft.registry.Registries.BLOCK.getId(block).getPath();
        this.miningStats.merge(key, count, Integer::sum);
        long worldDay = latestGameTime() / DAILY_AGGREGATE_INTERVAL;
        DailyStatSnapshot snapshot = this.dailyStats.getOrDefault(worldDay, DailyStatSnapshot.empty(worldDay));
        this.dailyStats.put(worldDay, snapshot.withMining(key, count));
    }

    public void recordCombatStat(EntityType<?> mob, boolean killed, double damageTaken) {
        String key = mob == null ? "unknown" : net.minecraft.registry.Registries.ENTITY_TYPE.getId(mob).getPath();
        if (killed) {
            this.combatStats.merge("kill:" + key, 1, Integer::sum);
        }
        if (damageTaken > 0.0D) {
            this.combatStats.merge("damage:" + key, (int) Math.round(damageTaken), Integer::sum);
        }
        long worldDay = latestGameTime() / DAILY_AGGREGATE_INTERVAL;
        DailyStatSnapshot snapshot = this.dailyStats.getOrDefault(worldDay, DailyStatSnapshot.empty(worldDay));
        if (killed) {
            snapshot = snapshot.withCombat("kill:" + key, 1);
        }
        if (damageTaken > 0.0D) {
            snapshot = snapshot.withCombat("damage:" + key, (int) Math.round(damageTaken));
        }
        this.dailyStats.put(worldDay, snapshot);
    }

    public void recordBuildingStat(Block block, int count) {
        if (block == null || count <= 0) {
            return;
        }
        String key = net.minecraft.registry.Registries.BLOCK.getId(block).getPath();
        this.buildingStats.merge(key, count, Integer::sum);
        long worldDay = latestGameTime() / DAILY_AGGREGATE_INTERVAL;
        DailyStatSnapshot snapshot = this.dailyStats.getOrDefault(worldDay, DailyStatSnapshot.empty(worldDay));
        this.dailyStats.put(worldDay, snapshot.withBuilding(key, count));
    }

    public void aggregateDailyStats(long worldDay) {
        long safeWorldDay = Math.max(0L, worldDay);
        this.lastAggregatedDay = Math.max(this.lastAggregatedDay, safeWorldDay);
        this.dailyStats.putIfAbsent(safeWorldDay, DailyStatSnapshot.empty(safeWorldDay));
        while (this.dailyStats.size() > MAX_DAILY_HISTORY) {
            this.dailyStats.pollFirstEntry();
        }
    }

    public void aggregateWeeklyStats() {
        if (this.dailyStats.isEmpty()) {
            return;
        }
        List<DailyStatSnapshot> recent = this.dailyStats.descendingMap().values().stream().limit(WEEKLY_DAYS).toList();
        if (recent.isEmpty()) {
            return;
        }
        Map<String, Integer> mining = mergeSnapshots(recent, DailyStatSnapshot::mining);
        Map<String, Integer> combat = mergeSnapshots(recent, DailyStatSnapshot::combat);
        Map<String, Integer> building = mergeSnapshots(recent, DailyStatSnapshot::building);
        long endDay = recent.getFirst().day();
        long startDay = recent.getLast().day();
        this.weeklyStats.addFirst(new WeeklyStatSnapshot(startDay, endDay, mining, combat, building));
        while (this.weeklyStats.size() > MAX_WEEKLY_HISTORY) {
            this.weeklyStats.removeLast();
        }
    }

    public int getStat(String category, String key) {
        if (key == null || key.isBlank()) {
            return 0;
        }
        return categoryMap(category).getOrDefault(key, 0);
    }

    public List<Map.Entry<String, Integer>> getTopStats(String category, int limit) {
        return categoryMap(category).entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit <= 0 ? DEFAULT_TOP_LIMIT : limit))
            .toList();
    }

    public Map<String, Integer> getStatsForPeriod(String category, long fromDay, long toDay) {
        Map<String, Integer> merged = new LinkedHashMap<>();
        long safeFrom = Math.min(fromDay, toDay);
        long safeTo = Math.max(fromDay, toDay);
        this.dailyStats.subMap(safeFrom, true, safeTo, true).values().forEach(snapshot ->
            snapshot.category(category).forEach((key, value) -> merged.merge(key, value, Integer::sum))
        );
        return Map.copyOf(merged);
    }

    public StatTrend getStatTrend(String category, String key) {
        if (key == null || key.isBlank()) {
            return StatTrend.STABLE;
        }
        List<Integer> values = this.dailyStats.descendingMap().values().stream()
            .limit(WEEKLY_DAYS)
            .map(snapshot -> snapshot.category(category).getOrDefault(key, 0))
            .toList();
        if (values.size() < 2) {
            return StatTrend.STABLE;
        }
        double latest = values.getFirst();
        double oldest = values.getLast();
        double denominator = Math.max(1.0D, Math.abs(oldest));
        double deltaRatio = (latest - oldest) / denominator;
        if (deltaRatio > TREND_THRESHOLD) {
            return StatTrend.INCREASING;
        }
        if (deltaRatio < -TREND_THRESHOLD) {
            return StatTrend.DECREASING;
        }
        return StatTrend.STABLE;
    }

    public String getMemoryStatsSummary() {
        long currentDay = latestGameTime() / DAILY_AGGREGATE_INTERVAL;
        aggregateDailyStats(currentDay);
        aggregateWeeklyStats();
        String miningTop = getTopStats("mining", 1).stream().findFirst().map(entry -> entry.getKey() + "=" + entry.getValue()).orElse("none");
        String buildingTop = getTopStats("building", 1).stream().findFirst().map(entry -> entry.getKey() + "=" + entry.getValue()).orElse("none");
        String combatTop = getTopStats("combat", 1).stream().findFirst().map(entry -> entry.getKey() + "=" + entry.getValue()).orElse("none");
        return STATUS_PREFIX + "summary:mining=" + miningTop
            + ":combat=" + combatTop
            + ":building=" + buildingTop
            + ":routes=" + this.cachedRoutes.size()
            + ":days=" + this.dailyStats.size();
    }

    public void storeTeaching(TeachingEntry entry) {
        if (entry == null) {
            return;
        }
        String topic = safePatternToken(entry.topic());
        String content = safePatternToken(entry.content());
        if (topic.isBlank() && content.isBlank()) {
            return;
        }
        long gameTime = entry.gameTime() > 0L ? entry.gameTime() : Math.max(1L, latestGameTime());
        record(
            MemoryEventType.DEMONSTRATION,
            TEACHING_SUMMARY_PREFIX + (topic.isBlank() ? "general" : topic) + "=" + (content.isBlank() ? "instruction" : content),
            entry.importance(),
            gameTime,
            entry.position()
        );
    }

    public List<MemoryEvent> findTeachings(String context) {
        String normalizedContext = safePatternToken(context);
        return this.events.stream()
            .filter(this::isTeachingEvent)
            .filter(event -> normalizedContext.isBlank() || safePatternToken(event.summary()).contains(normalizedContext))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .peek(this::trackAccess)
            .toList();
    }

    public void registerLearnedSkill(String name, String category, String descriptionCode, String sourceAction, long gameTime) {
        registerLearnedSkill(name, category, descriptionCode, sourceAction, gameTime, Set.of());
    }

    public void registerLearnedSkill(String name, String category, String descriptionCode, String sourceAction, long gameTime, Set<String> dependencies) {
        String normalizedName = safePatternToken(name);
        if (normalizedName.isBlank()) {
            return;
        }
        String normalizedCategory = safePatternToken(category);
        long safeTime = Math.max(0L, gameTime);
        LearnedSkill existing = this.learnedSkills.get(normalizedName);
        LearnedSkill updated = existing == null
            ? new LearnedSkill(
                normalizedName,
                normalizedCategory.isBlank() ? "general" : normalizedCategory,
                descriptionCode,
                sourceAction,
                0.5D,
                1,
                safeTime,
                safeTime,
                0,
                0,
                0,
                dependencies
            )
            : new LearnedSkill(
                normalizedName,
                normalizedCategory.isBlank() ? existing.category() : normalizedCategory,
                descriptionCode == null || descriptionCode.isBlank() ? existing.descriptionCode() : safePatternToken(descriptionCode),
                sourceAction == null || sourceAction.isBlank() ? existing.sourceAction() : safePatternToken(sourceAction),
                existing.successRate(),
                existing.version(),
                existing.createdTick(),
                Math.max(existing.lastUsedTick(), safeTime),
                existing.usageCount(),
                existing.validationSuccessCount(),
                existing.validationFailureCount(),
                dependencies == null || dependencies.isEmpty() ? existing.dependencies() : dependencies
            );
        this.learnedSkills.put(normalizedName, updated);
        pruneLearnedSkills();
        refreshCurriculumObjectives(normalizedCategory, safeTime);
        record(
            MemoryEventType.EVALUATION,
            "memory:skill:register:name=" + normalizedName + ":category=" + (updated.category().isBlank() ? "general" : updated.category()),
            2,
            safeTime,
            null
        );
    }

    public void recordSkillExecution(String name, String category, boolean success, long gameTime, String statusCode, BlockPos position) {
        String normalizedName = safePatternToken(name);
        if (normalizedName.isBlank()) {
            return;
        }
        registerLearnedSkill(normalizedName, category, "", "", gameTime);
        LearnedSkill existing = this.learnedSkills.get(normalizedName);
        if (existing == null) {
            return;
        }
        LearnedSkill updated = existing.withExecution(success, gameTime);
        this.learnedSkills.put(normalizedName, updated);
        this.skillExecutionHistory.addFirst(new SkillExecutionRecord(normalizedName, updated.category(), success, gameTime, statusCode, position));
        while (this.skillExecutionHistory.size() > MAX_SKILL_EXECUTION_HISTORY) {
            this.skillExecutionHistory.removeLast();
        }
        refreshCurriculumObjectives(updated.category(), gameTime);
        record(
            MemoryEventType.EVALUATION,
            "memory:skill:execution:name=" + normalizedName
                + ":success=" + success
                + ":rate=" + String.format(java.util.Locale.ROOT, "%.2f", updated.successRate())
                + (statusCode == null || statusCode.isBlank() ? "" : ":status=" + safePatternToken(statusCode)),
            success ? 2 : 3,
            Math.max(0L, gameTime),
            position
        );
    }

    public void recordSkillValidation(String name, boolean success, String statusCode, long gameTime, BlockPos position) {
        String normalizedName = safePatternToken(name);
        if (normalizedName.isBlank() || !this.learnedSkills.containsKey(normalizedName)) {
            return;
        }
        LearnedSkill updated = this.learnedSkills.get(normalizedName).withValidation(success);
        this.learnedSkills.put(normalizedName, updated);
        refreshCurriculumObjectives(updated.category(), gameTime);
        record(
            MemoryEventType.EVALUATION,
            "memory:skill:validation:name=" + normalizedName
                + ":success=" + success
                + ":checks=" + updated.validationSuccessCount() + "/" + (updated.validationSuccessCount() + updated.validationFailureCount())
                + (statusCode == null || statusCode.isBlank() ? "" : ":status=" + safePatternToken(statusCode)),
            success ? 2 : 4,
            Math.max(0L, gameTime),
            position
        );
    }

    public void storeGeneratedSkillDraft(String name, String category, String generatedCode, long gameTime) {
        String normalizedName = safePatternToken(name);
        if (normalizedName.isBlank()) {
            return;
        }
        String validation = validateGeneratedSkillDraft(generatedCode);
        GeneratedSkillDraft draft = new GeneratedSkillDraft(
            normalizedName,
            safePatternToken(category),
            generatedCode,
            validation,
            Math.max(0L, gameTime),
            validation.startsWith("memory:codegen:valid") ? 0 : 1,
            this.learnedSkills.getOrDefault(normalizedName, new LearnedSkill(normalizedName, safePatternToken(category), "", "", 0.5D, 1, gameTime, gameTime, 0, 0, 0, Set.of())).version()
        );
        this.generatedSkillDrafts.put(normalizedName, draft);
        while (this.generatedSkillDrafts.size() > MAX_GENERATED_SKILL_DRAFTS) {
            String oldest = this.generatedSkillDrafts.entrySet().stream()
                .min(Comparator.comparingLong(entry -> entry.getValue().createdTick()))
                .map(Map.Entry::getKey)
                .orElse(null);
            if (oldest == null) {
                break;
            }
            this.generatedSkillDrafts.remove(oldest);
        }
        record(
            MemoryEventType.EVALUATION,
            "memory:codegen:draft:name=" + normalizedName + ":status=" + safePatternToken(validation),
            validation.startsWith("memory:codegen:valid") ? 2 : 4,
            Math.max(0L, gameTime),
            null
        );
    }

    public String validateGeneratedSkillDraft(String generatedCode) {
        if (generatedCode == null || generatedCode.isBlank()) {
            return "memory:codegen:invalid:empty";
        }
        if (generatedCode.contains("toShortString(")) {
            return "memory:codegen:invalid:short_string";
        }
        if (generatedCode.contains("Box.from(")) {
            return "memory:codegen:invalid:box_from";
        }
        if (containsFloatLiteralSuffix(generatedCode)) {
            return "memory:codegen:invalid:float_literal";
        }
        if (containsLocalizedText(generatedCode)) {
            return "memory:codegen:invalid:localized_text";
        }
        return "memory:codegen:valid:length=" + generatedCode.length();
    }

    public boolean promoteGeneratedSkillDraft(String name, long gameTime) {
        String normalizedName = safePatternToken(name);
        GeneratedSkillDraft draft = this.generatedSkillDrafts.get(normalizedName);
        if (draft == null || !draft.isValid()) {
            return false;
        }
        registerLearnedSkill(normalizedName, draft.category(), "memory:skill:generated", "generated", gameTime);
        LearnedSkill current = this.learnedSkills.get(normalizedName);
        if (current == null) {
            return false;
        }
        LearnedSkill promoted = current.withPromotedVersion(gameTime);
        this.learnedSkills.put(normalizedName, promoted);
        this.generatedSkillDrafts.put(normalizedName, draft.withPromotedVersion(promoted.version()));
        refreshCurriculumObjectives(promoted.category(), gameTime);
        record(
            MemoryEventType.EVALUATION,
            "memory:codegen:promote:name=" + normalizedName + ":version=" + promoted.version(),
            2,
            Math.max(0L, gameTime),
            null
        );
        return true;
    }

    public String rollbackGeneratedSkillDraft(String name, long gameTime) {
        String normalizedName = safePatternToken(name);
        GeneratedSkillDraft draft = this.generatedSkillDrafts.get(normalizedName);
        if (draft == null) {
            return "memory:codegen:rollback:missing";
        }
        GeneratedSkillDraft failed = draft.withValidationStatus("memory:codegen:rollback", false);
        this.generatedSkillDrafts.put(normalizedName, failed);
        record(
            MemoryEventType.EVALUATION,
            "memory:codegen:rollback:name=" + normalizedName + ":failures=" + failed.validationFailureCount(),
            3,
            Math.max(0L, gameTime),
            null
        );
        return failed.validationFailureCount() >= MAX_GENERATED_SKILL_FAILURES
            ? "memory:codegen:rollback:retire"
            : "memory:codegen:rollback:retry";
    }

    public List<LearnedSkill> searchLearnedSkills(String query, String category, int limit) {
        String normalizedQuery = safePatternToken(query);
        String normalizedCategory = safePatternToken(category);
        int safeLimit = Math.max(1, Math.min(SKILL_SEARCH_LIMIT, limit <= 0 ? SKILL_SEARCH_LIMIT : limit));
        List<String> queryTokens = normalizedQuery.isBlank() ? List.of() : List.of(normalizedQuery.split("_"));
        return this.learnedSkills.values().stream()
            .filter(skill -> normalizedCategory.isBlank() || normalizedCategory.equals(skill.category()))
            .sorted(Comparator
                .comparingDouble((LearnedSkill skill) -> skillQueryScore(skill, queryTokens))
                .reversed()
                .thenComparingDouble(LearnedSkill::effectivenessScore)
                .reversed()
                .thenComparing(LearnedSkill::name))
            .limit(safeLimit)
            .toList();
    }

    public String suggestNextCurriculumObjective(String preferredCategory, long gameTime) {
        refreshCurriculumObjectives(preferredCategory, gameTime);
        CurriculumObjective next = this.curriculumObjectives.peekFirst();
        if (next == null) {
            return "memory:curriculum:focus=bootstrap:queue=0";
        }
        return "memory:curriculum:focus=" + next.skillName()
            + ":category=" + (next.category().isBlank() ? "general" : next.category())
            + ":priority=" + String.format(java.util.Locale.ROOT, "%.2f", next.priority())
            + ":progress=" + String.format(java.util.Locale.ROOT, "%.2f", next.progress())
            + ":queue=" + this.curriculumObjectives.size();
    }

    public String getSkillLibraryReport() {
        LearnedSkill best = this.learnedSkills.values().stream()
            .max(Comparator.comparingDouble(LearnedSkill::effectivenessScore))
            .orElse(null);
        LearnedSkill weakest = this.learnedSkills.values().stream()
            .min(Comparator.comparingDouble(LearnedSkill::effectivenessScore))
            .orElse(null);
        return "memory:skill_library:count=" + this.learnedSkills.size()
            + ":top=" + (best == null ? "none" : best.name())
            + ":weak=" + (weakest == null ? "none" : weakest.name())
            + ":drafts=" + this.generatedSkillDrafts.size()
            + ":history=" + this.skillExecutionHistory.size();
    }

    public String getCurriculumReport(String preferredCategory, long gameTime) {
        refreshCurriculumObjectives(preferredCategory, gameTime);
        CurriculumObjective next = this.curriculumObjectives.peekFirst();
        return "memory:curriculum_report:queue=" + this.curriculumObjectives.size()
            + ":focus=" + (next == null ? "none" : next.skillName())
            + ":category=" + (next == null || next.category().isBlank() ? "general" : next.category())
            + ":preferred=" + (safePatternToken(preferredCategory).isBlank() ? "general" : safePatternToken(preferredCategory));
    }

    public String getGeneratedCodeReport() {
        long validCount = this.generatedSkillDrafts.values().stream().filter(GeneratedSkillDraft::isValid).count();
        long promotedCount = this.generatedSkillDrafts.values().stream().filter(draft -> draft.promotedVersion() > 0).count();
        String latest = this.generatedSkillDrafts.values().stream()
            .max(Comparator.comparingLong(GeneratedSkillDraft::createdTick))
            .map(GeneratedSkillDraft::skillName)
            .orElse("none");
        return "memory:codegen:count=" + this.generatedSkillDrafts.size()
            + ":valid=" + validCount
            + ":promoted=" + promotedCount
            + ":latest=" + latest;
    }

    public Optional<PointOfInterestMemory> findNearestPointOfInterest(String kind, BlockPos origin, double maxDistance) {
        return this.pointsOfInterest.stream()
            .filter(poi -> poi.kind().equals(kind) && poi.position().isWithinDistance(origin, maxDistance))
            .min(Comparator.comparingDouble(poi -> poi.position().getSquaredDistance(origin)));
    }

    public double getDangerLevel(BlockPos pos) {
        if (pos == null) {
            return 0.0D;
        }
        ensureFreshIndices();
        ChunkPos center = new ChunkPos(pos);
        long latestTick = latestGameTime();
        double score = 0.0D;
        double weight = 0.0D;
        for (int chunkX = center.x - DANGER_INDEX_RADIUS; chunkX <= center.x + DANGER_INDEX_RADIUS; chunkX++) {
            for (int chunkZ = center.z - DANGER_INDEX_RADIUS; chunkZ <= center.z + DANGER_INDEX_RADIUS; chunkZ++) {
                ChunkPos candidate = new ChunkPos(chunkX, chunkZ);
                for (MemoryEvent event : this.dangerZoneIndex.getOrDefault(candidate, List.of())) {
                    if (event.position() == null) {
                        continue;
                    }
                    double distanceWeight = 1.0D / (1.0D + Math.sqrt(event.position().getSquaredDistance(pos)));
                    double ageDays = Math.max(0L, latestTick - event.gameTime()) / (double) TICKS_PER_DAY;
                    double decay = Math.max(0.0D, 1.0D - (ageDays * DANGER_DECAY_PER_DAY));
                    double eventWeight = Math.max(0.1D, event.importance() / 5.0D) * distanceWeight * decay;
                    score += eventWeight;
                    weight += Math.max(0.1D, distanceWeight);
                }
            }
        }
        if (weight <= 0.0D) {
            return 0.0D;
        }
        return Math.max(0.0D, Math.min(1.0D, score / Math.max(1.0D, weight)));
    }

    public DangerType classifyDanger(MemoryEvent event) {
        if (event == null || event.summary() == null) {
            return DangerType.UNKNOWN;
        }
        String summary = event.summary().toLowerCase(java.util.Locale.ROOT);
        if (summary.contains("lava") || summary.contains("burn")) {
            return DangerType.LAVA;
        }
        if (summary.contains("creeper") || summary.contains("explode")) {
            return DangerType.CREEPER;
        }
        if (summary.contains("fall") || summary.contains("void")) {
            return DangerType.FALL;
        }
        if (summary.contains("mob") || summary.contains("hostile") || summary.contains("combat")) {
            return DangerType.MOB;
        }
        if (summary.contains("water") || summary.contains("drown") || summary.contains("flood")) {
            return DangerType.WATER;
        }
        if (summary.contains("fire")) {
            return DangerType.FIRE;
        }
        return DangerType.UNKNOWN;
    }

    public void recordSuccess(String actionType, BlockPos position, Map<String, Object> context) {
        PatternMemory pattern = new PatternMemory(actionType, position, normalizePatternContext(context), "", latestGameTime(), true);
        this.successPatterns.add(pattern);
        while (this.successPatterns.size() > MAX_SUCCESS_PATTERNS) {
            this.successPatterns.removeFirst();
        }
        record(
            MemoryEventType.EVALUATION,
            "memory:success_pattern:action=" + safePatternAction(actionType) + ":context=" + summarizePatternContext(pattern.context()),
            2,
            latestGameTime(),
            position
        );
    }

    public void recordFailure(String actionType, BlockPos position, String reason) {
        PatternMemory pattern = new PatternMemory(actionType, position, Map.of(), reason, latestGameTime(), false);
        this.failurePatterns.add(pattern);
        while (this.failurePatterns.size() > MAX_FAILURE_PATTERNS) {
            this.failurePatterns.removeFirst();
        }
        record(
            MemoryEventType.EVALUATION,
            "memory:failure_pattern:action=" + safePatternAction(actionType) + ":reason=" + safePatternToken(reason),
            3,
            latestGameTime(),
            position
        );
    }

    public Optional<MemoryEvent> findSimilarPattern(String actionType, Map<String, Object> context) {
        Map<String, String> normalizedContext = normalizePatternContext(context);
        return this.events.stream()
            .filter(event -> event.summary().startsWith("memory:success_pattern:action=" + safePatternAction(actionType))
                || event.summary().startsWith("memory:failure_pattern:action=" + safePatternAction(actionType)))
            .sorted(Comparator.comparingDouble((MemoryEvent event) -> patternSimilarity(event.summary(), normalizedContext)).reversed()
                .thenComparing(Comparator.comparingLong(MemoryEvent::gameTime).reversed()))
            .filter(event -> patternSimilarity(event.summary(), normalizedContext) >= PATTERN_SIMILARITY_THRESHOLD)
            .findFirst();
    }

    public double getAverageSuccessRate(String prefix) {
        return this.actionOutcomes.entrySet().stream()
            .filter(entry -> entry.getKey().startsWith(prefix))
            .map(Map.Entry::getValue)
            .mapToDouble(ActionOutcomeStats::successRate)
            .average()
            .orElse(0.5D);
    }

    public ActionOutcomeStats getActionOutcome(String actionKey) {
        return this.actionOutcomes.getOrDefault(actionKey, ActionOutcomeStats.empty());
    }

    public StrategyValueStats getStrategyValueStats(String strategyKey) {
        return this.strategyValues.getOrDefault(strategyKey, StrategyValueStats.empty());
    }

    public double getStrategyValue(String strategyKey) {
        return getStrategyValueStats(strategyKey).averageScore();
    }

    public List<String> summarizeRecentTradeObservations(int limit) {
        return this.events.stream()
            .filter(event -> event.summary().startsWith("Checked nearby merchant offers: "))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(Math.max(1, limit))
            .map(MemoryEvent::summary)
            .toList();
    }

    public List<String> summarizeRankedTradeObservations(int limit) {
        return this.events.stream()
            .filter(event -> event.summary().startsWith("Ranked nearby merchant offers: "))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(Math.max(1, limit))
            .map(MemoryEvent::summary)
            .toList();
    }

    public List<String> summarizeRecentExplorationObservations(int limit) {
        return this.events.stream()
            .filter(event -> event.summary().startsWith("Scouted nearby ")
                || event.summary().startsWith("Finished scouting nearby area")
                || event.summary().startsWith("Scouted a nearby sector around "))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(Math.max(1, limit))
            .map(MemoryEvent::summary)
            .toList();
    }

    public List<String> summarizeRecentPlannerTelemetry(int limit) {
        return this.events.stream()
            .filter(event -> event.summary().startsWith("Planner selected: "))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(Math.max(1, limit))
            .map(MemoryEvent::summary)
            .toList();
    }

    public String summarizePlannerTrend(int limit) {
        Map<String, Integer> counts = new HashMap<>();
        summarizeRecentPlannerTelemetry(limit).forEach(summary -> {
            String key = extractPlannerKey(summary);
            if (!key.isBlank()) {
                counts.merge(key, 1, Integer::sum);
            }
        });
        return counts.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .limit(3)
            .map(entry -> entry.getKey() + "x" + entry.getValue())
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    public String summarizePlannerStability(int limit) {
        List<String> keys = summarizeRecentPlannerTelemetry(limit).stream()
            .map(this::extractPlannerKey)
            .filter(key -> !key.isBlank())
            .toList();
        if (keys.isEmpty()) {
            return "";
        }
        String latest = keys.getFirst();
        int streak = 0;
        for (String key : keys) {
            if (!key.equals(latest)) {
                break;
            }
            streak++;
        }
        return "focus=" + latest + ", streak=" + streak + ", switches=" + countPlannerDirectiveSwitches(limit);
    }

    public int countPlannerDirectiveSwitches(int limit) {
        List<String> keys = summarizeRecentPlannerTelemetry(limit).stream()
            .map(this::extractPlannerKey)
            .filter(key -> !key.isBlank())
            .toList();
        if (keys.size() < 2) {
            return 0;
        }
        int switches = 0;
        for (int i = 1; i < keys.size(); i++) {
            if (!keys.get(i - 1).equals(keys.get(i))) {
                switches++;
            }
        }
        return switches;
    }

    public int latestPlannerDirectiveStreak(int limit) {
        List<String> keys = summarizeRecentPlannerTelemetry(limit).stream()
            .map(this::extractPlannerKey)
            .filter(key -> !key.isBlank())
            .toList();
        if (keys.isEmpty()) {
            return 0;
        }
        String latest = keys.getFirst();
        int streak = 0;
        for (String key : keys) {
            if (!key.equals(latest)) {
                break;
            }
            streak++;
        }
        return streak;
    }

    public List<String> summarizeRecentActionFailures(int limit) {
        return this.events.stream()
            .filter(event -> event.type() == MemoryEventType.ACTION_OUTCOME)
            .filter(event -> event.summary().startsWith("Action failed: ")
                || event.summary().contains("failed")
                || event.summary().contains("could not")
                || event.summary().contains("No reliable nearby container")
                || event.summary().contains("No matching gather target"))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(Math.max(1, limit))
            .map(MemoryEvent::summary)
            .toList();
    }

    public List<String> summarizeRecentEvaluations(int limit) {
        return this.events.stream()
            .filter(event -> event.type() == MemoryEventType.EVALUATION)
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(Math.max(1, limit))
            .map(MemoryEvent::summary)
            .toList();
    }

    public List<String> summarizeRecentPlayerFeedback(int limit) {
        return this.events.stream()
            .filter(event -> event.type() == MemoryEventType.PLAYER_ACTION)
            .filter(event -> event.summary().startsWith("Player feedback: "))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(Math.max(1, limit))
            .map(MemoryEvent::summary)
            .toList();
    }

    public List<String> summarizeRecentDialogueFriction(int limit) {
        return this.events.stream()
            .filter(event -> event.type() == MemoryEventType.PLAYER_ACTION)
            .filter(event -> event.summary().startsWith("Dialogue friction: "))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(Math.max(1, limit))
            .map(MemoryEvent::summary)
            .toList();
    }

    public int countRecentActionFailuresContaining(String needle, int limit) {
        if (needle == null || needle.isBlank()) {
            return 0;
        }
        String normalized = needle.toLowerCase();
        return (int) summarizeRecentActionFailures(limit).stream()
            .filter(summary -> summary.toLowerCase().contains(normalized))
            .count();
    }

    public String summarizeExplorationTargetTrend(int limit) {
        Map<String, TrendCounter> counters = new HashMap<>();
        this.actionOutcomes.forEach((key, stats) -> {
            if (key.startsWith("explore_target_") && (key.endsWith("_found") || key.endsWith("_empty"))) {
                String target = key.substring("explore_target_".length(), key.lastIndexOf('_'));
                TrendCounter counter = counters.computeIfAbsent(target, ignored -> new TrendCounter());
                if (key.endsWith("_found")) {
                    counter.successes += stats.successCount();
                    counter.failures += stats.failureCount();
                } else {
                    counter.failures += stats.failureCount();
                    counter.successes += stats.successCount();
                }
            }
        });
        return summarizeCounters(counters, limit);
    }

    public String summarizeGatherResourceTrend(int limit) {
        Map<String, TrendCounter> counters = new HashMap<>();
        this.actionOutcomes.forEach((key, stats) -> {
            if (key.startsWith("gather_") && !key.equals("gather_resource")) {
                String target = key.substring("gather_".length());
                TrendCounter counter = counters.computeIfAbsent(target, ignored -> new TrendCounter());
                counter.successes += stats.successCount();
                counter.failures += stats.failureCount();
            }
        });
        return summarizeCounters(counters, limit);
    }

    public String summarizeFarmingTargetTrend(int limit) {
        Map<String, TrendCounter> counters = new HashMap<>();
        this.actionOutcomes.forEach((key, stats) -> {
            if (key.startsWith("farm_harvest_")) {
                String target = key.substring("farm_harvest_".length());
                TrendCounter counter = counters.computeIfAbsent(target, ignored -> new TrendCounter());
                counter.successes += stats.successCount();
                counter.failures += stats.failureCount();
            } else if (key.startsWith("farm_plant_")) {
                String target = key.substring("farm_plant_".length());
                TrendCounter counter = counters.computeIfAbsent(target, ignored -> new TrendCounter());
                counter.successes += stats.successCount();
                counter.failures += stats.failureCount();
            }
        });
        return summarizeCounters(counters, limit);
    }

    public String summarizeEpisodeOutcomeTrend(int limit) {
        return this.actionOutcomes.entrySet().stream()
            .filter(entry -> entry.getKey().startsWith("episode_"))
            .sorted(Comparator
                .comparingInt((Map.Entry<String, ActionOutcomeStats> entry) ->
                    entry.getValue().successCount() + entry.getValue().failureCount())
                .reversed()
                .thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> entry.getKey().replace("episode_", "") + "="
                + entry.getValue().successCount() + "S/"
                + entry.getValue().failureCount() + "F")
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    public String summarizePlayerFeedbackTrend(int limit) {
        return this.actionOutcomes.entrySet().stream()
            .filter(entry -> entry.getKey().startsWith("player_feedback_"))
            .sorted(Comparator
                .comparingInt((Map.Entry<String, ActionOutcomeStats> entry) ->
                    entry.getValue().successCount() + entry.getValue().failureCount())
                .reversed()
                .thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> entry.getKey().replace("player_feedback_", "") + "="
                + entry.getValue().successCount() + "ok/"
                + entry.getValue().failureCount() + "stop")
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    public String summarizeDialogueFrictionTrend(int limit) {
        Map<String, Integer> counts = new HashMap<>();
        summarizeRecentDialogueFriction(limit * 2).forEach(summary -> {
            String key = summary.contains("clarification required") ? "clarification" : summary.contains("unsupported request") ? "unsupported" : "other";
            counts.merge(key, 1, Integer::sum);
        });
        return counts.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> entry.getKey() + "x" + entry.getValue())
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    public String summarizeStrategyValueTrend(int limit) {
        return this.strategyValues.entrySet().stream()
            .sorted(Comparator
                .comparingInt((Map.Entry<String, StrategyValueStats> entry) -> entry.getValue().sampleCount())
                .reversed()
                .thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> entry.getKey() + "=" + String.format(java.util.Locale.ROOT, "%.2f", entry.getValue().averageScore()))
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    public String summarizeTopStrategyValuesContaining(int limit, boolean positive, String requiredSubstring, String... prefixes) {
        String normalizedRequired = requiredSubstring == null ? "" : requiredSubstring;
        return this.strategyValues.entrySet().stream()
            .filter(entry -> matchesAnyPrefix(entry.getKey(), prefixes))
            .filter(entry -> normalizedRequired.isBlank() || entry.getKey().contains(normalizedRequired))
            .filter(entry -> positive ? entry.getValue().averageScore() > 0.0D : entry.getValue().averageScore() < 0.0D)
            .sorted(Comparator
                .comparingDouble((Map.Entry<String, StrategyValueStats> entry) ->
                    positive ? -entry.getValue().averageScore() : entry.getValue().averageScore())
                .thenComparing((Map.Entry<String, StrategyValueStats> entry) -> entry.getValue().sampleCount(), Comparator.reverseOrder())
                .thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> entry.getKey() + "=" + String.format(java.util.Locale.ROOT, "%.2f", entry.getValue().averageScore()))
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    public Map<String, StrategyValueStats> snapshotStrategyValues() {
        return Map.copyOf(this.strategyValues);
    }

    public String summarizeTopStrategyValues(int limit, boolean positive, String... prefixes) {
        return this.strategyValues.entrySet().stream()
            .filter(entry -> matchesAnyPrefix(entry.getKey(), prefixes))
            .filter(entry -> positive ? entry.getValue().averageScore() > 0.0D : entry.getValue().averageScore() < 0.0D)
            .sorted(Comparator
                .comparingDouble((Map.Entry<String, StrategyValueStats> entry) ->
                    positive ? -entry.getValue().averageScore() : entry.getValue().averageScore())
                .thenComparing((Map.Entry<String, StrategyValueStats> entry) -> entry.getValue().sampleCount(), Comparator.reverseOrder())
                .thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> entry.getKey() + "=" + String.format(java.util.Locale.ROOT, "%.2f", entry.getValue().averageScore()))
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    public double getExplorationTargetConfidence(String target) {
        if (target == null || target.isBlank()) {
            return getActionOutcome("explore_area").successRate();
        }
        ActionOutcomeStats found = getActionOutcome("explore_target_" + target + "_found");
        ActionOutcomeStats empty = getActionOutcome("explore_target_" + target + "_empty");
        int hits = found.successCount();
        int misses = empty.failureCount();
        if (hits == 0 && misses == 0) {
            return 0.5D;
        }
        return Math.max(0.0D, Math.min(1.0D, 0.5D + hits * 0.15D - misses * 0.10D));
    }

    public int getExplorationTargetMissCount(String target) {
        if (target == null || target.isBlank()) {
            return getActionOutcome("explore_empty_sector").failureCount();
        }
        return getActionOutcome("explore_target_" + target + "_empty").failureCount();
    }

    public List<String> summarizeHostileOutcomeBiases(int limit) {
        return this.actionOutcomes.entrySet().stream()
            .filter(entry -> entry.getKey().startsWith("combat_") && !entry.getKey().equals("combat_support"))
            .sorted(Comparator
                .comparingInt((Map.Entry<String, ActionOutcomeStats> entry) ->
                    entry.getValue().successCount() + entry.getValue().failureCount())
                .reversed()
                .thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> entry.getKey().replace("combat_", "") + "="
                + entry.getValue().successCount() + "W/"
                + entry.getValue().failureCount() + "L")
            .toList();
    }

    public void setActionCooldown(String actionKey, long untilGameTime) {
        if (actionKey == null || actionKey.isBlank()) {
            return;
        }
        this.actionCooldowns.put(actionKey, untilGameTime);
    }

    public boolean isActionOnCooldown(String actionKey, long gameTime) {
        return getActionCooldownRemaining(actionKey, gameTime) > 0L;
    }

    public long getActionCooldownRemaining(String actionKey, long gameTime) {
        Long until = this.actionCooldowns.get(actionKey);
        if (until == null) {
            return 0L;
        }
        return Math.max(0L, until - gameTime);
    }

    public void rememberPointOfInterest(String kind, String label, BlockPos position, long gameTime) {
        Optional<Integer> existingIndex = findPoiIndex(kind, position);
        if (existingIndex.isPresent()) {
            int index = existingIndex.get();
            this.pointsOfInterest.set(index, this.pointsOfInterest.get(index).refresh(gameTime, label));
            this.poiNetworkGraph.addPoi(poiNodeId(kind, position), position, normalizePoiType(kind));
            return;
        }

        this.pointsOfInterest.add(new PointOfInterestMemory(kind, label, position.toImmutable(), gameTime, gameTime, 1));
        this.poiNetworkGraph.addPoi(poiNodeId(kind, position), position, normalizePoiType(kind));
        this.suppressAutoPoiRegistration = true;
        this.record(MemoryEventType.POINT_OF_INTEREST, "Discovered " + kind + ": " + label, 3, gameTime, position);
        prunePois();
    }

    public void recordActionOutcome(String actionKey, boolean success, long gameTime, BlockPos position, String summary) {
        this.actionOutcomes.put(actionKey, getActionOutcome(actionKey).withOutcome(success, gameTime));
        this.record(
            MemoryEventType.ACTION_OUTCOME,
            summary == null || summary.isBlank() ? (success ? "Action succeeded: " : "Action failed: ") + actionKey : summary,
            success ? 3 : 4,
            gameTime,
            position
        );
        if (success) {
            recordSuccess(actionKey, position, Map.of("summary", summary == null ? "" : summary));
        } else {
            recordFailure(actionKey, position, summary == null ? actionKey : summary);
        }
    }

    public int consolidateMemories() {
        ensureDerivedStateRebuilt();
        List<MemoryEvent> consolidated = this.memoryConsolidator.consolidate(snapshot());
        int removed = Math.max(0, this.events.size() - consolidated.size());
        if (removed > 0) {
            replaceEvents(consolidated);
        }
        return removed;
    }

    public void recordStrategyValue(String strategyKey, double delta, long gameTime, BlockPos position, String summary) {
        if (strategyKey == null || strategyKey.isBlank()) {
            return;
        }
        this.strategyValues.put(strategyKey, getStrategyValueStats(strategyKey).withDelta(delta, gameTime));
        this.record(
            MemoryEventType.EVALUATION,
            summary == null || summary.isBlank()
                ? "Strategy value updated: key=" + strategyKey + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
                : summary,
            delta >= 0.0D ? 2 : 4,
            gameTime,
            position
        );
    }

    public void writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        for (MemoryEvent event : this.events) {
            list.add(event.toNbt());
        }
        nbt.put(MEMORIES_KEY, list);

        NbtList poiList = new NbtList();
        for (PointOfInterestMemory poi : this.pointsOfInterest) {
            poiList.add(poi.toNbt());
        }
        nbt.put(POINTS_OF_INTEREST_KEY, poiList);

        NbtList outcomeList = new NbtList();
        for (Map.Entry<String, ActionOutcomeStats> entry : this.actionOutcomes.entrySet()) {
            NbtCompound outcome = entry.getValue().toNbt();
            outcome.putString(ACTION_KEY_KEY, entry.getKey());
            outcomeList.add(outcome);
        }
        nbt.put(ACTION_OUTCOMES_KEY, outcomeList);

        NbtList cooldownList = new NbtList();
        for (Map.Entry<String, Long> entry : this.actionCooldowns.entrySet()) {
            NbtCompound cooldown = new NbtCompound();
            cooldown.putString(ACTION_KEY_KEY, entry.getKey());
            cooldown.putLong(COOLDOWN_UNTIL_KEY, entry.getValue());
            cooldownList.add(cooldown);
        }
        nbt.put(ACTION_COOLDOWNS_KEY, cooldownList);

        NbtList strategyValueList = new NbtList();
        for (Map.Entry<String, StrategyValueStats> entry : this.strategyValues.entrySet()) {
            NbtCompound strategyValue = entry.getValue().toNbt();
            strategyValue.putString(ACTION_KEY_KEY, entry.getKey());
            strategyValueList.add(strategyValue);
        }
        nbt.put(STRATEGY_VALUES_KEY, strategyValueList);

        NbtList goalStatusList = new NbtList();
        for (String status : this.recentGoalStatuses) {
            goalStatusList.add(net.minecraft.nbt.NbtString.of(status));
        }
        nbt.put(GOAL_STATUS_HISTORY_KEY, goalStatusList);

        NbtCompound goalProgressNbt = new NbtCompound();
        this.goalProgressById.forEach(goalProgressNbt::putDouble);
        nbt.put(GOAL_PROGRESS_CACHE_KEY, goalProgressNbt);
        NbtList skillList = new NbtList();
        for (LearnedSkill skill : this.learnedSkills.values()) {
            NbtCompound skillNbt = new NbtCompound();
            skillNbt.putString("Name", skill.name());
            skillNbt.putString("Category", skill.category());
            skillNbt.putString("DescriptionCode", skill.descriptionCode());
            skillNbt.putString("SourceAction", skill.sourceAction());
            skillNbt.putDouble("SuccessRate", skill.successRate());
            skillNbt.putInt("Version", skill.version());
            skillNbt.putLong("CreatedTick", skill.createdTick());
            skillNbt.putLong("LastUsedTick", skill.lastUsedTick());
            skillNbt.putInt("UsageCount", skill.usageCount());
            skillNbt.putInt("ValidationSuccessCount", skill.validationSuccessCount());
            skillNbt.putInt("ValidationFailureCount", skill.validationFailureCount());
            NbtList dependencyList = new NbtList();
            for (String dependency : skill.dependencies()) {
                dependencyList.add(net.minecraft.nbt.NbtString.of(dependency));
            }
            skillNbt.put("Dependencies", dependencyList);
            skillList.add(skillNbt);
        }
        nbt.put(SKILL_LIBRARY_KEY, skillList);
        NbtList executionList = new NbtList();
        for (SkillExecutionRecord execution : this.skillExecutionHistory) {
            NbtCompound executionNbt = new NbtCompound();
            executionNbt.putString("SkillName", execution.skillName());
            executionNbt.putString("Category", execution.category());
            executionNbt.putBoolean("Success", execution.success());
            executionNbt.putLong("GameTime", execution.gameTime());
            executionNbt.putString("StatusCode", execution.statusCode());
            if (execution.position() != null) {
                executionNbt.putLong("Pos", execution.position().asLong());
            }
            executionList.add(executionNbt);
        }
        nbt.put(SKILL_EXECUTION_HISTORY_KEY, executionList);
        NbtList objectiveList = new NbtList();
        for (CurriculumObjective objective : this.curriculumObjectives) {
            NbtCompound objectiveNbt = new NbtCompound();
            objectiveNbt.putString("SkillName", objective.skillName());
            objectiveNbt.putString("Category", objective.category());
            objectiveNbt.putDouble("Priority", objective.priority());
            objectiveNbt.putDouble("Progress", objective.progress());
            objectiveNbt.putLong("LastReviewTick", objective.lastReviewTick());
            objectiveNbt.putString("StatusCode", objective.statusCode());
            objectiveNbt.putInt("RetryCount", objective.retryCount());
            objectiveList.add(objectiveNbt);
        }
        nbt.put(CURRICULUM_OBJECTIVES_KEY, objectiveList);
        NbtList draftList = new NbtList();
        for (GeneratedSkillDraft draft : this.generatedSkillDrafts.values()) {
            NbtCompound draftNbt = new NbtCompound();
            draftNbt.putString("SkillName", draft.skillName());
            draftNbt.putString("Category", draft.category());
            draftNbt.putString("GeneratedCode", draft.generatedCode());
            draftNbt.putString("ValidationStatus", draft.validationStatus());
            draftNbt.putLong("CreatedTick", draft.createdTick());
            draftNbt.putInt("ValidationFailureCount", draft.validationFailureCount());
            draftNbt.putInt("PromotedVersion", draft.promotedVersion());
            draftList.add(draftNbt);
        }
        nbt.put(GENERATED_SKILL_DRAFTS_KEY, draftList);
        NbtList routeList = new NbtList();
        for (CachedRoute route : this.cachedRoutes) {
            NbtCompound routeNbt = new NbtCompound();
            routeNbt.putLong("Start", route.start().asLong());
            routeNbt.putLong("End", route.end().asLong());
            routeNbt.putLong("CreatedTick", route.createdTick());
            routeNbt.putInt("UseCount", route.useCount());
            routeNbt.putString("Dimension", route.dimensionId());
            routeNbt.putString("Label", route.label());
            routeNbt.putDouble("Difficulty", route.difficulty());
            routeNbt.putBoolean("Dangerous", route.dangerous());
            routeNbt.putBoolean("NightRoute", route.nightRoute());
            NbtList waypointList = new NbtList();
            for (BlockPos waypoint : route.waypoints()) {
                NbtCompound waypointNbt = new NbtCompound();
                waypointNbt.putLong("Pos", waypoint.asLong());
                waypointList.add(waypointNbt);
            }
            routeNbt.put("Waypoints", waypointList);
            routeList.add(routeNbt);
        }
        nbt.put(ROUTE_CACHE_KEY, routeList);
        nbt.putInt(ROUTE_CACHE_HITS_KEY, this.routeCacheHits);
        nbt.putInt(ROUTE_CACHE_MISSES_KEY, this.routeCacheMisses);
        nbt.putInt(ROUTE_CACHE_INVALIDATIONS_KEY, this.routeCacheInvalidations);
        NbtCompound portalNbt = new NbtCompound();
        this.portalPositions.forEach((dimension, pos) -> portalNbt.putLong(dimension, pos.asLong()));
        nbt.put(PORTAL_POSITIONS_KEY, portalNbt);
        writeStatsNbt(nbt);
    }

    public void writeFullMemoryNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        writeNbt(nbt);
        nbt.putInt(MEMORY_NBT_VERSION_KEY, MEMORY_NBT_VERSION);
        nbt.put(FULL_HABIT_PROFILE_KEY, this.learnedHabitProfile.toNbt());
        nbt.put(FULL_PLAYER_FEEDBACK_KEY, this.playerFeedbackLearning.toNbt());
        nbt.put(EMOTION_STATE_KEY, this.emotionStateTracker.toNbt());
        nbt.put(PLAYER_RELATIONSHIP_KEY, this.playerRelationship.toNbt());
        nbt.putString(LAST_SUGGESTED_ACTION_KEY, this.lastSuggestedAction);
        nbt.putString(LAST_SELECTED_STRATEGY_KEY, this.lastSelectedStrategy);
        nbt.putString(LAST_PREDICTED_ACTIVITY_KEY, this.lastPredictedActivity);
        nbt.putString(LAST_TRACKED_INVENTORY_SUMMARY_KEY, this.lastTrackedInventorySummary);
        NbtCompound inventoryDeltaNbt = new NbtCompound();
        this.lastInventoryDelta.forEach(inventoryDeltaNbt::putInt);
        nbt.put(LAST_INVENTORY_DELTA_KEY, inventoryDeltaNbt);
    }

    public void readFullMemoryNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        readNbt(nbt);
        this.learnedHabitProfile = nbt.contains(FULL_HABIT_PROFILE_KEY)
            ? HabitProfile.fromNbt(nbt.getCompound(FULL_HABIT_PROFILE_KEY))
            : HabitProfile.empty();
        this.playerFeedbackLearning.readNbt(nbt.getCompound(FULL_PLAYER_FEEDBACK_KEY));
        if (nbt.contains(EMOTION_STATE_KEY)) {
            this.emotionStateTracker.readNbt(nbt.getCompound(EMOTION_STATE_KEY));
        }
        if (nbt.contains(PLAYER_RELATIONSHIP_KEY)) {
            this.playerRelationship.readNbt(nbt.getCompound(PLAYER_RELATIONSHIP_KEY));
        }
        this.lastSuggestedAction = nbt.getString(LAST_SUGGESTED_ACTION_KEY);
        this.lastSelectedStrategy = nbt.getString(LAST_SELECTED_STRATEGY_KEY);
        this.lastPredictedActivity = nbt.getString(LAST_PREDICTED_ACTIVITY_KEY);
        this.lastTrackedInventorySummary = nbt.contains(LAST_TRACKED_INVENTORY_SUMMARY_KEY)
            ? nbt.getString(LAST_TRACKED_INVENTORY_SUMMARY_KEY)
            : "empty";
        this.lastInventoryDelta.clear();
        NbtCompound inventoryDeltaNbt = nbt.getCompound(LAST_INVENTORY_DELTA_KEY);
        for (String key : inventoryDeltaNbt.getKeys()) {
            this.lastInventoryDelta.put(key, inventoryDeltaNbt.getInt(key));
        }
    }

    public void readNbt(NbtCompound nbt) {
        this.events.clear();
        this.pointsOfInterest.clear();
        this.eventTypeIndex.clear();
        this.actionOutcomes.clear();
        this.actionCooldowns.clear();
        this.strategyValues.clear();
        this.gatherFailureCount.clear();
        this.gatherBlacklist.clear();
        this.visitedChunks.clear();
        this.timeline.clear();
        this.recentMemories.clear();
        this.associations.clear();
        this.pinnedMemoryIds.clear();
        this.decayedImportanceByMemoryId.clear();
        this.scoredImportanceByMemoryId.clear();
        this.tagsByMemoryId.clear();
        this.referenceCountsByMemoryId.clear();
        this.memoryPriorityQueue.clear();
        this.memoryAccessTracker.clear();
        this.memoryLinkGraph.clear();
        this.spatialMemoryIndex.clear();
        this.temporalMemoryIndex.clear();
        this.semanticTagIndex.clear();
        this.spatialMemoryHeatmap.clear();
        this.poiNetworkGraph.clear();
        this.emotionStateTracker.clear();
        this.playerRelationship.clear();
        this.recentGoalStatuses.clear();
        this.goalProgressById.clear();
        this.cachedRoutes.clear();
        this.frequentRouteCounter.clear();
        this.portalPositions.clear();
        this.learnedSkills.clear();
        this.skillExecutionHistory.clear();
        this.curriculumObjectives.clear();
        this.generatedSkillDrafts.clear();
        this.routeCacheHits = 0;
        this.routeCacheMisses = 0;
        this.routeCacheInvalidations = 0;
        this.miningStats.clear();
        this.combatStats.clear();
        this.buildingStats.clear();
        this.dailyStats.clear();
        this.weeklyStats.clear();
        this.learnedHabitProfile = HabitProfile.empty();
        this.lastInventoryDelta.clear();
        this.lastSuggestedAction = "";
        this.lastSelectedStrategy = "";
        this.lastPredictedActivity = "";
        this.lastTrackedInventorySummary = "empty";
        this.lastBackupGameTime = Long.MIN_VALUE;
        this.latestBackupSnapshot = new NbtCompound();
        this.playerFeedbackLearning.readNbt(new NbtCompound());
        NbtList list = nbt.getList(MEMORIES_KEY, NbtElement.COMPOUND_TYPE);
        for (NbtElement element : list) {
            MemoryEvent event = MemoryEvent.fromNbt((NbtCompound) element);
            this.events.add(event);
        }
        NbtList poiList = nbt.getList(POINTS_OF_INTEREST_KEY, NbtElement.COMPOUND_TYPE);
        for (NbtElement element : poiList) {
            this.pointsOfInterest.add(PointOfInterestMemory.fromNbt((NbtCompound) element));
        }
        NbtList outcomeList = nbt.getList(ACTION_OUTCOMES_KEY, NbtElement.COMPOUND_TYPE);
        for (NbtElement element : outcomeList) {
            NbtCompound compound = (NbtCompound) element;
            this.actionOutcomes.put(compound.getString(ACTION_KEY_KEY), ActionOutcomeStats.fromNbt(compound));
        }
        NbtList cooldownList = nbt.getList(ACTION_COOLDOWNS_KEY, NbtElement.COMPOUND_TYPE);
        for (NbtElement element : cooldownList) {
            NbtCompound compound = (NbtCompound) element;
            this.actionCooldowns.put(compound.getString(ACTION_KEY_KEY), compound.getLong(COOLDOWN_UNTIL_KEY));
        }
        NbtList strategyValueList = nbt.getList(STRATEGY_VALUES_KEY, NbtElement.COMPOUND_TYPE);
        for (NbtElement element : strategyValueList) {
            NbtCompound compound = (NbtCompound) element;
            this.strategyValues.put(compound.getString(ACTION_KEY_KEY), StrategyValueStats.fromNbt(compound));
        }
        for (NbtElement element : nbt.getList(GOAL_STATUS_HISTORY_KEY, NbtElement.STRING_TYPE)) {
            rememberGoalStatus(element.asString());
        }
        NbtCompound goalProgressNbt = nbt.getCompound(GOAL_PROGRESS_CACHE_KEY);
        for (String key : goalProgressNbt.getKeys()) {
            this.goalProgressById.put(key, goalProgressNbt.getDouble(key));
        }
        for (NbtElement element : nbt.getList(SKILL_LIBRARY_KEY, NbtElement.COMPOUND_TYPE)) {
            NbtCompound skillNbt = (NbtCompound) element;
            LinkedHashSet<String> dependencies = new LinkedHashSet<>();
            for (NbtElement dependencyElement : skillNbt.getList("Dependencies", NbtElement.STRING_TYPE)) {
                dependencies.add(safePatternToken(dependencyElement.asString()));
            }
            LearnedSkill skill = new LearnedSkill(
                skillNbt.getString("Name"),
                skillNbt.getString("Category"),
                skillNbt.getString("DescriptionCode"),
                skillNbt.getString("SourceAction"),
                skillNbt.getDouble("SuccessRate"),
                skillNbt.contains("Version") ? skillNbt.getInt("Version") : 1,
                skillNbt.getLong("CreatedTick"),
                skillNbt.getLong("LastUsedTick"),
                skillNbt.getInt("UsageCount"),
                skillNbt.getInt("ValidationSuccessCount"),
                skillNbt.getInt("ValidationFailureCount"),
                dependencies
            );
            this.learnedSkills.put(skill.name(), skill);
        }
        for (NbtElement element : nbt.getList(SKILL_EXECUTION_HISTORY_KEY, NbtElement.COMPOUND_TYPE)) {
            NbtCompound executionNbt = (NbtCompound) element;
            this.skillExecutionHistory.addLast(new SkillExecutionRecord(
                executionNbt.getString("SkillName"),
                executionNbt.getString("Category"),
                executionNbt.getBoolean("Success"),
                executionNbt.getLong("GameTime"),
                executionNbt.getString("StatusCode"),
                executionNbt.contains("Pos") ? BlockPos.fromLong(executionNbt.getLong("Pos")) : null
            ));
        }
        for (NbtElement element : nbt.getList(CURRICULUM_OBJECTIVES_KEY, NbtElement.COMPOUND_TYPE)) {
            NbtCompound objectiveNbt = (NbtCompound) element;
            this.curriculumObjectives.addLast(new CurriculumObjective(
                objectiveNbt.getString("SkillName"),
                objectiveNbt.getString("Category"),
                objectiveNbt.getDouble("Priority"),
                objectiveNbt.getDouble("Progress"),
                objectiveNbt.getLong("LastReviewTick"),
                objectiveNbt.getString("StatusCode"),
                objectiveNbt.getInt("RetryCount")
            ));
        }
        for (NbtElement element : nbt.getList(GENERATED_SKILL_DRAFTS_KEY, NbtElement.COMPOUND_TYPE)) {
            NbtCompound draftNbt = (NbtCompound) element;
            GeneratedSkillDraft draft = new GeneratedSkillDraft(
                draftNbt.getString("SkillName"),
                draftNbt.getString("Category"),
                draftNbt.getString("GeneratedCode"),
                draftNbt.getString("ValidationStatus"),
                draftNbt.getLong("CreatedTick"),
                draftNbt.getInt("ValidationFailureCount"),
                draftNbt.getInt("PromotedVersion")
            );
            this.generatedSkillDrafts.put(draft.skillName(), draft);
        }
        for (NbtElement element : nbt.getList(ROUTE_CACHE_KEY, NbtElement.COMPOUND_TYPE)) {
            NbtCompound routeNbt = (NbtCompound) element;
            List<BlockPos> waypoints = new ArrayList<>();
            for (NbtElement waypointElement : routeNbt.getList("Waypoints", NbtElement.COMPOUND_TYPE)) {
                NbtCompound waypointNbt = (NbtCompound) waypointElement;
                if (waypointNbt.contains("Pos")) {
                    waypoints.add(BlockPos.fromLong(waypointNbt.getLong("Pos")));
                }
            }
            this.cachedRoutes.add(new CachedRoute(
                routeNbt.contains("Start") ? BlockPos.fromLong(routeNbt.getLong("Start")) : BlockPos.ORIGIN,
                routeNbt.contains("End") ? BlockPos.fromLong(routeNbt.getLong("End")) : BlockPos.ORIGIN,
                waypoints,
                routeNbt.getLong("CreatedTick"),
                routeNbt.getInt("UseCount"),
                routeNbt.getString("Dimension"),
                routeNbt.getString("Label"),
                routeNbt.getDouble("Difficulty"),
                routeNbt.getBoolean("Dangerous"),
                routeNbt.getBoolean("NightRoute")
            ));
        }
        this.routeCacheHits = nbt.getInt(ROUTE_CACHE_HITS_KEY);
        this.routeCacheMisses = nbt.getInt(ROUTE_CACHE_MISSES_KEY);
        this.routeCacheInvalidations = nbt.getInt(ROUTE_CACHE_INVALIDATIONS_KEY);
        NbtCompound portalNbt = nbt.getCompound(PORTAL_POSITIONS_KEY);
        for (String key : portalNbt.getKeys()) {
            this.portalPositions.put(key, BlockPos.fromLong(portalNbt.getLong(key)));
        }
        readStatsNbt(nbt);
        this.lastEnvironmentSnapshot = findRecentEnvironmentChanges(1).stream()
            .map(MemoryEvent::summary)
            .map(summary -> summary.substring(summary.lastIndexOf("->") + 2))
            .findFirst()
            .orElse("");
        rebuildPoiNetworkGraph();
        rebuildIndices();
        rebuildRecentMemories();
        pruneObservationEvents();
        pruneActionOutcomeEvents();
        this.prune();
        prunePois();
    }

    private void prune() {
        if (this.events.size() <= MAX_MEMORIES) {
            return;
        }

        long latestTick = latestGameTime();
        this.events.sort(Comparator
            .comparing((MemoryEvent event) -> shouldRetainEvent(event, latestTick))
            .thenComparingInt(this::effectiveImportance)
            .thenComparingLong(MemoryEvent::gameTime));
        while (this.events.size() > MAX_MEMORIES) {
            int removalIndex = 0;
            while (removalIndex < this.events.size() && this.pinnedMemoryIds.contains(memoryId(this.events.get(removalIndex)))) {
                removalIndex++;
            }
            MemoryEvent removed = this.events.remove(removalIndex < this.events.size() ? removalIndex : 0);
            removeFromRecentMemories(removed);
            notifyMemoryRemoved(removed);
        }
        rebuildDerivedMemoryState();
    }

    private void rememberGoalStatus(String summary) {
        if (summary == null || summary.isBlank()) {
            return;
        }
        this.recentGoalStatuses.remove(summary);
        this.recentGoalStatuses.addFirst(summary);
        while (this.recentGoalStatuses.size() > MAX_GOAL_STATUS_HISTORY) {
            this.recentGoalStatuses.removeLast();
        }
    }

    public void writeStatsNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound statsNbt = new NbtCompound();
        statsNbt.put(STAT_KEY_MINING, writeStatMap(this.miningStats));
        statsNbt.put(STAT_KEY_COMBAT, writeStatMap(this.combatStats));
        statsNbt.put(STAT_KEY_BUILDING, writeStatMap(this.buildingStats));
        NbtList dailyList = new NbtList();
        this.dailyStats.values().forEach(snapshot -> dailyList.add(snapshot.toNbt()));
        statsNbt.put("Daily", dailyList);
        NbtList weeklyList = new NbtList();
        this.weeklyStats.forEach(snapshot -> weeklyList.add(snapshot.toNbt()));
        statsNbt.put("Weekly", weeklyList);
        statsNbt.putLong("LastAggregatedDay", this.lastAggregatedDay);
        nbt.put(STATS_NBT_KEY, statsNbt);
    }

    public void readStatsNbt(NbtCompound nbt) {
        this.miningStats.clear();
        this.combatStats.clear();
        this.buildingStats.clear();
        this.dailyStats.clear();
        this.weeklyStats.clear();
        if (nbt == null || !nbt.contains(STATS_NBT_KEY)) {
            return;
        }
        NbtCompound statsNbt = nbt.getCompound(STATS_NBT_KEY);
        readStatMap(statsNbt.getCompound(STAT_KEY_MINING), this.miningStats);
        readStatMap(statsNbt.getCompound(STAT_KEY_COMBAT), this.combatStats);
        readStatMap(statsNbt.getCompound(STAT_KEY_BUILDING), this.buildingStats);
        for (NbtElement element : statsNbt.getList("Daily", NbtElement.COMPOUND_TYPE)) {
            DailyStatSnapshot snapshot = DailyStatSnapshot.fromNbt((NbtCompound) element);
            this.dailyStats.put(snapshot.day(), snapshot);
        }
        for (NbtElement element : statsNbt.getList("Weekly", NbtElement.COMPOUND_TYPE)) {
            this.weeklyStats.addLast(WeeklyStatSnapshot.fromNbt((NbtCompound) element));
        }
        this.lastAggregatedDay = statsNbt.contains("LastAggregatedDay") ? statsNbt.getLong("LastAggregatedDay") : Long.MIN_VALUE;
    }

    private Map<String, Integer> categoryMap(String category) {
        String normalized = category == null ? "" : category.toLowerCase(java.util.Locale.ROOT);
        return switch (normalized) {
            case "mining" -> this.miningStats;
            case "combat" -> this.combatStats;
            case "building" -> this.buildingStats;
            default -> Map.of();
        };
    }

    private static NbtCompound writeStatMap(Map<String, Integer> values) {
        NbtCompound nbt = new NbtCompound();
        values.forEach(nbt::putInt);
        return nbt;
    }

    private static void readStatMap(NbtCompound nbt, Map<String, Integer> target) {
        for (String key : nbt.getKeys()) {
            target.put(key, nbt.getInt(key));
        }
    }

    private static Map<String, Integer> mergeSnapshots(List<DailyStatSnapshot> snapshots, java.util.function.Function<DailyStatSnapshot, Map<String, Integer>> extractor) {
        Map<String, Integer> merged = new LinkedHashMap<>();
        for (DailyStatSnapshot snapshot : snapshots) {
            extractor.apply(snapshot).forEach((key, value) -> merged.merge(key, value, Integer::sum));
        }
        return Map.copyOf(merged);
    }

    private record DailyStatSnapshot(long day, Map<String, Integer> mining, Map<String, Integer> combat, Map<String, Integer> building) {
        private static DailyStatSnapshot empty(long day) {
            return new DailyStatSnapshot(day, Map.of(), Map.of(), Map.of());
        }

        private DailyStatSnapshot withMining(String key, int delta) {
            return new DailyStatSnapshot(this.day, merge(this.mining, key, delta), this.combat, this.building);
        }

        private DailyStatSnapshot withCombat(String key, int delta) {
            return new DailyStatSnapshot(this.day, this.mining, merge(this.combat, key, delta), this.building);
        }

        private DailyStatSnapshot withBuilding(String key, int delta) {
            return new DailyStatSnapshot(this.day, this.mining, this.combat, merge(this.building, key, delta));
        }

        private Map<String, Integer> category(String category) {
            return switch (category == null ? "" : category.toLowerCase(java.util.Locale.ROOT)) {
                case "mining" -> this.mining;
                case "combat" -> this.combat;
                case "building" -> this.building;
                default -> Map.of();
            };
        }

        private NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putLong("Day", this.day);
            nbt.put("Mining", writeStatMap(this.mining));
            nbt.put("Combat", writeStatMap(this.combat));
            nbt.put("Building", writeStatMap(this.building));
            return nbt;
        }

        private static DailyStatSnapshot fromNbt(NbtCompound nbt) {
            Map<String, Integer> mining = new LinkedHashMap<>();
            Map<String, Integer> combat = new LinkedHashMap<>();
            Map<String, Integer> building = new LinkedHashMap<>();
            readStatMap(nbt.getCompound("Mining"), mining);
            readStatMap(nbt.getCompound("Combat"), combat);
            readStatMap(nbt.getCompound("Building"), building);
            return new DailyStatSnapshot(nbt.getLong("Day"), Map.copyOf(mining), Map.copyOf(combat), Map.copyOf(building));
        }

        private static Map<String, Integer> merge(Map<String, Integer> source, String key, int delta) {
            LinkedHashMap<String, Integer> merged = new LinkedHashMap<>(source);
            merged.merge(key, delta, Integer::sum);
            return Map.copyOf(merged);
        }
    }

    private record WeeklyStatSnapshot(long startDay, long endDay, Map<String, Integer> mining, Map<String, Integer> combat, Map<String, Integer> building) {
        private NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putLong("StartDay", this.startDay);
            nbt.putLong("EndDay", this.endDay);
            nbt.put("Mining", writeStatMap(this.mining));
            nbt.put("Combat", writeStatMap(this.combat));
            nbt.put("Building", writeStatMap(this.building));
            return nbt;
        }

        private static WeeklyStatSnapshot fromNbt(NbtCompound nbt) {
            Map<String, Integer> mining = new LinkedHashMap<>();
            Map<String, Integer> combat = new LinkedHashMap<>();
            Map<String, Integer> building = new LinkedHashMap<>();
            readStatMap(nbt.getCompound("Mining"), mining);
            readStatMap(nbt.getCompound("Combat"), combat);
            readStatMap(nbt.getCompound("Building"), building);
            return new WeeklyStatSnapshot(nbt.getLong("StartDay"), nbt.getLong("EndDay"), Map.copyOf(mining), Map.copyOf(combat), Map.copyOf(building));
        }
    }

    public enum StatTrend {
        INCREASING,
        DECREASING,
        STABLE
    }

    private void pruneObservationEvents() {
        boolean changed = false;
        while (countEventsByType(MemoryEventType.OBSERVATION) > MAX_OBSERVATION_EVENTS) {
            MemoryEvent evicted = this.events.stream()
                .filter(event -> event.type() == MemoryEventType.OBSERVATION)
                .min(Comparator
                    .comparingInt(MemoryEvent::importance)
                    .thenComparingLong(MemoryEvent::gameTime))
                .orElse(null);
            if (evicted == null) {
                return;
            }
            this.events.remove(evicted);
            removeFromRecentMemories(evicted);
            List<MemoryEvent> typeList = this.eventTypeIndex.get(evicted.type());
            if (typeList != null) {
                typeList.remove(evicted);
            }
            notifyMemoryRemoved(evicted);
            changed = true;
        }
        if (changed) {
            rebuildDerivedMemoryState();
        }
    }

    private void pruneActionOutcomeEvents() {
        boolean changed = false;
        while (countEventsByType(MemoryEventType.ACTION_OUTCOME) > MAX_ACTION_OUTCOME_EVENTS) {
            MemoryEvent evicted = this.events.stream()
                .filter(event -> event.type() == MemoryEventType.ACTION_OUTCOME)
                .min(Comparator
                    .comparingInt(MemoryEvent::importance)
                    .thenComparingLong(MemoryEvent::gameTime))
                .orElse(null);
            if (evicted == null) {
                return;
            }
            this.events.remove(evicted);
            removeFromRecentMemories(evicted);
            List<MemoryEvent> typeList = this.eventTypeIndex.get(evicted.type());
            if (typeList != null) {
                typeList.remove(evicted);
            }
            notifyMemoryRemoved(evicted);
            changed = true;
        }
        if (changed) {
            rebuildDerivedMemoryState();
        }
    }

    private void pruneEnvironmentChangeEvents() {
        boolean changed = false;
        while (findRecentEnvironmentChanges(Integer.MAX_VALUE).size() > MAX_ENVIRONMENT_CHANGE_EVENTS) {
            MemoryEvent oldest = this.events.stream()
                .filter(event -> event.type() == MemoryEventType.OBSERVATION)
                .filter(event -> isEnvironmentChangeSummary(event.summary()))
                .min(Comparator.comparingLong(MemoryEvent::gameTime))
                .orElse(null);
            if (oldest == null) {
                return;
            }
            this.events.remove(oldest);
            removeFromRecentMemories(oldest);
            notifyMemoryRemoved(oldest);
            changed = true;
        }
        if (changed) {
            rebuildDerivedMemoryState();
        }
    }

    private Optional<Integer> findPoiIndex(String kind, BlockPos position) {
        for (int i = 0; i < this.pointsOfInterest.size(); i++) {
            PointOfInterestMemory poi = this.pointsOfInterest.get(i);
            if (poi.kind().equals(kind) && poi.position().equals(position)) {
                return Optional.of(i);
            }
        }
        return Optional.empty();
    }

    private void prunePois() {
        if (this.pointsOfInterest.size() <= MAX_POINTS_OF_INTEREST) {
            return;
        }

        this.pointsOfInterest.sort(Comparator
            .comparingInt(this::poiRetentionScore)
            .thenComparingLong(PointOfInterestMemory::lastSeenGameTime));
        while (this.pointsOfInterest.size() > MAX_POINTS_OF_INTEREST) {
            this.pointsOfInterest.removeFirst();
        }
    }

    private int poiRetentionScore(PointOfInterestMemory poi) {
        int kindBias = switch (poi.kind()) {
            case "shelter" -> 8;
            case "container", "workstation", "farm" -> 6;
            case "merchant" -> 5;
            case "hazard_edge", "bad_build_site", "empty_sector" -> 4;
            case "failed_container" -> 3;
            default -> 2;
        };
        return kindBias + poi.sightings();
    }

    public int expireOldPois(long currentGameTime) {
        int before = this.pointsOfInterest.size();
        this.pointsOfInterest.removeIf(poi -> shouldExpirePoi(poi, currentGameTime));
        return before - this.pointsOfInterest.size();
    }

    public int expireOldMemories(long currentTick) {
        List<MemoryEvent> expired = this.events.stream()
            .filter(event -> !isProtectedEvent(event))
            .filter(event -> currentTick - event.gameTime() >= EXPIRY_AGE_TICKS)
            .filter(event -> scoredImportance(event) <= EXPIRY_IMPORTANCE_THRESHOLD)
            .toList();
        if (expired.isEmpty()) {
            return 0;
        }
        List<MemoryEvent> retained = this.events.stream()
            .filter(event -> !expired.contains(event))
            .toList();
        replaceEvents(retained);
        return expired.size();
    }

    public float getPoiConfidence(PointOfInterestMemory poi, long currentGameTime) {
        if (poi == null) {
            return 0.0F;
        }
        double base = Math.min(1.0D, Math.max(BASE_CONFIDENCE_PER_SIGHTING, poi.sightings() * BASE_CONFIDENCE_PER_SIGHTING));
        long elapsed = Math.max(0L, currentGameTime - poi.lastSeenGameTime());
        long intervals = elapsed / CONFIDENCE_DECAY_INTERVAL_TICKS;
        double decayed = Math.round((base - intervals * CONFIDENCE_DECAY_PER_INTERVAL) * 100.0D) / 100.0D;
        return (float) Math.max(0.0D, Math.min(1.0D, Math.max(MIN_CONFIDENCE, decayed)));
    }

    public void recordGatherFailure(BlockPos pos, long currentTick) {
        if (pos == null) {
            return;
        }
        BlockPos immutable = pos.toImmutable();
        int failures = this.gatherFailureCount.merge(immutable, 1, Integer::sum);
        if (failures >= BLACKLIST_FAIL_COUNT) {
            this.gatherBlacklist.put(immutable, currentTick + GATHER_BLACKLIST_EXPIRE_TICKS);
        }
    }

    public boolean isBlacklisted(BlockPos pos, long currentTick) {
        if (pos == null) {
            return false;
        }
        Long expiresAt = this.gatherBlacklist.get(pos);
        if (expiresAt == null) {
            return false;
        }
        if (expiresAt <= currentTick) {
            this.gatherBlacklist.remove(pos);
            this.gatherFailureCount.remove(pos);
            return false;
        }
        return true;
    }

    public void decayImportance(long currentTick) {
        Map<String, Float> decayedScores = this.memoryDecayManager.applyTimeDecay(this.events, currentTick);
        for (MemoryEvent event : this.events) {
            String memoryId = memoryId(event);
            if (this.pinnedMemoryIds.contains(memoryId)) {
                this.decayedImportanceByMemoryId.put(memoryId, event.importance());
                continue;
            }
            int decayed = ImportanceRecalculator.recalculate(event, currentTick, referenceCount(event), relatedEventCount(event));
            float semanticScore = decayedScores.getOrDefault(memoryId, scoredImportance(event));
            int semanticImportance = Math.max(1, Math.round(semanticScore * (float) 5.0D));
            this.decayedImportanceByMemoryId.put(memoryId, Math.max(decayed, semanticImportance));
        }
    }

    public void pinMemory(String memoryId) {
        if (memoryId == null || memoryId.isBlank()) {
            return;
        }
        this.pinnedMemoryIds.add(memoryId);
    }

    public void unpinMemory(String memoryId) {
        if (memoryId == null || memoryId.isBlank()) {
            return;
        }
        this.pinnedMemoryIds.remove(memoryId);
    }

    public String compressMemories(String type, int threshold) {
        MemoryEventType resolved = resolveMemoryEventType(type);
        if (resolved == null) {
            return "";
        }
        int effectiveThreshold = threshold > 0 ? threshold : COMPRESS_THRESHOLD;
        List<MemoryEvent> matching = findEventsByType(resolved, Integer.MAX_VALUE);
        if (matching.size() < effectiveThreshold) {
            return "";
        }
        String summary = "memory:compressed:type=" + type.toLowerCase(java.util.Locale.ROOT) + ":count=" + matching.size();
        this.events.removeIf(event -> event.type() == resolved);
        rebuildEventTypeIndex();
        record(resolved, summary, 2, matching.getFirst().gameTime(), matching.getFirst().position());
        return summary;
    }

    public String predictResource(BlockPos area) {
        if (area == null) {
            return "";
        }
        Map<String, Integer> nearbyHits = new HashMap<>();
        for (MemoryEvent event : this.events) {
            if (event.position() == null || !event.position().isWithinDistance(area, ASSOCIATION_RADIUS)) {
                continue;
            }
            String itemId = extractGatheredItemId(event.summary());
            if (!itemId.isBlank()) {
                nearbyHits.merge(itemId, 1, Integer::sum);
            }
        }
        Map.Entry<String, Integer> best = nearbyHits.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .orElse(null);
        if (best == null) {
            return "";
        }
        return "memory:predict:" + best.getKey() + ":" + (best.getValue() >= 3 ? "high" : "low");
    }

    public Map<String, String> buildMemoryContext(int maxEntries) {
        int limit = Math.max(1, maxEntries <= 0 ? DEFAULT_CONTEXT_ENTRIES : maxEntries);
        Map<String, String> context = new java.util.LinkedHashMap<>();
        for (MemoryEvent event : findRecentEvents((MemoryEventType) null, limit)) {
            context.put(memoryId(event), event.summary());
        }
        return context;
    }

    public void tagEvent(MemoryEvent event, List<String> tags) {
        if (event == null || tags == null || tags.isEmpty()) {
            return;
        }
        Set<String> normalizedTags = this.tagsByMemoryId.computeIfAbsent(memoryId(event), ignored -> new LinkedHashSet<>());
        for (String tag : tags) {
            if (tag != null && !tag.isBlank()) {
                normalizedTags.add(tag.toLowerCase(java.util.Locale.ROOT));
            }
        }
    }

    public List<MemoryEvent> findByTag(String tag, int limit) {
        if (tag == null || tag.isBlank() || limit <= 0) {
            return List.of();
        }
        ensureDerivedStateRebuilt();
        String normalized = tag.toLowerCase(java.util.Locale.ROOT);
        List<MemoryEvent> matched = this.events.stream()
            .filter(event -> this.tagsByMemoryId.getOrDefault(memoryId(event), Set.of()).contains(normalized))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .toList();
        List<MemoryEvent> consolidated = this.memoryConsolidator.consolidate(matched);
        return consolidated.stream()
            .limit(limit)
            .peek(this::incrementReference)
            .toList();
    }

    public List<MemoryEvent> searchBySemanticTag(String tag, int limit) {
        if (tag == null || tag.isBlank() || limit <= 0) {
            return List.of();
        }
        ensureDerivedStateRebuilt();
        return this.semanticTagIndex.searchByTag(tag, limit).stream()
            .peek(this::incrementReference)
            .toList();
    }

    public List<String> identifySpatialHotspots(String eventType, int topN) {
        return this.spatialMemoryHeatmap.identifyHotspots(eventType, topN);
    }

    public void linkMemories(MemoryEvent a, MemoryEvent b, String linkType) {
        this.memoryLinkGraph.linkMemories(a, b, linkType);
    }

    public List<MemoryEvent> getLinkedMemories(MemoryEvent event, int depth) {
        if (event == null) {
            return List.of();
        }
        ensureDerivedStateRebuilt();
        Set<String> linkedIds = new LinkedHashSet<>(this.memoryLinkGraph.getLinkedMemories(event, depth));
        return this.events.stream()
            .filter(candidate -> linkedIds.contains(memoryId(candidate)))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .toList();
    }

    public String predictNextMemoryAction() {
        return this.memoryBehaviorPredictor.predictNextActionFromEvents(findRecentEvents((MemoryEventType) null, MemoryBehaviorPredictor.PREDICTION_WINDOW));
    }

    public String predictPreparationAction() {
        return this.memoryBehaviorPredictor.getPreparationAction(predictNextMemoryAction());
    }

    public double calculatePoiDistance(String poiA, String poiB) {
        return this.poiNetworkGraph.calculateDistance(poiA, poiB);
    }

    public Optional<String> findNearestPoiNode(BlockPos currentPos, String poiType) {
        return this.poiNetworkGraph.findNearestPoi(currentPos, poiType);
    }

    public Map<String, Object> summarizeCurrentDayExperience(long currentTick) {
        long dayStart = Math.max(0L, currentTick - ExperienceSummarizer.DAY_TICKS);
        List<MemoryEvent> dailyEvents = this.events.stream()
            .filter(event -> event.gameTime() >= dayStart && event.gameTime() <= currentTick)
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime))
            .toList();
        return this.experienceSummarizer.summarizeDay(dailyEvents);
    }

    public Map<String, Object> summarizeRecentWeekExperience(long currentTick) {
        List<Map<String, Object>> days = new ArrayList<>();
        for (int i = ExperienceSummarizer.WEEK_DAYS - 1; i >= 0; i--) {
            long sliceEnd = currentTick - (long) i * ExperienceSummarizer.DAY_TICKS;
            days.add(summarizeCurrentDayExperience(sliceEnd));
        }
        return this.experienceSummarizer.summarizeWeek(days);
    }

    public String buildMemorySearchReport(String keyword, long fromTick, long toTick, BlockPos anchor, int limit) {
        return new MemorySearchEngine().search(this, keyword, fromTick, toTick, anchor, limit).statusCode();
    }

    public String buildMemoryNarrativeReport(long currentTick) {
        return new MemoryNarrativeBuilder().build(this, currentTick).statusCode();
    }

    public String buildMemoryEmotionCorrelationReport() {
        return new MemoryEmotionCorrelator().correlate(this).statusCode();
    }

    public String buildMemoryLandmarkAssociationReport(BlockPos anchor) {
        return new MemoryLandmarkAssociator().associate(this, anchor).statusCode();
    }

    public String buildMemoryDailyDigestReport(long currentTick) {
        return new MemoryDailyDigest().build(this, currentTick).statusCode();
    }

    public String buildMemoryWeeklyReport(long currentTick) {
        return new MemoryWeeklyReport().build(this, currentTick).statusCode();
    }

    public String profilePredictedActivity(long currentTick) {
        return this.lastPredictedActivity == null || this.lastPredictedActivity.isBlank()
            ? this.learnedHabitProfile.predictActivity(currentTick)
            : this.lastPredictedActivity;
    }

    public String profileSuggestedAction() {
        return this.lastSuggestedAction == null || this.lastSuggestedAction.isBlank() ? "none" : this.lastSuggestedAction;
    }

    public String profileSelectedStrategy() {
        return this.lastSelectedStrategy == null || this.lastSelectedStrategy.isBlank() ? "none" : this.lastSelectedStrategy;
    }

    public String buildMemoryPlayerProfileReport(long currentTick) {
        return new MemoryPlayerProfileBuilder().build(this, currentTick).statusCode();
    }

    public String buildMemoryLocationHistoryReport() {
        return new MemoryLocationHistory().build(this).statusCode();
    }

    public String buildMemoryItemTrackerReport() {
        return new MemoryItemTracker().build(this).statusCode();
    }

    public String buildMemoryMobEncounterReport() {
        return new MemoryMobEncounterLog().build(this).statusCode();
    }

    public String buildMemoryBuildingRecordReport() {
        return new MemoryBuildingRecord().build(this).statusCode();
    }

    public String buildMemoryAchievementReport() {
        return new MemoryAchievementTracker().build(this).statusCode();
    }

    public String buildMemorySkillProgressionReport(long currentTick) {
        return new MemorySkillProgression().build(this, currentTick).statusCode();
    }

    public String buildMemoryRelationshipJournalReport() {
        return new MemoryRelationshipJournal().build(this).statusCode();
    }

    public String buildMemoryDangerMapReport(BlockPos anchor) {
        return new MemoryDangerMap().build(this, anchor).statusCode();
    }

    public String buildMemoryResourceMapReport() {
        return new MemoryResourceMap().build(this).statusCode();
    }

    public String buildMemoryRoutineReport(long currentTick) {
        return new MemoryRoutineAnalyzer().build(this, currentTick).statusCode();
    }

    public String buildMemoryPredictionReport(long currentTick) {
        return new MemoryPredictionEngine().build(this, currentTick).statusCode();
    }

    public String buildMemoryImportanceReport() {
        return new MemoryImportanceRecalculator().build(this).statusCode();
    }

    public String buildMemoryCompressionReport() {
        return new MemoryCompressionEngine().build(this).statusCode();
    }

    public String buildMemoryExportImportReport() {
        return new MemoryExportImport().build(this).statusCode();
    }

    public String buildMemoryVisualizationReport() {
        return new MemoryVisualizationData().build(this).statusCode();
    }

    public String buildMemoryConflictReport() {
        return new MemoryConflictDetector().build(this).statusCode();
    }

    public String buildMemoryPriorityReport() {
        return new MemoryPriorityScheduler().build(this).statusCode();
    }

    public String buildMemoryClusterReport() {
        return new MemoryClusterAnalyzer().build(this).statusCode();
    }

    public String buildMemoryBiomeAtlasReport() {
        return new MemoryBiomeAtlas().build(this);
    }

    public String buildMemoryStructureAtlasReport() {
        return new MemoryStructureAtlas().build(this);
    }

    public String buildMemoryVillageRegistryReport() {
        return new MemoryVillageRegistry().build(this);
    }

    public String buildMemoryMobSpawnMapReport() {
        return new MemoryMobSpawnMap().build(this);
    }

    public String buildMemoryDeathMapReport() {
        return new MemoryDeathMap().build(this);
    }

    public String buildMemoryTreasureMapReport() {
        return new MemoryTreasureMap().build(this);
    }

    public String buildMemoryDungeonMapReport() {
        return new MemoryDungeonMap().build(this);
    }

    public String buildMemoryPortalMapReport() {
        return new MemoryPortalMap().build(this);
    }

    public String buildMemoryChestContentCacheReport() {
        return new MemoryChestContentCache().build(this);
    }

    public String buildMemoryPlayerBuildStyleReport() {
        return new MemoryPlayerBuildStyle().build(this);
    }

    public String buildMemoryCraftingHistoryReport() {
        return new MemoryCraftingHistory().build(this);
    }

    public String buildMemoryTradeHistoryReport() {
        return new MemoryTradeHistory().build(this);
    }

    public String buildMemoryFarmYieldHistoryReport() {
        return new MemoryFarmYieldHistory().build(this);
    }

    public String buildMemoryCombatHistoryReport() {
        return new MemoryCombatHistory().build(this);
    }

    public String buildMemoryExplorationLogReport() {
        return new MemoryExplorationLog().build(this);
    }

    public String buildMemoryWeatherLogReport() {
        return new MemoryWeatherLog().build(this);
    }

    public String buildMemoryTimeSpentTrackerReport() {
        return new MemoryTimeSpentTracker().build(this);
    }

    public String buildMemoryFavoriteLocationReport() {
        return new MemoryFavoriteLocation().build(this);
    }

    public String buildMemoryDangerousLocationReport() {
        return new MemoryDangerousLocation().build(this);
    }

    public String buildMemorySafeLocationReport() {
        return new MemorySafeLocation().build(this);
    }

    public String buildMemoryResourceHotspotReport() {
        return new MemoryResourceHotspot().build(this);
    }

    public String buildMemoryAnimalPopulationReport() {
        return new MemoryAnimalPopulation().build(this);
    }

    public String buildMemoryVillagerDirectoryReport() {
        return new MemoryVillagerDirectory().build(this);
    }

    public String buildMemoryRecipeBookReport() {
        return new MemoryRecipeBook().build(this);
    }

    public String buildMemoryEnchantmentLogReport() {
        return new MemoryEnchantmentLog().build(this);
    }

    public String buildMemoryPotionLogReport() {
        return new MemoryPotionLog().build(this);
    }

    public String buildMemoryToolUsageLogReport() {
        return new MemoryToolUsageLog().build(this);
    }

    public String buildMemoryBlockPlacementLogReport() {
        return new MemoryBlockPlacementLog().build(this);
    }

    public String buildMemoryPlayerCommandLogReport() {
        return new MemoryPlayerCommandLog().build(this);
    }

    public String buildMemoryCompanionDiaryReport() {
        return new MemoryCompanionDiary().build(this);
    }

    public String buildMemoryMilestoneLogReport() {
        return new MemoryMilestoneLog().build(this);
    }

    public String buildMemoryStatisticsEngineReport() {
        return new MemoryStatisticsEngine().build(this);
    }

    public String buildMemoryTrendAnalyzerReport() {
        return new MemoryTrendAnalyzer().build(this);
    }

    public String buildMemoryPatternMatcherReport() {
        return new MemoryPatternMatcher().build(this);
    }

    public String buildMemoryAnomalyDetectorReport() {
        return new MemoryAnomalyDetector().build(this);
    }

    public String buildMemoryCorrelationFinderReport() {
        return new MemoryCorrelationFinder().build(this);
    }

    public String buildMemorySummaryWriterReport() {
        return new MemorySummaryWriter().build(this);
    }

    public String buildMemoryQueryEngineReport() {
        return new MemoryQueryEngine().build(this);
    }

    public String buildMemoryIndexBuilderReport() {
        return new MemoryIndexBuilder().build(this);
    }

    public String buildMemoryGarbageCollectorReport() {
        return new MemoryGarbageCollector().build(this);
    }

    public MemoryEvent dequeuePriorityMemory() {
        ensureDerivedStateRebuilt();
        return this.memoryPriorityQueue.dequeue();
    }

    public MemoryTypeClassifier.MemoryCategory classifyMemory(MemoryEvent event) {
        return this.memoryTypeClassifier.classify(event);
    }

    public float scoreMemoryConfidence(MemoryEvent event, long currentTick) {
        return this.memoryConfidenceScorer.scoreConfidence(event, currentTick, verificationCount(event));
    }

    public MemoryEvent resolveMemoryConflict(MemoryEvent older, MemoryEvent newer, long currentTick) {
        return this.memoryConflictResolver.resolveConflict(older, newer, currentTick);
    }

    public void createBackup(NbtCompound nbt) {
        this.memoryBackupManager.createBackup(this, nbt);
    }

    public void restoreFromBackup(NbtCompound nbt) {
        MemorySystem restored = this.memoryBackupManager.restoreFromBackup(nbt);
        NbtCompound restoredNbt = new NbtCompound();
        restored.writeFullMemoryNbt(restoredNbt);
        readFullMemoryNbt(restoredNbt);
    }

    public Map<String, Object> generateMemoryStats() {
        return this.memoryStatsGenerator.generateStats(this);
    }

    public NbtCompound backup(long currentTick) {
        if (this.lastBackupGameTime != Long.MIN_VALUE && currentTick - this.lastBackupGameTime < BACKUP_INTERVAL) {
            return this.latestBackupSnapshot.copy();
        }
        NbtCompound backup = new NbtCompound();
        createBackup(backup);
        this.latestBackupSnapshot = backup.copy();
        this.memoryBackupManager.backup(snapshot());
        this.lastBackupGameTime = currentTick;
        return backup;
    }

    public boolean restoreFromBackup() {
        if (this.latestBackupSnapshot.getKeys().isEmpty()) {
            return false;
        }
        restoreFromBackup(this.latestBackupSnapshot.copy());
        return true;
    }

    public List<MemoryEvent> getFrequentlyAccessedMemories(int topN) {
        Set<String> ids = new LinkedHashSet<>(this.memoryAccessTracker.getFrequentlyAccessed(topN));
        return this.events.stream()
            .filter(event -> ids.contains(memoryId(event)))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .toList();
    }

    public List<MemoryEvent> selectMemoriesForLlmContext(String context, BlockPos currentPos, long currentTick, int maxCount) {
        return this.memoryRelevanceScorer.selectForLlmContext(snapshot(), context, currentPos, currentTick, maxCount);
    }

    public String classifyMemoryAge(MemoryEvent event, long currentTick) {
        return this.memoryTimeClassifier.classifyByTime(event, currentTick);
    }

    public List<MemoryEvent> triggerAssociations(String currentContext, BlockPos currentPos) {
        return this.memoryAssociationTrigger.triggerAssociation(snapshot(), currentContext, currentPos);
    }

    public List<String> triggerAssociationTopics(String currentContext, BlockPos currentPos) {
        return triggerAssociations(currentContext, currentPos).stream()
            .map(this.memoryAssociationTrigger::convertToDialogueTopic)
            .distinct()
            .toList();
    }

    public List<MemoryEvent> compressOldMemories(long currentTick, long ageThreshold) {
        List<MemoryEvent> compressed = this.memoryCompressor.compressOldMemories(snapshot(), currentTick, ageThreshold);
        if (!compressed.isEmpty()) {
            replaceEvents(this.events.stream()
                .filter(event -> currentTick - event.gameTime() < (ageThreshold > 0L ? ageThreshold : MemoryCompressor.COMPRESSION_AGE_THRESHOLD_TICKS))
                .collect(java.util.stream.Collectors.collectingAndThen(java.util.stream.Collectors.toList(), retained -> {
                    retained.addAll(compressed);
                    return retained;
                })));
        }
        return compressed;
    }

    public List<MemoryEvent> getCompressedMemories(int count) {
        return this.memoryCompressor.getCompressedMemories(count);
    }

    public void recordPlayerFeedback(String actionType, boolean positive, long tick) {
        this.playerFeedbackLearning.recordFeedback(actionType, positive, tick);
    }

    public float getPlayerFeedbackAdjustment(String actionType) {
        return this.playerFeedbackLearning.getActionAdjustment(actionType);
    }

    public void tickMemoryIntelligence(CompanionEntity companion, long gameTick) {
        if (companion == null || gameTick < 0L || gameTick % MEMORY_INTELLIGENCE_TICK_INTERVAL != 0L) {
            return;
        }
        ACTIVE_SESSIONS.put(companion.getUuidAsString(), new CompanionSession(companion, gameTick));
        enforceSessionLimit();
        if (this.lastSessionCleanupTick == Long.MIN_VALUE || gameTick - this.lastSessionCleanupTick >= CLEANUP_INTERVAL_TICKS) {
            cleanupDeadCompanionSessions();
            this.lastSessionCleanupTick = gameTick;
        }
        try {
            this.memorySubIntegrator.tick(this, gameTick);
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[MemorySystem] Swallowed exception", ignored);
        }
        String predictedAction = predictNextMemoryAction();
        if (!predictedAction.isBlank()) {
            this.learnedHabitProfile.recordHabit(predictedAction, gameTick);
        }
        this.lastPredictedActivity = this.learnedHabitProfile.predictActivity(gameTick);
        if (!this.lastPredictedActivity.isBlank()) {
            companion.getPlayerPreferenceModel().updatePreference("habit", this.lastPredictedActivity, (float) 0.2D);
            recordIntelligenceStatus("memory:intelligence:habit:" + this.lastPredictedActivity, gameTick);
        }

        this.lastSuggestedAction = companion.getPlayerPreferenceModel().suggestAction(MEMORY_INTELLIGENCE_ACTIONS);
        if (!this.lastSuggestedAction.isBlank()) {
            recordIntelligenceStatus("memory:intelligence:suggest:" + this.lastSuggestedAction, gameTick);
        }

        List<String> strategies = new ArrayList<>();
        if (!predictedAction.isBlank()) {
            strategies.add(predictedAction);
        }
        if (!this.lastPredictedActivity.isBlank()) {
            strategies.add(this.lastPredictedActivity);
        }
        if (!this.lastSuggestedAction.isBlank()) {
            strategies.add(this.lastSuggestedAction);
        }
        String preparationAction = predictPreparationAction();
        if (!preparationAction.isBlank()) {
            strategies.add(preparationAction);
        }
        this.lastSelectedStrategy = companion.getLearningEpisodeTracker().selectBestStrategy(strategies);
        if (!this.lastSelectedStrategy.isBlank()) {
            recordIntelligenceStatus("memory:intelligence:strategy:" + this.lastSelectedStrategy, gameTick);
        }

        String inventorySummary = companion.getBehaviorSettings().getLastInventorySummary();
        Map<String, Integer> delta = InventoryDeltaAnalyzer.analyzeDelta(
            InventoryDeltaAnalyzer.parseSummary(this.lastTrackedInventorySummary),
            InventoryDeltaAnalyzer.parseSummary(inventorySummary)
        );
        this.lastInventoryDelta.clear();
        this.lastInventoryDelta.putAll(delta);
        InventoryDeltaAnalyzer.recordSignificantDelta(delta, this);
        this.lastTrackedInventorySummary = inventorySummary == null || inventorySummary.isBlank() ? "empty" : inventorySummary;

        compressOldMemories(gameTick, FULL_MEMORY_COMPRESSION_AGE_TICKS);

        // MemoryForgettingCurve: apply forgetting to old memories
        try {
            List<MemoryEvent> toForget = new ArrayList<>();
            for (MemoryEvent evt : this.events) {
                if (this.forgettingCurve.shouldForget(evt, gameTick)) {
                    toForget.add(evt);
                }
            }
            for (MemoryEvent evt : toForget) {
                this.events.remove(evt);
                notifyMemoryRemoved(evt);
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[MemorySystem] Swallowed exception", ignored); // Forgetting curve failure is non-critical
        }

        // Periodic subsystem ticks with try-catch protection
        try {
            this.emotionStateTracker.tick();
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[MemorySystem] Swallowed exception", ignored); // Emotion tick failure is non-critical
        }

        try {
            this.playerRelationship.decayAll();
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[MemorySystem] Swallowed exception", ignored); // Relationship decay failure is non-critical
        }

        try {
            runCleanup(gameTick);
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[MemorySystem] Swallowed exception", ignored); // Cleanup failure is non-critical
        }

        // Periodic backup every BACKUP_INTERVAL ticks
        if (this.lastBackupGameTime == Long.MIN_VALUE || gameTick - this.lastBackupGameTime >= BACKUP_INTERVAL) {
            try {
                this.memoryBackupManager.backup(snapshot());
                this.lastBackupGameTime = gameTick;
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[MemorySystem] Swallowed exception", ignored); // Backup failure is non-critical
            }
        }

        // Periodic consolidation
        if (this.lastConsolidationTick == Long.MIN_VALUE || gameTick - this.lastConsolidationTick >= CONSOLIDATION_TICK_INTERVAL) {
            try {
                this.lastConsolidationTick = gameTick;
                ensureDerivedStateRebuilt();
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[MemorySystem] Swallowed exception", ignored); // Consolidation failure is non-critical
            }
        }

        // Periodic spatial index rebuild
        if (this.lastSpatialIndexRebuildTick == Long.MIN_VALUE || gameTick - this.lastSpatialIndexRebuildTick >= SPATIAL_INDEX_REBUILD_INTERVAL) {
            try {
                this.lastSpatialIndexRebuildTick = gameTick;
                ensureFreshIndices();
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[MemorySystem] Swallowed exception", ignored); // Spatial index rebuild failure is non-critical
            }
        }
    }

    public void enforceSessionLimit() {
        synchronized (ACTIVE_SESSIONS) {
            while (ACTIVE_SESSIONS.size() > MAX_SESSIONS) {
                String oldest = ACTIVE_SESSIONS.keySet().iterator().next();
                ACTIVE_SESSIONS.remove(oldest);
            }
        }
    }

    public void cleanupDeadCompanionSessions() {
        synchronized (ACTIVE_SESSIONS) {
            ACTIVE_SESSIONS.entrySet().removeIf(entry -> {
                CompanionEntity companion = entry.getValue().companion();
                return companion == null || !companion.isAlive() || companion.isRemoved();
            });
        }
    }

    public List<MemoryEvent> search(String keyword, int limit) {
        ensureDerivedStateRebuilt();
        return dev.aicompanion.mod.memory.search.MemorySearchEngine.search(this, keyword, limit);
    }

    public void linkCause(String eventId, String causeEventId) {
        this.memoryGraphBuilder.linkCause(eventId, causeEventId);
    }

    public List<String> getCausalChain(String eventId) {
        return this.memoryGraphBuilder.getCausalChain(eventId);
    }

    public double predictDanger(BlockPos pos) {
        return DangerPredictor.predictDanger(this, pos);
    }

    public String recommendResourceLocation(String itemId) {
        return ResourceRecommender.recommendResourceLocation(this, itemId);
    }

    public String compress(String type, long olderThanTick) {
        return MemoryCompressor.compress(this, type, olderThanTick);
    }

    public NbtCompound serializeAll() {
        return MemoryNbtSerializer.serializeAll(this);
    }

    public Map<String, Integer> getTypeDistribution() {
        return MemoryStatistics.getTypeDistribution(this);
    }

    public int getTotalCount() {
        return MemoryStatistics.getTotalCount(this);
    }

    public int deduplicate(String type) {
        return MemoryDeduplicator.deduplicate(this, type);
    }

    public Map<Integer, Integer> learnTimePattern(String eventType) {
        return TemporalPatternLearner.learnTimePattern(snapshot(), eventType);
    }

    public Map<Long, Integer> learnSpatialPattern(String eventType) {
        return SpatialPatternLearner.learnSpatialPattern(snapshot(), eventType);
    }

    public Map<String, Integer> learnSequence(List<String> actions) {
        return BehaviorSequenceLearner.learnSequence(actions);
    }

    public String learnDangerAvoidance(BlockPos dangerPos, String dangerType, long currentTick) {
        return DangerAvoidanceLearner.learnDangerAvoidance(snapshot(), dangerPos, dangerType, currentTick);
    }

    public String learnDepletion(BlockPos area, String resourceType, int remaining) {
        return ResourceDepletionLearner.learnDepletion(area, resourceType, remaining);
    }

    public String predictNextAction(List<String> recentActions) {
        return NextActionPredictor.predictNextAction(learnSequence(recentActions), recentActions);
    }

    public String predictRequest(String lastRequest, long timeSinceLastRequest) {
        List<String> requests = this.events.stream()
            .filter(event -> event.type() == MemoryEventType.PLAYER_ACTION)
            .map(MemoryEvent::summary)
            .toList();
        return PlayerRequestPredictor.predictRequest(requests, lastRequest, timeSinceLastRequest);
    }

    public String predictResourceNeeds(int horizonTicks) {
        return ResourceNeedPredictor.predictResourceNeeds(this, horizonTicks);
    }

    public List<MemoryEvent> queryByArea(BlockPos center, int radius) {
        if (center == null || radius < 0) {
            return List.of();
        }
        ensureFreshIndices();
        int chunkRadius = Math.max(0, radius / 16 + 1);
        ChunkPos chunkPos = new ChunkPos(center);
        List<MemoryEvent> matches = new ArrayList<>();
        for (int chunkX = chunkPos.x - chunkRadius; chunkX <= chunkPos.x + chunkRadius; chunkX++) {
            for (int chunkZ = chunkPos.z - chunkRadius; chunkZ <= chunkPos.z + chunkRadius; chunkZ++) {
                matches.addAll(this.spatialIndex.getOrDefault(ChunkPos.toLong(chunkX, chunkZ), List.of()));
            }
        }
        return matches.stream()
            .filter(event -> event.position() != null && event.position().isWithinDistance(center, radius))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .distinct()
            .peek(this::trackAccess)
            .toList();
    }

    public List<MemoryEvent> queryByTimeRange(long startTick, long endTick) {
        if (endTick < startTick) {
            return List.of();
        }
        ensureFreshIndices();
        return this.timeIndex.subMap(startTick, true, endTick, true).values().stream()
            .flatMap(List::stream)
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime))
            .peek(this::trackAccess)
            .toList();
    }

    public List<MemoryEvent> rankByImportance(List<MemoryEvent> events) {
        return ImportanceRanker.rankByImportance(events);
    }

    public int enforceCapacity(int maxEvents) {
        int limit = maxEvents > 0 ? maxEvents : MAX_MEMORIES;
        List<MemoryEvent> protectedEvents = this.events.stream()
            .filter(this::isProtectedEvent)
            .toList();
        List<MemoryEvent> rankedRetained = dev.aicompanion.mod.memory.management.MemoryCapacityManager.enforceCapacity(
            this.events.stream().filter(event -> !isProtectedEvent(event)).toList(),
            Math.max(0, limit - protectedEvents.size())
        );
        List<MemoryEvent> retained = new ArrayList<>(protectedEvents);
        retained.addAll(rankedRetained);
        retained.sort(Comparator.comparingLong(MemoryEvent::gameTime));
        replaceEvents(retained);
        return this.events.size();
    }

    public int allocateCapacity(Map<String, Integer> typeQuotas) {
        List<MemoryEvent> retained = TypeCapacityAllocator.allocateCapacity(snapshot(), typeQuotas);
        replaceEvents(retained);
        return this.events.size();
    }

    public void scheduleCleanup(int intervalTicks) {
        this.cleanupScheduler.scheduleCleanup(intervalTicks, latestGameTime());
    }

    public boolean runCleanup(long currentTick) {
        if (!this.cleanupScheduler.runCleanup(currentTick)) {
            return false;
        }
        deduplicate("observation");
        compress("observation", currentTick - 168000L);
        enforceCapacity(1000);
        this.cleanupScheduler.scheduleCleanup(MemoryCleanupScheduler.CLEANUP_INTERVAL, currentTick);
        return true;
    }

    public String checkHealth(long currentTick) {
        return MemoryHealthChecker.checkHealth(snapshot(), currentTick);
    }

    public NbtCompound exportSharedMemory(String targetAgentId) {
        return MemoryExchanger.exportSharedMemory(this, targetAgentId);
    }

    public int importSharedMemory(NbtCompound data) {
        return MemoryExchanger.importSharedMemory(this, data);
    }

    public List<PointOfInterestMemory> sharePois(List<PointOfInterestMemory> pois) {
        return PoiSharer.sharePois(pois);
    }

    public int receivePois(List<PointOfInterestMemory> pois) {
        List<PointOfInterestMemory> merged = PoiSharer.receivePois(snapshotPointsOfInterest(), pois);
        this.pointsOfInterest.clear();
        this.pointsOfInterest.addAll(merged);
        return merged.size();
    }

    public String getCurrentMood() {
        return this.emotionStateTracker.getCurrentMood();
    }

    public String modifyBehaviorForMood() {
        return EmotionBehaviorModifier.modifyBehavior(getCurrentMood());
    }

    public void updateRelationship(String playerUuid, float delta) {
        this.playerRelationship.updateRelationship(playerUuid, delta);
    }

    public float getRelationship(String playerUuid) {
        return this.playerRelationship.getRelationship(playerUuid);
    }

    public String decideTrustAction(String playerUuid, String requestType) {
        return TrustBasedBehavior.decideTrustAction(getRelationship(playerUuid), requestType);
    }

    public String generateDailyDiary(long dayStart, long dayEnd) {
        return DiaryGenerator.generateDailyDiary(snapshot(), dayStart, dayEnd);
    }

    public List<String> checkAchievements() {
        return AchievementTracker.checkAchievements(snapshot(), snapshotPointsOfInterest(), this.visitedChunks.size());
    }

    public String summarizeAdventure(int lastNDays, long currentTick) {
        return AdventureSummarizer.summarizeAdventure(snapshot(), lastNDays, currentTick);
    }

    public MemoryQueryBuilder query() {
        return new MemoryQueryBuilder(this);
    }

    public List<MemoryEvent> findNearby(BlockPos center, int radius, String type) {
        MemoryEventType resolvedType = resolveMemoryEventType(type);
        return queryByArea(center, radius).stream()
            .filter(event -> resolvedType == null || event.type() == resolvedType)
            .toList();
    }

    public void tagPOIDanger(BlockPos poi, String dangerType) {
        tagPoiLabel(poi, POI_DANGER_LABEL_PREFIX, dangerType);
    }

    public void tagPOIResource(BlockPos poi, String resourceType) {
        tagPoiLabel(poi, POI_RESOURCE_LABEL_PREFIX, resourceType);
    }

    public List<MemoryEvent> getRecentMemories(int limit) {
        if (limit <= 0 || this.recentMemories.isEmpty()) {
            return List.of();
        }
        return this.recentMemories.stream()
            .limit(Math.max(1, limit))
            .peek(this::trackAccess)
            .toList();
    }

    public void trackAccess(MemoryEvent event) {
        if (event == null) {
            return;
        }
        String id = memoryId(event);
        this.referenceCountsByMemoryId.merge(id, 1, Integer::sum);
        this.memoryAccessTracker.recordAccess(id, Math.max(latestGameTime(), event.gameTime()));
    }

    public void addMemoryListener(MemoryListener listener) {
        if (listener == null || this.memoryListeners.contains(listener)) {
            return;
        }
        this.memoryListeners.add(listener);
        while (this.memoryListeners.size() > MAX_LISTENERS) {
            this.memoryListeners.removeFirst();
        }
    }

    public void removeMemoryListener(MemoryListener listener) {
        if (listener == null) {
            return;
        }
        this.memoryListeners.remove(listener);
    }

    public void rebuildIndices() {
        this.derivedStateDirty = false;
        rebuildDerivedMemoryStateFull(true);
    }

    public String selfTest() {
        MemorySystem probe = new MemorySystem();
        BlockPos sample = new BlockPos(8, 64, 8);
        probe.record(MemoryEventType.HAZARD, "memory:self_test:lava", 4, 100L, sample);
        probe.recordActionOutcome("self_test_action", true, 120L, sample, "memory:self_test:success");
        probe.storeTeaching(new TeachingEntry("mining", "safety", sample, 140L, 3));
        boolean dangerIndexed = probe.getDangerLevel(sample) > 0.0D;
        boolean teachingFound = !probe.findTeachings("mining").isEmpty();
        boolean nearbyFound = !probe.findNearby(sample, 8, "hazard").isEmpty();
        probe.registerLearnedSkill("build_bridge", "build", "memory:skill:test", "build", 160L, Set.of("route_cache"));
        probe.recordSkillExecution("build_bridge", "build", true, 180L, "memory:skill:test:success", sample);
        probe.recordSkillValidation("build_bridge", true, "memory:skill:test:valid", 200L, sample);
        probe.storeGeneratedSkillDraft("build_bridge", "build", "memory:generated:build_bridge", 220L);
        boolean promoted = probe.promoteGeneratedSkillDraft("build_bridge", 240L);
        boolean skillRegistered = probe.searchLearnedSkills("build_bridge", "build", 1).size() == 1;
        boolean curriculumReady = probe.suggestNextCurriculumObjective("build", 260L).startsWith("memory:curriculum:");
        boolean searchReady = probe.buildMemorySearchReport("lava", 0L, 200L, sample, 5).contains("memory:search:");
        boolean narrativeReady = probe.buildMemoryNarrativeReport(24000L).contains("memory:narrative:");
        boolean emotionReady = probe.buildMemoryEmotionCorrelationReport().contains("memory:emotion:");
        boolean landmarkReady = probe.buildMemoryLandmarkAssociationReport(sample).contains("memory:landmark:");
        boolean dailyReady = probe.buildMemoryDailyDigestReport(24000L).contains("memory:daily:");
        boolean weeklyReady = probe.buildMemoryWeeklyReport(24000L).contains("memory:weekly:");
        boolean profileReady = probe.buildMemoryPlayerProfileReport(24000L).contains("memory:profile:");
        boolean locationReady = probe.buildMemoryLocationHistoryReport().contains("memory:location:");
        boolean itemReady = probe.buildMemoryItemTrackerReport().contains("memory:item:");
        boolean mobReady = probe.buildMemoryMobEncounterReport().contains("memory:mob:");
        boolean buildingReady = probe.buildMemoryBuildingRecordReport().contains("memory:building:");
        boolean achievementReady = probe.buildMemoryAchievementReport().contains("memory:achievement:");
        boolean skillProgressReady = probe.buildMemorySkillProgressionReport(24000L).contains("memory:skill_progress:");
        boolean relationshipReady = probe.buildMemoryRelationshipJournalReport().contains("memory:relationship:");
        boolean dangerMapReady = probe.buildMemoryDangerMapReport(sample).contains("memory:danger_map:");
        boolean resourceMapReady = probe.buildMemoryResourceMapReport().contains("memory:resource_map:");
        boolean routineReady = probe.buildMemoryRoutineReport(24000L).contains("memory:routine:");
        boolean predictionReady = probe.buildMemoryPredictionReport(24000L).contains("memory:prediction:");
        boolean importanceReady = probe.buildMemoryImportanceReport().contains("memory:importance:");
        boolean compressionReady = probe.buildMemoryCompressionReport().contains("memory:compression:");
        boolean exportImportReady = probe.buildMemoryExportImportReport().contains("memory:export_import:");
        boolean visualizationReady = probe.buildMemoryVisualizationReport().contains("memory:visualization:");
        boolean conflictReady = probe.buildMemoryConflictReport().contains("memory:conflict:");
        boolean priorityReady = probe.buildMemoryPriorityReport().contains("memory:priority:");
        boolean clusterReady = probe.buildMemoryClusterReport().contains("memory:cluster:");
        boolean biomeAtlasReady = probe.buildMemoryBiomeAtlasReport().contains("memory:biome_atlas:");
        boolean structureAtlasReady = probe.buildMemoryStructureAtlasReport().contains("memory:structure_atlas:");
        boolean villageRegistryReady = probe.buildMemoryVillageRegistryReport().contains("memory:village_registry:");
        boolean mobSpawnReady = probe.buildMemoryMobSpawnMapReport().contains("memory:mob_spawn_map:");
        boolean deathMapReady = probe.buildMemoryDeathMapReport().contains("memory:death_map:");
        boolean treasureMapReady = probe.buildMemoryTreasureMapReport().contains("memory:treasure_map:");
        boolean dungeonMapReady = probe.buildMemoryDungeonMapReport().contains("memory:dungeon_map:");
        boolean portalMapReady = probe.buildMemoryPortalMapReport().contains("memory:portal_map:");
        boolean chestCacheReady = probe.buildMemoryChestContentCacheReport().contains("memory:chest_cache:");
        boolean playerBuildStyleReady = probe.buildMemoryPlayerBuildStyleReport().contains("memory:player_build_style:");
        boolean craftingHistoryReady = probe.buildMemoryCraftingHistoryReport().contains("memory:crafting_history:");
        boolean tradeHistoryReady = probe.buildMemoryTradeHistoryReport().contains("memory:trade_history:");
        boolean farmYieldReady = probe.buildMemoryFarmYieldHistoryReport().contains("memory:farm_yield:");
        boolean combatHistoryReady = probe.buildMemoryCombatHistoryReport().contains("memory:combat_history:");
        boolean explorationReady = probe.buildMemoryExplorationLogReport().contains("memory:exploration_log:");
        boolean weatherReady = probe.buildMemoryWeatherLogReport().contains("memory:weather_log:");
        boolean timeSpentReady = probe.buildMemoryTimeSpentTrackerReport().contains("memory:time_spent:");
        boolean favoriteReady = probe.buildMemoryFavoriteLocationReport().contains("memory:favorite_location:");
        boolean dangerousReady = probe.buildMemoryDangerousLocationReport().contains("memory:dangerous_location:");
        boolean safeReady = probe.buildMemorySafeLocationReport().contains("memory:safe_location:");
        boolean hotspotReady = probe.buildMemoryResourceHotspotReport().contains("memory:resource_hotspot:");
        boolean animalPopulationReady = probe.buildMemoryAnimalPopulationReport().contains("memory:animal_population:");
        boolean villagerDirectoryReady = probe.buildMemoryVillagerDirectoryReport().contains("memory:villager_directory:");
        boolean recipeBookReady = probe.buildMemoryRecipeBookReport().contains("memory:recipe_book:");
        boolean enchantmentReady = probe.buildMemoryEnchantmentLogReport().contains("memory:enchantment_log:");
        boolean potionReady = probe.buildMemoryPotionLogReport().contains("memory:potion_log:");
        boolean toolUsageReady = probe.buildMemoryToolUsageLogReport().contains("memory:tool_usage:");
        boolean blockPlacementReady = probe.buildMemoryBlockPlacementLogReport().contains("memory:block_placement:");
        boolean playerCommandReady = probe.buildMemoryPlayerCommandLogReport().contains("memory:player_command_log:");
        boolean diaryReady = probe.buildMemoryCompanionDiaryReport().contains("memory:companion_diary:");
        boolean milestoneReady = probe.buildMemoryMilestoneLogReport().contains("memory:milestone_log:");
        boolean statisticsReady = probe.buildMemoryStatisticsEngineReport().contains("memory:statistics_engine:");
        boolean trendReady = probe.buildMemoryTrendAnalyzerReport().contains("memory:trend_analyzer:");
        boolean patternReady = probe.buildMemoryPatternMatcherReport().contains("memory:pattern_matcher:");
        boolean anomalyReady = probe.buildMemoryAnomalyDetectorReport().contains("memory:anomaly_detector:");
        boolean correlationReady = probe.buildMemoryCorrelationFinderReport().contains("memory:correlation_finder:");
        boolean summaryReady = probe.buildMemorySummaryWriterReport().contains("memory:summary_writer:");
        boolean queryEngineReady = probe.buildMemoryQueryEngineReport().contains("memory:query_engine:");
        boolean indexBuilderReady = probe.buildMemoryIndexBuilderReport().contains("memory:index_builder:");
        boolean garbageCollectorReady = probe.buildMemoryGarbageCollectorReport().contains("memory:garbage_collector:");
        NbtCompound roundTrip = new NbtCompound();
        probe.writeFullMemoryNbt(roundTrip);
        MemorySystem restored = new MemorySystem();
        restored.readFullMemoryNbt(roundTrip);
        boolean serialized = restored.getTotalCount() == probe.getTotalCount()
            && restored.searchLearnedSkills("build_bridge", "build", 1).size() == 1
            && restored.getGeneratedCodeReport().contains("count=1");
        return "memory:self_test:"
            + (dangerIndexed && teachingFound && nearbyFound && skillRegistered && curriculumReady && promoted && serialized
            && searchReady && narrativeReady && emotionReady && landmarkReady && dailyReady
            && weeklyReady && profileReady && locationReady && itemReady && mobReady
            && buildingReady && achievementReady && skillProgressReady && relationshipReady && dangerMapReady
            && resourceMapReady && routineReady && predictionReady && importanceReady && compressionReady
            && exportImportReady && visualizationReady && conflictReady && priorityReady && clusterReady
            && biomeAtlasReady && structureAtlasReady && villageRegistryReady && mobSpawnReady && deathMapReady
            && treasureMapReady && dungeonMapReady && portalMapReady && chestCacheReady && playerBuildStyleReady
            && craftingHistoryReady && tradeHistoryReady && farmYieldReady && combatHistoryReady && explorationReady
            && weatherReady && timeSpentReady && favoriteReady && dangerousReady && safeReady && hotspotReady
            && animalPopulationReady && villagerDirectoryReady && recipeBookReady && enchantmentReady && potionReady
            && toolUsageReady && blockPlacementReady && playerCommandReady && diaryReady && milestoneReady
            && statisticsReady && trendReady && patternReady && anomalyReady && correlationReady
            && summaryReady && queryEngineReady && indexBuilderReady && garbageCollectorReady ? "ok" : "check")
            + ":danger=" + dangerIndexed
            + ":teaching=" + teachingFound
            + ":nearby=" + nearbyFound
            + ":skills=" + skillRegistered
            + ":curriculum=" + curriculumReady
            + ":search=" + searchReady
            + ":narrative=" + narrativeReady
            + ":emotion=" + emotionReady
            + ":landmark=" + landmarkReady
            + ":daily=" + dailyReady
            + ":weekly=" + weeklyReady
            + ":profile=" + profileReady
            + ":location=" + locationReady
            + ":item=" + itemReady
            + ":mob=" + mobReady
            + ":building=" + buildingReady
            + ":achievement=" + achievementReady
            + ":skill_progress=" + skillProgressReady
            + ":relationship=" + relationshipReady
            + ":danger_map=" + dangerMapReady
            + ":resource_map=" + resourceMapReady
            + ":routine=" + routineReady
            + ":prediction=" + predictionReady
            + ":importance=" + importanceReady
            + ":compression=" + compressionReady
            + ":export_import=" + exportImportReady
            + ":visualization=" + visualizationReady
            + ":conflict=" + conflictReady
            + ":priority=" + priorityReady
            + ":cluster=" + clusterReady
            + ":biome_atlas=" + biomeAtlasReady
            + ":structure_atlas=" + structureAtlasReady
            + ":village_registry=" + villageRegistryReady
            + ":mob_spawn_map=" + mobSpawnReady
            + ":death_map=" + deathMapReady
            + ":treasure_map=" + treasureMapReady
            + ":dungeon_map=" + dungeonMapReady
            + ":portal_map=" + portalMapReady
            + ":chest_cache=" + chestCacheReady
            + ":player_build_style=" + playerBuildStyleReady
            + ":crafting_history=" + craftingHistoryReady
            + ":trade_history=" + tradeHistoryReady
            + ":farm_yield=" + farmYieldReady
            + ":combat_history=" + combatHistoryReady
            + ":exploration_log=" + explorationReady
            + ":weather_log=" + weatherReady
            + ":time_spent=" + timeSpentReady
            + ":favorite_location=" + favoriteReady
            + ":dangerous_location=" + dangerousReady
            + ":safe_location=" + safeReady
            + ":resource_hotspot=" + hotspotReady
            + ":animal_population=" + animalPopulationReady
            + ":villager_directory=" + villagerDirectoryReady
            + ":recipe_book=" + recipeBookReady
            + ":enchantment_log=" + enchantmentReady
            + ":potion_log=" + potionReady
            + ":tool_usage=" + toolUsageReady
            + ":block_placement=" + blockPlacementReady
            + ":player_command_log=" + playerCommandReady
            + ":companion_diary=" + diaryReady
            + ":milestone_log=" + milestoneReady
            + ":statistics_engine=" + statisticsReady
            + ":trend_analyzer=" + trendReady
            + ":pattern_matcher=" + patternReady
            + ":anomaly_detector=" + anomalyReady
            + ":correlation_finder=" + correlationReady
            + ":summary_writer=" + summaryReady
            + ":query_engine=" + queryEngineReady
            + ":index_builder=" + indexBuilderReady
            + ":garbage_collector=" + garbageCollectorReady
            + ":codegen=" + promoted
            + ":serialized=" + serialized;
    }

    public String getDebugInfo() {
        return "memory:debug:total=" + this.events.size()
            + ":recent=" + this.recentMemories.size()
            + ":spatial=" + indexSize(this.spatialIndex)
            + ":time=" + indexSize(this.timeIndex)
            + ":danger=" + indexSize(this.dangerZoneIndex)
            + ":teaching=" + findTeachings("").size()
            + ":skills=" + this.learnedSkills.size()
            + ":curriculum=" + this.curriculumObjectives.size()
            + ":codegen=" + this.generatedSkillDrafts.size()
            + ":search=" + buildMemorySearchReport("", 0L, latestGameTime(), null, 5)
            + ":narrative=" + buildMemoryNarrativeReport(latestGameTime())
            + ":emotion=" + buildMemoryEmotionCorrelationReport()
            + ":landmark=" + buildMemoryLandmarkAssociationReport(null)
            + ":daily=" + buildMemoryDailyDigestReport(latestGameTime())
            + ":weekly=" + buildMemoryWeeklyReport(latestGameTime())
            + ":profile=" + buildMemoryPlayerProfileReport(latestGameTime())
            + ":location=" + buildMemoryLocationHistoryReport()
            + ":item=" + buildMemoryItemTrackerReport()
            + ":mob=" + buildMemoryMobEncounterReport()
            + ":building=" + buildMemoryBuildingRecordReport()
            + ":achievement=" + buildMemoryAchievementReport()
            + ":skill_progress=" + buildMemorySkillProgressionReport(latestGameTime())
            + ":relationship=" + buildMemoryRelationshipJournalReport()
            + ":danger_map=" + buildMemoryDangerMapReport(null)
            + ":resource_map=" + buildMemoryResourceMapReport()
            + ":routine=" + buildMemoryRoutineReport(latestGameTime())
            + ":prediction=" + buildMemoryPredictionReport(latestGameTime())
            + ":importance=" + buildMemoryImportanceReport()
            + ":compression=" + buildMemoryCompressionReport()
            + ":export_import=" + buildMemoryExportImportReport()
            + ":visualization=" + buildMemoryVisualizationReport()
            + ":conflict=" + buildMemoryConflictReport()
            + ":priority=" + buildMemoryPriorityReport()
            + ":cluster=" + buildMemoryClusterReport()
            + ":biome_atlas=" + buildMemoryBiomeAtlasReport()
            + ":structure_atlas=" + buildMemoryStructureAtlasReport()
            + ":village_registry=" + buildMemoryVillageRegistryReport()
            + ":mob_spawn_map=" + buildMemoryMobSpawnMapReport()
            + ":death_map=" + buildMemoryDeathMapReport()
            + ":treasure_map=" + buildMemoryTreasureMapReport()
            + ":dungeon_map=" + buildMemoryDungeonMapReport()
            + ":portal_map=" + buildMemoryPortalMapReport()
            + ":chest_cache=" + buildMemoryChestContentCacheReport()
            + ":player_build_style=" + buildMemoryPlayerBuildStyleReport()
            + ":crafting_history=" + buildMemoryCraftingHistoryReport()
            + ":trade_history=" + buildMemoryTradeHistoryReport()
            + ":farm_yield=" + buildMemoryFarmYieldHistoryReport()
            + ":combat_history=" + buildMemoryCombatHistoryReport()
            + ":exploration_log=" + buildMemoryExplorationLogReport()
            + ":weather_log=" + buildMemoryWeatherLogReport()
            + ":time_spent=" + buildMemoryTimeSpentTrackerReport()
            + ":favorite_location=" + buildMemoryFavoriteLocationReport()
            + ":dangerous_location=" + buildMemoryDangerousLocationReport()
            + ":safe_location=" + buildMemorySafeLocationReport()
            + ":resource_hotspot=" + buildMemoryResourceHotspotReport()
            + ":animal_population=" + buildMemoryAnimalPopulationReport()
            + ":villager_directory=" + buildMemoryVillagerDirectoryReport()
            + ":recipe_book=" + buildMemoryRecipeBookReport()
            + ":enchantment_log=" + buildMemoryEnchantmentLogReport()
            + ":potion_log=" + buildMemoryPotionLogReport()
            + ":tool_usage=" + buildMemoryToolUsageLogReport()
            + ":block_placement=" + buildMemoryBlockPlacementLogReport()
            + ":player_command_log=" + buildMemoryPlayerCommandLogReport()
            + ":companion_diary=" + buildMemoryCompanionDiaryReport()
            + ":milestone_log=" + buildMemoryMilestoneLogReport()
            + ":statistics_engine=" + buildMemoryStatisticsEngineReport()
            + ":trend_analyzer=" + buildMemoryTrendAnalyzerReport()
            + ":pattern_matcher=" + buildMemoryPatternMatcherReport()
            + ":anomaly_detector=" + buildMemoryAnomalyDetectorReport()
            + ":correlation_finder=" + buildMemoryCorrelationFinderReport()
            + ":summary_writer=" + buildMemorySummaryWriterReport()
            + ":query_engine=" + buildMemoryQueryEngineReport()
            + ":index_builder=" + buildMemoryIndexBuilderReport()
            + ":garbage_collector=" + buildMemoryGarbageCollectorReport()
            + ":capacity=" + this.memoryCapacityManager.getCapacityStatus(this.events.size(), MAX_MEMORIES)
            + ":backup=" + (this.lastBackupGameTime == Long.MIN_VALUE ? "none" : this.lastBackupGameTime);
    }

    public NbtCompound migrate(NbtCompound oldData, int fromVersion, int toVersion) {
        return MemoryMigrator.migrate(oldData, fromVersion, toVersion);
    }

    public String dumpMemory() {
        return MemoryDumper.dumpMemory(this);
    }

    public String generateGrandReport(long currentTick) {
        return MemoryGrandReport.generateGrandReport(this, checkHealth(currentTick), checkAchievements(), getCurrentMood());
    }

    public int referenceCount(MemoryEvent event) {
        return event == null ? 0 : this.referenceCountsByMemoryId.getOrDefault(memoryId(event), 0);
    }

    public Set<String> tagsFor(MemoryEvent event) {
        if (event == null) {
            return Set.of();
        }
        return Set.copyOf(this.tagsByMemoryId.getOrDefault(memoryId(event), Set.of()));
    }

    private String normalizeBuiltStructureKey(String buildingId) {
        return buildingId == null ? "" : buildingId.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private void trimBuiltStructures() {
        if (this.builtStructures.size() <= MAX_STRUCTURE_SNAPSHOTS) {
            return;
        }
        String oldestKey = this.builtStructures.entrySet().stream()
            .min(Comparator.comparingLong(entry -> entry.getValue().recordedAtGameTime()))
            .map(Map.Entry::getKey)
            .orElse("");
        if (!oldestKey.isBlank()) {
            this.builtStructures.remove(oldestKey);
        }
    }

    private boolean shouldExpirePoi(PointOfInterestMemory poi, long currentGameTime) {
        if (poi == null || POI_NO_EXPIRE_KINDS.contains(poi.kind()) || poi.sightings() > 1) {
            return false;
        }
        return currentGameTime - poi.lastSeenGameTime() >= POI_EXPIRE_TICKS;
    }

    private void maybeExpirePois(long currentGameTime) {
        if (this.lastPoiExpireCheckTime != Long.MIN_VALUE
            && currentGameTime - this.lastPoiExpireCheckTime < POI_EXPIRE_CHECK_INTERVAL_TICKS) {
            return;
        }
        expireOldPois(currentGameTime);
        this.lastPoiExpireCheckTime = currentGameTime;
    }

    private void indexEvent(MemoryEvent event) {
        if (event == null || event.type() == null) {
            return;
        }
        this.eventTypeIndex.computeIfAbsent(event.type(), ignored -> new ArrayList<>()).add(event);
        if (event.position() != null) {
            long spatialKey = chunkKey(event.position());
            this.spatialIndex.computeIfAbsent(spatialKey, ignored -> new ArrayList<>()).add(event);
            ChunkPos dangerChunk = new ChunkPos(event.position());
            if (event.type() == MemoryEventType.HAZARD || classifyDanger(event) != DangerType.UNKNOWN) {
                this.dangerZoneIndex.computeIfAbsent(dangerChunk, ignored -> new ArrayList<>()).add(event);
            }
        }
        this.timeIndex.computeIfAbsent(event.gameTime(), ignored -> new ArrayList<>()).add(event);
        trimAuxiliaryIndices();
    }

    private void rebuildEventTypeIndex() {
        this.eventTypeIndex.clear();
        this.dangerZoneIndex.clear();
        this.spatialIndex.clear();
        this.timeIndex.clear();
        this.spatialMemoryIndex.clear();
        this.temporalMemoryIndex.clear();
        for (MemoryEvent event : this.events) {
            indexEvent(event);
            this.spatialMemoryIndex.indexByPosition(event);
            this.temporalMemoryIndex.indexByTime(event);
        }
        this.lastSpatialIndexRebuildTick = latestGameTime();
    }

    private Map<String, String> normalizePatternContext(Map<String, Object> context) {
        if (context == null || context.isEmpty()) {
            return Map.of();
        }
        Map<String, String> normalized = new LinkedHashMap<>();
        context.forEach((key, value) -> {
            String normalizedKey = safePatternToken(key);
            String normalizedValue = safePatternToken(value == null ? "" : String.valueOf(value));
            if (!normalizedKey.isBlank() && !normalizedValue.isBlank()) {
                normalized.put(normalizedKey, normalizedValue);
            }
        });
        return normalized;
    }

    private List<BlockPos> normalizeRouteWaypoints(BlockPos start, BlockPos end, List<BlockPos> waypoints) {
        List<BlockPos> normalized = new ArrayList<>();
        if (waypoints != null) {
            for (BlockPos waypoint : waypoints) {
                if (waypoint == null) {
                    continue;
                }
                BlockPos immutable = waypoint.toImmutable();
                if (normalized.isEmpty() || !normalized.getLast().equals(immutable)) {
                    normalized.add(immutable);
                }
            }
        }
        if (normalized.isEmpty()) {
            normalized.add(start.toImmutable());
            normalized.add(end.toImmutable());
        } else {
            if (!normalized.getFirst().equals(start)) {
                normalized.addFirst(start.toImmutable());
            }
            if (!normalized.getLast().equals(end)) {
                normalized.add(end.toImmutable());
            }
        }
        return List.copyOf(normalized);
    }

    private Optional<Integer> findExistingRouteIndex(BlockPos start, BlockPos end, String dimensionId) {
        for (int index = 0; index < this.cachedRoutes.size(); index++) {
            CachedRoute route = this.cachedRoutes.get(index);
            if (!route.dimensionId().equals(normalizeDimensionId(dimensionId))) {
                continue;
            }
            if (route.start().isWithinDistance(start, ROUTE_MATCH_TOLERANCE)
                && route.end().isWithinDistance(end, ROUTE_MATCH_TOLERANCE)) {
                return Optional.of(index);
            }
        }
        return Optional.empty();
    }

    private void trimRouteCache() {
        pruneExpiredRoutes(latestGameTime());
        while (totalRouteWaypoints() > MAX_TOTAL_WAYPOINTS || this.cachedRoutes.size() > MAX_CACHED_ROUTES) {
            Optional<Integer> removableIndex = this.cachedRoutes.stream()
                .filter(route -> !route.isFavorite())
                .min(Comparator.comparingLong(CachedRoute::createdTick))
                .map(this.cachedRoutes::indexOf);
            if (removableIndex.isEmpty()) {
                if (!this.cachedRoutes.isEmpty()) {
                    this.cachedRoutes.removeFirst();
                }
                break;
            }
            this.cachedRoutes.remove((int) removableIndex.get());
        }
    }

    private void pruneExpiredRoutes(long currentTick) {
        this.cachedRoutes.removeIf(route ->
            !route.isFavorite() && Math.max(0L, currentTick - route.createdTick()) > ROUTE_EXPIRE_TICKS
        );
    }

    private int totalRouteWaypoints() {
        return this.cachedRoutes.stream().mapToInt(CachedRoute::waypointCount).sum();
    }

    private static String normalizeRouteLabel(BlockPos start, BlockPos end, String label) {
        if (label != null && !label.isBlank()) {
            return label;
        }
        return formatPos(start) + "->" + formatPos(end);
    }

    private static String routeKey(BlockPos start, BlockPos end, String dimensionId) {
        return normalizeDimensionId(dimensionId) + ":" + formatPos(start) + "->" + formatPos(end);
    }

    private static String normalizeDimensionId(String dimensionId) {
        if (dimensionId == null || dimensionId.isBlank()) {
            return "unknown";
        }
        return dimensionId.toLowerCase(java.util.Locale.ROOT);
    }

    private static String summarizePatternContext(Map<String, String> context) {
        if (context == null || context.isEmpty()) {
            return "none";
        }
        return context.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(entry -> entry.getKey() + "=" + entry.getValue())
            .reduce((left, right) -> left + "," + right)
            .orElse("none");
    }

    private static String safePatternAction(String actionType) {
        return safePatternToken(actionType);
    }

    private static String safePatternToken(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.toLowerCase(java.util.Locale.ROOT)
            .replace("minecraft:", "")
            .replaceAll("[^a-z0-9_:=,.-]+", "_")
            .replaceAll("_+", "_")
            .replaceAll("^_|_$", "");
    }

    private static double patternSimilarity(String summary, Map<String, String> context) {
        if (summary == null || summary.isBlank()) {
            return 0.0D;
        }
        if (context == null || context.isEmpty()) {
            return summary.contains(":context=none") ? 1.0D : 0.0D;
        }
        int matches = 0;
        for (Map.Entry<String, String> entry : context.entrySet()) {
            if (summary.contains(entry.getKey() + "=" + entry.getValue())) {
                matches++;
            }
        }
        return matches / (double) context.size();
    }

    private void pruneLearnedSkills() {
        while (this.learnedSkills.size() > MAX_SKILL_LIBRARY_SIZE) {
            String removable = this.learnedSkills.values().stream()
                .min(Comparator
                    .comparingDouble(LearnedSkill::effectivenessScore)
                    .thenComparingLong(LearnedSkill::lastUsedTick))
                .map(LearnedSkill::name)
                .orElse(null);
            if (removable == null) {
                return;
            }
            this.learnedSkills.remove(removable);
        }
    }

    private void refreshCurriculumObjectives(String preferredCategory, long gameTime) {
        long safeTime = Math.max(0L, gameTime);
        String normalizedCategory = safePatternToken(preferredCategory);
        List<CurriculumObjective> refreshed = this.learnedSkills.values().stream()
            .filter(skill -> normalizedCategory.isBlank() || normalizedCategory.equals(skill.category()))
            .sorted(Comparator
                .comparingDouble((LearnedSkill skill) -> curriculumPriority(skill, safeTime))
                .reversed()
                .thenComparing(LearnedSkill::name))
            .limit(MAX_CURRICULUM_OBJECTIVES)
            .map(skill -> new CurriculumObjective(
                skill.name(),
                skill.category(),
                curriculumPriority(skill, safeTime),
                Math.max(0.0D, Math.min(1.0D, skill.successRate())),
                safeTime,
                "memory:curriculum:skill=" + skill.name() + ":category=" + skill.category(),
                Math.max(0, skill.validationFailureCount() - skill.validationSuccessCount())
            ))
            .toList();
        this.curriculumObjectives.clear();
        if (refreshed.isEmpty()) {
            this.curriculumObjectives.addLast(new CurriculumObjective(
                normalizedCategory.isBlank() ? "bootstrap_general" : "bootstrap_" + normalizedCategory,
                normalizedCategory.isBlank() ? "general" : normalizedCategory,
                1.0D,
                0.0D,
                safeTime,
                "memory:curriculum:bootstrap",
                0
            ));
        } else {
            refreshed.forEach(this.curriculumObjectives::addLast);
        }
    }

    private static double curriculumPriority(LearnedSkill skill, long gameTime) {
        if (skill == null) {
            return 0.0D;
        }
        double masteryGap = 1.0D - skill.successRate();
        double validationPressure = Math.min(0.4D, skill.validationFailureCount() / 10.0D);
        double inactivityBonus = skill.lastUsedTick() <= 0L ? 0.3D : Math.min(0.3D, Math.max(0L, gameTime - skill.lastUsedTick()) / (double) CURRICULUM_REVIEW_INTERVAL_TICKS * 0.05D);
        double dependencyBonus = Math.min(0.2D, skill.dependencies().size() * 0.05D);
        double usageBonus = skill.usageCount() <= 0 ? 0.2D : Math.min(0.2D, 1.0D / (double) skill.usageCount());
        return masteryGap + validationPressure + inactivityBonus + dependencyBonus + usageBonus;
    }

    private static double skillQueryScore(LearnedSkill skill, List<String> queryTokens) {
        if (skill == null) {
            return 0.0D;
        }
        if (queryTokens == null || queryTokens.isEmpty()) {
            return skill.effectivenessScore();
        }
        double score = 0.0D;
        for (String token : queryTokens) {
            if (token == null || token.isBlank()) {
                continue;
            }
            if (skill.name().contains(token)) {
                score += 1.5D;
            }
            if (skill.category().contains(token)) {
                score += 1.0D;
            }
            if (skill.descriptionCode().contains(token) || skill.sourceAction().contains(token)) {
                score += 0.75D;
            }
        }
        return score + skill.effectivenessScore();
    }

    private static boolean containsLocalizedText(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        for (int index = 0; index < value.length(); index++) {
            Character.UnicodeBlock block = Character.UnicodeBlock.of(value.charAt(index));
            if (block == Character.UnicodeBlock.HANGUL_SYLLABLES
                || block == Character.UnicodeBlock.HANGUL_JAMO
                || block == Character.UnicodeBlock.HANGUL_COMPATIBILITY_JAMO) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsFloatLiteralSuffix(String value) {
        if (value == null || value.length() < 2) {
            return false;
        }
        for (int index = 1; index < value.length(); index++) {
            char current = value.charAt(index);
            char previous = value.charAt(index - 1);
            if ((current == 'f' || current == 'F') && ((previous >= '0' && previous <= '9') || previous == '.')) {
                return true;
            }
        }
        return false;
    }

    private static String formatPos(BlockPos pos) {
        if (pos == null) {
            return "unknown";
        }
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private static String buildEnvironmentChangeSummary(String previousEnvCode, String currentEnvCode) {
        return ENVIRONMENT_CHANGE_PREFIX + previousEnvCode + "->" + currentEnvCode;
    }

    private static boolean isEnvironmentChangeSummary(String summary) {
        return summary != null && summary.startsWith(ENVIRONMENT_CHANGE_PREFIX);
    }

    private static MemoryEventType resolveMemoryEventType(String memoryType) {
        if (memoryType == null || memoryType.isBlank()) {
            return null;
        }
        String normalized = memoryType.toLowerCase(java.util.Locale.ROOT);
        MemoryEventType aliased = TYPE_ALIASES.get(normalized);
        if (aliased != null) {
            return aliased;
        }
        try {
            return MemoryEventType.valueOf(memoryType.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private int effectiveImportance(MemoryEvent event) {
        if (event == null) {
            return 0;
        }
        return this.decayedImportanceByMemoryId.getOrDefault(memoryId(event), event.importance());
    }

    private float scoredImportance(MemoryEvent event) {
        if (event == null) {
            return (float) 0.0D;
        }
        return this.scoredImportanceByMemoryId.getOrDefault(memoryId(event), this.memoryImportanceScorer.scoreImportance(event));
    }

    private void tagRecordedEvent(MemoryEvent event) {
        if (event == null) {
            return;
        }
        List<String> semanticTags = this.semanticTagIndex.autoTag(event);
        List<String> allTags = new ArrayList<>(MemoryTagger.inferTags(event));
        allTags.addAll(semanticTags);
        tagEvent(event, allTags);
        this.semanticTagIndex.indexMemory(event, semanticTags);
        this.semanticTagIndex.indexEvent(event, allTags);
    }

    private void incrementReference(MemoryEvent event) {
        trackAccess(event);
    }

    private void updateEmotionForEvent(MemoryEvent event) {
        if (event == null) {
            return;
        }
        this.emotionStateTracker.updateEmotion(
            EmotionTagger.tagEmotion(event),
            Math.max((float) 0.1D, event.importance() / (float) 5.0D)
        );
    }

    private int relatedEventCount(MemoryEvent event) {
        if (event == null || event.position() == null) {
            return 0;
        }
        return (int) this.events.stream()
            .filter(other -> other != event)
            .filter(other -> other.position() != null && other.position().isWithinDistance(event.position(), ASSOCIATION_RADIUS))
            .filter(other -> other.type() == event.type())
            .count();
    }

    private int verificationCount(MemoryEvent event) {
        if (event == null) {
            return 0;
        }
        return this.referenceCountsByMemoryId.getOrDefault(memoryId(event), 0) + Math.max(0, relatedEventCount(event) - 1);
    }

    private void linkRecentCause(MemoryEvent event) {
        if (event == null || event.position() == null) {
            return;
        }
        MemoryEvent cause = this.events.stream()
            .filter(other -> other != event)
            .filter(other -> other.position() != null && other.position().isWithinDistance(event.position(), 4.0D))
            .filter(other -> Math.max(0L, event.gameTime() - other.gameTime()) <= 20L)
            .max(Comparator.comparingLong(MemoryEvent::gameTime))
            .orElse(null);
        if (cause != null) {
            linkCause(memoryId(event), memoryId(cause));
        }
    }

    private MemoryEvent storeOrMergeEvent(MemoryEvent candidate) {
        MemoryEvent duplicate = this.memoryConsolidator.findBestDuplicate(this.events, candidate);
        if (duplicate == null) {
            MemoryEvent conflict = candidate.type() == MemoryEventType.EVALUATION
                ? this.events.stream()
                    .filter(existing -> existing.type() == candidate.type())
                    .filter(existing -> existing.position() != null && candidate.position() != null)
                    .filter(existing -> existing.position().equals(candidate.position()))
                    .filter(existing -> !existing.summary().equals(candidate.summary()))
                    .max(Comparator.comparingLong(MemoryEvent::gameTime))
                    .orElse(null)
                : null;
            if (conflict != null) {
                MemoryEvent resolved = this.memoryConflictResolver.resolveConflict(conflict, candidate, Math.max(latestGameTime(), candidate.gameTime()));
                int conflictIndex = this.events.indexOf(conflict);
                if (conflictIndex >= 0) {
                    this.events.set(conflictIndex, resolved);
                    return resolved;
                }
            }
            this.events.add(candidate);
            return candidate;
        }
        MemoryEvent merged = this.memoryConsolidator.mergeMemories(duplicate, candidate);
        int index = this.events.indexOf(duplicate);
        if (index >= 0) {
            this.events.set(index, merged);
        } else {
            this.events.add(merged);
        }
        return merged;
    }

    private void rebuildDerivedMemoryState() {
        this.derivedStateDirty = true;
    }

    private void ensureDerivedStateRebuilt() {
        if (!this.derivedStateDirty) {
            return;
        }
        this.derivedStateDirty = false;
        rebuildDerivedMemoryStateFull(false);
    }

    private void rebuildDerivedMemoryStateFull(boolean rebuildEmotion) {
        rebuildEventTypeIndex();
        this.tagsByMemoryId.clear();
        this.scoredImportanceByMemoryId.clear();
        this.semanticTagIndex.clear();
        this.spatialMemoryHeatmap.clear();
        this.memoryLinkGraph.clear();
        this.memoryPriorityQueue.clear();
        if (rebuildEmotion) {
            this.emotionStateTracker.clear();
        }
        for (MemoryEvent event : this.events) {
            tagRecordedEvent(event);
            float semanticBoost = this.memoryTypeClassifier.strengthenSemantic(event, relatedEventCount(event));
            float confidence = this.memoryConfidenceScorer.scoreConfidence(event, latestGameTime(), verificationCount(event));
            float scored = Math.min((float) 1.0D, this.memoryImportanceScorer.scoreImportance(event) + semanticBoost);
            this.scoredImportanceByMemoryId.put(memoryId(event), scored);
            this.memoryPriorityQueue.enqueue(event, scored + confidence);
            if (event.position() != null) {
                for (int i = 0; i < mergedEventCount(event); i++) {
                    this.spatialMemoryHeatmap.recordSpatialEvent(event.position(), semanticEventType(event));
                }
            }
            linkDerivedMemories(event);
            if (rebuildEmotion) {
                updateEmotionForEvent(event);
            }
        }
    }

    private boolean shouldRetainEvent(MemoryEvent event, long currentTick) {
        if (event == null) {
            return false;
        }
        return this.memoryImportanceScorer.shouldRetain(scoredImportance(event), Math.max(0L, currentTick - event.gameTime()));
    }

    private String semanticEventType(MemoryEvent event) {
        if (event == null) {
            return "";
        }
        List<String> semanticTags = this.semanticTagIndex.autoTag(event);
        return semanticTags.isEmpty() ? event.type().name().toLowerCase(java.util.Locale.ROOT) : semanticTags.getFirst();
    }

    private int mergedEventCount(MemoryEvent event) {
        if (event == null || event.summary() == null) {
            return 1;
        }
        String marker = ":merged=";
        int markerIndex = event.summary().lastIndexOf(marker);
        if (markerIndex < 0) {
            return 1;
        }
        try {
            return Math.max(1, Integer.parseInt(event.summary().substring(markerIndex + marker.length())));
        } catch (NumberFormatException ignored) {
            return 1;
        }
    }

    private void linkDerivedMemories(MemoryEvent event) {
        if (event == null) {
            return;
        }
        for (MemoryEvent other : this.events) {
            if (other == event) {
                continue;
            }
            if (event.position() != null && other.position() != null && other.position().isWithinDistance(event.position(), ASSOCIATION_RADIUS)) {
                this.memoryLinkGraph.linkMemories(event, other, MemoryLinkGraph.LINK_SPATIAL);
            }
            if (Math.abs(event.gameTime() - other.gameTime()) <= MemoryConsolidator.SIMILARITY_TIME_WINDOW_TICKS) {
                this.memoryLinkGraph.linkMemories(event, other, MemoryLinkGraph.LINK_TEMPORAL);
            }
        }
        this.memoryLinkGraph.autoLink(event, this.events);
    }

    private String poiNodeId(String kind, BlockPos position) {
        if (kind == null || kind.isBlank() || position == null) {
            return "";
        }
        return normalizeAssociationKey(kind) + "@" + position.asLong();
    }

    private String normalizePoiType(String kind) {
        if (kind == null || kind.isBlank()) {
            return PoiNetworkGraph.POI_TYPE_HOME;
        }
        return switch (normalizeAssociationKey(kind)) {
            case "mine", "cave", "shaft" -> PoiNetworkGraph.POI_TYPE_MINE;
            case "farm", "crop", "animal_pen" -> PoiNetworkGraph.POI_TYPE_FARM;
            default -> PoiNetworkGraph.POI_TYPE_HOME;
        };
    }

    private void rebuildPoiNetworkGraph() {
        this.poiNetworkGraph.clear();
        for (PointOfInterestMemory poi : this.pointsOfInterest) {
            this.poiNetworkGraph.addPoi(poiNodeId(poi.kind(), poi.position()), poi.position(), normalizePoiType(poi.kind()));
        }
    }

    private static String memoryId(MemoryEvent event) {
        if (event == null) {
            return "";
        }
        return event.type().name() + ":" + event.gameTime() + ":" + event.summary();
    }

    private static long chunkKey(BlockPos pos) {
        long chunkX = Math.floorDiv(pos.getX(), VISITED_CHUNK_RESOLUTION);
        long chunkZ = Math.floorDiv(pos.getZ(), VISITED_CHUNK_RESOLUTION);
        return (chunkX << 32) ^ (chunkZ & 0xffffffffL);
    }

    private static String normalizeAssociationKey(String itemId) {
        return itemId.toLowerCase(java.util.Locale.ROOT).replace("minecraft:", "");
    }

    private static double horizontalDistance(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static String extractGatheredItemId(String summary) {
        if (summary == null || summary.isBlank()) {
            return "";
        }
        String marker = "item=";
        int index = summary.indexOf(marker);
        if (index < 0) {
            return "";
        }
        int start = index + marker.length();
        int end = summary.indexOf(':', start);
        if (end < 0) {
            end = summary.length();
        }
        return summary.substring(start, end);
    }

    private String extractPlannerKey(String summary) {
        String trimmed = summary.replace("Planner selected: ", "");
        return trimmed.split("\\|")[0].trim();
    }

    private boolean matchesAnyPrefix(String key, String... prefixes) {
        if (prefixes == null || prefixes.length == 0) {
            return true;
        }
        for (String prefix : prefixes) {
            if (prefix != null && !prefix.isBlank() && key.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private String summarizeCounters(Map<String, TrendCounter> counters, int limit) {
        return counters.entrySet().stream()
            .filter(entry -> entry.getValue().attempts() > 0)
            .sorted(Comparator
                .comparingInt((Map.Entry<String, TrendCounter> entry) -> entry.getValue().attempts())
                .reversed()
                .thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> entry.getKey() + "=" + entry.getValue().successes + "S/" + entry.getValue().failures + "F")
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    private static final class TrendCounter {
        private int successes;
        private int failures;

        private int attempts() {
            return this.successes + this.failures;
        }
    }

    private record TimedEvent(String type, String detail, long tick) {
    }

    private void replaceEvents(List<MemoryEvent> retained) {
        List<MemoryEvent> removed = this.events.stream()
            .filter(event -> retained == null || !retained.contains(event))
            .toList();
        this.events.clear();
        if (retained != null) {
            this.events.addAll(retained);
        }
        rebuildDerivedMemoryStateFull(true);
        decayImportance(latestGameTime());
        rebuildRecentMemories();
        removed.forEach(this::notifyMemoryRemoved);
    }

    private void recordIntelligenceStatus(String summary, long gameTick) {
        if (summary == null || summary.isBlank()) {
            return;
        }
        boolean duplicateRecent = this.events.stream()
            .filter(event -> event.type() == MemoryEventType.EVALUATION)
            .filter(event -> summary.equals(event.summary()))
            .anyMatch(event -> Math.max(0L, gameTick - event.gameTime()) <= MEMORY_INTELLIGENCE_TICK_INTERVAL);
        if (!duplicateRecent) {
            record(MemoryEventType.EVALUATION, summary, 2, gameTick, null);
        }
    }

    private long latestGameTime() {
        return this.events.stream().mapToLong(MemoryEvent::gameTime).max().orElse(0L);
    }

    private void updateRecentMemories(MemoryEvent event) {
        if (event == null) {
            return;
        }
        removeFromRecentMemories(event);
        this.recentMemories.addFirst(event);
        while (this.recentMemories.size() > RECENT_BUFFER_SIZE) {
            this.recentMemories.removeLast();
        }
    }

    private void rebuildRecentMemories() {
        this.recentMemories.clear();
        this.events.stream()
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(RECENT_BUFFER_SIZE)
            .forEach(this.recentMemories::addLast);
    }

    private void removeFromRecentMemories(MemoryEvent event) {
        if (event == null) {
            return;
        }
        this.recentMemories.removeIf(candidate -> candidate.equals(event));
    }

    private void notifyMemoryAdded(MemoryEvent event) {
        if (event == null) {
            return;
        }
        for (MemoryListener listener : List.copyOf(this.memoryListeners)) {
            listener.onMemoryAdded(event);
        }
    }

    private void notifyMemoryRemoved(MemoryEvent event) {
        if (event == null) {
            return;
        }
        for (MemoryListener listener : List.copyOf(this.memoryListeners)) {
            listener.onMemoryRemoved(event);
        }
    }

    private boolean isTeachingEvent(MemoryEvent event) {
        return event != null
            && (event.type() == MemoryEventType.DEMONSTRATION || event.summary().startsWith(TEACHING_SUMMARY_PREFIX));
    }

    private boolean isProtectedEvent(MemoryEvent event) {
        if (event == null) {
            return false;
        }
        String summary = event.summary() == null ? "" : event.summary().toLowerCase(java.util.Locale.ROOT);
        return isTeachingEvent(event) || summary.contains("death") || summary.contains("near_death");
    }

    private void tagPoiLabel(BlockPos poi, String prefix, String tagValue) {
        if (poi == null || tagValue == null || tagValue.isBlank()) {
            return;
        }
        int index = findPoiIndexByPosition(poi);
        String token = safePatternToken(tagValue);
        if (index < 0 || token.isBlank()) {
            return;
        }
        PointOfInterestMemory existing = this.pointsOfInterest.get(index);
        String marker = prefix + token;
        String updatedLabel = existing.label().contains(marker)
            ? existing.label()
            : existing.label() + "|" + marker;
        this.pointsOfInterest.set(index, existing.refresh(Math.max(existing.lastSeenGameTime(), latestGameTime()), updatedLabel));
        record(MemoryEventType.EVALUATION, "memory:poi_tag:" + marker + ":pos=" + formatPos(poi), 2, latestGameTime(), poi);
    }

    private int findPoiIndexByPosition(BlockPos position) {
        if (position == null) {
            return -1;
        }
        for (int i = 0; i < this.pointsOfInterest.size(); i++) {
            if (this.pointsOfInterest.get(i).position().equals(position)) {
                return i;
            }
        }
        return -1;
    }

    private void trimAuxiliaryIndices() {
        trimIndexMap(this.spatialIndex);
        trimIndexMap(this.dangerZoneIndex);
        while (indexSize(this.timeIndex) > MAX_INDEX_SIZE && !this.timeIndex.isEmpty()) {
            this.timeIndex.pollFirstEntry();
        }
    }

    private void ensureFreshIndices() {
        long latestTick = latestGameTime();
        if (this.lastSpatialIndexRebuildTick == Long.MIN_VALUE || latestTick - this.lastSpatialIndexRebuildTick >= SPATIAL_INDEX_REBUILD_INTERVAL) {
            rebuildEventTypeIndex();
        }
    }

    private static void trimIndexMap(Map<?, List<MemoryEvent>> index) {
        while (indexSize(index) > MAX_INDEX_SIZE && !index.isEmpty()) {
            Object oldestKey = index.entrySet().stream()
                .min(Comparator.comparingLong(entry -> entry.getValue().stream()
                    .mapToLong(MemoryEvent::gameTime)
                    .min()
                    .orElse(Long.MAX_VALUE)))
                .map(Map.Entry::getKey)
                .orElse(null);
            if (oldestKey == null) {
                return;
            }
            index.remove(oldestKey);
        }
    }

    private static int indexSize(Map<?, ? extends List<MemoryEvent>> index) {
        return index.values().stream().mapToInt(List::size).sum();
    }

    public record BuiltStructureSnapshot(
        String buildingId,
        BlockPos origin,
        List<BlockPlacement> blocks,
        long recordedAtGameTime
    ) {
    }

    private record CompanionSession(CompanionEntity companion, long lastSeenTick) {
    }
}
