package dev.aicompanion.mod.task.longterm;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import dev.aicompanion.mod.task.event.TaskEventBus;
import dev.aicompanion.mod.task.learning.LearningEngine;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class LongTermGoalManager {
    public static final int MAX_ACTIVE_GOALS = 5;
    private static final long GOAL_CHECK_INTERVAL = 400L;
    private static final double TIER_UPGRADE_PRIORITY = 0.8D;
    private static final int FULL_SET_PIECES = 4;
    private static final double HOUSE_GOAL_PRIORITY = 0.7D;
    private static final int MIN_ROOM_SIZE = 16;
    private static final int MIN_LIGHT_LEVEL = 8;
    private static final double NETHER_PREP_PRIORITY = 0.6D;
    private static final int OBSIDIAN_NEEDED = 10;
    private static final int NETHER_FOOD_MIN = 32;
    private static final double EMERALD_GOAL_PRIORITY = 0.4D;
    private static final int MIN_EMERALD_TARGET = 16;
    private static final double TARGET_MULTIPLIER = 2.0D;
    private static final double FARM_GOAL_PRIORITY = 0.5D;
    private static final int MIN_CROP_TYPES = 3;
    private static final double FARM_EXPANSION_RATIO = 1.5D;
    private static final long PROGRESS_CHECK_INTERVAL = 24000L;
    private static final int PROGRESS_STALE_DAYS = 5;
    private static final double MILESTONE_25 = 0.25D;
    private static final double MILESTONE_50 = 0.5D;
    private static final double MILESTONE_75 = 0.75D;
    private static final long SUGGESTION_COOLDOWN_TICKS = 6000L;
    private static final int MIN_GOALS_FOR_SUGGEST = 0;
    private static final int MAX_SUGGESTIONS = 3;
    private static final String NBT_KEY_GOALS = "long_term_goals";
    private static final String NBT_KEY_COMPLETED = "completed_goals";
    private static final int MAX_COMPLETED_HISTORY = 20;
    private static final long REPRIORITIZE_INTERVAL = 2400L;
    private static final double DANGER_PRIORITY_BOOST = 0.3D;
    private static final double DANGER_INTERRUPT_THRESHOLD = 0.7D;
    private static final double RESOURCE_PRIORITY_BOOST = 0.15D;
    private static final int STALE_DAYS_THRESHOLD = 5;
    private static final double ABANDON_PROGRESS_MIN = 0.1D;
    private static final double GOAL_ROUTINE_BONUS = 0.25D;
    private static final int PROGRESS_BAR_SEGMENTS = 10;
    private static final double ENDER_PREP_PRIORITY = 0.5D;
    private static final int BLAZE_ROD_MIN = 7;
    private static final int ENDER_PEARL_MIN = 12;
    private static final double BEACON_GOAL_PRIORITY = 0.3D;
    private static final int WITHER_SKULL_NEEDED = 3;
    private static final double VILLAGE_GOAL_PRIORITY = 0.4D;
    private static final int MIN_VILLAGER_COUNT = 3;
    private static final double SELF_SUFFICIENT_PRIORITY = 0.55D;
    private static final int FOOD_AUTO_THRESHOLD = 64;
    private static final int WEAPON_AUTO_THRESHOLD = 2;
    private static final long CONFLICT_CHECK_INTERVAL = 1200L;
    private static final double RESOURCE_SPLIT_RATIO = 0.6D;
    private static final double SYNERGY_BONUS = 0.15D;
    private static final int PREDICTION_MIN_DAYS = 2;
    private static final double PREDICTION_SMOOTHING = 0.3D;
    private static final double PLAYER_GOAL_PRIORITY = 1.0D;
    private static final double EASY_THRESHOLD = 0.3D;
    private static final double MEDIUM_THRESHOLD = 0.6D;
    private static final double HARD_THRESHOLD = 0.85D;
    private static final int MAX_GOALS_PER_CATEGORY = 2;
    private static final int HISTORY_MAX_SIZE = 50;
    private static final long AUTO_COMPLETE_CHECK_INTERVAL = 200L;
    private static final int FAILURE_ANALYSIS_DEPTH = 3;
    private static final boolean GOAL_ITEM_PROTECT_FLAG = true;
    private static final long FAST_PROGRESS_INTERVAL = 2400L;
    private static final long SLOW_PROGRESS_INTERVAL = 12000L;
    private static final double FAST_THRESHOLD = 0.05D;
    private static final double NEAR_COMPLETE_THRESHOLD = 0.9D;
    private static final double STAGNANT_THRESHOLD = 0.02D;
    private static final long GOAL_TICK_STAGGER = 10L;
    private static final int DIAMOND_SET_TOTAL = 6;
    private static final double ROOM_WEIGHT = 0.3D;
    private static final double FURNITURE_WEIGHT = 0.2D;
    private static final double LIGHTING_WEIGHT = 0.2D;
    private static final double SIZE_WEIGHT = 0.3D;
    private static final int NETHER_CHECK_ITEMS = 4;
    private static final double CHEST_SCAN_RADIUS = 16.0D;
    private static final int TARGET_FARMLAND = 162;
    private static final int TARGET_CROP_TYPES = 4;
    private static final int TARGET_ANIMALS = 10;
    private static final long CHAIN_SUGGEST_DELAY_TICKS = 1200L;
    private static final int MAX_TEMPLATES = 20;
    private static final int SNAPSHOT_INTERVAL_DAYS = 1;
    private static final int SNAPSHOT_HISTORY = 7;
    private static final String GOAL_CONTEXT_KEY = "active_goals";
    private static final long NOTIFICATION_COOLDOWN = 1200L;
    private static final double IMPORTANCE_THRESHOLD = 0.3D;
    private static final double EXPLORATION_DIRECTION_WEIGHT = 0.4D;
    private static final double ABANDON_RECONSIDER_THRESHOLD = 0.8D;
    private static final double ABANDON_ACCEPT_THRESHOLD = 0.5D;
    private static final double GOAL_MEMORY_PROGRESS_DELTA = 0.05D;
    private static final long COMPETITION_CHECK_INTERVAL = 2400L;
    private static final long DISCOVERY_TO_GOAL_DELAY = 200L;
    private static final double CONFIDENCE_DIFFICULTY_WEIGHT = 0.2D;
    private static final String EVENT_KEY_PREFIX = "goal_event_";
    private static final boolean KEEP_HISTORY_ON_DEATH = true;
    private static final String ACTIVE_KEY = "ActiveGoal";
    private static final String QUEUED_KEY = "QueuedGoals";
    private static final String COMPLETED_KEY = "CompletedGoals";
    private static final String ARCHIVED_KEY = "ArchivedGoals";
    private static final String SNAPSHOT_KEY = "Snapshots";
    private static final String FAILURE_KEY = "Failures";
    private static final String NOTIFICATION_KEY = "Notifications";
    private static final String TEMPLATE_KEY = "Templates";
    private static final String BADGES_KEY = "Badges";
    private static final String LAST_GOAL_CHECK_KEY = "LastGoalCheck";
    private static final String LAST_PROGRESS_CHECK_KEY = "LastProgressCheck";
    private static final String LAST_REPRIORITIZE_KEY = "LastReprioritize";
    private static final String LAST_CONFLICT_KEY = "LastConflictCheck";
    private static final String LAST_AUTOCOMPLETE_KEY = "LastAutoCompleteCheck";
    private static final String LAST_SUGGESTION_KEY = "LastSuggestionTick";
    private static final String LAST_COMPETITION_KEY = "LastCompetitionCheck";
    private static final String ACHIEVEMENT_LEVEL_KEY = "AchievementLevel";
    private static final String LAST_EVENT_CODE_KEY = "LastEventCode";

    private final List<LongTermGoal> queuedGoals = new ArrayList<>();
    private final List<LongTermGoal> completedGoals = new ArrayList<>();
    private final List<LongTermGoal> archivedGoals = new ArrayList<>();
    private final Map<String, List<ProgressSnapshot>> progressSnapshots = new LinkedHashMap<>();
    private final Map<String, GoalFailureAnalysis> failureAnalyses = new LinkedHashMap<>();
    private final Map<String, Long> lastNotificationTicks = new LinkedHashMap<>();
    private final Map<String, GoalTemplate> templates = new LinkedHashMap<>();
    private final Deque<String> achievementBadges = new ArrayDeque<>();
    private final TaskEventBus eventBus = new TaskEventBus();
    private final ResourcePlanner resourcePlanner = new ResourcePlanner();
    private final GoalCompletionReporter completionReporter = new GoalCompletionReporter();
    private final LongTermGoalDecomposer decomposer = new LongTermGoalDecomposer();

    private LongTermGoal activeGoal;
    private long lastGoalCheckTick = Long.MIN_VALUE;
    private long lastProgressCheckTick = Long.MIN_VALUE;
    private long lastReprioritizeTick = Long.MIN_VALUE;
    private long lastConflictCheckTick = Long.MIN_VALUE;
    private long lastAutoCompleteCheckTick = Long.MIN_VALUE;
    private long lastSuggestionTick = Long.MIN_VALUE;
    private long lastCompetitionCheckTick = Long.MIN_VALUE;
    private int achievementLevel;
    private String lastEventCode = "";
    private String lastLearningDomain = "";
    private double lastLearningConfidence = 0.5D;
    private double lastLearningPriorityAdjustment;

    public LongTermGoalManager() {
        initializeTemplates();
    }

    public record GoalStep(String key, String actionId, String target, int targetCount, List<String> dependencies, boolean completed) {
        public GoalStep {
            key = sanitize(key);
            actionId = actionId == null ? "" : actionId;
            target = sanitize(target);
            targetCount = Math.max(1, targetCount);
            dependencies = dependencies == null ? List.of() : List.copyOf(dependencies);
        }

        public GoalStep complete() {
            return new GoalStep(this.key, this.actionId, this.target, this.targetCount, this.dependencies, true);
        }

        NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putString("Key", this.key);
            nbt.putString("ActionId", this.actionId);
            nbt.putString("Target", this.target);
            nbt.putInt("TargetCount", this.targetCount);
            nbt.putBoolean("Completed", this.completed);
            NbtList dependenciesNbt = new NbtList();
            for (String dependency : this.dependencies) {
                dependenciesNbt.add(net.minecraft.nbt.NbtString.of(dependency));
            }
            nbt.put("Dependencies", dependenciesNbt);
            return nbt;
        }

        static GoalStep fromNbt(NbtCompound nbt) {
            List<String> dependencies = new ArrayList<>();
            for (NbtElement element : nbt.getList("Dependencies", NbtElement.STRING_TYPE)) {
                dependencies.add(element.asString());
            }
            return new GoalStep(
                nbt.getString("Key"),
                nbt.getString("ActionId"),
                nbt.getString("Target"),
                nbt.getInt("TargetCount"),
                dependencies,
                nbt.getBoolean("Completed")
            );
        }
    }

    public enum GoalCategory {
        EQUIPMENT,
        BUILDING,
        EXPLORATION,
        ECONOMY,
        COMBAT,
        FARMING,
        SURVIVAL
    }

    public enum GoalDifficulty {
        EASY,
        MEDIUM,
        HARD,
        EPIC
    }

    public record LongTermGoal(
        String id,
        String goalType,
        String target,
        int targetCount,
        int currentCount,
        long startTick,
        double priorityScore,
        GoalCategory category,
        GoalDifficulty difficulty,
        String source,
        long targetDay,
        List<GoalStep> subGoals,
        double measuredProgress,
        long lastProgressTick,
        int milestoneMask,
        String explorationHint,
        String protectedResourceKey,
        String statusCode,
        String competingMetric
    ) {
        public LongTermGoal {
            id = id == null || id.isBlank() ? UUID.randomUUID().toString() : id;
            goalType = sanitize(goalType);
            target = sanitize(target);
            targetCount = Math.max(1, targetCount);
            currentCount = Math.max(0, currentCount);
            startTick = Math.max(0L, startTick);
            priorityScore = Math.max(0.0D, priorityScore);
            category = category == null ? inferCategory(goalType, target) : category;
            difficulty = difficulty == null ? inferDifficulty(targetCount, priorityScore) : difficulty;
            source = sanitize(source);
            targetDay = Math.max(0L, targetDay);
            subGoals = subGoals == null ? List.of() : List.copyOf(subGoals);
            measuredProgress = clamp(measuredProgress);
            lastProgressTick = Math.max(0L, lastProgressTick);
            milestoneMask = Math.max(0, milestoneMask);
            explorationHint = sanitize(explorationHint);
            protectedResourceKey = sanitize(protectedResourceKey);
            statusCode = statusCode == null ? "" : statusCode;
            competingMetric = sanitize(competingMetric);
        }

        public LongTermGoal(String goalType, String target, int targetCount, int currentCount, long startTick) {
            this(
                UUID.randomUUID().toString(),
                goalType,
                target,
                targetCount,
                currentCount,
                startTick,
                defaultPriority(goalType, target),
                inferCategory(goalType, target),
                inferDifficulty(targetCount, defaultPriority(goalType, target)),
                "auto",
                0L,
                List.of(),
                targetCount <= 0 ? 0.0D : Math.max(0.0D, Math.min(1.0D, currentCount / (double) targetCount)),
                startTick,
                0,
                "",
                defaultProtectedResource(target),
                "",
                ""
            );
        }

        public LongTermGoal withProgress(int amount) {
            int updated = Math.min(this.targetCount, this.currentCount + Math.max(0, amount));
            return withMeasuredProgress(updated, updated / (double) Math.max(1, this.targetCount), this.lastProgressTick);
        }

        public LongTermGoal withMeasuredProgress(int currentCount, double progress, long tick) {
            return new LongTermGoal(
                this.id,
                this.goalType,
                this.target,
                this.targetCount,
                Math.min(this.targetCount, Math.max(0, currentCount)),
                this.startTick,
                this.priorityScore,
                this.category,
                this.difficulty,
                this.source,
                this.targetDay,
                this.subGoals,
                clamp(progress),
                Math.max(this.startTick, tick),
                this.milestoneMask,
                this.explorationHint,
                this.protectedResourceKey,
                this.statusCode,
                this.competingMetric
            );
        }

        public LongTermGoal withPriority(double priorityScore) {
            return new LongTermGoal(
                this.id,
                this.goalType,
                this.target,
                this.targetCount,
                this.currentCount,
                this.startTick,
                priorityScore,
                this.category,
                this.difficulty,
                this.source,
                this.targetDay,
                this.subGoals,
                this.measuredProgress,
                this.lastProgressTick,
                this.milestoneMask,
                this.explorationHint,
                this.protectedResourceKey,
                this.statusCode,
                this.competingMetric
            );
        }

        public LongTermGoal withStatus(String statusCode) {
            return new LongTermGoal(
                this.id,
                this.goalType,
                this.target,
                this.targetCount,
                this.currentCount,
                this.startTick,
                this.priorityScore,
                this.category,
                this.difficulty,
                this.source,
                this.targetDay,
                this.subGoals,
                this.measuredProgress,
                this.lastProgressTick,
                this.milestoneMask,
                this.explorationHint,
                this.protectedResourceKey,
                statusCode,
                this.competingMetric
            );
        }

        public LongTermGoal withSubGoals(List<GoalStep> subGoals) {
            return new LongTermGoal(
                this.id,
                this.goalType,
                this.target,
                this.targetCount,
                this.currentCount,
                this.startTick,
                this.priorityScore,
                this.category,
                this.difficulty,
                this.source,
                this.targetDay,
                subGoals,
                this.measuredProgress,
                this.lastProgressTick,
                this.milestoneMask,
                this.explorationHint,
                this.protectedResourceKey,
                this.statusCode,
                this.competingMetric
            );
        }

        public LongTermGoal withMilestoneMask(int milestoneMask) {
            return new LongTermGoal(
                this.id,
                this.goalType,
                this.target,
                this.targetCount,
                this.currentCount,
                this.startTick,
                this.priorityScore,
                this.category,
                this.difficulty,
                this.source,
                this.targetDay,
                this.subGoals,
                this.measuredProgress,
                this.lastProgressTick,
                milestoneMask,
                this.explorationHint,
                this.protectedResourceKey,
                this.statusCode,
                this.competingMetric
            );
        }

        public LongTermGoal withTargetDay(long targetDay) {
            return new LongTermGoal(
                this.id,
                this.goalType,
                this.target,
                this.targetCount,
                this.currentCount,
                this.startTick,
                this.priorityScore,
                this.category,
                this.difficulty,
                this.source,
                targetDay,
                this.subGoals,
                this.measuredProgress,
                this.lastProgressTick,
                this.milestoneMask,
                this.explorationHint,
                this.protectedResourceKey,
                this.statusCode,
                this.competingMetric
            );
        }

        public LongTermGoal withSource(String source) {
            return new LongTermGoal(
                this.id,
                this.goalType,
                this.target,
                this.targetCount,
                this.currentCount,
                this.startTick,
                this.priorityScore,
                this.category,
                this.difficulty,
                source,
                this.targetDay,
                this.subGoals,
                this.measuredProgress,
                this.lastProgressTick,
                this.milestoneMask,
                this.explorationHint,
                this.protectedResourceKey,
                this.statusCode,
                this.competingMetric
            );
        }

        public LongTermGoal withDifficulty(GoalDifficulty difficulty) {
            return new LongTermGoal(
                this.id,
                this.goalType,
                this.target,
                this.targetCount,
                this.currentCount,
                this.startTick,
                this.priorityScore,
                this.category,
                difficulty == null ? this.difficulty : difficulty,
                this.source,
                this.targetDay,
                this.subGoals,
                this.measuredProgress,
                this.lastProgressTick,
                this.milestoneMask,
                this.explorationHint,
                this.protectedResourceKey,
                this.statusCode,
                this.competingMetric
            );
        }

        public boolean isComplete() {
            return this.currentCount >= this.targetCount || this.measuredProgress >= 1.0D;
        }

        public NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putString("Id", this.id);
            nbt.putString("GoalType", this.goalType);
            nbt.putString("Target", this.target);
            nbt.putInt("TargetCount", this.targetCount);
            nbt.putInt("CurrentCount", this.currentCount);
            nbt.putLong("StartTick", this.startTick);
            nbt.putDouble("PriorityScore", this.priorityScore);
            nbt.putString("Category", this.category.name());
            nbt.putString("Difficulty", this.difficulty.name());
            nbt.putString("Source", this.source);
            nbt.putLong("TargetDay", this.targetDay);
            nbt.putDouble("MeasuredProgress", this.measuredProgress);
            nbt.putLong("LastProgressTick", this.lastProgressTick);
            nbt.putInt("MilestoneMask", this.milestoneMask);
            nbt.putString("ExplorationHint", this.explorationHint);
            nbt.putString("ProtectedResourceKey", this.protectedResourceKey);
            nbt.putString("StatusCode", this.statusCode);
            nbt.putString("CompetingMetric", this.competingMetric);
            NbtList subGoalsNbt = new NbtList();
            for (GoalStep step : this.subGoals) {
                subGoalsNbt.add(step.toNbt());
            }
            nbt.put("SubGoals", subGoalsNbt);
            return nbt;
        }

        public static LongTermGoal fromNbt(NbtCompound nbt) {
            List<GoalStep> subGoals = new ArrayList<>();
            for (NbtElement element : nbt.getList("SubGoals", NbtElement.COMPOUND_TYPE)) {
                subGoals.add(GoalStep.fromNbt((NbtCompound) element));
            }
            return new LongTermGoal(
                nbt.getString("Id"),
                nbt.getString("GoalType"),
                nbt.getString("Target"),
                nbt.getInt("TargetCount"),
                nbt.getInt("CurrentCount"),
                nbt.getLong("StartTick"),
                nbt.contains("PriorityScore") ? nbt.getDouble("PriorityScore") : defaultPriority(nbt.getString("GoalType"), nbt.getString("Target")),
                parseCategory(nbt.getString("Category")),
                parseDifficulty(nbt.getString("Difficulty")),
                nbt.getString("Source"),
                nbt.getLong("TargetDay"),
                subGoals,
                nbt.contains("MeasuredProgress") ? nbt.getDouble("MeasuredProgress") : 0.0D,
                nbt.getLong("LastProgressTick"),
                nbt.getInt("MilestoneMask"),
                nbt.getString("ExplorationHint"),
                nbt.getString("ProtectedResourceKey"),
                nbt.getString("StatusCode"),
                nbt.getString("CompetingMetric")
            );
        }
    }

    public record ProgressSnapshot(long day, double progress, double delta, String statusCode) {
        NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putLong("Day", this.day);
            nbt.putDouble("Progress", this.progress);
            nbt.putDouble("Delta", this.delta);
            nbt.putString("Status", this.statusCode == null ? "" : this.statusCode);
            return nbt;
        }

        static ProgressSnapshot fromNbt(NbtCompound nbt) {
            return new ProgressSnapshot(nbt.getLong("Day"), nbt.getDouble("Progress"), nbt.getDouble("Delta"), nbt.getString("Status"));
        }
    }

    public record GoalFailureAnalysis(String goalId, String cause, String detail, long day) {
        NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putString("GoalId", this.goalId);
            nbt.putString("Cause", this.cause);
            nbt.putString("Detail", this.detail);
            nbt.putLong("Day", this.day);
            return nbt;
        }

        static GoalFailureAnalysis fromNbt(NbtCompound nbt) {
            return new GoalFailureAnalysis(nbt.getString("GoalId"), nbt.getString("Cause"), nbt.getString("Detail"), nbt.getLong("Day"));
        }
    }

    public record GoalTemplate(String key, String goalType, String target, int targetCount, GoalCategory category, double priority) {
        LongTermGoal instantiate(long tick, String source, int dynamicTarget) {
            int resolvedTarget = Math.max(1, dynamicTarget > 0 ? dynamicTarget : this.targetCount);
            return new LongTermGoal(this.goalType, this.target, resolvedTarget, 0, tick)
                .withPriority(this.priority)
                .withSource(source)
                .withSubGoals(List.of());
        }

        NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putString("Key", this.key);
            nbt.putString("GoalType", this.goalType);
            nbt.putString("Target", this.target);
            nbt.putInt("TargetCount", this.targetCount);
            nbt.putString("Category", this.category.name());
            nbt.putDouble("Priority", this.priority);
            return nbt;
        }

        static GoalTemplate fromNbt(NbtCompound nbt) {
            return new GoalTemplate(
                nbt.getString("Key"),
                nbt.getString("GoalType"),
                nbt.getString("Target"),
                nbt.getInt("TargetCount"),
                parseCategory(nbt.getString("Category")),
                nbt.getDouble("Priority")
            );
        }
    }

    public void tick(CompanionEntity companion) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld world)) {
            return;
        }
        long gameTime = world.getTime();
        if (gameTime - this.lastGoalCheckTick < GOAL_TICK_STAGGER) {
            return;
        }
        this.lastGoalCheckTick = gameTime;
        promoteNextGoal();
        maybeGenerateAutomaticGoals(companion, world);
        if (gameTime - this.lastProgressCheckTick >= PROGRESS_CHECK_INTERVAL || this.lastProgressCheckTick == Long.MIN_VALUE) {
            this.lastProgressCheckTick = gameTime;
            updateGoalProgress(companion, world);
        }
        if (gameTime - this.lastAutoCompleteCheckTick >= AUTO_COMPLETE_CHECK_INTERVAL) {
            this.lastAutoCompleteCheckTick = gameTime;
            autoCompleteSubGoals(companion, world);
        }
        if (gameTime - this.lastReprioritizeTick >= REPRIORITIZE_INTERVAL) {
            this.lastReprioritizeTick = gameTime;
            reprioritizeGoals(companion, world);
        }
        if (gameTime - this.lastConflictCheckTick >= CONFLICT_CHECK_INTERVAL) {
            this.lastConflictCheckTick = gameTime;
            resolveConflictsAndSynergies(companion, world);
        }
        if (gameTime - this.lastCompetitionCheckTick >= COMPETITION_CHECK_INTERVAL) {
            this.lastCompetitionCheckTick = gameTime;
            evaluateCompetition(companion, world);
        }
        maybeAbandonStaleGoals(companion, world);
        maybeSuggestGoals(companion, world);
        applyLearningConfidence(companion);
        publishGoalContext(companion);
        syncGoalMemory(companion, gameTime);
    }

    public void setGoal(LongTermGoal goal) {
        if (goal == null) {
            return;
        }
        LongTermGoal enriched = enrichGoal(goal);
        if (this.activeGoal == null) {
            this.activeGoal = enriched;
            emitEvent("created", enriched.id(), 0L);
            return;
        }
        registerGoal(enriched);
    }

    public Optional<LongTermGoal> getActiveGoal() {
        return Optional.ofNullable(this.activeGoal);
    }

    public List<LongTermGoal> getCompletedGoals() {
        return List.copyOf(this.completedGoals);
    }

    public List<LongTermGoal> getQueuedGoals() {
        return List.copyOf(this.queuedGoals);
    }

    public List<LongTermGoal> getArchivedGoals() {
        return List.copyOf(this.archivedGoals);
    }

    public boolean registerGoal(LongTermGoal goal) {
        if (goal == null || exceedsCategoryLimit(goal.category())) {
            return false;
        }
        LongTermGoal enriched = enrichGoal(goal);
        if (sameGoal(this.activeGoal, enriched) || this.queuedGoals.stream().anyMatch(existing -> sameGoal(existing, enriched))) {
            return false;
        }
        this.queuedGoals.add(enriched);
        trimGoals(this.queuedGoals, MAX_ACTIVE_GOALS);
        sortQueuedGoals();
        emitEvent("created", enriched.id(), enriched.startTick());
        if (this.activeGoal == null) {
            promoteNextGoal();
        }
        return true;
    }

    public boolean updateProgress(String target, int amount) {
        if (this.activeGoal == null || target == null || !target.equalsIgnoreCase(this.activeGoal.target())) {
            return false;
        }
        this.activeGoal = this.activeGoal.withProgress(amount);
        if (this.activeGoal.isComplete()) {
            completeActiveGoal(this.activeGoal, this.activeGoal.startTick(), null);
            return true;
        }
        return false;
    }

    public double getProgressPercent() {
        if (this.activeGoal == null) {
            return 0.0D;
        }
        return this.activeGoal.measuredProgress();
    }

    public String emitProgressCode() {
        if (this.activeGoal == null) {
            return "goal:progress:none";
        }
        return "goal:progress:"
            + this.activeGoal.target()
            + ":"
            + this.activeGoal.currentCount()
            + "/"
            + this.activeGoal.targetCount()
            + ":difficulty="
            + this.activeGoal.difficulty().name().toLowerCase(Locale.ROOT);
    }

    public String abandonGoal(String reason) {
        if (this.activeGoal == null) {
            return "goal:abandoned:none";
        }
        LongTermGoal abandoned = this.activeGoal;
        this.archivedGoals.add(abandoned.withStatus("goal:abandoned:" + abandoned.goalType() + ":reason=" + sanitize(reason)));
        trimGoals(this.archivedGoals, HISTORY_MAX_SIZE);
        this.failureAnalyses.put(abandoned.id(), analyzeFailure(abandoned, reason, currentDay(abandoned.startTick())));
        emitEvent("abandoned", abandoned.id(), abandoned.startTick());
        this.activeGoal = null;
        promoteNextGoal();
        return "goal:abandoned:" + abandoned.goalType().toLowerCase(Locale.ROOT) + ":reason=" + sanitize(reason);
    }

    public void changeGoal(LongTermGoal newGoal) {
        if (this.activeGoal != null) {
            this.archivedGoals.add(this.activeGoal);
        }
        this.activeGoal = enrichGoal(newGoal);
        sortQueuedGoals();
    }

    public List<String> nextSubtaskCodes(LongTermGoalDecomposer decomposer) {
        if (decomposer == null || this.activeGoal == null) {
            return List.of();
        }
        return decomposer.decompose(this.activeGoal, LongTermGoalDecomposer.DECOMPOSE_MAX_STEPS).stream()
            .map(task -> "goal:subtask:action="
                + task.actionId().toLowerCase(Locale.ROOT)
                + ":goal="
                + sanitize(task.goal())
                + ":priority="
                + priorityCode(task.goal()))
            .toList();
    }

    public List<CompanionTask> nextSubtasks() {
        if (this.activeGoal == null) {
            return List.of();
        }
        return this.decomposer.decompose(this.activeGoal, LongTermGoalDecomposer.DECOMPOSE_MAX_STEPS);
    }

    public double routineBonus(String activityKey) {
        if (this.activeGoal == null || activityKey == null || activityKey.isBlank()) {
            return 0.0D;
        }
        String normalized = sanitize(activityKey);
        String goalType = sanitize(this.activeGoal.goalType());
        String target = sanitize(this.activeGoal.target());
        double confidenceScale = 0.8D + (this.lastLearningConfidence * 0.4D);
        if (normalized.contains("mine") || normalized.contains("coal") || normalized.contains("wood") || normalized.contains("stone")) {
            return (goalType.contains("equipment")
                || goalType.contains("nether")
                || target.contains("diamond")
                || target.contains("obsidian")
                || target.contains("beacon")
                ? GOAL_ROUTINE_BONUS
                : 0.0D) * confidenceScale;
        }
        if (normalized.contains("build")) {
            return (this.activeGoal.category() == GoalCategory.BUILDING ? GOAL_ROUTINE_BONUS : 0.0D) * confidenceScale;
        }
        if (normalized.contains("farm") || normalized.contains("food")) {
            return (this.activeGoal.category() == GoalCategory.FARMING ? GOAL_ROUTINE_BONUS : 0.0D) * confidenceScale;
        }
        if (normalized.contains("explore")) {
            return (this.activeGoal.category() == GoalCategory.EXPLORATION ? GOAL_ROUTINE_BONUS * EXPLORATION_DIRECTION_WEIGHT : 0.0D) * confidenceScale;
        }
        if (normalized.contains("trade") || normalized.contains("emerald")) {
            return (this.activeGoal.category() == GoalCategory.ECONOMY ? GOAL_ROUTINE_BONUS : 0.0D) * confidenceScale;
        }
        if (normalized.contains("guard") || normalized.contains("shelter") || normalized.contains("return")) {
            return (this.activeGoal.category() == GoalCategory.SURVIVAL || this.activeGoal.category() == GoalCategory.BUILDING
                ? GOAL_ROUTINE_BONUS * 0.6D
                : 0.0D) * confidenceScale;
        }
        return 0.0D;
    }

    public String activeGoalContextCode() {
        if (this.activeGoal == null) {
            return GOAL_CONTEXT_KEY + ":none";
        }
        return GOAL_CONTEXT_KEY + ":" + activeGoalContextPayload();
    }

    public String goalDialogueContextCode() {
        if (this.activeGoal == null) {
            return "goal:active:none";
        }
        return "goal:active:" + activeGoalContextPayload();
    }

    public List<String> dialogueContextCodes(int limit) {
        int max = Math.max(1, limit);
        java.util.ArrayList<String> context = new java.util.ArrayList<>();
        context.add(goalDialogueContextCode());
        context.add(emitProgressCode());
        context.add("goal:queue:size=" + this.queuedGoals.size()
            + ":next=" + this.queuedGoals.stream().findFirst().map(goal -> sanitize(goal.target())).filter(value -> !value.isBlank()).orElse("none"));
        context.add("goal:completed:count=" + this.completedGoals.size() + ":achievement=" + this.achievementLevel);
        context.add(statisticsSummary());
        if (!this.lastEventCode.isBlank()) {
            context.add(this.lastEventCode);
        }
        context.addAll(nextSubtaskCodes(this.decomposer).stream().limit(Math.max(1, max / 2)).toList());
        return context.stream()
            .filter(code -> code != null && !code.isBlank())
            .distinct()
            .limit(max)
            .toList();
    }

    public List<String> goalVisualizationData() {
        return allGoals().stream()
            .map(goal -> "goal:data:id=" + goal.id()
                + ":progress=" + progressBar(goal.measuredProgress())
                + ":remaining=" + Math.max(0, goal.targetCount() - goal.currentCount())
                + ":eta=" + estimatedCompletionDay(goal))
            .toList();
    }

    public String statisticsSummary() {
        long averageDuration = this.completedGoals.stream()
            .mapToLong(goal -> Math.max(0L, goal.lastProgressTick() - goal.startTick()))
            .reduce(0L, Long::sum);
        averageDuration = this.completedGoals.isEmpty() ? 0L : averageDuration / this.completedGoals.size();
        Map<GoalCategory, Long> byCategory = this.completedGoals.stream()
            .collect(java.util.stream.Collectors.groupingBy(LongTermGoal::category, LinkedHashMap::new, java.util.stream.Collectors.counting()));
        return "goal:stats:completed="
            + this.completedGoals.size()
            + ":avg_duration="
            + averageDuration
            + ":active="
            + (this.activeGoal == null ? 0 : 1 + this.queuedGoals.size())
            + ":learning="
            + (this.lastLearningDomain.isBlank() ? "none" : this.lastLearningDomain + "@" + format(this.lastLearningConfidence))
            + ":categories="
            + byCategory.entrySet().stream()
                .map(entry -> entry.getKey().name().toLowerCase(Locale.ROOT) + "=" + entry.getValue())
                .reduce((left, right) -> left + "," + right)
                .orElse("none");
    }

    public boolean isProtectedItem(String resourceKey) {
        if (!GOAL_ITEM_PROTECT_FLAG || resourceKey == null || resourceKey.isBlank()) {
            return false;
        }
        String normalized = sanitize(resourceKey);
        return allGoals().stream()
            .map(LongTermGoal::protectedResourceKey)
            .filter(key -> !key.isBlank())
            .anyMatch(key -> normalized.contains(key) || key.contains(normalized));
    }

    public List<LongTermGoal> history(String category, int limit) {
        String normalizedCategory = sanitize(category);
        int max = limit <= 0 ? HISTORY_MAX_SIZE : Math.min(HISTORY_MAX_SIZE, limit);
        return java.util.stream.Stream.concat(this.completedGoals.stream(), this.archivedGoals.stream())
            .filter(goal -> normalizedCategory.isBlank() || goal.category().name().equalsIgnoreCase(normalizedCategory))
            .sorted(Comparator.comparingLong(LongTermGoal::startTick).reversed())
            .limit(max)
            .toList();
    }

    public TaskEventBus eventBus() {
        return this.eventBus;
    }

    public GoalCompletionReporter completionReporter() {
        return this.completionReporter;
    }

    public ResourcePlanner resourcePlanner() {
        return this.resourcePlanner;
    }

    public String lastEventCode() {
        return this.lastEventCode;
    }

    public boolean registerDiscoveryGoal(String discoveryTarget, long tick) {
        String normalized = sanitize(discoveryTarget);
        if (normalized.isBlank()) {
            return false;
        }
        if (normalized.contains("stronghold") && findGoalByTarget("ender_portal").isEmpty()) {
            return registerGoal(template("ender_prep").instantiate(tick + DISCOVERY_TO_GOAL_DELAY, "curiosity_stronghold", 1)
                .withPriority(ENDER_PREP_PRIORITY + 0.1D)
                .withStatus("goal:suggest:discovery:stronghold"));
        }
        if (normalized.contains("ancient_debris") && findGoalByTarget("ancient_debris").isEmpty()) {
            return registerGoal(new LongTermGoal(
                UUID.randomUUID().toString(),
                "equipment_upgrade",
                "ancient_debris",
                8,
                0,
                tick + DISCOVERY_TO_GOAL_DELAY,
                0.85D,
                GoalCategory.EQUIPMENT,
                GoalDifficulty.HARD,
                "curiosity_discovery",
                0L,
                List.of(),
                0.0D,
                tick,
                0,
                "nether",
                "ancient_debris",
                "goal:suggest:discovery:ancient_debris",
                ""
            ));
        }
        return false;
    }

    public void resetGoals(boolean deathReset) {
        this.activeGoal = null;
        this.queuedGoals.clear();
        this.progressSnapshots.clear();
        this.failureAnalyses.clear();
        this.lastNotificationTicks.clear();
        this.lastGoalCheckTick = Long.MIN_VALUE;
        this.lastProgressCheckTick = Long.MIN_VALUE;
        this.lastReprioritizeTick = Long.MIN_VALUE;
        this.lastConflictCheckTick = Long.MIN_VALUE;
        this.lastAutoCompleteCheckTick = Long.MIN_VALUE;
        this.lastSuggestionTick = Long.MIN_VALUE;
        this.lastCompetitionCheckTick = Long.MIN_VALUE;
        this.lastEventCode = "";
        if (!deathReset || !KEEP_HISTORY_ON_DEATH) {
            this.completedGoals.clear();
            this.archivedGoals.clear();
            this.achievementBadges.clear();
            this.achievementLevel = 0;
        }
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        if (this.activeGoal != null) {
            nbt.put(ACTIVE_KEY, this.activeGoal.toNbt());
        }
        nbt.put(QUEUED_KEY, toGoalList(this.queuedGoals));
        nbt.put(COMPLETED_KEY, toGoalList(this.completedGoals));
        nbt.put(ARCHIVED_KEY, toGoalList(this.archivedGoals));
        nbt.put(NBT_KEY_GOALS, toGoalList(this.queuedGoals));
        nbt.put(NBT_KEY_COMPLETED, toGoalList(this.completedGoals));
        nbt.put(SNAPSHOT_KEY, toSnapshotNbt());
        nbt.put(FAILURE_KEY, toFailureNbt());
        nbt.put(NOTIFICATION_KEY, toNotificationNbt());
        nbt.put(TEMPLATE_KEY, toTemplateNbt());
        NbtList badgeNbt = new NbtList();
        for (String badge : this.achievementBadges) {
            badgeNbt.add(net.minecraft.nbt.NbtString.of(badge));
        }
        nbt.put(BADGES_KEY, badgeNbt);
        nbt.putLong(LAST_GOAL_CHECK_KEY, this.lastGoalCheckTick);
        nbt.putLong(LAST_PROGRESS_CHECK_KEY, this.lastProgressCheckTick);
        nbt.putLong(LAST_REPRIORITIZE_KEY, this.lastReprioritizeTick);
        nbt.putLong(LAST_CONFLICT_KEY, this.lastConflictCheckTick);
        nbt.putLong(LAST_AUTOCOMPLETE_KEY, this.lastAutoCompleteCheckTick);
        nbt.putLong(LAST_SUGGESTION_KEY, this.lastSuggestionTick);
        nbt.putLong(LAST_COMPETITION_KEY, this.lastCompetitionCheckTick);
        nbt.putInt(ACHIEVEMENT_LEVEL_KEY, this.achievementLevel);
        nbt.putString(LAST_EVENT_CODE_KEY, this.lastEventCode);
    }

    public void readNbt(NbtCompound nbt) {
        this.activeGoal = nbt.contains(ACTIVE_KEY, NbtElement.COMPOUND_TYPE) ? LongTermGoal.fromNbt(nbt.getCompound(ACTIVE_KEY)) : null;
        this.queuedGoals.clear();
        this.queuedGoals.addAll(fromGoalList(nbt.getList(QUEUED_KEY, NbtElement.COMPOUND_TYPE)));
        this.completedGoals.clear();
        this.completedGoals.addAll(fromGoalList(nbt.getList(COMPLETED_KEY, NbtElement.COMPOUND_TYPE)));
        this.archivedGoals.clear();
        this.archivedGoals.addAll(fromGoalList(nbt.getList(ARCHIVED_KEY, NbtElement.COMPOUND_TYPE)));
        this.progressSnapshots.clear();
        this.progressSnapshots.putAll(fromSnapshotNbt(nbt.getCompound(SNAPSHOT_KEY)));
        this.failureAnalyses.clear();
        this.failureAnalyses.putAll(fromFailureNbt(nbt.getCompound(FAILURE_KEY)));
        this.lastNotificationTicks.clear();
        this.lastNotificationTicks.putAll(fromNotificationNbt(nbt.getCompound(NOTIFICATION_KEY)));
        if (nbt.contains(TEMPLATE_KEY)) {
            this.templates.clear();
            this.templates.putAll(fromTemplateNbt(nbt.getCompound(TEMPLATE_KEY)));
        } else {
            initializeTemplates();
        }
        this.achievementBadges.clear();
        for (NbtElement element : nbt.getList(BADGES_KEY, NbtElement.STRING_TYPE)) {
            this.achievementBadges.addLast(element.asString());
        }
        this.lastGoalCheckTick = nbt.getLong(LAST_GOAL_CHECK_KEY);
        this.lastProgressCheckTick = nbt.getLong(LAST_PROGRESS_CHECK_KEY);
        this.lastReprioritizeTick = nbt.getLong(LAST_REPRIORITIZE_KEY);
        this.lastConflictCheckTick = nbt.getLong(LAST_CONFLICT_KEY);
        this.lastAutoCompleteCheckTick = nbt.getLong(LAST_AUTOCOMPLETE_KEY);
        this.lastSuggestionTick = nbt.getLong(LAST_SUGGESTION_KEY);
        this.lastCompetitionCheckTick = nbt.getLong(LAST_COMPETITION_KEY);
        this.achievementLevel = nbt.getInt(ACHIEVEMENT_LEVEL_KEY);
        this.lastEventCode = nbt.getString(LAST_EVENT_CODE_KEY);
        sortQueuedGoals();
        if (this.activeGoal == null) {
            promoteNextGoal();
        }
    }

    private void initializeTemplates() {
        if (!this.templates.isEmpty()) {
            return;
        }
        registerTemplate(new GoalTemplate("equipment_diamond", "equipment_upgrade", "diamond_set", DIAMOND_SET_TOTAL, GoalCategory.EQUIPMENT, TIER_UPGRADE_PRIORITY));
        registerTemplate(new GoalTemplate("house_build", "house_upgrade", "house", 1, GoalCategory.BUILDING, HOUSE_GOAL_PRIORITY));
        registerTemplate(new GoalTemplate("nether_prep", "nether_prep", "nether_portal", 1, GoalCategory.EXPLORATION, NETHER_PREP_PRIORITY));
        registerTemplate(new GoalTemplate("emerald_savings", "emerald_savings", "emerald", MIN_EMERALD_TARGET, GoalCategory.ECONOMY, EMERALD_GOAL_PRIORITY));
        registerTemplate(new GoalTemplate("farm_expand", "farm_expand", "farm_growth", TARGET_FARMLAND, GoalCategory.FARMING, FARM_GOAL_PRIORITY));
        registerTemplate(new GoalTemplate("ender_prep", "ender_prep", "ender_portal", 1, GoalCategory.EXPLORATION, ENDER_PREP_PRIORITY));
        registerTemplate(new GoalTemplate("beacon_build", "beacon_build", "beacon", 1, GoalCategory.COMBAT, BEACON_GOAL_PRIORITY));
        registerTemplate(new GoalTemplate("village_development", "village_development", "village", MIN_VILLAGER_COUNT, GoalCategory.BUILDING, VILLAGE_GOAL_PRIORITY));
        registerTemplate(new GoalTemplate("self_sufficient", "self_sufficient", "automation", 1, GoalCategory.SURVIVAL, SELF_SUFFICIENT_PRIORITY));
    }

    private void registerTemplate(GoalTemplate template) {
        if (template == null || this.templates.size() >= MAX_TEMPLATES) {
            return;
        }
        this.templates.put(template.key(), template);
    }

    private void maybeGenerateAutomaticGoals(CompanionEntity companion, ServerWorld world) {
        // V2: automatic goal generation disabled — IntentArena/GoalDeliberator is sole authority
        return;
    }
    @SuppressWarnings("unused")
    private void maybeGenerateAutomaticGoalsLegacy(CompanionEntity companion, ServerWorld world) {
        if (allGoals().size() >= MAX_ACTIVE_GOALS) {
            return;
        }
        long tick = world.getTime();
        List<LongTermGoal> candidates = new ArrayList<>();
        autoEquipmentGoal(companion, tick).ifPresent(candidates::add);
        autoHouseGoal(companion, tick).ifPresent(candidates::add);
        autoNetherGoal(companion, tick).ifPresent(candidates::add);
        autoEmeraldGoal(companion, tick).ifPresent(candidates::add);
        autoFarmGoal(companion, tick).ifPresent(candidates::add);
        autoEnderGoal(companion, tick).ifPresent(candidates::add);
        autoBeaconGoal(companion, tick).ifPresent(candidates::add);
        autoVillageGoal(companion, tick).ifPresent(candidates::add);
        autoSelfSufficientGoal(companion, tick).ifPresent(candidates::add);
        candidates.stream()
            .sorted(Comparator.comparingDouble(LongTermGoal::priorityScore).reversed())
            .limit(MAX_SUGGESTIONS)
            .forEach(this::registerGoal);
    }

    private Optional<LongTermGoal> autoEquipmentGoal(CompanionEntity companion, long tick) {
        int ironPieces = equipmentPieces(companion, "iron");
        int diamondPieces = equipmentPieces(companion, "diamond");
        if (diamondPieces >= FULL_SET_PIECES) {
            return Optional.empty();
        }
        String target = ironPieces >= FULL_SET_PIECES ? "diamond_set" : "iron_set";
        if (findGoalByTarget(target).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(template("equipment_diamond").instantiate(tick, "auto_equipment", DIAMOND_SET_TOTAL)
            .withStatus("goal:suggest:equipment:" + target));
    }

    private Optional<LongTermGoal> autoHouseGoal(CompanionEntity companion, long tick) {
        HouseProgress progress = measureHouseProgress(companion);
        if (progress.progress() >= 1.0D || findGoalByCategoryAndTarget(GoalCategory.BUILDING, "house").isPresent()) {
            return Optional.empty();
        }
        return Optional.of(template("house_build").instantiate(tick, "auto_house", 1)
            .withMeasuredProgress(progress.blocks(), progress.progress(), tick)
            .withStatus("goal:suggest:house:progress=" + format(progress.progress())));
    }

    private Optional<LongTermGoal> autoNetherGoal(CompanionEntity companion, long tick) {
        var inv = companion.getInventoryController();
        if (inv == null) return Optional.empty();
        boolean geared = equipmentPieces(companion, "iron") >= FULL_SET_PIECES;
        boolean obsidianReady = inv.countMatchingTarget("obsidian") >= OBSIDIAN_NEEDED;
        boolean foodReady = inv.countMatchingTarget("food") >= NETHER_FOOD_MIN;
        if (!(geared && obsidianReady && foodReady) || findGoalByTarget("nether_portal").isPresent()) {
            return Optional.empty();
        }
        return Optional.of(template("nether_prep").instantiate(tick, "auto_nether", 1)
            .withTargetDay(currentDay(tick) + PREDICTION_MIN_DAYS)
            .withStatus("goal:suggest:nether_prep"));
    }

    private Optional<LongTermGoal> autoEmeraldGoal(CompanionEntity companion, long tick) {
        var inv = companion.getInventoryController();
        if (inv == null) return Optional.empty();
        if (nearbyVillagers(companion) == 0 || findGoalByCategory(GoalCategory.ECONOMY).isPresent()) {
            return Optional.empty();
        }
        int emeralds = inv.countMatchingTarget("emerald");
        int target = Math.max(MIN_EMERALD_TARGET, (int) Math.ceil(Math.max(1, emeralds) * TARGET_MULTIPLIER));
        return Optional.of(template("emerald_savings").instantiate(tick, "auto_emerald", target)
            .withMeasuredProgress(emeralds, emeralds / (double) target, tick)
            .withStatus("goal:suggest:emerald_savings"));
    }

    private Optional<LongTermGoal> autoFarmGoal(CompanionEntity companion, long tick) {
        FarmProgress progress = measureFarmProgress(companion);
        if (progress.progress() >= 1.0D || findGoalByCategory(GoalCategory.FARMING).isPresent()) {
            return Optional.empty();
        }
        int target = (int) Math.max(TARGET_FARMLAND, Math.ceil(progress.farmland() * FARM_EXPANSION_RATIO));
        return Optional.of(template("farm_expand").instantiate(tick, "auto_farm", target)
            .withMeasuredProgress(progress.farmland(), progress.progress(), tick)
            .withStatus("goal:suggest:farm_expand"));
    }

    private Optional<LongTermGoal> autoEnderGoal(CompanionEntity companion, long tick) {
        var inv = companion.getInventoryController();
        if (inv == null) return Optional.empty();
        boolean blazeReady = inv.countMatchingTarget("blaze_rod") >= BLAZE_ROD_MIN;
        if (!blazeReady || findGoalByTarget("ender_portal").isPresent()) {
            return Optional.empty();
        }
        return Optional.of(template("ender_prep").instantiate(tick, "auto_ender", 1)
            .withStatus("goal:suggest:ender_prep"));
    }

    private Optional<LongTermGoal> autoBeaconGoal(CompanionEntity companion, long tick) {
        var inv = companion.getInventoryController();
        if (inv == null) return Optional.empty();
        if (inv.countMatchingTarget("wither_skeleton_skull") < WITHER_SKULL_NEEDED || findGoalByTarget("beacon").isPresent()) {
            return Optional.empty();
        }
        return Optional.of(template("beacon_build").instantiate(tick, "auto_beacon", 1)
            .withStatus("goal:suggest:beacon"));
    }

    private Optional<LongTermGoal> autoVillageGoal(CompanionEntity companion, long tick) {
        if (nearbyVillagers(companion) < MIN_VILLAGER_COUNT || findGoalByTarget("village").isPresent()) {
            return Optional.empty();
        }
        return Optional.of(template("village_development").instantiate(tick, "auto_village", MIN_VILLAGER_COUNT)
            .withStatus("goal:suggest:village_development"));
    }

    private Optional<LongTermGoal> autoSelfSufficientGoal(CompanionEntity companion, long tick) {
        var inv = companion.getInventoryController();
        if (inv == null) return Optional.empty();
        int food = inv.countMatchingTarget("food");
        int weapons = inv.countMatchingTarget("iron_sword")
            + inv.countMatchingTarget("diamond_sword");
        if (food < FOOD_AUTO_THRESHOLD && weapons < WEAPON_AUTO_THRESHOLD && findGoalByTarget("automation").isEmpty()) {
            return Optional.of(template("self_sufficient").instantiate(tick, "auto_self_sufficient", 1)
                .withStatus("goal:suggest:self_sufficient"));
        }
        return Optional.empty();
    }

    private void updateGoalProgress(CompanionEntity companion, ServerWorld world) {
        long day = currentDay(world.getTime());
        if (this.activeGoal != null) {
            this.activeGoal = measureGoal(companion, world, this.activeGoal);
            recordProgressSnapshot(this.activeGoal, day);
            maybeEmitMilestone(companion, this.activeGoal, world.getTime());
            if (this.activeGoal.isComplete()) {
                completeActiveGoal(this.activeGoal, world.getTime(), companion);
            } else {
                maybeEmitProgressEmotion(companion, this.activeGoal);
            }
        }
        List<LongTermGoal> updatedQueued = new ArrayList<>();
        for (LongTermGoal goal : this.queuedGoals) {
            LongTermGoal measured = measureGoal(companion, world, goal);
            recordProgressSnapshot(measured, day);
            updatedQueued.add(measured);
        }
        this.queuedGoals.clear();
        this.queuedGoals.addAll(updatedQueued);
    }

    private void autoCompleteSubGoals(CompanionEntity companion, ServerWorld world) {
        if (this.activeGoal == null || this.activeGoal.subGoals().isEmpty()) {
            return;
        }
        List<GoalStep> updated = new ArrayList<>();
        for (GoalStep step : this.activeGoal.subGoals()) {
            if (step.completed()) {
                updated.add(step);
                continue;
            }
            if (isSubGoalSatisfied(step, companion, world)) {
                updated.add(step.complete());
            } else {
                updated.add(step);
            }
        }
        this.activeGoal = this.activeGoal.withSubGoals(updated);
    }

    private void reprioritizeGoals(CompanionEntity companion, ServerWorld world) {
        // V2: automatic goal generation disabled — IntentArena/GoalDeliberator is sole authority
        return;
    }
    @SuppressWarnings("unused")
    private void reprioritizeGoalsLegacy(CompanionEntity companion, ServerWorld world) {
        double dangerBoost = companion.getBehaviorSettings().getLastDangerScore() >= DANGER_INTERRUPT_THRESHOLD ? DANGER_PRIORITY_BOOST : 0.0D;
        var inv = companion.getInventoryController();
        boolean resourceRich = inv != null && inv.estimatedFreeCapacity() > 8;
        List<LongTermGoal> reprioritized = new ArrayList<>();
        for (LongTermGoal goal : this.queuedGoals) {
            double priority = goal.priorityScore();
            if (goal.category() == GoalCategory.SURVIVAL || goal.goalType().contains("nether")) {
                priority += dangerBoost;
            }
            if (resourceRich && (goal.category() == GoalCategory.BUILDING || goal.category() == GoalCategory.FARMING)) {
                priority += RESOURCE_PRIORITY_BOOST;
            }
            reprioritized.add(goal.withPriority(priority));
        }
        this.queuedGoals.clear();
        this.queuedGoals.addAll(reprioritized);
        sortQueuedGoals();
    }

    private void resolveConflictsAndSynergies(CompanionEntity companion, ServerWorld world) {
        if (allGoals().isEmpty()) {
            return;
        }
        Map<String, Integer> demand = this.resourcePlanner.aggregateDemand(allGoals());
        for (LongTermGoal goal : allGoals()) {
            String protectedKey = goal.protectedResourceKey();
            var inv = companion.getInventoryController();
            if (inv != null && !protectedKey.isBlank() && demand.getOrDefault(protectedKey, 0) > inv.countMatchingTarget(protectedKey)) {
                updateGoal(goal.withStatus("goal:conflict:resource=" + protectedKey + ":split=" + format(RESOURCE_SPLIT_RATIO)));
            }
            if (goal.category() == GoalCategory.FARMING && findGoalByCategory(GoalCategory.ECONOMY).isPresent()) {
                updateGoal(goal.withPriority(goal.priorityScore() + SYNERGY_BONUS));
            }
        }
        sortQueuedGoals();
    }

    private void evaluateCompetition(CompanionEntity companion, ServerWorld world) {
        if (this.activeGoal == null || companion.getOwnerPlayer() == null) {
            return;
        }
        String metric = this.activeGoal.competingMetric().isBlank() ? this.activeGoal.target() : this.activeGoal.competingMetric();
        var inv = companion.getInventoryController();
        if (inv != null && metric.contains("diamond") && inv.countMatchingTarget("diamond") < Math.max(1, this.activeGoal.currentCount())) {
            this.lastEventCode = "goal:competition:push";
            emitEvent("competition", this.activeGoal.id(), world.getTime());
        }
    }

    private void maybeAbandonStaleGoals(CompanionEntity companion, ServerWorld world) {
        if (this.activeGoal == null) {
            return;
        }
        long day = currentDay(world.getTime());
        ProgressSnapshot latest = latestSnapshot(this.activeGoal.id()).orElse(null);
        long staleDays = latest == null ? 0L : Math.max(0L, day - latest.day());
        if (staleDays < STALE_DAYS_THRESHOLD) {
            return;
        }
        if (this.activeGoal.measuredProgress() >= ABANDON_RECONSIDER_THRESHOLD) {
            this.activeGoal = this.activeGoal.withPriority(this.activeGoal.priorityScore() + 0.1D).withStatus("goal:abandon_reconsider");
            return;
        }
        if (this.activeGoal.measuredProgress() <= ABANDON_ACCEPT_THRESHOLD || this.activeGoal.measuredProgress() < ABANDON_PROGRESS_MIN) {
            abandonGoal("stale");
            companion.getEmotionController().requestTransition(EmotionState.SAD, "goal.stale", world.getTime());
        }
    }

    private void maybeSuggestGoals(CompanionEntity companion, ServerWorld world) {
        // V2: automatic goal generation disabled — IntentArena/GoalDeliberator is sole authority
        return;
    }
    @SuppressWarnings("unused")
    private void maybeSuggestGoalsLegacy(CompanionEntity companion, ServerWorld world) {
        if (world.getTime() - this.lastSuggestionTick < SUGGESTION_COOLDOWN_TICKS) {
            return;
        }
        this.lastSuggestionTick = world.getTime();
        if (allGoals().size() > MIN_GOALS_FOR_SUGGEST) {
            return;
        }
        List<String> suggestions = new ArrayList<>();
        autoEquipmentGoal(companion, world.getTime()).ifPresent(goal -> suggestions.add(goal.goalType()));
        autoHouseGoal(companion, world.getTime()).ifPresent(goal -> suggestions.add(goal.goalType()));
        autoFarmGoal(companion, world.getTime()).ifPresent(goal -> suggestions.add(goal.goalType()));
        if (!suggestions.isEmpty()) {
            this.lastEventCode = "goal:suggest:" + String.join(",", suggestions.subList(0, Math.min(MAX_SUGGESTIONS, suggestions.size())));
            emitEvent("suggest", "goal_suggest", world.getTime());
        }
    }

    private void publishGoalContext(CompanionEntity companion) {
        companion.getBehaviorSettings().setLastDialogueContextSummary(activeGoalContextCode());
    }

    private void syncGoalMemory(CompanionEntity companion, long tick) {
        if (companion == null) {
            return;
        }
        if (this.activeGoal != null) {
            companion.getMemorySystem().recordGoalStatus(this.activeGoal.id(), activeGoalContextCode(), tick, companion.getBlockPos());
            double latestProgress = companion.getMemorySystem().snapshotGoalProgress().getOrDefault(this.activeGoal.id(), -1.0D);
            if (latestProgress < 0.0D
                || Math.abs(this.activeGoal.measuredProgress() - latestProgress) >= GOAL_MEMORY_PROGRESS_DELTA
                || this.activeGoal.isComplete()) {
                companion.getMemorySystem().recordGoalProgress(
                    this.activeGoal.id(),
                    this.activeGoal.target(),
                    this.activeGoal.measuredProgress(),
                    tick,
                    companion.getBlockPos()
                );
            }
            if (!this.activeGoal.statusCode().isBlank()) {
                companion.getMemorySystem().recordGoalStatus(this.activeGoal.id(), this.activeGoal.statusCode(), tick, companion.getBlockPos());
            }
        }
        if (!this.lastEventCode.isBlank()) {
            companion.getMemorySystem().recordGoalStatus(
                this.activeGoal == null ? "goal_event" : this.activeGoal.id(),
                this.lastEventCode,
                tick,
                companion.getBlockPos()
            );
        }
    }

    private LongTermGoal measureGoal(CompanionEntity companion, ServerWorld world, LongTermGoal goal) {
        GoalMeasurement measurement = switch (goal.target()) {
            case "diamond_set" -> measureDiamondSet(companion);
            case "house" -> measureHouseProgress(companion).toMeasurement(1);
            case "nether_portal" -> measureNetherPreparation(companion);
            case "emerald" -> measureEmeraldSavings(companion, goal.targetCount());
            case "farm_growth" -> measureFarmProgress(companion).toMeasurement(goal.targetCount());
            case "ender_portal" -> measureEnderPreparation(companion);
            case "beacon" -> measureBeaconProgress(companion);
            case "village" -> measureVillageProgress(companion);
            case "automation" -> measureSelfSufficientProgress(companion);
            default -> genericMeasurement(companion, goal);
        };
        LongTermGoal measured = goal.withMeasuredProgress(measurement.currentCount(), measurement.progress(), world.getTime())
            .withStatus(measurement.statusCode());
        if (measured.subGoals().isEmpty()) {
            measured = measured.withSubGoals(goalStepsFor(measured));
        }
        measured = measured.withTargetDay(estimatedCompletionDay(measured));
        return measured;
    }

    private GoalMeasurement measureDiamondSet(CompanionEntity companion) {
        int owned = equipmentPieces(companion, "diamond");
        return new GoalMeasurement(owned, owned / (double) DIAMOND_SET_TOTAL, "goal:progress:diamond_set:" + owned + "/" + DIAMOND_SET_TOTAL);
    }

    private HouseProgress measureHouseProgress(CompanionEntity companion) {
        List<PointOfInterestMemory> pois = companion.getMemorySystem().snapshotPointsOfInterest();
        long homePois = pois.stream().filter(poi -> poi.kind().contains("home") || poi.kind().contains("shelter") || poi.kind().contains("container") || poi.kind().contains("workstation")).count();
        int roomBlocks = (int) Math.min(MIN_ROOM_SIZE, homePois * 4);
        int lighting = companion.getPerceptionSnapshot().nearbyHazardBlocks() == 0 ? MIN_LIGHT_LEVEL : Math.max(0, MIN_LIGHT_LEVEL / 2);
        int furniture = (int) pois.stream().filter(poi -> poi.kind().contains("container") || poi.kind().contains("workstation")).count();
        double progress = clamp(
            (roomBlocks / (double) MIN_ROOM_SIZE) * ROOM_WEIGHT
                + (furniture / 4.0D) * FURNITURE_WEIGHT
                + (lighting / (double) MIN_LIGHT_LEVEL) * LIGHTING_WEIGHT
                + Math.min(1.0D, homePois / 4.0D) * SIZE_WEIGHT
        );
        return new HouseProgress(roomBlocks, furniture, lighting, progress);
    }

    private GoalMeasurement measureNetherPreparation(CompanionEntity companion) {
        var inv = companion.getInventoryController();
        if (inv == null) return new GoalMeasurement(0, 0.0D, "goal:progress:nether_prep:0/" + NETHER_CHECK_ITEMS);
        int complete = 0;
        if (inv.countMatchingTarget("obsidian") >= OBSIDIAN_NEEDED) {
            complete++;
        }
        if (inv.countMatchingTarget("flint_and_steel") > 0) {
            complete++;
        }
        if (inv.countMatchingTarget("diamond_pickaxe") > 0 || inv.countMatchingTarget("iron_pickaxe") > 0) {
            complete++;
        }
        if (inv.countMatchingTarget("food") >= NETHER_FOOD_MIN) {
            complete++;
        }
        return new GoalMeasurement(complete, complete / (double) NETHER_CHECK_ITEMS, "goal:progress:nether_prep:" + complete + "/" + NETHER_CHECK_ITEMS);
    }

    private GoalMeasurement measureEmeraldSavings(CompanionEntity companion, int target) {
        var inv = companion.getInventoryController();
        if (inv == null) return new GoalMeasurement(0, 0.0D, "goal:progress:emerald:0/" + Math.max(1, target));
        int current = inv.countMatchingTarget("emerald");
        return new GoalMeasurement(current, current / (double) Math.max(1, target), "goal:progress:emerald:" + current + "/" + Math.max(1, target));
    }

    private FarmProgress measureFarmProgress(CompanionEntity companion) {
        int farmland = companion.getPerceptionSnapshot().nearbyFarmlandBlocks() + companion.getMemorySystem().findPointsOfInterest("farm").size() * 9;
        Set<String> cropTypes = new LinkedHashSet<>();
        var inv = companion.getInventoryController();
        String preferred = inv != null ? inv.preferredPlantingTarget() : "";
        if (!preferred.isBlank()) {
            cropTypes.add(preferred);
        }
        cropTypes.addAll(companion.getMemorySystem().findPointsOfInterest("farm_storage").stream().map(PointOfInterestMemory::label).map(LongTermGoalManager::sanitize).toList());
        int animals = nearbyAnimals(companion);
        double farmlandProgress = Math.min(1.0D, farmland / (double) TARGET_FARMLAND);
        double cropProgress = Math.min(1.0D, cropTypes.size() / (double) TARGET_CROP_TYPES);
        double animalProgress = Math.min(1.0D, animals / (double) TARGET_ANIMALS);
        return new FarmProgress(farmland, cropTypes.size(), animals, clamp((farmlandProgress + cropProgress + animalProgress) / 3.0D));
    }

    private GoalMeasurement measureEnderPreparation(CompanionEntity companion) {
        var inv = companion.getInventoryController();
        if (inv == null) return new GoalMeasurement(0, 0.0D, "goal:progress:ender_prep:0/3");
        int complete = 0;
        if (inv.countMatchingTarget("blaze_rod") >= BLAZE_ROD_MIN) {
            complete++;
        }
        if (inv.countMatchingTarget("ender_pearl") >= ENDER_PEARL_MIN) {
            complete++;
        }
        if (companion.getMemorySystem().findPointsOfInterest("portal").size() > 0) {
            complete++;
        }
        return new GoalMeasurement(complete, complete / 3.0D, "goal:progress:ender_prep:" + complete + "/3");
    }

    private GoalMeasurement measureBeaconProgress(CompanionEntity companion) {
        var inv = companion.getInventoryController();
        if (inv == null) return new GoalMeasurement(0, 0.0D, "goal:progress:beacon:0/3");
        int complete = 0;
        if (inv.countMatchingTarget("wither_skeleton_skull") >= WITHER_SKULL_NEEDED) {
            complete++;
        }
        if (inv.countMatchingTarget("nether_star") > 0) {
            complete++;
        }
        if (inv.countMatchingTarget("beacon") > 0) {
            complete++;
        }
        return new GoalMeasurement(complete, complete / 3.0D, "goal:progress:beacon:" + complete + "/3");
    }

    private GoalMeasurement measureVillageProgress(CompanionEntity companion) {
        int villagers = nearbyVillagers(companion);
        int workstations = companion.getMemorySystem().findPointsOfInterest("workstation").size();
        int crops = companion.getPerceptionSnapshot().nearbyCropBlocks();
        double progress = clamp((Math.min(1.0D, villagers / (double) MIN_VILLAGER_COUNT) + Math.min(1.0D, workstations / 3.0D) + Math.min(1.0D, crops / 16.0D)) / 3.0D);
        return new GoalMeasurement(villagers + workstations + crops, progress, "goal:progress:village:" + format(progress));
    }

    private GoalMeasurement measureSelfSufficientProgress(CompanionEntity companion) {
        var inv = companion.getInventoryController();
        if (inv == null) return new GoalMeasurement(0, 0.0D, "goal:progress:self_sufficient:0.00");
        int food = inv.countMatchingTarget("food");
        int weaponCount = inv.countMatchingTarget("iron_sword")
            + inv.countMatchingTarget("diamond_sword")
            + inv.countMatchingTarget("netherite_sword");
        int potionSystem = companion.getMemorySystem().findPointsOfInterest("workstation").stream().anyMatch(poi -> poi.label().contains("brewing")) ? 1 : 0;
        double progress = clamp(
            Math.min(1.0D, food / (double) FOOD_AUTO_THRESHOLD) * 0.4D
                + Math.min(1.0D, weaponCount / (double) WEAPON_AUTO_THRESHOLD) * 0.3D
                + potionSystem * 0.3D
        );
        return new GoalMeasurement(food + weaponCount + potionSystem, progress, "goal:progress:self_sufficient:" + format(progress));
    }

    private GoalMeasurement genericMeasurement(CompanionEntity companion, LongTermGoal goal) {
        var inv = companion.getInventoryController();
        if (inv == null) return new GoalMeasurement(0, 0.0D, "goal:progress:" + goal.target() + ":0/" + goal.targetCount());
        int current = inv.countMatchingTarget(goal.target());
        double progress = current / (double) Math.max(1, goal.targetCount());
        return new GoalMeasurement(current, progress, "goal:progress:" + goal.target() + ":" + current + "/" + goal.targetCount());
    }

    private void maybeEmitMilestone(CompanionEntity companion, LongTermGoal goal, long tick) {
        int mask = goal.milestoneMask();
        int updatedMask = mask;
        if (goal.measuredProgress() >= MILESTONE_25) {
            updatedMask |= 1;
        }
        if (goal.measuredProgress() >= MILESTONE_50) {
            updatedMask |= 2;
        }
        if (goal.measuredProgress() >= MILESTONE_75) {
            updatedMask |= 4;
        }
        if (updatedMask != mask) {
            LongTermGoal updatedGoal = goal.withMilestoneMask(updatedMask).withStatus("goal:milestone:" + progressBar(goal.measuredProgress()));
            updateGoal(updatedGoal);
            this.lastEventCode = updatedGoal.statusCode();
            emitEvent("milestone", goal.id(), tick);
            maybeNotify(companion, updatedGoal.statusCode(), updatedGoal.priorityScore(), tick);
            companion.getMemorySystem().recordGoalStatus(updatedGoal.id(), updatedGoal.statusCode(), tick, companion.getBlockPos());
        }
    }

    private void maybeEmitProgressEmotion(CompanionEntity companion, LongTermGoal goal) {
        Optional<ProgressSnapshot> latest = latestSnapshot(goal.id());
        if (latest.isEmpty()) {
            return;
        }
        if (goal.measuredProgress() >= NEAR_COMPLETE_THRESHOLD) {
            companion.getEmotionController().requestTransition(EmotionState.EXCITED, "goal.near_complete", goal.lastProgressTick());
            return;
        }
        if (latest.get().delta() <= STAGNANT_THRESHOLD) {
            companion.getEmotionController().requestTransition(EmotionState.SAD, "goal.stagnant", goal.lastProgressTick());
        }
    }

    private void completeActiveGoal(LongTermGoal goal, long tick) {
        completeActiveGoal(goal, tick, null);
    }

    private void completeActiveGoal(LongTermGoal goal, long tick, CompanionEntity companion) {
        LongTermGoal completed = goal.withStatus(this.completionReporter.report(goal.goalType(), goal.target(), Math.max(0L, tick - goal.startTick())));
        this.completedGoals.add(completed);
        trimGoals(this.completedGoals, MAX_COMPLETED_HISTORY);
        registerAchievementBadge(completed);
        this.lastEventCode = this.completionReporter.reportCelebration(completed.goalType(), completed.target(), tick, this.completedGoals.size());
        emitEvent("completed", completed.id(), tick);
        if (companion != null) {
            companion.getMemorySystem().recordGoalProgress(completed.id(), completed.target(), 1.0D, tick, companion.getBlockPos());
            companion.getMemorySystem().recordGoalStatus(completed.id(), completed.statusCode(), tick, companion.getBlockPos());
            companion.getMemorySystem().recordGoalStatus(completed.id(), this.lastEventCode, tick, companion.getBlockPos());
            companion.getMemorySystem().recordStrategyValue(
                "goal_complete_" + sanitize(completed.target()),
                1.0D,
                tick,
                companion.getBlockPos(),
                "goal:complete:memory=" + sanitize(completed.target())
            );
        }
        this.activeGoal = null;
        maybeChainGoal(completed, tick);
        promoteNextGoal();
    }

    private void maybeChainGoal(LongTermGoal goal, long tick) {
        if (goal.target().contains("iron_set") && findGoalByTarget("diamond_set").isEmpty()) {
            registerGoal(template("equipment_diamond").instantiate(tick + CHAIN_SUGGEST_DELAY_TICKS, "chain_equipment", DIAMOND_SET_TOTAL));
        }
        if (goal.target().contains("house") && findGoalByTarget("village").isEmpty()) {
            registerGoal(template("village_development").instantiate(tick + CHAIN_SUGGEST_DELAY_TICKS, "chain_village", MIN_VILLAGER_COUNT));
        }
    }

    private void maybeNotify(CompanionEntity companion, String statusCode, double importance, long tick) {
        if (statusCode == null || statusCode.isBlank() || importance < IMPORTANCE_THRESHOLD) {
            return;
        }
        long lastTick = this.lastNotificationTicks.getOrDefault(statusCode, Long.MIN_VALUE);
        long interval = importance >= FAST_THRESHOLD ? FAST_PROGRESS_INTERVAL : SLOW_PROGRESS_INTERVAL;
        if (tick - lastTick < Math.max(NOTIFICATION_COOLDOWN, interval)) {
            return;
        }
        this.lastNotificationTicks.put(statusCode, tick);
        companion.getBehaviorSettings().setLastDialogueContextSummary(statusCode);
        companion.getMemorySystem().record(MemoryEventType.EVALUATION, statusCode, 2, tick, companion.getBlockPos());
        companion.getMemorySystem().recordGoalStatus(this.activeGoal == null ? "goal" : this.activeGoal.id(), statusCode, tick, companion.getBlockPos());
    }

    private void recordProgressSnapshot(LongTermGoal goal, long day) {
        List<ProgressSnapshot> snapshots = this.progressSnapshots.computeIfAbsent(goal.id(), ignored -> new ArrayList<>());
        ProgressSnapshot latest = snapshots.isEmpty() ? null : snapshots.getLast();
        if (latest != null && latest.day() == day) {
            return;
        }
        double previous = latest == null ? 0.0D : latest.progress();
        snapshots.add(new ProgressSnapshot(day, goal.measuredProgress(), goal.measuredProgress() - previous, goal.statusCode()));
        while (snapshots.size() > SNAPSHOT_HISTORY) {
            snapshots.removeFirst();
        }
    }

    private Optional<ProgressSnapshot> latestSnapshot(String goalId) {
        List<ProgressSnapshot> snapshots = this.progressSnapshots.getOrDefault(goalId, List.of());
        return snapshots.isEmpty() ? Optional.empty() : Optional.of(snapshots.getLast());
    }

    private void promoteNextGoal() {
        if (this.activeGoal != null || this.queuedGoals.isEmpty()) {
            return;
        }
        sortQueuedGoals();
        this.activeGoal = this.queuedGoals.removeFirst();
    }

    private void sortQueuedGoals() {
        this.queuedGoals.sort(
            Comparator.comparingDouble(LongTermGoal::priorityScore).reversed()
                .thenComparingDouble(LongTermGoal::measuredProgress).reversed()
                .thenComparingLong(LongTermGoal::startTick)
        );
    }

    private boolean exceedsCategoryLimit(GoalCategory category) {
        if (category == null) {
            return false;
        }
        long count = allGoals().stream().filter(goal -> goal.category() == category).count();
        return count >= MAX_GOALS_PER_CATEGORY;
    }

    private void updateGoal(LongTermGoal updated) {
        if (updated == null) {
            return;
        }
        if (this.activeGoal != null && this.activeGoal.id().equals(updated.id())) {
            this.activeGoal = updated;
            return;
        }
        replaceGoalInList(this.queuedGoals, updated);
        replaceGoalInList(this.completedGoals, updated);
        replaceGoalInList(this.archivedGoals, updated);
    }

    private void replaceGoalInList(List<LongTermGoal> goals, LongTermGoal updated) {
        for (int i = 0; i < goals.size(); i++) {
            if (goals.get(i).id().equals(updated.id())) {
                goals.set(i, updated);
                return;
            }
        }
    }

    private LongTermGoal enrichGoal(LongTermGoal goal) {
        LongTermGoal enriched = goal;
        if (goal.subGoals().isEmpty()) {
            enriched = enriched.withSubGoals(goalStepsFor(goal));
        }
        if (goal.statusCode().isBlank()) {
            enriched = enriched.withStatus("goal:registered:" + goal.goalType() + ":target=" + goal.target());
        }
        if (goal.targetDay() <= 0L) {
            enriched = enriched.withTargetDay(currentDay(goal.startTick()) + PREDICTION_MIN_DAYS);
        }
        return enriched;
    }

    GoalDifficulty applyLearningConfidence(GoalDifficulty current, double confidence) {
        GoalDifficulty safeCurrent = current == null ? GoalDifficulty.MEDIUM : current;
        if (confidence >= 0.8D) {
            return switch (safeCurrent) {
                case EPIC -> GoalDifficulty.HARD;
                case HARD -> GoalDifficulty.MEDIUM;
                case MEDIUM, EASY -> GoalDifficulty.EASY;
            };
        }
        if (confidence <= 0.25D) {
            return switch (safeCurrent) {
                case EASY -> GoalDifficulty.MEDIUM;
                case MEDIUM -> GoalDifficulty.HARD;
                case HARD, EPIC -> GoalDifficulty.EPIC;
            };
        }
        return safeCurrent;
    }

    String learningDomainFor(LongTermGoal goal) {
        if (goal == null) {
            return "";
        }
        return switch (goal.category()) {
            case EQUIPMENT, COMBAT -> "fight";
            case BUILDING -> "build";
            case EXPLORATION -> "explore";
            case ECONOMY -> "trade";
            case FARMING -> "farm";
            case SURVIVAL -> "survival";
        };
    }

    private void applyLearningConfidence(CompanionEntity companion) {
        if (this.activeGoal == null || companion == null) {
            this.lastLearningDomain = "";
            this.lastLearningConfidence = 0.5D;
            this.lastLearningPriorityAdjustment = 0.0D;
            return;
        }
        LearningEngine engine = companion.getLearningSystemManager().engine();
        String domain = learningDomainFor(this.activeGoal);
        if (engine == null || domain.isBlank()) {
            this.lastLearningDomain = "";
            this.lastLearningConfidence = 0.5D;
            this.lastLearningPriorityAdjustment = 0.0D;
            return;
        }
        double confidence = engine.domainConfidence(domain);
        String dimension = dimensionForGoal(this.activeGoal);
        if (!dimension.isBlank()) {
            confidence = (confidence * 0.7D) + (engine.dimensionReadiness(dimension) * 0.3D);
        }
        double baselinePriority = Math.max(0.0D, this.activeGoal.priorityScore() - this.lastLearningPriorityAdjustment);
        double adjustment = (confidence - 0.5D) * CONFIDENCE_DIFFICULTY_WEIGHT;
        double adjustedPriority = Math.max(0.0D, baselinePriority + adjustment);
        this.activeGoal = this.activeGoal
            .withDifficulty(applyLearningConfidence(this.activeGoal.difficulty(), confidence))
            .withPriority(adjustedPriority);
        this.lastLearningDomain = domain;
        this.lastLearningConfidence = confidence;
        this.lastLearningPriorityAdjustment = adjustment;
    }

    private String dimensionForGoal(LongTermGoal goal) {
        if (goal == null) {
            return "";
        }
        String target = sanitize(goal.target());
        String type = sanitize(goal.goalType());
        if (target.contains("nether") || target.contains("ancient_debris") || type.contains("nether") || target.contains("blaze")) {
            return "nether";
        }
        if (target.contains("end") || target.contains("ender") || target.contains("dragon") || type.contains("ender")) {
            return "end";
        }
        return "";
    }

    private List<GoalStep> goalStepsFor(LongTermGoal goal) {
        List<CompanionTask> tasks = this.decomposer.decompose(goal, LongTermGoalDecomposer.DECOMPOSE_MAX_STEPS);
        List<GoalStep> steps = new ArrayList<>();
        for (int i = 0; i < tasks.size(); i++) {
            CompanionTask task = tasks.get(i);
            List<String> dependencies = i == 0 ? List.of() : List.of("step_" + (i - 1));
            steps.add(new GoalStep("step_" + i, task.actionId(), task.goal(), extractCount(task.params()), dependencies, false));
        }
        return steps;
    }

    private boolean isSubGoalSatisfied(GoalStep step, CompanionEntity companion, ServerWorld world) {
        String action = sanitize(step.actionId());
        String target = sanitize(step.target());
        if (action.contains("gather") || action.contains("craft")) {
            var inv = companion.getInventoryController();
            return inv != null && inv.countMatchingTarget(target) >= step.targetCount();
        }
        if (target.contains("house") || target.contains("portal")) {
            return companion.getMemorySystem().snapshotPointsOfInterest().stream().anyMatch(poi -> poi.kind().contains(target) || poi.label().contains(target));
        }
        return false;
    }

    private int extractCount(JsonObject params) {
        if (params == null || !params.has("count")) {
            return 1;
        }
        try {
            return Math.max(1, params.get("count").getAsInt());
        } catch (RuntimeException ignored) {
            return 1;
        }
    }

    private void registerAchievementBadge(LongTermGoal completed) {
        String badge = "goal_badge:" + completed.category().name().toLowerCase(Locale.ROOT) + ":" + (this.completedGoals.size() + 1);
        this.achievementBadges.addFirst(badge);
        while (this.achievementBadges.size() > HISTORY_MAX_SIZE) {
            this.achievementBadges.removeLast();
        }
        this.achievementLevel = Math.min(10, this.completionReporter.achievementLevel(this.completedGoals.size()));
    }

    private GoalFailureAnalysis analyzeFailure(LongTermGoal goal, String reason, long day) {
        String normalizedReason = sanitize(reason);
        String cause = normalizedReason.contains("resource") || goal.protectedResourceKey().isBlank() ? "resource_shortage"
            : normalizedReason.contains("danger") ? "danger"
            : normalizedReason.contains("time") ? "timeout"
            : "stagnation";
        return new GoalFailureAnalysis(goal.id(), cause, normalizedReason, day);
    }

    private Optional<LongTermGoal> findGoalByTarget(String target) {
        String normalized = sanitize(target);
        return allGoals().stream().filter(goal -> goal.target().equals(normalized)).findFirst();
    }

    private Optional<LongTermGoal> findGoalByCategory(GoalCategory category) {
        return allGoals().stream().filter(goal -> goal.category() == category).findFirst();
    }

    private Optional<LongTermGoal> findGoalByCategoryAndTarget(GoalCategory category, String target) {
        String normalized = sanitize(target);
        return allGoals().stream().filter(goal -> goal.category() == category && goal.target().contains(normalized)).findFirst();
    }

    private List<LongTermGoal> allGoals() {
        List<LongTermGoal> goals = new ArrayList<>();
        if (this.activeGoal != null) {
            goals.add(this.activeGoal);
        }
        goals.addAll(this.queuedGoals);
        return List.copyOf(goals);
    }

    private GoalTemplate template(String key) {
        return this.templates.get(key);
    }

    private int nearbyVillagers(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld world)) {
            return 0;
        }
        return world.getEntitiesByClass(VillagerEntity.class, new Box(companion.getBlockPos()).expand(32.0D), VillagerEntity::isAlive).size();
    }

    private int nearbyAnimals(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld world)) {
            return 0;
        }
        return world.getEntitiesByClass(AnimalEntity.class, new Box(companion.getBlockPos()).expand(24.0D), AnimalEntity::isAlive).size();
    }

    private int equipmentPieces(CompanionEntity companion, String material) {
        var inv = companion.getInventoryController();
        if (inv == null) return 0;
        String prefix = sanitize(material);
        int armor = inv.countMatchingTarget(prefix + "_helmet")
            + inv.countMatchingTarget(prefix + "_chestplate")
            + inv.countMatchingTarget(prefix + "_leggings")
            + inv.countMatchingTarget(prefix + "_boots");
        int weapons = inv.countMatchingTarget(prefix + "_sword") > 0 ? 1 : 0;
        int tools = inv.countMatchingTarget(prefix + "_pickaxe") > 0 ? 1 : 0;
        return armor + weapons + tools;
    }

    private long estimatedCompletionDay(LongTermGoal goal) {
        List<ProgressSnapshot> snapshots = this.progressSnapshots.getOrDefault(goal.id(), List.of());
        if (snapshots.size() < 2) {
            return Math.max(currentDay(goal.startTick()) + PREDICTION_MIN_DAYS, goal.targetDay());
        }
        double averageDelta = 0.0D;
        for (ProgressSnapshot snapshot : snapshots) {
            averageDelta = averageDelta == 0.0D ? snapshot.delta() : averageDelta + (snapshot.delta() - averageDelta) * PREDICTION_SMOOTHING;
        }
        if (averageDelta <= 0.0D) {
            return currentDay(goal.startTick()) + STALE_DAYS_THRESHOLD;
        }
        double remaining = Math.max(0.0D, 1.0D - goal.measuredProgress());
        return currentDay(goal.startTick()) + Math.max(PREDICTION_MIN_DAYS, (long) Math.ceil(remaining / averageDelta));
    }

    private void emitEvent(String eventType, String goalId, long tick) {
        this.eventBus.publish(EVENT_KEY_PREFIX + eventType, new TaskEventBus.TaskEvent(goalId, eventType, tick));
    }

    private int currentDay(long tick) {
        return (int) Math.max(1L, Math.floorDiv(Math.max(0L, tick), 24000L) + 1L);
    }

    private NbtList toGoalList(List<LongTermGoal> goals) {
        NbtList list = new NbtList();
        for (LongTermGoal goal : goals) {
            list.add(goal.toNbt());
        }
        return list;
    }

    private List<LongTermGoal> fromGoalList(NbtList list) {
        List<LongTermGoal> goals = new ArrayList<>();
        for (NbtElement element : list) {
            goals.add(LongTermGoal.fromNbt((NbtCompound) element));
        }
        return goals;
    }

    private NbtCompound toSnapshotNbt() {
        NbtCompound root = new NbtCompound();
        for (Map.Entry<String, List<ProgressSnapshot>> entry : this.progressSnapshots.entrySet()) {
            NbtList list = new NbtList();
            for (ProgressSnapshot snapshot : entry.getValue()) {
                list.add(snapshot.toNbt());
            }
            root.put(entry.getKey(), list);
        }
        return root;
    }

    private Map<String, List<ProgressSnapshot>> fromSnapshotNbt(NbtCompound root) {
        Map<String, List<ProgressSnapshot>> decoded = new LinkedHashMap<>();
        for (String key : root.getKeys()) {
            List<ProgressSnapshot> snapshots = new ArrayList<>();
            for (NbtElement element : root.getList(key, NbtElement.COMPOUND_TYPE)) {
                snapshots.add(ProgressSnapshot.fromNbt((NbtCompound) element));
            }
            decoded.put(key, snapshots);
        }
        return decoded;
    }

    private NbtCompound toFailureNbt() {
        NbtCompound root = new NbtCompound();
        this.failureAnalyses.forEach((id, failure) -> root.put(id, failure.toNbt()));
        return root;
    }

    private Map<String, GoalFailureAnalysis> fromFailureNbt(NbtCompound root) {
        Map<String, GoalFailureAnalysis> decoded = new LinkedHashMap<>();
        for (String key : root.getKeys()) {
            decoded.put(key, GoalFailureAnalysis.fromNbt(root.getCompound(key)));
        }
        return decoded;
    }

    private NbtCompound toNotificationNbt() {
        NbtCompound root = new NbtCompound();
        this.lastNotificationTicks.forEach(root::putLong);
        return root;
    }

    private Map<String, Long> fromNotificationNbt(NbtCompound root) {
        Map<String, Long> decoded = new LinkedHashMap<>();
        for (String key : root.getKeys()) {
            decoded.put(key, root.getLong(key));
        }
        return decoded;
    }

    private NbtCompound toTemplateNbt() {
        NbtCompound root = new NbtCompound();
        this.templates.forEach((key, template) -> root.put(key, template.toNbt()));
        return root;
    }

    private Map<String, GoalTemplate> fromTemplateNbt(NbtCompound root) {
        Map<String, GoalTemplate> decoded = new LinkedHashMap<>();
        for (String key : root.getKeys()) {
            decoded.put(key, GoalTemplate.fromNbt(root.getCompound(key)));
        }
        return decoded;
    }

    private void trimGoals(List<LongTermGoal> goals, int max) {
        while (goals.size() > max) {
            goals.removeLast();
        }
    }

    private boolean sameGoal(LongTermGoal left, LongTermGoal right) {
        return left != null && right != null
            && left.goalType().equals(right.goalType())
            && left.target().equals(right.target());
    }

    private static String progressBar(double progress) {
        int filled = (int) Math.round(clamp(progress) * PROGRESS_BAR_SEGMENTS);
        return filled + "/" + PROGRESS_BAR_SEGMENTS;
    }

    private String activeGoalContextPayload() {
        return "type=" + this.activeGoal.goalType()
            + ":category=" + this.activeGoal.category().name().toLowerCase(Locale.ROOT)
            + ":target=" + this.activeGoal.target()
            + ":difficulty=" + this.activeGoal.difficulty().name().toLowerCase(Locale.ROOT)
            + ":progress=" + progressBar(this.activeGoal.measuredProgress())
            + ":eta=" + estimatedCompletionDay(this.activeGoal)
            + ":source=" + sanitize(this.activeGoal.source())
            + ":status=" + sanitize(this.activeGoal.statusCode())
            + ":learning=" + (this.lastLearningDomain.isBlank() ? "none" : this.lastLearningDomain)
            + ":confidence=" + format(this.lastLearningConfidence)
            + ":next=" + nextSubtasks().stream().findFirst().map(task -> sanitize(task.goal())).orElse("none");
    }

    private static double defaultPriority(String goalType, String target) {
        String normalized = sanitize(goalType + ":" + target);
        if (normalized.contains("player")) {
            return PLAYER_GOAL_PRIORITY;
        }
        if (normalized.contains("diamond") || normalized.contains("ender") || normalized.contains("beacon")) {
            return 0.8D;
        }
        if (normalized.contains("house") || normalized.contains("farm")) {
            return 0.6D;
        }
        if (normalized.contains("emerald") || normalized.contains("trade")) {
            return 0.45D;
        }
        return 0.4D;
    }

    private static GoalCategory inferCategory(String goalType, String target) {
        String normalized = sanitize(goalType + ":" + target);
        if (normalized.contains("diamond") || normalized.contains("iron") || normalized.contains("equipment")) {
            return GoalCategory.EQUIPMENT;
        }
        if (normalized.contains("house") || normalized.contains("village") || normalized.contains("beacon")) {
            return GoalCategory.BUILDING;
        }
        if (normalized.contains("nether") || normalized.contains("ender") || normalized.contains("explore") || normalized.contains("portal")) {
            return GoalCategory.EXPLORATION;
        }
        if (normalized.contains("emerald") || normalized.contains("trade")) {
            return GoalCategory.ECONOMY;
        }
        if (normalized.contains("farm") || normalized.contains("food")) {
            return GoalCategory.FARMING;
        }
        if (normalized.contains("survival") || normalized.contains("self")) {
            return GoalCategory.SURVIVAL;
        }
        return GoalCategory.COMBAT;
    }

    private static GoalDifficulty inferDifficulty(int targetCount, double priorityScore) {
        double score = Math.min(1.0D, priorityScore + Math.min(0.4D, targetCount / 64.0D));
        if (score < EASY_THRESHOLD) {
            return GoalDifficulty.EASY;
        }
        if (score < MEDIUM_THRESHOLD) {
            return GoalDifficulty.MEDIUM;
        }
        if (score < HARD_THRESHOLD) {
            return GoalDifficulty.HARD;
        }
        return GoalDifficulty.EPIC;
    }

    private static String defaultProtectedResource(String target) {
        String normalized = sanitize(target);
        if (normalized.contains("diamond")) {
            return "diamond";
        }
        if (normalized.contains("emerald")) {
            return "emerald";
        }
        if (normalized.contains("obsidian")) {
            return "obsidian";
        }
        if (normalized.contains("blaze")) {
            return "blaze_rod";
        }
        return normalized;
    }

    private static GoalCategory parseCategory(String name) {
        try {
            return GoalCategory.valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return GoalCategory.SURVIVAL;
        }
    }

    private static GoalDifficulty parseDifficulty(String name) {
        try {
            return GoalDifficulty.valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return GoalDifficulty.MEDIUM;
        }
    }

    private static double clamp(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    private static String sanitize(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String priorityCode(String goal) {
        String normalized = sanitize(goal);
        if (normalized.contains("diamond") || normalized.contains("portal") || normalized.contains("ender") || normalized.contains("beacon")) {
            return "high";
        }
        if (normalized.contains("build") || normalized.contains("house") || normalized.contains("farm")) {
            return "normal";
        }
        return "low";
    }

    private record GoalMeasurement(int currentCount, double progress, String statusCode) {
    }

    private record HouseProgress(int blocks, int furniture, int lighting, double progress) {
        GoalMeasurement toMeasurement(int targetCount) {
            return new GoalMeasurement(this.blocks + this.furniture + this.lighting, this.progress, "goal:progress:house:" + format(this.progress));
        }
    }

    private record FarmProgress(int farmland, int cropTypes, int animals, double progress) {
        GoalMeasurement toMeasurement(int targetCount) {
            return new GoalMeasurement(this.farmland + this.cropTypes + this.animals, this.progress, "goal:progress:farm:" + format(this.progress));
        }
    }
}
