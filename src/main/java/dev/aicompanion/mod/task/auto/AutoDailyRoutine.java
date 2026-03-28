package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.PersonalityType;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.behavior.RuntimeTaskResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import dev.aicompanion.mod.task.event.TaskEventBus;
import dev.aicompanion.mod.task.learning.LearningEngine;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.AbstractMap;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class AutoDailyRoutine {
    public static final long ROUTINE_MORNING_TICK = 0L;
    private static final long OFFLINE_SAFE_MODE_DELAY = 100L;
    private static final int OFFLINE_AUTONOMY_LEVEL = 0;
    private static final boolean OFFLINE_DEFENSE_ONLY = true;
    private static final long ROUTINE_NOON_TICK = 6000L;
    private static final long ROUTINE_EVENING_TICK = 12000L;
    private static final long ROUTINE_NIGHT_TICK = 18000L;

    public static final double DAWN_START = 0.0D;
    public static final double DAY_START = 6000.0D;
    public static final double DUSK_START = 12000.0D;
    public static final double NIGHT_START = 13000.0D;
    public static final double FULL_DAY = 24000.0D;
    private static final long PHASE_CHECK_INTERVAL_TICKS = 20L;
    private static final double FARM_CHECK_PRIORITY = 0.8D;
    private static final double MAX_FARM_DISTANCE = 64.0D;
    private static final double HARVEST_THRESHOLD = 0.5D;
    private static final double HARVEST_TASK_PRIORITY = 0.7D;
    private static final double EMPTY_PLOT_SCAN_RADIUS = 16.0D;
    private static final double SEED_PRIORITY_WHEAT = 0.9D;
    private static final double SEED_PRIORITY_CARROT = 0.7D;
    private static final double SEED_PRIORITY_POTATO = 0.6D;
    private static final double ANIMAL_SCAN_RADIUS = 32.0D;
    private static final double FEEDING_PRIORITY = 0.6D;
    private static final double AUTONOMOUS_SCORE_THRESHOLD = 0.3D;
    private static final long DAY_ACTIVITY_REEVAL_INTERVAL = 600L;
    private static final double MINING_BASE_SCORE = 0.5D;
    private static final double TOOL_BONUS = 0.15D;
    private static final double ORE_NEED_BONUS = 0.2D;
    private static final double GOAL_BONUS = 0.25D;
    private static final double BUILD_BASE_SCORE = 0.4D;
    private static final double UNFINISHED_PROJECT_BONUS = 0.3D;
    private static final double MATERIAL_READY_BONUS = 0.15D;
    private static final double EXPLORE_BASE_SCORE = 0.35D;
    private static final double CURIOSITY_BONUS_PER_LEVEL = 0.05D;
    private static final double UNEXPLORED_BONUS = 0.2D;
    private static final double TRADE_BASE_SCORE = 0.3D;
    private static final double EMERALD_SURPLUS_BONUS = 0.2D;
    private static final double VILLAGE_NEAR_BONUS = 0.15D;
    private static final double RETURN_PRIORITY = 0.9D;
    private static final String HOME_POI_KEY = "home";
    private static final double DUSK_URGENCY = 0.85D;
    private static final double INVENTORY_SORT_PRIORITY = 0.7D;
    private static final int JUNK_THRESHOLD_SLOTS = 20;
    private static final double REPAIR_DURABILITY_THRESHOLD = 0.2D;
    private static final double CHEST_SEARCH_RADIUS = 16.0D;
    private static final String STORAGE_POI_KEY = "storage";
    private static final double SHELTER_SAFETY_CHECK_RADIUS = 8.0D;
    private static final int MIN_INDOOR_LIGHT = 7;
    private static final double NIGHT_SAFETY_PRIORITY = 0.95D;
    private static final double CRAFTING_NIGHT_PRIORITY = 0.6D;
    private static final double TOOL_CRAFT_SCORE = 0.8D;
    private static final double FOOD_CRAFT_SCORE = 0.7D;
    private static final double BED_SEARCH_RADIUS = 16.0D;
    private static final double SLEEP_PRIORITY = 0.5D;
    private static final double MOB_SLEEP_BLOCK_RADIUS = 10.0D;
    private static final double ROUTINE_BONUS_MULTIPLIER = 1.5D;
    private static final double PHASE_WEIGHT_DAWN = 1.2D;
    private static final double PHASE_WEIGHT_DAY = 1.0D;
    private static final double PHASE_WEIGHT_DUSK = 1.3D;
    private static final double PHASE_WEIGHT_NIGHT = 1.1D;
    private static final double COMMAND_OVERRIDE_PRIORITY = 2.0D;
    private static final long RESUME_DELAY_TICKS = 100L;
    private static final double DANGER_INTERRUPT_THRESHOLD = 0.7D;
    private static final double DANGER_CLEAR_THRESHOLD = 0.2D;
    private static final long DANGER_RECHECK_INTERVAL = 40L;
    private static final int LOG_MAX_ENTRIES = 30;
    private static final long SUMMARY_GENERATION_TICK = 23500L;
    private static final int LEARNING_WINDOW_DAYS = 7;
    private static final double SUCCESS_BONUS = 0.1D;
    private static final double FAILURE_PENALTY = 0.05D;
    private static final int PLAYER_PATTERN_HISTORY = 14;
    private static final double ASSIST_SCORE_BONUS = 0.3D;
    private static final double PATTERN_CONFIDENCE_THRESHOLD = 0.6D;
    private static final String NBT_KEY_PREFIX = "routine_";
    private static final int MAX_SERIALIZED_LOGS = 14;
    private static final double RAIN_OUTDOOR_PENALTY = 0.3D;
    private static final double THUNDER_RETURN_URGENCY = 0.95D;
    private static final double INDOOR_WEATHER_BONUS = 0.25D;
    private static final double LOW_HEALTH_THRESHOLD = 0.5D;
    private static final double CRITICAL_HEALTH_THRESHOLD = 0.25D;
    private static final double HEAL_PRIORITY = 0.9D;
    private static final int FULL_INVENTORY_THRESHOLD = 3;
    private static final double LOW_DURABILITY_RATIO = 0.15D;
    private static final int LOW_FOOD_THRESHOLD = 4;
    private static final int SEASON_LENGTH_DAYS = 7;
    private static final double SPRING_FARM_BONUS = 0.2D;
    private static final double AUTUMN_HARVEST_BONUS = 0.25D;
    private static final double WINTER_INDOOR_BONUS = 0.15D;
    private static final int WEEK_CYCLE_DAYS = 7;
    private static final int CLEANUP_DAY = 3;
    private static final int EXPEDITION_DAY = 5;
    private static final int REST_DAY = 7;
    private static final double DAWN_EMOTION_SCORE = 0.6D;
    private static final double DAY_EMOTION_SCORE = 0.8D;
    private static final double DUSK_EMOTION_SCORE = 0.4D;
    private static final double NIGHT_EMOTION_SCORE = 0.3D;
    private static final long WAKE_UP_DELAY_TICKS = 20L;
    private static final int STRETCH_PARTICLE_COUNT = 2;
    private static final int MORNING_CHECK_FOOD_MIN = 8;
    private static final double MORNING_CHECK_TOOL_DURABILITY = 0.3D;
    private static final long MID_DAY_CHECK_INTERVAL = 3000L;
    private static final double EFFICIENCY_CHANGE_THRESHOLD = 0.4D;
    private static final long DUSK_WARNING_OFFSET = 500L;
    private static final double TRAVEL_SPEED_BLOCKS_PER_TICK = 0.2D;
    private static final long NIGHT_MOB_SCAN_INTERVAL = 60L;
    private static final double NIGHT_MOB_SCAN_RADIUS = 12.0D;
    private static final double DOOR_THREAT_DISTANCE = 3.0D;
    private static final boolean SKIP_FARM_IF_NO_POI = true;
    private static final double OUTDOOR_CAMP_FALLBACK_PRIORITY = 0.6D;
    private static final double EMERGENCY_HEALTH = 6.0D;
    private static final double EMERGENCY_HUNGER = 2.0D;
    private static final int EMERGENCY_MOB_COUNT = 3;
    private static final long REPORT_TICK = 23500L;
    private static final String REPORT_KEY_PREFIX = "daily_report_";
    private static final double PLAN_ADJUSTMENT_FACTOR = 0.15D;
    private static final double GOAL_ALIGNMENT_BONUS = 0.2D;
    private static final long RISK_RETURN_ADJUSTMENT_TICKS = 500L;
    private static final int DASHBOARD_HISTORY_DAYS = 7;
    private static final int TREND_MIN_SAMPLES = 3;
    private static final double TIER_WOOD = 0.0D;
    private static final double TIER_STONE = 1.0D;
    private static final double TIER_IRON = 2.0D;
    private static final double TIER_DIAMOND = 3.0D;
    private static final double TIER_NETHERITE = 4.0D;
    private static final int FOOD_STOCKPILE_MIN = 16;
    private static final double FISHING_FOOD_SCORE = 0.6D;
    private static final double HUNTING_FOOD_SCORE = 0.7D;
    private static final double HARVEST_FOOD_SCORE = 0.9D;
    private static final int FUEL_STOCKPILE_MIN = 32;
    private static final double WOOD_FUEL_SCORE = 0.5D;
    private static final double COAL_FUEL_SCORE = 0.8D;
    private static final double WATER_DETECT_RADIUS = 16.0D;
    private static final double WATER_ACTIVITY_BONUS = 0.15D;
    private static final double HIGH_ALTITUDE_Y = 100.0D;
    private static final double LOW_ALTITUDE_Y = 30.0D;
    private static final double ALTITUDE_BONUS = 0.1D;
    private static final double BIOME_BONUS = 0.15D;
    private static final long FATIGUE_THRESHOLD_TICKS = 6000L;
    private static final long FATIGUE_REST_DURATION = 200L;
    private static final double FATIGUE_SPEED_PENALTY = 0.2D;
    private static final double PLAYER_ABSENT_DISTANCE = 128.0D;
    private static final double SAFE_PATROL_RADIUS = 32.0D;
    private static final double NETHER_SURVIVAL_PRIORITY = 0.95D;
    private static final double END_SURVIVAL_PRIORITY = 0.98D;
    private static final long NETHER_MAX_STAY_TICKS = 12000L;
    private static final double SOUND_VOLUME = 0.5D;
    private static final double SOUND_PITCH_MORNING = 1.2D;
    private static final double SOUND_PITCH_NIGHT = 0.8D;
    private static final int ROUTINE_MIN_AUTONOMY_LEVEL = 2;
    private static final int AUTO_EXECUTE_MIN_LEVEL = 3;
    private static final double PERSONALITY_BONUS = 0.2D;
    private static final double GREETING_RANGE = 16.0D;
    private static final long GREETING_COOLDOWN_TICKS = 24000L;
    private static final double REPORT_RANGE = 16.0D;
    private static final double CHAT_CHANCE_PER_TICK = 0.00008D;
    private static final long CHAT_COOLDOWN_TICKS = 12000L;
    private static final String EVENT_KEY_PREFIX = "routine_event_";
    private static final long DEBUG_LOG_INTERVAL = 200L;
    private static final long ROUTINE_TICK_INTERVAL = 20L;

    private static final String STATE_KEY = NBT_KEY_PREFIX + "state";
    private static final String PHASE_KEY = NBT_KEY_PREFIX + "phase";
    private static final String ACTIVITY_KEY = NBT_KEY_PREFIX + "activity";
    private static final String STATUS_KEY = NBT_KEY_PREFIX + "status";
    private static final String REASON_KEY = NBT_KEY_PREFIX + "reason";
    private static final String LAST_TICK_KEY = NBT_KEY_PREFIX + "last_tick";
    private static final String LAST_TRANSITION_TICK_KEY = NBT_KEY_PREFIX + "last_transition_tick";
    private static final String PAUSED_UNTIL_KEY = NBT_KEY_PREFIX + "paused_until";
    private static final String LAST_GREETING_KEY = NBT_KEY_PREFIX + "last_greeting";
    private static final String LAST_CHAT_KEY = NBT_KEY_PREFIX + "last_chat";
    private static final String LAST_DAY_KEY = NBT_KEY_PREFIX + "last_day";
    private static final String LAST_OUTCOME_TICK_KEY = NBT_KEY_PREFIX + "last_outcome_tick";
    private static final String POSITION_X_KEY = NBT_KEY_PREFIX + "last_pos_x";
    private static final String POSITION_Y_KEY = NBT_KEY_PREFIX + "last_pos_y";
    private static final String POSITION_Z_KEY = NBT_KEY_PREFIX + "last_pos_z";
    private static final String TRAVEL_KEY = NBT_KEY_PREFIX + "travel";
    private static final String HARVEST_KEY = NBT_KEY_PREFIX + "harvest";
    private static final String MINED_KEY = NBT_KEY_PREFIX + "mined";
    private static final String COMBAT_KEY = NBT_KEY_PREFIX + "combat";
    private static final String FEED_KEY = NBT_KEY_PREFIX + "feed";
    private static final String STORAGE_KEY = NBT_KEY_PREFIX + "storage";
    private static final String LOGS_KEY = NBT_KEY_PREFIX + "logs";
    private static final String SUMMARIES_KEY = NBT_KEY_PREFIX + "summaries";
    private static final String LEARNING_KEY = NBT_KEY_PREFIX + "learning";
    private static final String PATTERNS_KEY = NBT_KEY_PREFIX + "patterns";
    private static final String TOMORROW_KEY = NBT_KEY_PREFIX + "tomorrow";

    private final TaskEventBus eventBus = new TaskEventBus();
    private final Deque<RoutineLogEntry> recentLogs = new ArrayDeque<>();
    private final Deque<DailySummary> dailySummaries = new ArrayDeque<>();
    private final EnumMap<Phase, EnumMap<Activity, LearningStat>> learningByPhase = new EnumMap<>(Phase.class);
    private final EnumMap<Phase, EnumMap<Activity, Integer>> playerPatternWeights = new EnumMap<>(Phase.class);
    private final EnumMap<Activity, Double> tomorrowAdjustments = new EnumMap<>(Activity.class);

    private Phase currentPhase = Phase.DAWN;
    private RoutineState state = RoutineState.IDLE;
    private Activity activeActivity = Activity.NONE;
    private String activeStatusCode = "";
    private String activeReason = "";
    private long lastRoutineTick = Long.MIN_VALUE;
    private long lastPhaseCheckTick = Long.MIN_VALUE;
    private long lastTransitionTick = Long.MIN_VALUE;
    private long lastActivityReevalTick = Long.MIN_VALUE;
    private long lastDangerCheckTick = Long.MIN_VALUE;
    private long pausedUntilTick = Long.MIN_VALUE;
    private long lastGreetingTick = Long.MIN_VALUE;
    private long lastNightChatTick = Long.MIN_VALUE;
    private long lastDebugLogTick = Long.MIN_VALUE;
    private long activeDay = Long.MIN_VALUE;
    private long lastSummaryDay = Long.MIN_VALUE;
    private long lastOutcomeTick = Long.MIN_VALUE;
    private long wakeUpTick = Long.MIN_VALUE;
    private boolean wakeStretchPending;
    private BlockPos lastTrackedPos = BlockPos.ORIGIN;
    private double todayTravelDistance;
    private int todayHarvestCount;
    private int todayMinedScore;
    private int todayCombatCount;
    private int todayFedAnimals;
    private int todayStorageActions;

    public AutoDailyRoutine() {
        initializeMaps();
    }

    public DailyPlan generateRoutine(CompanionEntity companion, ServerWorld world, long dayStartTick) {
        long start = Math.max(0L, dayStartTick);
        if (shouldUseOfflineSafeMode(companion, world)) {
            return generateOfflineRoutine(start);
        }
        String status = "routine:daily:phases=4";
        if (world != null) {
            long day = dayForTick(world.getTimeOfDay());
            status += ":season=" + seasonForDay(day).name().toLowerCase(Locale.ROOT)
                + ":week=" + weekDay(day);
        }
        return new DailyPlan(
            List.of(
                new DailyPhase("work", start + ROUTINE_MORNING_TICK, start + ROUTINE_NOON_TICK),
                new DailyPhase("explore", start + ROUTINE_NOON_TICK, start + ROUTINE_EVENING_TICK),
                new DailyPhase("organize", start + ROUTINE_EVENING_TICK, start + ROUTINE_NIGHT_TICK),
                new DailyPhase("guard", start + ROUTINE_NIGHT_TICK, start + (long) FULL_DAY)
            ),
            status
        );
    }

    public Phase getCurrentPhase(long worldTime) {
        long time = normalizeTimeOfDay(worldTime);
        if (time >= (long) NIGHT_START) {
            return Phase.NIGHT;
        }
        if (time >= (long) DUSK_START) {
            return Phase.DUSK;
        }
        if (time >= (long) DAY_START) {
            return Phase.DAY;
        }
        return Phase.DAWN;
    }

    public void tick(CompanionEntity companion) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld world)) {
            return;
        }
        long gameTime = world.getTime();
        if (gameTime - this.lastRoutineTick < ROUTINE_TICK_INTERVAL) {
            return;
        }
        this.lastRoutineTick = gameTime;
        RoutineContext context = buildContext(companion, world);
        rotateDayIfNeeded(companion, context);
        trackMovement(companion);
        captureRuntimeOutcome(companion, context);
        updatePlayerPatternSignals(companion, context);
        checkPhaseTransition(companion, world, context);
        maybeRunWakeUpSequence(companion, world, context);
        maybeIssueDuskWarning(companion, world, context);
        maybeEmitNightChat(companion, world, context);
        maybeGenerateReport(companion, world, context);

        RoutineCandidate interrupt = evaluateInterruptions(companion, context);
        if (interrupt != null) {
            applyCandidate(companion, world, context, interrupt);
            debugLog(companion, context, interrupt);
            return;
        }

        if (routineAutonomyLevel(companion, world) < ROUTINE_MIN_AUTONOMY_LEVEL && !context.offlineSafeMode()) {
            this.state = RoutineState.SUGGESTING;
            this.activeStatusCode = "routine:inactive:autonomy_low";
            companion.getBehaviorSettings().setLastDialogueContextSummary(this.activeStatusCode);
            return;
        }

        RoutineCandidate candidate = selectCandidate(companion, world, context);
        if (candidate != null) {
            applyCandidate(companion, world, context, candidate);
            debugLog(companion, context, candidate);
        }
    }

    public double routineScoreBonus(CompanionEntity companion, String activityKey) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld world)) {
            return 0.0D;
        }
        Activity activity = Activity.fromActivityKey(activityKey);
        if (activity == Activity.NONE) {
            return 0.0D;
        }
        RoutineContext context = buildContext(companion, world);
        double phaseBias = phaseBaseWeight(context.phase()) * activityPhaseAffinity(activity, context.phase());
        double learningBias = learningBias(context.phase(), activity);
        double playerBias = playerPatternBias(context.phase(), activity);
        double adjustment = this.tomorrowAdjustments.getOrDefault(activity, 0.0D);
        double weatherBias = weatherBias(activity, context);
        double healthBias = healthBias(activity, context);
        double inventoryBias = inventoryBias(activity, context);
        double seasonBias = seasonalBias(activity, context);
        double weekBias = weeklyBias(activity, context.day());
        double terrainBias = terrainBias(activity, context);
        double personalityBias = personalityBias(companion.getPersonalityType(), activity);
        double fatigueBias = fatigueBias(companion, activity);
        double absentBias = absentPlayerBias(activity, context);
        double netherBias = dimensionBias(activity, context);
        double goalBias = companion.getLongTermGoalManager().routineBonus(activityKey);
        double learnedActionBias = learningActionBias(companion, activity, context);
        double learnedReturnBias = learnedReturnBias(companion, activity, context);
        return Math.max(-1.0D, (
            phaseBias
                + learningBias
                + playerBias
                + adjustment
                + weatherBias
                + healthBias
                + inventoryBias
                + seasonBias
                + weekBias
                + terrainBias
                + personalityBias
                + fatigueBias
                + absentBias
                + netherBias
                + goalBias
                + learnedActionBias
                + learnedReturnBias
        ) * ROUTINE_BONUS_MULTIPLIER);
    }

    public boolean shouldUseOfflineSafeMode(CompanionEntity companion, ServerWorld world) {
        return companion != null
            && companion.getOwnerUuid() != null
            && world != null
            && companion.getOwnerPlayer() == null;
    }

    public int autonomyLevelForOwnerState(CompanionEntity companion, ServerWorld world) {
        if (shouldUseOfflineSafeMode(companion, world)) {
            return OFFLINE_AUTONOMY_LEVEL;
        }
        if (companion == null) {
            return 0;
        }
        return switch (companion.getBehaviorSettings().getAutonomy()) {
            case CLOSE_SUPPORT -> 1;
            case BALANCED -> 2;
            case INDEPENDENT -> 3;
        };
    }

    public void resetRoutine() {
        this.currentPhase = Phase.DAWN;
        this.state = RoutineState.IDLE;
        this.activeActivity = Activity.NONE;
        this.activeStatusCode = "";
        this.activeReason = "";
        this.lastRoutineTick = Long.MIN_VALUE;
        this.lastPhaseCheckTick = Long.MIN_VALUE;
        this.lastTransitionTick = Long.MIN_VALUE;
        this.lastActivityReevalTick = Long.MIN_VALUE;
        this.lastDangerCheckTick = Long.MIN_VALUE;
        this.pausedUntilTick = Long.MIN_VALUE;
        this.lastGreetingTick = Long.MIN_VALUE;
        this.lastNightChatTick = Long.MIN_VALUE;
        this.lastDebugLogTick = Long.MIN_VALUE;
        this.activeDay = Long.MIN_VALUE;
        this.lastSummaryDay = Long.MIN_VALUE;
        this.lastOutcomeTick = Long.MIN_VALUE;
        this.wakeUpTick = Long.MIN_VALUE;
        this.wakeStretchPending = false;
        this.lastTrackedPos = BlockPos.ORIGIN;
        this.todayTravelDistance = 0.0D;
        this.todayHarvestCount = 0;
        this.todayMinedScore = 0;
        this.todayCombatCount = 0;
        this.todayFedAnimals = 0;
        this.todayStorageActions = 0;
        this.recentLogs.clear();
        this.dailySummaries.clear();
        this.tomorrowAdjustments.clear();
        this.learningByPhase.values().forEach(map -> map.values().forEach(LearningStat::reset));
        this.playerPatternWeights.values().forEach(map -> map.replaceAll((key, value) -> 0));
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putString(STATE_KEY, this.state.name());
        nbt.putString(PHASE_KEY, this.currentPhase.name());
        nbt.putString(ACTIVITY_KEY, this.activeActivity.name());
        nbt.putString(STATUS_KEY, this.activeStatusCode);
        nbt.putString(REASON_KEY, this.activeReason);
        nbt.putLong(LAST_TICK_KEY, this.lastRoutineTick);
        nbt.putLong(LAST_TRANSITION_TICK_KEY, this.lastTransitionTick);
        nbt.putLong(PAUSED_UNTIL_KEY, this.pausedUntilTick);
        nbt.putLong(LAST_GREETING_KEY, this.lastGreetingTick);
        nbt.putLong(LAST_CHAT_KEY, this.lastNightChatTick);
        nbt.putLong(LAST_DAY_KEY, this.activeDay);
        nbt.putLong(LAST_OUTCOME_TICK_KEY, this.lastOutcomeTick);
        nbt.putInt(POSITION_X_KEY, this.lastTrackedPos.getX());
        nbt.putInt(POSITION_Y_KEY, this.lastTrackedPos.getY());
        nbt.putInt(POSITION_Z_KEY, this.lastTrackedPos.getZ());
        nbt.putDouble(TRAVEL_KEY, this.todayTravelDistance);
        nbt.putInt(HARVEST_KEY, this.todayHarvestCount);
        nbt.putInt(MINED_KEY, this.todayMinedScore);
        nbt.putInt(COMBAT_KEY, this.todayCombatCount);
        nbt.putInt(FEED_KEY, this.todayFedAnimals);
        nbt.putInt(STORAGE_KEY, this.todayStorageActions);
        NbtList logs = new NbtList();
        int keptLogs = 0;
        for (RoutineLogEntry entry : this.recentLogs) {
            if (keptLogs >= MAX_SERIALIZED_LOGS) {
                break;
            }
            logs.add(entry.toNbt());
            keptLogs++;
        }
        nbt.put(LOGS_KEY, logs);
        NbtList summaries = new NbtList();
        for (DailySummary summary : this.dailySummaries) {
            summaries.add(summary.toNbt());
        }
        nbt.put(SUMMARIES_KEY, summaries);
        nbt.put(LEARNING_KEY, encodeLearningStats());
        nbt.put(PATTERNS_KEY, encodePatternWeights());
        nbt.put(TOMORROW_KEY, encodeTomorrowAdjustments());
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        this.state = parseEnum(nbt.getString(STATE_KEY), RoutineState.IDLE);
        this.currentPhase = parseEnum(nbt.getString(PHASE_KEY), Phase.DAWN);
        this.activeActivity = parseEnum(nbt.getString(ACTIVITY_KEY), Activity.NONE);
        this.activeStatusCode = nbt.getString(STATUS_KEY);
        this.activeReason = nbt.getString(REASON_KEY);
        this.lastRoutineTick = nbt.getLong(LAST_TICK_KEY);
        this.lastTransitionTick = nbt.getLong(LAST_TRANSITION_TICK_KEY);
        this.pausedUntilTick = nbt.getLong(PAUSED_UNTIL_KEY);
        this.lastGreetingTick = nbt.getLong(LAST_GREETING_KEY);
        this.lastNightChatTick = nbt.getLong(LAST_CHAT_KEY);
        this.activeDay = nbt.getLong(LAST_DAY_KEY);
        this.lastOutcomeTick = nbt.getLong(LAST_OUTCOME_TICK_KEY);
        this.lastTrackedPos = new BlockPos(nbt.getInt(POSITION_X_KEY), nbt.getInt(POSITION_Y_KEY), nbt.getInt(POSITION_Z_KEY));
        this.todayTravelDistance = nbt.getDouble(TRAVEL_KEY);
        this.todayHarvestCount = nbt.getInt(HARVEST_KEY);
        this.todayMinedScore = nbt.getInt(MINED_KEY);
        this.todayCombatCount = nbt.getInt(COMBAT_KEY);
        this.todayFedAnimals = nbt.getInt(FEED_KEY);
        this.todayStorageActions = nbt.getInt(STORAGE_KEY);
        this.recentLogs.clear();
        for (NbtElement element : nbt.getList(LOGS_KEY, NbtElement.COMPOUND_TYPE)) {
            this.recentLogs.addLast(RoutineLogEntry.fromNbt((NbtCompound) element));
        }
        this.dailySummaries.clear();
        for (NbtElement element : nbt.getList(SUMMARIES_KEY, NbtElement.COMPOUND_TYPE)) {
            this.dailySummaries.addLast(DailySummary.fromNbt((NbtCompound) element));
        }
        decodeLearningStats(nbt.getCompound(LEARNING_KEY));
        decodePatternWeights(nbt.getCompound(PATTERNS_KEY));
        decodeTomorrowAdjustments(nbt.getCompound(TOMORROW_KEY));
    }

    public String activeStatusCode() {
        return this.activeStatusCode;
    }

    public Activity activeActivity() {
        return this.activeActivity;
    }

    public List<String> dialogueContextCodes(CompanionEntity companion, int limit) {
        int max = Math.max(1, limit);
        List<String> context = new ArrayList<>();
        context.add("routine:state:phase=" + sanitize(this.currentPhase.name())
            + ":mode=" + sanitize(this.state.name())
            + ":activity=" + sanitize(this.activeActivity.name())
            + ":status=" + sanitize(this.activeStatusCode)
            + ":reason=" + sanitize(this.activeReason));
        latestLogEntry().ifPresent(log -> context.add("routine:event:type=" + sanitize(log.event())
            + ":phase=" + sanitize(log.phase().name())
            + ":activity=" + sanitize(log.activity().name())
            + ":status=" + sanitize(log.statusCode())
            + ":score=" + format(log.score())));
        latestSummary().ifPresent(summary -> context.add("routine:summary:top=" + sanitize(summary.topActivity())
            + ":weakest=" + sanitize(summary.weakestActivity())
            + ":harvest=" + summary.harvestCount()
            + ":mined=" + summary.minedScore()
            + ":combat=" + summary.combatCount()
            + ":travel=" + format(summary.travelDistance())));
        strongestTomorrowAdjustment().ifPresent(entry -> context.add("routine:tomorrow:focus=" + sanitize(entry.getKey().name())
            + ":delta=" + format(entry.getValue())));
        if (companion != null && companion.getWorld() instanceof ServerWorld world) {
            DailyPlan plan = generateRoutine(companion, world, dayStartTick(world.getTimeOfDay()));
            context.add("routine:plan:status=" + sanitize(plan.statusCode())
                + ":next=" + sanitize(nextPlannedAction(plan, world.getTimeOfDay()))
                + ":offline=" + shouldUseOfflineSafeMode(companion, world));
        }
        return context.stream()
            .filter(code -> code != null && !code.isBlank())
            .distinct()
            .limit(max)
            .toList();
    }

    public TaskEventBus eventBus() {
        return this.eventBus;
    }

    private void initializeMaps() {
        for (Phase phase : Phase.values()) {
            EnumMap<Activity, LearningStat> learning = new EnumMap<>(Activity.class);
            EnumMap<Activity, Integer> patterns = new EnumMap<>(Activity.class);
            for (Activity activity : Activity.values()) {
                learning.put(activity, new LearningStat());
                patterns.put(activity, 0);
            }
            this.learningByPhase.put(phase, learning);
            this.playerPatternWeights.put(phase, patterns);
        }
    }

    private RoutineContext buildContext(CompanionEntity companion, ServerWorld world) {
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        long timeOfDay = normalizeTimeOfDay(world.getTimeOfDay());
        long day = dayForTick(world.getTimeOfDay());
        BlockPos origin = companion.getBlockPos();
        Optional<PointOfInterestMemory> homePoi = resolveHomePoi(companion, origin);
        Optional<PointOfInterestMemory> farmPoi = resolveFarmPoi(companion, origin);
        Optional<PointOfInterestMemory> storagePoi = resolveStoragePoi(companion, origin);
        Optional<BlockPos> bedPos = findNearbyBed(world, origin, BED_SEARCH_RADIUS);
        Optional<BlockPos> workstationPos = snapshot.nearestWorkstationPos();
        Optional<BlockPos> homeAnchor = homePoi.map(PointOfInterestMemory::position)
            .map(BlockPos::toImmutable)
            .or(() -> bedPos.map(BlockPos::toImmutable))
            .or(() -> storagePoi.map(PointOfInterestMemory::position).map(BlockPos::toImmutable))
            .or(() -> workstationPos.map(BlockPos::toImmutable));
        double healthRatio = companion.getMaxHealth() <= 0.0D ? 1.0D : companion.getHealth() / companion.getMaxHealth();
        InventoryController inv = companion.getInventoryController();
        double toolTier = inv != null ? detectEquipmentTier(inv) : 0.0D;
        return new RoutineContext(
            getCurrentPhase(timeOfDay),
            timeOfDay,
            day,
            world.isRaining(),
            world.isThundering(),
            healthRatio,
            snapshot.companionFoodLevel(),
            inv != null ? inv.estimatedFreeCapacity() : 0,
            inv != null ? inv.countMatchingTarget("food") : 0,
            snapshot.nearbyHostileCount(),
            snapshot.nearbyHazardBlocks(),
            snapshot.nearbyVillagerCount(),
            shouldUseOfflineSafeMode(companion, world),
            ownerAbsent(companion),
            homePoi,
            farmPoi,
            storagePoi,
            bedPos,
            workstationPos,
            homeAnchor,
            scanNearbyWater(world, origin, WATER_DETECT_RADIUS),
            biomeKey(world, origin),
            origin.getY(),
            dimensionKey(world),
            toolTier
        );
    }

    private void rotateDayIfNeeded(CompanionEntity companion, RoutineContext context) {
        if (this.activeDay == Long.MIN_VALUE) {
            this.activeDay = context.day();
            return;
        }
        if (context.day() == this.activeDay) {
            return;
        }
        if (!this.recentLogs.isEmpty()) {
            DailySummary summary = buildSummaryForDay(this.activeDay);
            this.dailySummaries.addFirst(summary);
            trimDeque(this.dailySummaries, DASHBOARD_HISTORY_DAYS);
            adaptTomorrow(summary);
            this.lastSummaryDay = Math.max(this.lastSummaryDay, this.activeDay);
            companion.getMemorySystem().record(
                MemoryEventType.EVALUATION,
                summary.reportCode(),
                2,
                Math.max(0L, this.lastRoutineTick),
                companion.getBlockPos()
            );
        }
        this.activeDay = context.day();
        this.todayTravelDistance = 0.0D;
        this.todayHarvestCount = 0;
        this.todayMinedScore = 0;
        this.todayCombatCount = 0;
        this.todayFedAnimals = 0;
        this.todayStorageActions = 0;
        decayPlayerPatterns();
    }

    private void trackMovement(CompanionEntity companion) {
        BlockPos current = companion.getBlockPos();
        if (this.lastTrackedPos == null || this.lastTrackedPos.equals(BlockPos.ORIGIN) && this.todayTravelDistance == 0.0D) {
            this.lastTrackedPos = current.toImmutable();
            return;
        }
        this.todayTravelDistance += Math.sqrt(this.lastTrackedPos.getSquaredDistance(current));
        this.lastTrackedPos = current.toImmutable();
    }

    private void captureRuntimeOutcome(CompanionEntity companion, RoutineContext context) {
        Optional<RuntimeTaskResult> result = companion.getBehaviorSettings().getLatestVerifiedRuntimeResult();
        if (result.isEmpty()) {
            return;
        }
        RuntimeTaskResult runtimeTaskResult = result.get();
        if (runtimeTaskResult.recordedAtTick() <= this.lastOutcomeTick) {
            return;
        }
        this.lastOutcomeTick = runtimeTaskResult.recordedAtTick();
        Activity activity = activityFromRuntime(runtimeTaskResult.actionId(), runtimeTaskResult.detail(), this.activeActivity);
        LearningStat stat = this.learningByPhase.get(context.phase()).get(activity);
        stat.record(runtimeTaskResult.success(), context.day());
        trimLearning(stat);
        if (runtimeTaskResult.success()) {
            this.tomorrowAdjustments.merge(activity, SUCCESS_BONUS, Double::sum);
            incrementCountersFromActivity(activity);
        } else {
            this.tomorrowAdjustments.merge(activity, -FAILURE_PENALTY, Double::sum);
        }
        String eventType = runtimeTaskResult.success() ? "complete" : "fail";
        publishEvent(EVENT_KEY_PREFIX + eventType, runtimeTaskResult.actionId(), runtimeTaskResult.recordedAtTick());
    }

    private void updatePlayerPatternSignals(CompanionEntity companion, RoutineContext context) {
        EnumMap<Activity, Integer> weights = this.playerPatternWeights.get(context.phase());
        var habit = companion.getHabitAnalyzer().snapshot();
        weights.merge(Activity.MINING, habit.combatRatio() > 0.18D ? 0 : 1, Integer::sum);
        weights.merge(Activity.EXPLORING, habit.sprintRatio() > 0.35D ? 2 : 0, Integer::sum);
        weights.merge(Activity.BUILDING, habit.baseAffinity() > 0.45D ? 2 : 0, Integer::sum);
        if (context.phase() == Phase.DAWN && context.farmPoi().isPresent()) {
            weights.merge(Activity.FARM_HARVEST, 2, Integer::sum);
        }
        if (context.phase() == Phase.NIGHT && context.homeAnchor().isPresent()) {
            weights.merge(Activity.CRAFTING, 1, Integer::sum);
        }
        trimPatternWeights(weights);
    }

    private void checkPhaseTransition(CompanionEntity companion, ServerWorld world, RoutineContext context) {
        long gameTime = world.getTime();
        if (gameTime - this.lastPhaseCheckTick < PHASE_CHECK_INTERVAL_TICKS) {
            return;
        }
        this.lastPhaseCheckTick = gameTime;
        if (context.phase() == this.currentPhase) {
            return;
        }
        Phase previous = this.currentPhase;
        this.currentPhase = context.phase();
        this.lastTransitionTick = gameTime;
        onPhaseTransition(companion, world, previous, context.phase(), context);
    }

    private void onPhaseTransition(CompanionEntity companion, ServerWorld world, Phase oldPhase, Phase newPhase, RoutineContext context) {
        publishEvent(EVENT_KEY_PREFIX + "transition", oldPhase.name().toLowerCase(Locale.ROOT) + "_to_" + newPhase.name().toLowerCase(Locale.ROOT), world.getTime());
        recordLog(world.getTime(), context.day(), newPhase, Activity.NONE, "transition", "routine:phase=" + newPhase.name().toLowerCase(Locale.ROOT), 0.0D);
        switch (newPhase) {
            case DAWN -> {
                transitionEmotion(companion, EmotionState.HAPPY, DAWN_EMOTION_SCORE, "routine:phase:dawn");
                maybeEmitGreeting(companion, world, context);
                this.wakeStretchPending = true;
                this.wakeUpTick = world.getTime() + WAKE_UP_DELAY_TICKS;
                playTransitionSound(companion, true);
            }
            case DAY -> transitionEmotion(companion, EmotionState.HAPPY, DAY_EMOTION_SCORE, "routine:phase:day");
            case DUSK -> {
                transitionEmotion(companion, EmotionState.CALM, DUSK_EMOTION_SCORE, "routine:phase:dusk");
                maybeEmitDuskReport(companion, world, context);
            }
            case NIGHT -> {
                transitionEmotion(companion, EmotionState.TIRED, NIGHT_EMOTION_SCORE, "routine:phase:night");
                playTransitionSound(companion, false);
            }
        }
    }

    private void maybeRunWakeUpSequence(CompanionEntity companion, ServerWorld world, RoutineContext context) {
        if (!this.wakeStretchPending || world.getTime() < this.wakeUpTick) {
            return;
        }
        this.wakeStretchPending = false;
        companion.swingHand(Hand.MAIN_HAND);
        companion.setVelocity(companion.getVelocity().x, 0.25D, companion.getVelocity().z);
        world.spawnParticles(
            ParticleTypes.HAPPY_VILLAGER,
            companion.getX(),
            companion.getBodyY(0.8D),
            companion.getZ(),
            STRETCH_PARTICLE_COUNT,
            0.15D,
            0.1D,
            0.15D,
            0.01D
        );
        this.activeStatusCode = "routine:dawn:wake_up";
        companion.getBehaviorSettings().setLastDialogueContextSummary(this.activeStatusCode);
        morningInventoryCheck(companion, context);
    }

    private void morningInventoryCheck(CompanionEntity companion, RoutineContext context) {
        List<String> missing = new ArrayList<>();
        if (context.foodItems() < MORNING_CHECK_FOOD_MIN) {
            missing.add("food");
        }
        InventoryController inv = companion.getInventoryController();
        if (context.toolTier() <= TIER_WOOD || (inv != null && inv.countMatchingTarget("pickaxe") == 0)) {
            missing.add("tool");
        }
        if (!missing.isEmpty()) {
            companion.getBehaviorSettings().setLastDialogueContextSummary(
                "routine:dawn:inventory_check:missing=" + String.join(",", missing)
            );
        }
    }

    private void maybeIssueDuskWarning(CompanionEntity companion, ServerWorld world, RoutineContext context) {
        long time = context.timeOfDay();
        if (time < (long) (DUSK_START - DUSK_WARNING_OFFSET) || time >= (long) DUSK_START) {
            return;
        }
        if (this.activeStatusCode.startsWith("routine:dusk:warning") && this.activeDay == context.day()) {
            return;
        }
        double estimated = context.homeAnchor()
            .map(pos -> Math.sqrt(pos.getSquaredDistance(companion.getBlockPos())) / TRAVEL_SPEED_BLOCKS_PER_TICK)
            .orElse(0.0D);
        this.activeStatusCode = "routine:dusk:warning:travel=" + format(estimated) + ":lead=" + learnedReturnLeadTicks(companion, time);
        companion.getBehaviorSettings().setLastDialogueContextSummary(this.activeStatusCode);
        publishEvent(EVENT_KEY_PREFIX + "warning", this.activeStatusCode, world.getTime());
    }

    private void maybeEmitNightChat(CompanionEntity companion, ServerWorld world, RoutineContext context) {
        if (context.phase() != Phase.NIGHT || world.getTime() - this.lastNightChatTick < CHAT_COOLDOWN_TICKS) {
            return;
        }
        if (this.activeActivity != Activity.SLEEP && this.activeActivity != Activity.CRAFTING && Math.random() <= CHAT_CHANCE_PER_TICK * ROUTINE_TICK_INTERVAL) {
            this.lastNightChatTick = world.getTime();
            companion.getBehaviorSettings().setLastDialogueContextSummary(
                "routine:night:chat:memory=" + companion.getMemorySystem().snapshot().stream()
                    .sorted(Comparator.comparingLong(dev.aicompanion.mod.memory.MemoryEvent::gameTime).reversed())
                    .findFirst()
                    .map(memory -> sanitize(memory.summary()))
                    .orElse("quiet")
            );
        }
    }

    private void maybeGenerateReport(CompanionEntity companion, ServerWorld world, RoutineContext context) {
        if (context.timeOfDay() < REPORT_TICK || this.lastSummaryDay == context.day()) {
            return;
        }
        DailySummary summary = buildSummaryForDay(context.day());
        this.dailySummaries.addFirst(summary);
        trimDeque(this.dailySummaries, DASHBOARD_HISTORY_DAYS);
        this.lastSummaryDay = context.day();
        this.activeStatusCode = summary.reportCode();
        companion.getBehaviorSettings().setLastDialogueContextSummary(summary.reportCode());
        companion.getMemorySystem().record(MemoryEventType.EVALUATION, summary.reportCode(), 2, world.getTime(), companion.getBlockPos());
        adaptTomorrow(summary);
    }

    private RoutineCandidate evaluateInterruptions(CompanionEntity companion, RoutineContext context) {
        CompanionBehaviorSettings settings = companion.getBehaviorSettings();
        long now = companion.getWorld().getTime();
        if (settings.hasRecentPlayerCommandHold(now)) {
            this.state = RoutineState.PAUSED;
            this.pausedUntilTick = now + RESUME_DELAY_TICKS;
            this.activeReason = "player_command";
            return new RoutineCandidate(Activity.NONE, CompanionDirective.OBSERVE_WORLD, "routine:paused:player_command", COMMAND_OVERRIDE_PRIORITY, "", "", null, false);
        }
        if (this.state == RoutineState.PAUSED && now < this.pausedUntilTick) {
            return new RoutineCandidate(Activity.NONE, CompanionDirective.OBSERVE_WORLD, "routine:paused:cooldown", 1.0D, "", "", null, false);
        }
        if (now - this.lastDangerCheckTick >= DANGER_RECHECK_INTERVAL) {
            this.lastDangerCheckTick = now;
            if (context.healthRatio() <= CRITICAL_HEALTH_THRESHOLD
                || companion.getHealth() <= EMERGENCY_HEALTH
                || context.foodLevel() <= EMERGENCY_HUNGER
                || context.hostileCount() >= EMERGENCY_MOB_COUNT) {
                this.state = RoutineState.INTERRUPTED;
                this.activeReason = "emergency";
                return new RoutineCandidate(Activity.SURVIVAL, CompanionDirective.SURVIVAL_RECOVER, "routine:emergency:survival", HEAL_PRIORITY, "heal", "", context.homeAnchor().orElse(null), true);
            }
            if (companion.getBehaviorSettings().getLastDangerScore() >= DANGER_INTERRUPT_THRESHOLD || context.hostileCount() > 0) {
                this.state = RoutineState.INTERRUPTED;
                this.activeReason = "danger";
                return new RoutineCandidate(Activity.RETURN_HOME, CompanionDirective.UTILITY_ASSIST, "routine:interrupt:danger", RETURN_PRIORITY, "secure_shelter", "", context.homeAnchor().orElse(null), true);
            }
            if (this.state == RoutineState.INTERRUPTED
                && companion.getBehaviorSettings().getLastDangerScore() <= DANGER_CLEAR_THRESHOLD
                && context.hostileCount() == 0) {
                this.state = RoutineState.ACTIVE;
                this.activeReason = "";
            }
        }
        return null;
    }

    private RoutineCandidate selectCandidate(CompanionEntity companion, ServerWorld world, RoutineContext context) {
        if (!"overworld".equals(context.dimensionKey())) {
            return selectDimensionCandidate(companion, context);
        }
        if (context.offlineSafeMode() || context.ownerAbsent()) {
            return selectOfflineCandidate(companion, context);
        }
        return switch (context.phase()) {
            case DAWN -> selectDawnCandidate(companion, world, context);
            case DAY -> selectDayCandidate(companion, context);
            case DUSK -> selectDuskCandidate(companion, context);
            case NIGHT -> selectNightCandidate(companion, world, context);
        };
    }

    private RoutineCandidate selectDawnCandidate(CompanionEntity companion, ServerWorld world, RoutineContext context) {
        if (context.farmPoi().isEmpty() && SKIP_FARM_IF_NO_POI) {
            return selectAnimalCandidate(companion, context)
                .orElse(new RoutineCandidate(Activity.ORGANIZE, CompanionDirective.OBSERVE_WORLD, "routine:dawn:skip_farm", 0.1D, "", "", null, false));
        }
        Optional<PointOfInterestMemory> farmPoi = context.farmPoi();
        if (farmPoi.isPresent() && companion.getBlockPos().isWithinDistance(farmPoi.get().position(), MAX_FARM_DISTANCE)) {
            FarmScan scan = scanFarmArea(world, farmPoi.get().position(), EMPTY_PLOT_SCAN_RADIUS);
            if (scan.matureRatio() >= HARVEST_THRESHOLD) {
                return new RoutineCandidate(
                    Activity.FARM_HARVEST,
                    CompanionDirective.FARMING_ASSIST,
                    "routine:dawn:farm_harvest:mature=" + format(scan.matureRatio()),
                    FARM_CHECK_PRIORITY + HARVEST_TASK_PRIORITY + seasonalBias(Activity.FARM_HARVEST, context),
                    "harvest_ripe",
                    preferredCropTarget(companion, scan),
                    farmPoi.get().position(),
                    true
                );
            }
            InventoryController invForSeed = companion.getInventoryController();
            String seedTarget = invForSeed != null ? preferredSeedTarget(invForSeed) : "";
            if (scan.emptyPlots() > 0 && !seedTarget.isBlank()) {
                return new RoutineCandidate(
                    Activity.FARM_PLANT,
                    CompanionDirective.FARMING_ASSIST,
                    "routine:dawn:farm_plant:empty=" + scan.emptyPlots(),
                    FARM_CHECK_PRIORITY + seedPriority(seedTarget) + seasonalBias(Activity.FARM_PLANT, context),
                    "plant_available",
                    seedTarget,
                    farmPoi.get().position(),
                    true
                );
            }
        }
        return selectAnimalCandidate(companion, context)
            .orElse(new RoutineCandidate(Activity.OBSERVE, CompanionDirective.OBSERVE_WORLD, "routine:dawn:observe", 0.2D, "", "", null, false));
    }

    private Optional<RoutineCandidate> selectAnimalCandidate(CompanionEntity companion, RoutineContext context) {
        if (!(companion.getWorld() instanceof ServerWorld world)) {
            return Optional.empty();
        }
        Box animalBox = new Box(companion.getBlockPos()).expand(ANIMAL_SCAN_RADIUS);
        List<AnimalEntity> hungryAnimals = world.getEntitiesByClass(
            AnimalEntity.class,
            animalBox,
            animal -> {
                InventoryController invAnimal = companion.getInventoryController();
                return animal.isAlive() && animal.canEat() && invAnimal != null && invAnimal.hasBreedingFoodFor(animal);
            }
        );
        if (hungryAnimals.isEmpty()) {
            return Optional.empty();
        }
        InventoryController invAnimalTarget = companion.getInventoryController();
        String animalTarget = invAnimalTarget != null ? invAnimalTarget.preferredAnimalTarget() : "";
        return Optional.of(new RoutineCandidate(
            Activity.ANIMAL_CARE,
            CompanionDirective.ANIMALS_ASSIST,
            "routine:dawn:feed_animals:count=" + hungryAnimals.size(),
            FEEDING_PRIORITY + playerPatternBias(context.phase(), Activity.ANIMAL_CARE),
            "feed",
            animalTarget,
            hungryAnimals.getFirst().getBlockPos(),
            true
        ));
    }

    private RoutineCandidate selectDayCandidate(CompanionEntity companion, RoutineContext context) {
        long now = companion.getWorld().getTime();
        long reevaluateInterval = this.activeActivity == Activity.NONE ? DAY_ACTIVITY_REEVAL_INTERVAL : MID_DAY_CHECK_INTERVAL;
        if (this.activeActivity != Activity.NONE && now - this.lastActivityReevalTick < reevaluateInterval) {
            return new RoutineCandidate(this.activeActivity, companion.getBehaviorSettings().getCurrentDirective(), this.activeStatusCode, AUTONOMOUS_SCORE_THRESHOLD, "", "", null, false);
        }
        this.lastActivityReevalTick = now;
        List<RoutineCandidate> candidates = new ArrayList<>();
        candidates.add(buildDayActivityCandidate(companion, context, Activity.MINING));
        candidates.add(buildDayActivityCandidate(companion, context, Activity.BUILDING));
        candidates.add(buildDayActivityCandidate(companion, context, Activity.EXPLORING));
        candidates.add(buildDayActivityCandidate(companion, context, Activity.TRADING));
        candidates.add(buildDayActivityCandidate(companion, context, Activity.FOOD_STOCKPILE));
        candidates.add(buildDayActivityCandidate(companion, context, Activity.FUEL_STOCKPILE));
        return candidates.stream()
            .filter(candidate -> candidate.priority() >= AUTONOMOUS_SCORE_THRESHOLD)
            .max(Comparator.comparingDouble(RoutineCandidate::priority))
            .orElse(new RoutineCandidate(Activity.OBSERVE, CompanionDirective.OBSERVE_WORLD, "routine:day:observe", 0.1D, "", "", null, false));
    }

    private RoutineCandidate buildDayActivityCandidate(CompanionEntity companion, RoutineContext context, Activity activity) {
        double base = switch (activity) {
            case MINING -> miningScore(companion, context);
            case BUILDING -> buildingScore(companion, context);
            case EXPLORING -> explorationScore(companion, context);
            case TRADING -> tradeScore(companion, context);
            case FOOD_STOCKPILE -> foodStockpileScore(companion, context);
            case FUEL_STOCKPILE -> fuelStockpileScore(companion, context);
            default -> 0.0D;
        };
        String target = switch (activity) {
            case MINING -> chooseMiningTarget(companion, context);
            case EXPLORING -> chooseExploreTarget(context);
            case FOOD_STOCKPILE -> chooseFoodTarget(companion, context);
            case FUEL_STOCKPILE -> chooseFuelTarget(companion, context);
            default -> "";
        };
        CompanionDirective directive = switch (activity) {
            case MINING, FOOD_STOCKPILE, FUEL_STOCKPILE -> CompanionDirective.GATHER_RESOURCE;
            case BUILDING -> CompanionDirective.BUILD_STRUCTURE;
            case EXPLORING -> CompanionDirective.EXPLORE_AREA;
            case TRADING -> CompanionDirective.TRADE_ASSIST;
            default -> CompanionDirective.OBSERVE_WORLD;
        };
        String action = switch (activity) {
            case BUILDING -> "base_improvement";
            case TRADING -> "trade_nearby";
            default -> "";
        };
        return new RoutineCandidate(
            activity,
            directive,
            "routine:day:" + activity.name().toLowerCase(Locale.ROOT) + ":score=" + format(base),
            base,
            action,
            target,
            context.homeAnchor().orElse(null),
            true
        );
    }

    private RoutineCandidate selectDuskCandidate(CompanionEntity companion, RoutineContext context) {
        if (context.homeAnchor().isPresent()) {
            InventoryController invDusk = companion.getInventoryController();
            if (context.freeCapacity() <= FULL_INVENTORY_THRESHOLD || (invDusk != null && invDusk.isInventoryPressured())) {
                return new RoutineCandidate(
                    Activity.ORGANIZE,
                    CompanionDirective.INVENTORY_ASSIST,
                    "routine:dusk:inventory_sort",
                    RETURN_PRIORITY + INVENTORY_SORT_PRIORITY,
                    "store_all",
                    "mixed",
                    context.storagePoi().map(PointOfInterestMemory::position).orElse(context.homeAnchor().get()),
                    true
                );
            }
            return new RoutineCandidate(
                Activity.RETURN_HOME,
                CompanionDirective.UTILITY_ASSIST,
                "routine:dusk:return_home",
                Math.max(RETURN_PRIORITY, context.thundering() ? THUNDER_RETURN_URGENCY : DUSK_URGENCY)
                    + learnedReturnBias(companion, Activity.RETURN_HOME, context),
                "return_home",
                HOME_POI_KEY,
                context.homeAnchor().get(),
                true
            );
        }
        return new RoutineCandidate(
            Activity.RETURN_HOME,
            CompanionDirective.FOLLOW_PLAYER,
            "routine:dusk:follow_owner",
            DUSK_URGENCY,
            "",
            "",
            null,
            true
        );
    }

    private RoutineCandidate selectNightCandidate(CompanionEntity companion, ServerWorld world, RoutineContext context) {
        ShelterScan shelter = scanShelter(world, context.homeAnchor().orElse(companion.getBlockPos()), SHELTER_SAFETY_CHECK_RADIUS);
        if (!shelter.safe()) {
            if (context.homeAnchor().isPresent()) {
                return new RoutineCandidate(
                    Activity.SECURE_SHELTER,
                    CompanionDirective.UTILITY_ASSIST,
                    "routine:night:secure_shelter:light=" + shelter.lightSources(),
                    NIGHT_SAFETY_PRIORITY,
                    "secure_shelter",
                    "",
                    context.homeAnchor().get(),
                    true
                );
            }
            return new RoutineCandidate(
                Activity.CAMP,
                CompanionDirective.BUILD_STRUCTURE,
                "routine:night:camp_fallback",
                OUTDOOR_CAMP_FALLBACK_PRIORITY,
                "small_shelter",
                "small_shelter",
                companion.getBlockPos(),
                true
            );
        }
        if (needsNightCrafting(companion, context, shelter)) {
            return new RoutineCandidate(
                Activity.CRAFTING,
                CompanionDirective.CRAFTING_ASSIST,
                "routine:night:crafting",
                CRAFTING_NIGHT_PRIORITY + (context.foodItems() < FOOD_STOCKPILE_MIN ? FOOD_CRAFT_SCORE : TOOL_CRAFT_SCORE),
                "prepare_tomorrow",
                preferredCraftTarget(context),
                context.workstationPos().orElse(context.homeAnchor().orElse(companion.getBlockPos())),
                true
            );
        }
        if (context.bedPos().isPresent() && canSleep(world, context.bedPos().get())) {
            return new RoutineCandidate(
                Activity.SLEEP,
                CompanionDirective.UTILITY_ASSIST,
                "routine:night:sleep",
                SLEEP_PRIORITY,
                "sleep",
                "",
                context.bedPos().get(),
                true
            );
        }
        return new RoutineCandidate(
            Activity.GUARD,
            CompanionDirective.GUARD_AREA,
            "routine:night:guard",
            NIGHT_SAFETY_PRIORITY,
            "",
            "",
            context.homeAnchor().orElse(companion.getBlockPos()),
            true
        );
    }

    private RoutineCandidate selectOfflineCandidate(CompanionEntity companion, RoutineContext context) {
        if (context.farmPoi().isPresent()) {
            return new RoutineCandidate(
                Activity.FARM_HARVEST,
                CompanionDirective.FARMING_ASSIST,
                "routine:offline:farm_safe",
                FARM_CHECK_PRIORITY,
                "harvest_ripe",
                companion.getInventoryController() != null ? preferredSeedTarget(companion.getInventoryController()) : "",
                context.farmPoi().get().position(),
                routineAutonomyLevel(companion, null) >= ROUTINE_MIN_AUTONOMY_LEVEL
            );
        }
        return new RoutineCandidate(
            Activity.GUARD,
            CompanionDirective.PATROL_AREA,
            "routine:offline:safe_patrol",
            0.8D,
            "",
            "",
            context.homeAnchor().orElse(companion.getBlockPos()),
            routineAutonomyLevel(companion, null) >= ROUTINE_MIN_AUTONOMY_LEVEL
        );
    }

    private RoutineCandidate selectDimensionCandidate(CompanionEntity companion, RoutineContext context) {
        double priority = "the_end".equals(context.dimensionKey()) ? END_SURVIVAL_PRIORITY : NETHER_SURVIVAL_PRIORITY;
        return new RoutineCandidate(
            Activity.SURVIVAL,
            CompanionDirective.SURVIVAL_RECOVER,
            "routine:dimension:" + context.dimensionKey() + ":survival",
            priority,
            "survive_dimension",
            "",
            context.homeAnchor().orElse(companion.getBlockPos()),
            true
        );
    }

    private void applyCandidate(CompanionEntity companion, ServerWorld world, RoutineContext context, RoutineCandidate candidate) {
        boolean canAutoExecute = candidate.autoExecutable() && routineAutonomyLevel(companion, world) >= AUTO_EXECUTE_MIN_LEVEL;
        this.activeActivity = candidate.activity();
        this.activeStatusCode = candidate.statusCode();
        this.state = canAutoExecute ? RoutineState.ACTIVE : RoutineState.SUGGESTING;
        companion.getBehaviorSettings().setLastDialogueContextSummary(candidate.statusCode());
        companion.getBehaviorSettings().setLastWorkCycleSummary(candidate.statusCode());
        recordLog(world.getTime(), context.day(), context.phase(), candidate.activity(), "select", candidate.statusCode(), candidate.priority());

        if (candidate.activity() == Activity.SLEEP) {
            this.wakeStretchPending = true;
            this.wakeUpTick = world.getTime() + WAKE_UP_DELAY_TICKS;
        }
        if (!canAutoExecute || companion.getTaskQueue().size() > 0 && candidate.priority() < RETURN_PRIORITY) {
            return;
        }
        applyDirective(companion, candidate);
        publishEvent(EVENT_KEY_PREFIX + "start", candidate.statusCode(), world.getTime());
    }

    private void applyDirective(CompanionEntity companion, RoutineCandidate candidate) {
        CompanionBehaviorSettings settings = companion.getBehaviorSettings();
        settings.setCurrentDirective(candidate.directive());
        settings.setRequestedResource("");
        settings.setRequestedBuild("");
        settings.setRequestedTerrainTask("");
        settings.setRequestedInventoryAction("");
        settings.setRequestedInventoryTarget("");
        settings.setRequestedInventoryContainerType("");
        settings.setRequestedCraftAction("");
        settings.setRequestedCraftTarget("");
        settings.setRequestedFarmingAction("");
        settings.setRequestedFarmingTarget("");
        settings.setRequestedFarmingReplant(false);
        settings.setRequestedAnimalAction("");
        settings.setRequestedAnimalTarget("");
        settings.setRequestedTradeAction("");
        settings.setRequestedTradeTarget("");
        settings.setRequestedUtilityAction("");
        settings.setRequestedUtilityTarget("");
        settings.setRequestedRecoveryMode("");
        settings.setRequestedCombatTarget("");
        settings.setRequestedCombatNearbyOnly(false);
        settings.setRequestedExplorationTarget("");
        if (candidate.anchor() != null) {
            settings.setRequestedGuardAnchor(candidate.anchor());
            settings.setRequestedTerrainAnchor(candidate.anchor());
        }
        switch (candidate.activity()) {
            case FARM_HARVEST -> {
                settings.setRequestedFarmingAction("harvest_ripe");
                settings.setRequestedFarmingTarget(blankFallback(candidate.target(), "nearby_crops"));
                settings.setRequestedFarmingReplant(true);
            }
            case FARM_PLANT -> {
                settings.setRequestedFarmingAction("plant_available");
                settings.setRequestedFarmingTarget(blankFallback(candidate.target(), "wheat"));
                settings.setRequestedFarmingReplant(true);
            }
            case ANIMAL_CARE -> {
                settings.setRequestedAnimalAction("feed");
                settings.setRequestedAnimalTarget(blankFallback(candidate.target(), "animal"));
            }
            case MINING, FOOD_STOCKPILE, FUEL_STOCKPILE -> settings.setRequestedResource(blankFallback(candidate.target(), "food"));
            case BUILDING, CAMP -> settings.setRequestedBuild(blankFallback(candidate.requestedAction(), blankFallback(candidate.target(), "small_shelter")));
            case EXPLORING -> settings.setRequestedExplorationTarget(blankFallback(candidate.target(), "area"));
            case TRADING -> {
                settings.setRequestedTradeAction("trade");
                settings.setRequestedTradeTarget(blankFallback(candidate.target(), "nearby"));
            }
            case RETURN_HOME, GUARD, SECURE_SHELTER -> {
                settings.setRequestedUtilityAction(blankFallback(candidate.requestedAction(), "secure_shelter"));
                settings.setRequestedUtilityTarget(candidate.anchor() == null ? "" : formatPos(candidate.anchor()));
            }
            case ORGANIZE -> {
                settings.setRequestedInventoryAction("store_all");
                settings.setRequestedInventoryTarget(blankFallback(candidate.target(), "mixed"));
                settings.setRequestedInventoryContainerType("container");
            }
            case CRAFTING -> {
                settings.setRequestedCraftAction("prepare_tomorrow");
                settings.setRequestedCraftTarget(blankFallback(candidate.target(), "tool"));
            }
            case SLEEP, SURVIVAL -> {
                settings.setRequestedRecoveryMode(blankFallback(candidate.requestedAction(), "heal"));
                settings.setRequestedUtilityAction(blankFallback(candidate.requestedAction(), "heal"));
            }
            default -> {
            }
        }
    }

    private double miningScore(CompanionEntity companion, RoutineContext context) {
        InventoryController inventory = companion.getInventoryController();
        if (inventory == null) return 0.0D;
        double toolReady = inventory.countMatchingTarget("pickaxe") > 0 ? TOOL_BONUS : -0.2D;
        double oreNeed = inventory.countMatchingTarget("coal") < FUEL_STOCKPILE_MIN / 2 ? ORE_NEED_BONUS : 0.05D;
        double success = companion.getMemorySystem().getActionOutcome("gather_coal").successRate();
        double goal = companion.getMemorySystem().getStrategyValue("gather_coal") > 0.1D ? GOAL_BONUS : 0.0D;
        return MINING_BASE_SCORE
            + toolReady
            + oreNeed
            + goal
            + learningBias(context.phase(), Activity.MINING)
            + terrainBias(Activity.MINING, context)
            + healthBias(Activity.MINING, context)
            + inventoryBias(Activity.MINING, context)
            + success * 0.25D;
    }

    private double buildingScore(CompanionEntity companion, RoutineContext context) {
        InventoryController inventory = companion.getInventoryController();
        if (inventory == null) return 0.0D;
        boolean noShelter = context.homeAnchor().isEmpty();
        boolean materialReady = inventory.countMatchingTarget("wood") >= 16 || inventory.countMatchingTarget("stone") >= 16;
        double playerBuildBias = companion.getHabitAnalyzer().snapshot().baseAffinity() > 0.45D ? 0.15D : 0.0D;
        return BUILD_BASE_SCORE
            + (noShelter ? UNFINISHED_PROJECT_BONUS : 0.0D)
            + (materialReady ? MATERIAL_READY_BONUS : 0.0D)
            + playerBuildBias
            + learningBias(context.phase(), Activity.BUILDING)
            + seasonalBias(Activity.BUILDING, context)
            + terrainBias(Activity.BUILDING, context)
            + personalityBias(companion.getPersonalityType(), Activity.BUILDING);
    }

    private double explorationScore(CompanionEntity companion, RoutineContext context) {
        int poiCount = companion.getMemorySystem().snapshotPointsOfInterest().size();
        double curiosity = companion.getPersonalityType() == PersonalityType.CURIOUS ? 2.0D : 1.0D;
        double unexplored = poiCount < 4 ? UNEXPLORED_BONUS : 0.05D;
        return EXPLORE_BASE_SCORE
            + curiosity * CURIOSITY_BONUS_PER_LEVEL
            + unexplored
            + learningBias(context.phase(), Activity.EXPLORING)
            + personalityBias(companion.getPersonalityType(), Activity.EXPLORING)
            + terrainBias(Activity.EXPLORING, context)
            + weatherBias(Activity.EXPLORING, context)
            + inventoryBias(Activity.EXPLORING, context);
    }

    private double tradeScore(CompanionEntity companion, RoutineContext context) {
        InventoryController invTrade = companion.getInventoryController();
        double emeraldBonus = invTrade != null && invTrade.countMatchingTarget("emerald") > 6 ? EMERALD_SURPLUS_BONUS : 0.0D;
        boolean villageNear = context.villagerCount() > 0 || companion.getMemorySystem().findPointsOfInterest("merchant").size() > 0;
        return TRADE_BASE_SCORE
            + emeraldBonus
            + (villageNear ? VILLAGE_NEAR_BONUS : -0.1D)
            + learningBias(context.phase(), Activity.TRADING)
            + playerPatternBias(context.phase(), Activity.TRADING)
            + healthBias(Activity.TRADING, context);
    }

    private double foodStockpileScore(CompanionEntity companion, RoutineContext context) {
        if (context.foodItems() >= FOOD_STOCKPILE_MIN && context.foodLevel() > LOW_FOOD_THRESHOLD) {
            return 0.0D;
        }
        double harvest = context.farmPoi().isPresent() ? HARVEST_FOOD_SCORE : 0.0D;
        double hunt = context.hostileCount() == 0 ? HUNTING_FOOD_SCORE * 0.5D : 0.0D;
        double fish = context.nearWater() ? FISHING_FOOD_SCORE : 0.0D;
        return 0.45D + Math.max(harvest, Math.max(hunt, fish)) + healthBias(Activity.FOOD_STOCKPILE, context);
    }

    private double fuelStockpileScore(CompanionEntity companion, RoutineContext context) {
        InventoryController invFuel = companion.getInventoryController();
        if (invFuel == null) return 0.0D;
        int fuel = invFuel.countMatchingTarget("coal")
            + invFuel.countMatchingTarget("charcoal")
            + invFuel.countMatchingTarget("log");
        if (fuel >= FUEL_STOCKPILE_MIN) {
            return 0.0D;
        }
        return 0.35D + (companion.getBlockY() < LOW_ALTITUDE_Y ? COAL_FUEL_SCORE : WOOD_FUEL_SCORE);
    }

    private double weatherBias(Activity activity, RoutineContext context) {
        double bias = 0.0D;
        if (context.raining() || context.thundering()) {
            if (activity.isOutdoor()) {
                bias -= RAIN_OUTDOOR_PENALTY;
            }
            if (activity.isIndoor()) {
                bias += INDOOR_WEATHER_BONUS;
            }
        }
        if (context.thundering() && activity == Activity.RETURN_HOME) {
            bias += THUNDER_RETURN_URGENCY;
        }
        return bias;
    }

    private double healthBias(Activity activity, RoutineContext context) {
        if (context.healthRatio() <= CRITICAL_HEALTH_THRESHOLD) {
            return activity == Activity.SURVIVAL || activity == Activity.RETURN_HOME ? HEAL_PRIORITY : -0.9D;
        }
        if (context.healthRatio() <= LOW_HEALTH_THRESHOLD) {
            return switch (activity) {
                case FOOD_STOCKPILE, SURVIVAL, RETURN_HOME, CRAFTING -> 0.25D;
                case MINING, EXPLORING, TRADING -> -0.25D;
                default -> 0.0D;
            };
        }
        return 0.0D;
    }

    private double inventoryBias(Activity activity, RoutineContext context) {
        double bias = 0.0D;
        if (context.freeCapacity() <= FULL_INVENTORY_THRESHOLD) {
            bias += activity == Activity.ORGANIZE || activity == Activity.RETURN_HOME ? 0.6D : -0.35D;
        }
        if (context.foodItems() <= LOW_FOOD_THRESHOLD) {
            bias += activity == Activity.FOOD_STOCKPILE ? 0.6D : 0.0D;
        }
        if (context.toolTier() <= TIER_WOOD) {
            bias += activity == Activity.CRAFTING ? 0.3D : (activity == Activity.MINING ? -0.25D : 0.0D);
        }
        return bias;
    }

    private double seasonalBias(Activity activity, RoutineContext context) {
        return switch (seasonForDay(context.day())) {
            case SPRING -> activity == Activity.FARM_PLANT ? SPRING_FARM_BONUS : 0.0D;
            case SUMMER -> activity == Activity.FARM_HARVEST ? 0.1D : 0.0D;
            case AUTUMN -> activity == Activity.FARM_HARVEST ? AUTUMN_HARVEST_BONUS : 0.0D;
            case WINTER -> activity.isIndoor() ? WINTER_INDOOR_BONUS : -0.05D;
        };
    }

    private double weeklyBias(Activity activity, long day) {
        int weekDay = weekDay(day);
        if (weekDay == CLEANUP_DAY) {
            return activity == Activity.ORGANIZE ? 0.35D : 0.0D;
        }
        if (weekDay == EXPEDITION_DAY) {
            return activity == Activity.EXPLORING ? 0.3D : 0.0D;
        }
        if (weekDay == REST_DAY) {
            return activity == Activity.CRAFTING || activity == Activity.SLEEP ? 0.25D : -0.05D;
        }
        return 0.0D;
    }

    private double terrainBias(Activity activity, RoutineContext context) {
        double bias = 0.0D;
        if (context.nearWater() && (activity == Activity.FARM_PLANT || activity == Activity.FARM_HARVEST || activity == Activity.FOOD_STOCKPILE)) {
            bias += WATER_ACTIVITY_BONUS;
        }
        if (context.altitude() > HIGH_ALTITUDE_Y && (activity == Activity.EXPLORING || activity == Activity.BUILDING)) {
            bias += ALTITUDE_BONUS;
        }
        if (context.altitude() < LOW_ALTITUDE_Y && activity == Activity.MINING) {
            bias += ALTITUDE_BONUS;
        }
        if (context.biomeKey().contains("plains") && (activity == Activity.FARM_PLANT || activity == Activity.FARM_HARVEST)) {
            bias += BIOME_BONUS;
        } else if ((context.biomeKey().contains("mountain") || context.biomeKey().contains("peak")) && activity == Activity.MINING) {
            bias += BIOME_BONUS;
        } else if (context.biomeKey().contains("forest") && (activity == Activity.FUEL_STOCKPILE || activity == Activity.EXPLORING)) {
            bias += BIOME_BONUS;
        } else if (context.biomeKey().contains("desert") && activity == Activity.EXPLORING) {
            bias += BIOME_BONUS;
        }
        return bias;
    }

    private double personalityBias(PersonalityType personality, Activity activity) {
        if (personality == null) {
            return 0.0D;
        }
        return switch (personality) {
            case CURIOUS -> activity == Activity.EXPLORING ? PERSONALITY_BONUS : 0.0D;
            case LOYAL -> activity == Activity.RETURN_HOME || activity == Activity.GUARD ? PERSONALITY_BONUS : 0.0D;
            case BRAVE -> activity == Activity.MINING || activity == Activity.TRADING ? PERSONALITY_BONUS * 0.5D : 0.0D;
            case CAUTIOUS -> activity == Activity.SURVIVAL || activity == Activity.ORGANIZE ? PERSONALITY_BONUS : -0.05D;
        };
    }

    private double fatigueBias(CompanionEntity companion, Activity activity) {
        long workTicks = companion.getCompanionBrain().getContinuousWorkTicks();
        if (workTicks < FATIGUE_THRESHOLD_TICKS) {
            return 0.0D;
        }
        return activity == Activity.SLEEP || activity == Activity.CRAFTING || activity == Activity.ORGANIZE
            ? 0.25D
            : -FATIGUE_SPEED_PENALTY;
    }

    private double absentPlayerBias(Activity activity, RoutineContext context) {
        if (!context.ownerAbsent() && !context.offlineSafeMode()) {
            return 0.0D;
        }
        return switch (activity) {
            case GUARD, FARM_HARVEST, FARM_PLANT, ORGANIZE -> 0.25D;
            case EXPLORING, TRADING -> -0.4D;
            default -> 0.0D;
        };
    }

    private double dimensionBias(Activity activity, RoutineContext context) {
        if ("overworld".equals(context.dimensionKey())) {
            return 0.0D;
        }
        return activity == Activity.SURVIVAL || activity == Activity.RETURN_HOME ? 0.35D : -0.5D;
    }

    private double learningActionBias(CompanionEntity companion, Activity activity, RoutineContext context) {
        LearningEngine engine = learningEngine(companion);
        if (engine == null) {
            return 0.0D;
        }
        String actionId = learningActionId(activity);
        if (actionId.isBlank()) {
            return 0.0D;
        }
        String weatherKey = context.thundering() ? "thunder" : context.raining() ? "rain" : "clear";
        double actionBias = engine.actionScoreAdjustment(actionId) * 0.35D;
        double routineBias = engine.routineActionBias(actionId, context.timeOfDay()) * 0.2D;
        double weatherBias = engine.weatherActionBias(weatherKey, actionId) * 0.25D;
        double weatherSurvivalBias = engine.weatherSurvivalBias(weatherKey, actionId, context.timeOfDay()) * 0.15D;
        double nightBias = context.phase() == Phase.NIGHT ? engine.nightActionBias(actionId) * 0.2D : 0.0D;
        double dimensionBias = engine.dimensionActionBias(context.dimensionKey(), actionId) * 0.25D;
        return Math.max(-0.35D, Math.min(0.35D, actionBias + routineBias + weatherBias + weatherSurvivalBias + nightBias + dimensionBias));
    }

    private double learnedReturnBias(CompanionEntity companion, Activity activity, RoutineContext context) {
        if (activity != Activity.RETURN_HOME) {
            return 0.0D;
        }
        long leadTicks = learnedReturnLeadTicks(companion, context.timeOfDay());
        if (leadTicks <= 0L) {
            return 0.0D;
        }
        long startTick = Math.max(0L, (long) DUSK_START - leadTicks);
        return context.timeOfDay() >= startTick ? 0.35D : 0.0D;
    }

    long learnedReturnLeadTicks(CompanionEntity companion, long worldTime) {
        LearningEngine engine = learningEngine(companion);
        if (engine == null) {
            return 0L;
        }
        double risk = engine.timeRisk(worldTime + 2000L);
        return Math.max(0L, Math.round(RISK_RETURN_ADJUSTMENT_TICKS * risk));
    }

    private LearningEngine learningEngine(CompanionEntity companion) {
        return companion == null ? null : companion.getLearningSystemManager().engine();
    }

    private String learningActionId(Activity activity) {
        return switch (activity) {
            case MINING -> "mine_resource";
            case BUILDING -> "build_structure";
            case EXPLORING -> "explore_area";
            case TRADING -> "trade_villager";
            case FOOD_STOCKPILE -> "gather_food";
            case FUEL_STOCKPILE -> "gather_fuel";
            case RETURN_HOME -> "return_home";
            case SURVIVAL -> "emergency_survival";
            case ORGANIZE -> "store_food";
            case CRAFTING -> "craft_tool";
            default -> "";
        };
    }

    private double learningBias(Phase phase, Activity activity) {
        LearningStat stat = this.learningByPhase.get(phase).get(activity);
        if (stat.days().isEmpty()) {
            return 0.0D;
        }
        return stat.successRate() >= 0.5D ? SUCCESS_BONUS : -FAILURE_PENALTY;
    }

    private double playerPatternBias(Phase phase, Activity activity) {
        EnumMap<Activity, Integer> weights = this.playerPatternWeights.get(phase);
        int total = weights.values().stream().mapToInt(Integer::intValue).sum();
        if (total <= 0) {
            return 0.0D;
        }
        double confidence = weights.getOrDefault(activity, 0) / (double) total;
        return confidence >= PATTERN_CONFIDENCE_THRESHOLD ? ASSIST_SCORE_BONUS : confidence * 0.15D;
    }

    private double activityPhaseAffinity(Activity activity, Phase phase) {
        return switch (phase) {
            case DAWN -> switch (activity) {
                case FARM_HARVEST, FARM_PLANT, ANIMAL_CARE -> 0.9D;
                case ORGANIZE -> 0.35D;
                default -> 0.1D;
            };
            case DAY -> switch (activity) {
                case MINING, BUILDING, EXPLORING, TRADING, FOOD_STOCKPILE, FUEL_STOCKPILE -> 0.85D;
                default -> 0.1D;
            };
            case DUSK -> switch (activity) {
                case RETURN_HOME, ORGANIZE -> 0.95D;
                default -> 0.15D;
            };
            case NIGHT -> switch (activity) {
                case SECURE_SHELTER, CRAFTING, SLEEP, GUARD, SURVIVAL -> 0.9D;
                default -> 0.1D;
            };
        };
    }

    private double phaseBaseWeight(Phase phase) {
        return switch (phase) {
            case DAWN -> PHASE_WEIGHT_DAWN;
            case DAY -> PHASE_WEIGHT_DAY;
            case DUSK -> PHASE_WEIGHT_DUSK;
            case NIGHT -> PHASE_WEIGHT_NIGHT;
        };
    }

    private void maybeEmitGreeting(CompanionEntity companion, ServerWorld world, RoutineContext context) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null || companion.squaredDistanceTo(owner) > GREETING_RANGE * GREETING_RANGE) {
            return;
        }
        if (world.getTime() - this.lastGreetingTick < GREETING_COOLDOWN_TICKS) {
            return;
        }
        this.lastGreetingTick = world.getTime();
        String relationshipLevel = companion.getRelationshipState().relationshipLevel();
        companion.getBehaviorSettings().setLastDialogueContextSummary("routine:greeting:" + relationshipLevel + ":dawn");
    }

    private void maybeEmitDuskReport(CompanionEntity companion, ServerWorld world, RoutineContext context) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null || companion.squaredDistanceTo(owner) > REPORT_RANGE * REPORT_RANGE) {
            return;
        }
        DailySummary summary = buildSummaryForDay(context.day());
        companion.getBehaviorSettings().setLastDialogueContextSummary("routine:dusk:report:" + sanitize(summary.topActivity()));
    }

    private void transitionEmotion(CompanionEntity companion, EmotionState state, double intensity, String trigger) {
        companion.getEmotionController().requestTransition(state, trigger, companion.getWorld().getTime());
        companion.getEmotionController().setIntensity((float) Math.max(0.0D, Math.min(1.0D, intensity)));
    }

    private void playTransitionSound(CompanionEntity companion, boolean morning) {
        companion.playSound(
            morning ? SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP : SoundEvents.BLOCK_CHEST_CLOSE,
            (float) SOUND_VOLUME,
            (float) (morning ? SOUND_PITCH_MORNING : SOUND_PITCH_NIGHT)
        );
    }

    private Optional<PointOfInterestMemory> resolveFarmPoi(CompanionEntity companion, BlockPos origin) {
        return companion.getMemorySystem().findNearestPointOfInterest("farm", origin, MAX_FARM_DISTANCE)
            .or(() -> companion.getPerceptionSnapshot().nearestCropPos().map(pos -> new PointOfInterestMemory("farm", "crop_patch", pos, 0L, 0L, 1)));
    }

    private Optional<PointOfInterestMemory> resolveStoragePoi(CompanionEntity companion, BlockPos origin) {
        return companion.getMemorySystem().findNearestPointOfInterest("farm_storage", origin, CHEST_SEARCH_RADIUS)
            .or(() -> companion.getMemorySystem().findNearestPointOfInterest("container", origin, CHEST_SEARCH_RADIUS)
                .map(memory -> new PointOfInterestMemory(STORAGE_POI_KEY, memory.label(), memory.position(), memory.firstSeenGameTime(), memory.lastSeenGameTime(), memory.sightings())));
    }

    private Optional<PointOfInterestMemory> resolveHomePoi(CompanionEntity companion, BlockPos origin) {
        return companion.getMemorySystem().findNearestPointOfInterest(HOME_POI_KEY, origin, SAFE_PATROL_RADIUS * 2.0D)
            .or(() -> companion.getMemorySystem().findNearestPointOfInterest("shelter", origin, SAFE_PATROL_RADIUS * 2.0D))
            .or(() -> companion.getMemorySystem().findNearestPointOfInterest("workstation", origin, SAFE_PATROL_RADIUS * 2.0D));
    }

    private FarmScan scanFarmArea(ServerWorld world, BlockPos center, double radius) {
        int mature = 0;
        int totalCrops = 0;
        int emptyPlots = 0;
        int soil = 0;
        int scanRadius = (int) Math.ceil(radius);
        for (BlockPos pos : BlockPos.iterate(center.add(-scanRadius, -1, -scanRadius), center.add(scanRadius, 1, scanRadius))) {
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof CropBlock cropBlock) {
                totalCrops++;
                if (cropBlock.isMature(state)) {
                    mature++;
                }
            }
            if (state.isOf(Blocks.FARMLAND)) {
                soil++;
                if (world.getBlockState(pos.up()).isAir()) {
                    emptyPlots++;
                }
            }
        }
        return new FarmScan(totalCrops, mature, emptyPlots, soil);
    }

    private ShelterScan scanShelter(ServerWorld world, BlockPos anchor, double radius) {
        int lightSources = 0;
        int doorCount = 0;
        int roofBlocks = 0;
        int hostiles = world.getEntitiesByClass(HostileEntity.class, new Box(anchor).expand(radius), HostileEntity::isAlive).size();
        int scanRadius = (int) Math.ceil(radius);
        for (BlockPos pos : BlockPos.iterate(anchor.add(-scanRadius, -1, -scanRadius), anchor.add(scanRadius, 2, scanRadius))) {
            BlockState state = world.getBlockState(pos);
            if (state.isIn(BlockTags.DOORS)) {
                doorCount++;
            }
            if (world.getLightLevel(pos) >= MIN_INDOOR_LIGHT) {
                lightSources++;
            }
            if (!world.getBlockState(pos.up(2)).isAir()) {
                roofBlocks++;
            }
        }
        boolean safe = hostiles == 0 && lightSources > 0 && roofBlocks > 0;
        return new ShelterScan(safe, lightSources, doorCount, hostiles, roofBlocks);
    }

    private Optional<BlockPos> findNearbyBed(ServerWorld world, BlockPos origin, double radius) {
        int scanRadius = (int) Math.ceil(radius);
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(origin.add(-scanRadius, -2, -scanRadius), origin.add(scanRadius, 2, scanRadius))) {
            if (!world.getBlockState(pos).isIn(BlockTags.BEDS)) {
                continue;
            }
            double distance = pos.getSquaredDistance(origin);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = pos.toImmutable();
            }
        }
        return Optional.ofNullable(best);
    }

    private boolean canSleep(ServerWorld world, BlockPos bedPos) {
        int hostiles = world.getEntitiesByClass(HostileEntity.class, new Box(bedPos).expand(MOB_SLEEP_BLOCK_RADIUS), HostileEntity::isAlive).size();
        return hostiles == 0;
    }

    private boolean needsNightCrafting(CompanionEntity companion, RoutineContext context, ShelterScan shelter) {
        if (!shelter.safe()) {
            return false;
        }
        if (context.foodItems() < FOOD_STOCKPILE_MIN) {
            return true;
        }
        if (context.toolTier() <= TIER_STONE) {
            return true;
        }
        return context.freeCapacity() <= JUNK_THRESHOLD_SLOTS / 2;
    }

    private String preferredCraftTarget(RoutineContext context) {
        if (context.foodItems() < FOOD_STOCKPILE_MIN) {
            return "food";
        }
        if (context.toolTier() <= TIER_STONE) {
            return "tool";
        }
        return "material";
    }

    private String chooseMiningTarget(CompanionEntity companion, RoutineContext context) {
        InventoryController invMining = companion.getInventoryController();
        if (invMining != null && invMining.countMatchingTarget("coal") < FUEL_STOCKPILE_MIN) {
            return "coal";
        }
        if (context.altitude() < LOW_ALTITUDE_Y) {
            return "stone";
        }
        return "wood";
    }

    private String chooseExploreTarget(RoutineContext context) {
        if (context.biomeKey().contains("desert")) {
            return "temple";
        }
        if (context.biomeKey().contains("forest")) {
            return "wood";
        }
        if (context.biomeKey().contains("plains")) {
            return "village";
        }
        return "area";
    }

    private String chooseFoodTarget(CompanionEntity companion, RoutineContext context) {
        if (context.farmPoi().isPresent()) {
            return "food";
        }
        if (context.nearWater()) {
            return "fish";
        }
        return "food";
    }

    private String chooseFuelTarget(CompanionEntity companion, RoutineContext context) {
        return companion.getBlockY() < LOW_ALTITUDE_Y ? "coal" : "wood";
    }

    private String preferredCropTarget(CompanionEntity companion, FarmScan scan) {
        InventoryController invCrop = companion.getInventoryController();
        String preferred = invCrop != null ? invCrop.preferredPlantingTarget() : "";
        return preferred.isBlank() ? "wheat" : preferred;
    }

    private String preferredSeedTarget(InventoryController inventoryController) {
        String target = inventoryController.preferredPlantingTarget();
        return target.isBlank() ? "wheat" : target;
    }

    private double seedPriority(String seedTarget) {
        return switch (seedTarget) {
            case "wheat" -> SEED_PRIORITY_WHEAT;
            case "carrot" -> SEED_PRIORITY_CARROT;
            case "potato" -> SEED_PRIORITY_POTATO;
            default -> 0.5D;
        };
    }

    private boolean scanNearbyWater(ServerWorld world, BlockPos origin, double radius) {
        int scanRadius = (int) Math.ceil(radius);
        for (BlockPos pos : BlockPos.iterate(origin.add(-scanRadius, -2, -scanRadius), origin.add(scanRadius, 2, scanRadius))) {
            if (world.getBlockState(pos).isOf(Blocks.WATER)) {
                return true;
            }
        }
        return false;
    }

    private boolean ownerAbsent(CompanionEntity companion) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        return owner == null || companion.squaredDistanceTo(owner) > PLAYER_ABSENT_DISTANCE * PLAYER_ABSENT_DISTANCE;
    }

    private String biomeKey(ServerWorld world, BlockPos pos) {
        return world.getBiome(pos)
            .getKey()
            .map(key -> key.getValue().getPath())
            .orElse("unknown");
    }

    private String dimensionKey(ServerWorld world) {
        return world.getRegistryKey().getValue().getPath();
    }

    private long normalizeTimeOfDay(long worldTime) {
        return Math.floorMod(worldTime, (long) FULL_DAY);
    }

    private long dayForTick(long worldTime) {
        return Math.floorDiv(Math.max(0L, worldTime), (long) FULL_DAY) + 1L;
    }

    private Season seasonForDay(long day) {
        int seasonIndex = (int) Math.floorMod(Math.max(0L, day - 1L) / SEASON_LENGTH_DAYS, 4L);
        return switch (seasonIndex) {
            case 0 -> Season.SPRING;
            case 1 -> Season.SUMMER;
            case 2 -> Season.AUTUMN;
            default -> Season.WINTER;
        };
    }

    private int weekDay(long day) {
        return (int) Math.max(1L, Math.floorMod(day - 1L, WEEK_CYCLE_DAYS) + 1L);
    }

    private double detectEquipmentTier(InventoryController inventoryController) {
        if (inventoryController.countMatchingTarget("netherite_pickaxe") > 0 || inventoryController.countMatchingTarget("netherite_sword") > 0) {
            return TIER_NETHERITE;
        }
        if (inventoryController.countMatchingTarget("diamond_pickaxe") > 0 || inventoryController.countMatchingTarget("diamond_sword") > 0) {
            return TIER_DIAMOND;
        }
        if (inventoryController.countMatchingTarget("iron_pickaxe") > 0 || inventoryController.countMatchingTarget("iron_sword") > 0) {
            return TIER_IRON;
        }
        if (inventoryController.countMatchingTarget("stone_pickaxe") > 0 || inventoryController.countMatchingTarget("stone_sword") > 0) {
            return TIER_STONE;
        }
        return TIER_WOOD;
    }

    private void incrementCountersFromActivity(Activity activity) {
        switch (activity) {
            case FARM_HARVEST -> this.todayHarvestCount += 4;
            case MINING -> this.todayMinedScore += 6;
            case ANIMAL_CARE -> this.todayFedAnimals++;
            case ORGANIZE -> this.todayStorageActions++;
            case SURVIVAL, GUARD -> this.todayCombatCount++;
            default -> {
            }
        }
    }

    private Activity activityFromRuntime(String actionId, String detail, Activity fallback) {
        String normalized = sanitize(actionId + ":" + detail);
        if (normalized.contains("farm")) {
            return normalized.contains("plant") ? Activity.FARM_PLANT : Activity.FARM_HARVEST;
        }
        if (normalized.contains("animal") || normalized.contains("feed")) {
            return Activity.ANIMAL_CARE;
        }
        if (normalized.contains("craft")) {
            return Activity.CRAFTING;
        }
        if (normalized.contains("build")) {
            return Activity.BUILDING;
        }
        if (normalized.contains("trade")) {
            return Activity.TRADING;
        }
        if (normalized.contains("explore")) {
            return Activity.EXPLORING;
        }
        if (normalized.contains("recover") || normalized.contains("heal")) {
            return Activity.SURVIVAL;
        }
        if (normalized.contains("sleep")) {
            return Activity.SLEEP;
        }
        if (normalized.contains("gather") || normalized.contains("dig")) {
            return Activity.MINING;
        }
        if (normalized.contains("inventory") || normalized.contains("store")) {
            return Activity.ORGANIZE;
        }
        return fallback == null ? Activity.NONE : fallback;
    }

    private void adaptTomorrow(DailySummary summary) {
        this.tomorrowAdjustments.replaceAll((activity, value) -> value * 0.5D);
        Activity weakest = Activity.fromActivityKey(summary.weakestActivity());
        Activity top = Activity.fromActivityKey(summary.topActivity());
        if (weakest != Activity.NONE) {
            this.tomorrowAdjustments.merge(weakest, PLAN_ADJUSTMENT_FACTOR, Double::sum);
        }
        if (top != Activity.NONE) {
            this.tomorrowAdjustments.merge(top, GOAL_ALIGNMENT_BONUS * 0.5D, Double::sum);
        }
    }

    private DailySummary buildSummaryForDay(long day) {
        Map<Activity, Integer> activityCounts = new HashMap<>();
        for (RoutineLogEntry entry : this.recentLogs) {
            if (entry.day() != day || "transition".equals(entry.event())) {
                continue;
            }
            activityCounts.merge(entry.activity(), 1, Integer::sum);
        }
        Activity top = activityCounts.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse(Activity.NONE);
        Activity weakest = activityCounts.entrySet().stream()
            .min(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse(Activity.NONE);
        String reportCode = REPORT_KEY_PREFIX
            + "day=" + day
            + ":top=" + sanitize(top.name())
            + ":harvest=" + this.todayHarvestCount
            + ":mined=" + this.todayMinedScore
            + ":travel=" + format(this.todayTravelDistance)
            + ":combat=" + this.todayCombatCount;
        return new DailySummary(day, reportCode, sanitize(top.name()), sanitize(weakest.name()), this.todayHarvestCount, this.todayMinedScore, this.todayCombatCount, this.todayTravelDistance);
    }

    private void recordLog(long tick, long day, Phase phase, Activity activity, String event, String statusCode, double score) {
        this.recentLogs.addFirst(new RoutineLogEntry(tick, day, phase, activity, event, statusCode, score));
        trimDeque(this.recentLogs, LOG_MAX_ENTRIES);
    }

    private void publishEvent(String eventType, String detail, long tick) {
        this.eventBus.publish(eventType, new TaskEventBus.TaskEvent(sanitize(this.activeActivity.name()), detail, tick));
    }

    private void debugLog(CompanionEntity companion, RoutineContext context, RoutineCandidate candidate) {
        long gameTime = companion.getWorld().getTime();
        if (gameTime - this.lastDebugLogTick < DEBUG_LOG_INTERVAL) {
            return;
        }
        this.lastDebugLogTick = gameTime;
        AiCompanionMod.LOGGER.debug(
            "Routine phase={} state={} activity={} score={} reason={} danger={} hostiles={} inv_free={}",
            context.phase(),
            this.state,
            candidate.activity(),
            format(candidate.priority()),
            candidate.statusCode(),
            format(companion.getBehaviorSettings().getLastDangerScore()),
            context.hostileCount(),
            context.freeCapacity()
        );
    }

    private NbtCompound encodeLearningStats() {
        NbtCompound root = new NbtCompound();
        for (Phase phase : Phase.values()) {
            NbtCompound phaseTag = new NbtCompound();
            for (Activity activity : Activity.values()) {
                phaseTag.put(activity.name(), this.learningByPhase.get(phase).get(activity).toNbt());
            }
            root.put(phase.name(), phaseTag);
        }
        return root;
    }

    private void decodeLearningStats(NbtCompound root) {
        if (root == null) {
            return;
        }
        for (Phase phase : Phase.values()) {
            NbtCompound phaseTag = root.getCompound(phase.name());
            for (Activity activity : Activity.values()) {
                this.learningByPhase.get(phase).get(activity).readNbt(phaseTag.getCompound(activity.name()));
            }
        }
    }

    private NbtCompound encodePatternWeights() {
        NbtCompound root = new NbtCompound();
        for (Phase phase : Phase.values()) {
            NbtCompound phaseTag = new NbtCompound();
            for (Map.Entry<Activity, Integer> entry : this.playerPatternWeights.get(phase).entrySet()) {
                phaseTag.putInt(entry.getKey().name(), entry.getValue());
            }
            root.put(phase.name(), phaseTag);
        }
        return root;
    }

    private void decodePatternWeights(NbtCompound root) {
        if (root == null) {
            return;
        }
        for (Phase phase : Phase.values()) {
            NbtCompound phaseTag = root.getCompound(phase.name());
            for (Activity activity : Activity.values()) {
                this.playerPatternWeights.get(phase).put(activity, phaseTag.getInt(activity.name()));
            }
        }
    }

    private NbtCompound encodeTomorrowAdjustments() {
        NbtCompound root = new NbtCompound();
        for (Map.Entry<Activity, Double> entry : this.tomorrowAdjustments.entrySet()) {
            root.putDouble(entry.getKey().name(), entry.getValue());
        }
        return root;
    }

    private void decodeTomorrowAdjustments(NbtCompound root) {
        this.tomorrowAdjustments.clear();
        if (root == null) {
            return;
        }
        for (Activity activity : Activity.values()) {
            if (root.contains(activity.name())) {
                this.tomorrowAdjustments.put(activity, root.getDouble(activity.name()));
            }
        }
    }

    private void decayPlayerPatterns() {
        for (EnumMap<Activity, Integer> weights : this.playerPatternWeights.values()) {
            weights.replaceAll((activity, value) -> Math.max(0, value - Math.max(1, PLAYER_PATTERN_HISTORY / 7)));
        }
    }

    private void trimLearning(LearningStat stat) {
        while (stat.days().size() > LEARNING_WINDOW_DAYS) {
            stat.removeOldest();
        }
    }

    private void trimPatternWeights(EnumMap<Activity, Integer> weights) {
        int total = weights.values().stream().mapToInt(Integer::intValue).sum();
        if (total <= PLAYER_PATTERN_HISTORY * 4) {
            return;
        }
        weights.replaceAll((activity, value) -> Math.max(0, value - 1));
    }

    private <T> void trimDeque(Deque<T> deque, int maxSize) {
        while (deque.size() > maxSize) {
            deque.removeLast();
        }
    }

    private String blankFallback(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private long dayStartTick(long worldTimeOfDay) {
        return dayForTick(worldTimeOfDay) * (long) FULL_DAY;
    }

    private String nextPlannedAction(DailyPlan plan, long worldTimeOfDay) {
        if (plan == null || plan.phases().isEmpty()) {
            return "none";
        }
        long currentTick = Math.max(0L, worldTimeOfDay);
        for (DailyPhase phase : plan.phases()) {
            if (currentTick < phase.endTick()) {
                return blankFallback(phase.action(), "none");
            }
        }
        return blankFallback(plan.phases().getFirst().action(), "none");
    }

    private Optional<RoutineLogEntry> latestLogEntry() {
        return this.recentLogs.stream().findFirst();
    }

    private Optional<DailySummary> latestSummary() {
        return this.dailySummaries.stream().findFirst();
    }

    private Optional<Map.Entry<Activity, Double>> strongestTomorrowAdjustment() {
        return this.tomorrowAdjustments.entrySet().stream()
            .max(Comparator.comparingDouble(entry -> Math.abs(entry.getValue())))
            .map(entry -> new AbstractMap.SimpleImmutableEntry<>(entry.getKey(), entry.getValue()));
    }

    private String format(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private String formatPos(BlockPos pos) {
        return pos == null ? "" : pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private String sanitize(String value) {
        return value == null || value.isBlank()
            ? "none"
            : value.toLowerCase(Locale.ROOT).replace(' ', '_').replace(':', '_');
    }

    private <E extends Enum<E>> E parseEnum(String name, E fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(fallback.getDeclaringClass(), name);
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    private DailyPlan generateOfflineRoutine(long start) {
        return new DailyPlan(
            List.of(
                new DailyPhase("wait", start, start + OFFLINE_SAFE_MODE_DELAY),
                new DailyPhase("observe", start + OFFLINE_SAFE_MODE_DELAY, start + ROUTINE_EVENING_TICK),
                new DailyPhase("guard", start + ROUTINE_EVENING_TICK, start + (long) FULL_DAY)
            ),
            "routine:offline_safe:autonomy=" + OFFLINE_AUTONOMY_LEVEL + ":defense_only=" + OFFLINE_DEFENSE_ONLY
        );
    }

    private int routineAutonomyLevel(CompanionEntity companion, ServerWorld world) {
        return autonomyLevelForOwnerState(companion, world);
    }

    public enum Phase {
        DAWN,
        DAY,
        DUSK,
        NIGHT
    }

    private enum Season {
        SPRING,
        SUMMER,
        AUTUMN,
        WINTER
    }

    private enum RoutineState {
        IDLE,
        ACTIVE,
        PAUSED,
        INTERRUPTED,
        SUGGESTING
    }

    public enum Activity {
        NONE(false, false),
        OBSERVE(false, false),
        FARM_HARVEST(true, false),
        FARM_PLANT(true, false),
        ANIMAL_CARE(true, false),
        MINING(true, false),
        BUILDING(true, false),
        EXPLORING(true, false),
        TRADING(true, false),
        RETURN_HOME(true, false),
        ORGANIZE(false, true),
        SECURE_SHELTER(false, true),
        CRAFTING(false, true),
        SLEEP(false, true),
        GUARD(false, true),
        SURVIVAL(false, true),
        FOOD_STOCKPILE(true, false),
        FUEL_STOCKPILE(true, false),
        CAMP(true, false);

        private final boolean outdoor;
        private final boolean indoor;

        Activity(boolean outdoor, boolean indoor) {
            this.outdoor = outdoor;
            this.indoor = indoor;
        }

        public boolean isOutdoor() {
            return this.outdoor;
        }

        public boolean isIndoor() {
            return this.indoor;
        }

        static Activity fromActivityKey(String key) {
            if (key == null || key.isBlank()) {
                return NONE;
            }
            String normalized = key.toLowerCase(Locale.ROOT);
            if ("food".equals(normalized) || normalized.contains("fish") || normalized.contains("harvest")) {
                return FOOD_STOCKPILE;
            }
            if ("wood".equals(normalized) || "coal".equals(normalized) || normalized.contains("fuel") || normalized.contains("charcoal")) {
                return FUEL_STOCKPILE;
            }
            if ("stone".equals(normalized) || "sand".equals(normalized) || "dirt".equals(normalized) || "utility".equals(normalized) || normalized.contains("mine")) {
                return MINING;
            }
            if (normalized.contains("combat")) {
                return SURVIVAL;
            }
            if (normalized.contains("farm")) {
                return FARM_HARVEST;
            }
            if (normalized.contains("build")) {
                return BUILDING;
            }
            if (normalized.contains("explore")) {
                return EXPLORING;
            }
            if (normalized.contains("trade")) {
                return TRADING;
            }
            if (normalized.contains("gather") || normalized.contains("dig") || normalized.contains("mine")) {
                return MINING;
            }
            if (normalized.contains("sleep")) {
                return SLEEP;
            }
            if (normalized.contains("inventory") || normalized.contains("store")) {
                return ORGANIZE;
            }
            if (normalized.contains("craft")) {
                return CRAFTING;
            }
            return switch (normalized) {
                case "food" -> FOOD_STOCKPILE;
                case "fuel" -> FUEL_STOCKPILE;
                case "return" -> RETURN_HOME;
                default -> NONE;
            };
        }
    }

    public record DailyPlan(List<DailyPhase> phases, String statusCode) {
        public DailyPlan {
            phases = phases == null ? List.of() : List.copyOf(phases);
            statusCode = statusCode == null ? "" : statusCode;
        }
    }

    public record DailyPhase(String action, long startTick, long endTick) {
        public DailyPhase {
            action = action == null ? "" : action;
            startTick = Math.max(0L, startTick);
            endTick = Math.max(startTick, endTick);
        }
    }

    private record RoutineCandidate(
        Activity activity,
        CompanionDirective directive,
        String statusCode,
        double priority,
        String requestedAction,
        String target,
        BlockPos anchor,
        boolean autoExecutable
    ) {
    }

    private record RoutineContext(
        Phase phase,
        long timeOfDay,
        long day,
        boolean raining,
        boolean thundering,
        double healthRatio,
        int foodLevel,
        int freeCapacity,
        int foodItems,
        int hostileCount,
        int hazardCount,
        int villagerCount,
        boolean offlineSafeMode,
        boolean ownerAbsent,
        Optional<PointOfInterestMemory> homePoi,
        Optional<PointOfInterestMemory> farmPoi,
        Optional<PointOfInterestMemory> storagePoi,
        Optional<BlockPos> bedPos,
        Optional<BlockPos> workstationPos,
        Optional<BlockPos> homeAnchor,
        boolean nearWater,
        String biomeKey,
        double altitude,
        String dimensionKey,
        double toolTier
    ) {
    }

    private record FarmScan(int cropCount, int matureCount, int emptyPlots, int farmlandCount) {
        double matureRatio() {
            return this.cropCount <= 0 ? 0.0D : this.matureCount / (double) this.cropCount;
        }
    }

    private record ShelterScan(boolean safe, int lightSources, int doorCount, int hostiles, int roofBlocks) {
    }

    private static final class LearningStat {
        private final Deque<Integer> days = new ArrayDeque<>();
        private final Deque<Boolean> results = new ArrayDeque<>();

        void record(boolean success, long day) {
            this.days.addLast((int) Math.max(0L, day));
            this.results.addLast(success);
        }

        void removeOldest() {
            if (!this.days.isEmpty()) {
                this.days.removeFirst();
            }
            if (!this.results.isEmpty()) {
                this.results.removeFirst();
            }
        }

        void reset() {
            this.days.clear();
            this.results.clear();
        }

        double successRate() {
            if (this.results.isEmpty()) {
                return 0.0D;
            }
            long successCount = this.results.stream().filter(Boolean::booleanValue).count();
            return successCount / (double) this.results.size();
        }

        Deque<Integer> days() {
            return this.days;
        }

        NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            NbtList dayList = new NbtList();
            for (Integer day : this.days) {
                dayList.add(NbtString.of(String.valueOf(day)));
            }
            NbtList resultList = new NbtList();
            for (Boolean result : this.results) {
                resultList.add(NbtString.of(result ? "1" : "0"));
            }
            nbt.put("days", dayList);
            nbt.put("results", resultList);
            return nbt;
        }

        void readNbt(NbtCompound nbt) {
            reset();
            for (NbtElement element : nbt.getList("days", NbtElement.STRING_TYPE)) {
                this.days.addLast(Integer.parseInt(element.asString()));
            }
            for (NbtElement element : nbt.getList("results", NbtElement.STRING_TYPE)) {
                this.results.addLast("1".equals(element.asString()));
            }
        }
    }

    private record RoutineLogEntry(long tick, long day, Phase phase, Activity activity, String event, String statusCode, double score) {
        NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putLong("tick", this.tick);
            nbt.putLong("day", this.day);
            nbt.putString("phase", this.phase.name());
            nbt.putString("activity", this.activity.name());
            nbt.putString("event", this.event);
            nbt.putString("status", this.statusCode);
            nbt.putDouble("score", this.score);
            return nbt;
        }

        static RoutineLogEntry fromNbt(NbtCompound nbt) {
            return new RoutineLogEntry(
                nbt.getLong("tick"),
                nbt.getLong("day"),
                Phase.valueOf(nbt.getString("phase")),
                Activity.valueOf(nbt.getString("activity")),
                nbt.getString("event"),
                nbt.getString("status"),
                nbt.getDouble("score")
            );
        }
    }

    private record DailySummary(long day, String reportCode, String topActivity, String weakestActivity, int harvestCount, int minedScore, int combatCount, double travelDistance) {
        NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putLong("day", this.day);
            nbt.putString("report", this.reportCode);
            nbt.putString("top", this.topActivity);
            nbt.putString("weakest", this.weakestActivity);
            nbt.putInt("harvest", this.harvestCount);
            nbt.putInt("mined", this.minedScore);
            nbt.putInt("combat", this.combatCount);
            nbt.putDouble("travel", this.travelDistance);
            return nbt;
        }

        static DailySummary fromNbt(NbtCompound nbt) {
            return new DailySummary(
                nbt.getLong("day"),
                nbt.getString("report"),
                nbt.getString("top"),
                nbt.getString("weakest"),
                nbt.getInt("harvest"),
                nbt.getInt("mined"),
                nbt.getInt("combat"),
                nbt.getDouble("travel")
            );
        }
    }
}
