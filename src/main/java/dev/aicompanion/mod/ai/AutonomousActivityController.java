package dev.aicompanion.mod.ai;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.action.ActionRegistry;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.behavior.RuntimeTaskResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.observation.curiosity.CuriosityDriver;
import dev.aicompanion.mod.task.auto.AutoDailyRoutine;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public final class AutonomousActivityController {
    private static final long BALANCED_DECISION_INTERVAL = 200L;
    private static final long INDEPENDENT_DECISION_INTERVAL = 120L;
    private static final double DIRECTIVE_SWITCH_MARGIN = 0.85D;
    private static final double ROUTINE_WEIGHT = 0.3D;
    private static final double CURIOSITY_WEIGHT = 0.2D;
    private static final double ANIMAL_CARE_BASE_SCORE = 3.0D;
    private static final double ANIMAL_BREED_BONUS = 2.0D;
    private static final double CHEST_ORG_BASE_SCORE = 2.5D;
    private static final double INVENTORY_FULL_BONUS = 3.5D;
    private static final double PATROL_BASE_SCORE = 3.0D;
    private static final double NIGHT_PATROL_BONUS = 2.5D;
    private static final double COOKING_BASE_SCORE = 2.5D;
    private static final double RAW_FOOD_BONUS = 2.5D;
    private static final double CHAIN_SCORE_BONUS = 0.15D;
    private static final int MAX_CHAIN_LENGTH = 4;
    private static final long TRANSITION_DELAY_TICKS = 40L;
    private static final long MIN_ACTIVITY_TICKS = 200L;
    private static final double EFFICIENCY_THRESHOLD = 0.2D;
    private static final int HISTORY_SIZE = 20;
    private static final double DIVERSITY_BONUS = 0.1D;
    private static final double REPETITION_PENALTY = 0.15D;
    private static final long SCORE_DEBUG_INTERVAL = 200L;
    private static final long MONITOR_INTERVAL = 60L;
    private static final long STALL_THRESHOLD_TICKS = 300L;
    private static final String NBT_KEY_AUTONOMOUS = "autonomous_state";
    private static final String EVENT_KEY_PREFIX = "autonomous_event_";
    private static final double HAPPY_ACTIVE_BONUS = 0.1D;
    private static final double AFRAID_SAFE_BONUS = 0.2D;
    private static final double BORED_NOVEL_BONUS = 0.15D;
    private static final double TRUST_ADVENTUROUS_THRESHOLD = 0.6D;
    private static final double TRUST_PLAYFUL_THRESHOLD = 0.8D;
    private static final double RAIN_INDOOR_BONUS = 0.2D;
    private static final double CLEAR_OUTDOOR_BONUS = 0.1D;
    private static final double EMERGENCY_OVERRIDE_SCORE = 10.0D;
    private static final double IDLE_THRESHOLD = 0.15D;
    private static final double IDLE_FOLLOW_WEIGHT = 0.5D;
    private static final double IDLE_OBSERVE_WEIGHT = 0.3D;
    private static final double IDLE_SIT_WEIGHT = 0.2D;
    private static final double SUCCESS_FEEDBACK = 0.05D;
    private static final double FAILURE_FEEDBACK = 0.1D;
    private static final double GOAL_ALIGNMENT_BONUS = 0.2D;
    private static final double COST_WEIGHT = 0.3D;
    private static final double VALUE_WEIGHT = 0.7D;
    private static final double OWNER_ABSENT_SAFE_BONUS = 0.35D;
    private static final double OWNER_FAR_SAFE_BONUS = 0.15D;
    private static final double OWNER_FAR_RISK_PENALTY = 0.2D;
    private static final double COOP_SCORE_BONUS = 0.35D;
    private static final long AUTONOMOUS_TICK_INTERVAL = 20L;
    private static final List<String> RESOURCE_SCOUT_PRIORITY = List.of("food", "wood", "coal", "stone", "utility", "sand", "dirt");
    private static final int EVENT_HISTORY_SIZE = 16;

    private long lastDecisionTick = -1L;
    private String lastDecisionKey = "";
    private long lastDebugTick = -1L;
    private long currentActivityStartedAt = -1L;
    private long lastMonitorTick = -1L;
    private long lastProgressTick = -1L;
    private long lastOutcomeFeedbackTick = -1L;
    private BlockPos lastProgressPos = BlockPos.ORIGIN;
    private String currentActivityStatus = "autonomy:state:idle";
    private final Deque<String> activityHistory = new ArrayDeque<>();
    private final Deque<String> eventHistory = new ArrayDeque<>();
    private final Deque<AutonomousDecision> reservedActions = new ArrayDeque<>();
    private final Map<String, ActivityStats> activityStats = new LinkedHashMap<>();
    private final InventoryController inventoryController;
    private final ActionRegistry actionRegistry;
    private final AutoDailyRoutine autoDailyRoutine;
    private final CuriosityDriver curiosityDriver;

    public AutonomousActivityController(
        InventoryController inventoryController,
        ActionRegistry actionRegistry,
        AutoDailyRoutine autoDailyRoutine,
        CuriosityDriver curiosityDriver
    ) {
        this.inventoryController = inventoryController;
        this.actionRegistry = actionRegistry;
        this.autoDailyRoutine = autoDailyRoutine;
        this.curiosityDriver = curiosityDriver;
    }

    public void tick(CompanionEntity companion) {
        if (companion.getMemorySystem() == null) {
            return;
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        AutonomyLevel autonomy = companion.getBehaviorSettings().getAutonomy();
        long gameTime = companion.getWorld().getTime();
        monitorCurrentActivity(companion, gameTime);
        ingestRuntimeFeedback(companion, gameTime);

        // 플레이어가 최근에 명령을 내린 경우 자율 활동이 덮어쓰지 못함 (5분 = 6000 ticks)
        if (companion.getBehaviorSettings().hasRecentPlayerCommandHold(gameTime)) {
            return;
        }

        // 플레이어가 명시적으로 준 directive는 자율 활동이 덮어쓰지 못함
        CompanionDirective currentDirective = companion.getBehaviorSettings().getCurrentDirective();
        if (currentDirective != CompanionDirective.FOLLOW_PLAYER
            && currentDirective != CompanionDirective.OBSERVE_WORLD
            && currentDirective != CompanionDirective.WAIT) {
            // BUILD_STRUCTURE, GATHER_RESOURCE, COMBAT_SUPPORT 등 플레이어 명령 중이면 스킵
            return;
        }
        if (shouldSkipTick(owner == null, companion.isInFirstContactSequence(), companion.getTarget() != null, gameTime, this.lastDecisionTick, autonomy)) {
            return;
        }

        DecisionContext decisionContext = chooseDecision(companion, owner, autonomy);
        Optional<ScoredDecision> decision = decisionContext.decision();
        if (decision.isEmpty()) {
            setIdleStatus(companion, gameTime);
            return;
        }

        applyDecision(companion, decisionContext, gameTime);
        debugScores(companion, decisionContext, gameTime);
    }

    private DecisionContext chooseDecision(CompanionEntity companion, ServerPlayerEntity owner, AutonomyLevel autonomy) {
        if (owner == null) {
            return chooseOwnerAbsentDecision(companion, autonomy);
        }
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        double dangerScore = companion.getBehaviorSettings().getLastDangerScore();
        String preferredExploreTarget = preferredExplorationTarget(companion, snapshot, autonomy);
        List<ScoredDecision> candidates = new ArrayList<>();
        candidates.add(scored(scoreCombat(snapshot, companion, owner, dangerScore) + routineBonus(companion, "combat"), decision("combat-support", CompanionDirective.COMBAT_SUPPORT, "COMBAT_SUPPORT", "protection_combat")));
        candidates.add(scored(scoreRegroup(snapshot, autonomy) + routineBonus(companion, "return"), decision("regroup-owner", CompanionDirective.FOLLOW_PLAYER, "FOLLOW_PLAYER", "follow_positioning")));
        candidates.add(scored(scoreTerrainCleanup(companion, owner), decision("dig-near-owner", CompanionDirective.DIG_TERRAIN, "DIG_TERRAIN", "mining_digging").withMode("flatten near player")));
        candidates.add(scored(scoreShelter(snapshot, companion, owner, autonomy, dangerScore) + routineBonus(companion, "build"), decision("build-shelter", CompanionDirective.BUILD_STRUCTURE, "BUILD_STRUCTURE", "building_placing").withTarget("small_shelter")));
        candidates.add(scored(scoreFarming(snapshot, companion, autonomy) + routineBonus(companion, "farm"), decision("farm-nearby", CompanionDirective.FARMING_ASSIST, "HARVEST_RIPE_CROPS", "farm_management").withTarget(preferredFarmingTarget(companion)).withMode("harvest_ripe")));
        candidates.add(new ScoredDecision(
            scoreExploration(snapshot, companion, autonomy, dangerScore, preferredExploreTarget)
                + routineBonus(companion, "explore")
                + curiosityBonus(),
            decision(
                preferredExploreTarget.isBlank() ? "explore-area" : "explore-" + preferredExploreTarget,
                CompanionDirective.EXPLORE_AREA,
                "EXPLORE_AREA",
                "exploration_navigation"
            ).withExplorationTarget(preferredExploreTarget)
        ));

        findNearbyResourceTarget(companion, autonomy).ifPresent(resource ->
            candidates.add(scored(
                scoreGather(companion, resource, snapshot, autonomy, dangerScore) + routineBonus(companion, resource),
                decision("gather-" + resource, CompanionDirective.GATHER_RESOURCE, "GATHER_RESOURCE", "gathering_resources").withTarget(resource)
            ))
        );
        candidates.add(scored(scoreAnimalCare(snapshot, companion, autonomy), animalCareDecision(snapshot, companion)));
        candidates.add(scored(scoreInventoryOrganization(snapshot, companion), inventoryDecision(snapshot, companion)));
        candidates.add(scored(scorePatrol(snapshot, companion, autonomy, dangerScore), decision("patrol-base", CompanionDirective.PATROL_AREA, "PATROL_AREA", "follow_positioning")));
        candidates.add(scored(scoreCooking(snapshot, companion), decision("cook-food", CompanionDirective.CRAFTING_ASSIST, "SMELT_ITEMS", "crafting_preparation").withTarget("food").withMode("smelt_or_cook")));
        AutonomousDecision reserved = reservedActions.peekFirst();
        if (reserved != null) {
            candidates.add(scored(scoreFollowUpReservation(companion), reserved));
        }
        List<ScoredDecision> adjusted = adjustCandidateScores(companion, candidates, dangerScore, false);
        Optional<ScoredDecision> selected = selectDecision(companion, autonomy, snapshot, adjusted);
        Optional<ScoredDecision> stabilized = applyDirectiveHysteresis(companion, selected, adjusted, autonomy);
        return new DecisionContext(stabilized, adjusted);
    }

    private DecisionContext chooseOwnerAbsentDecision(CompanionEntity companion, AutonomyLevel autonomy) {
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        double dangerScore = companion.getBehaviorSettings().getLastDangerScore();
        List<ScoredDecision> candidates = new ArrayList<>();
        candidates.add(scored(scoreFarming(snapshot, companion, autonomy) + routineBonus(companion, "farm"), decision("farm-nearby", CompanionDirective.FARMING_ASSIST, "HARVEST_RIPE_CROPS", "farm_management").withTarget(preferredFarmingTarget(companion)).withMode("harvest_ripe")));
        candidates.add(scored(scoreAnimalCare(snapshot, companion, autonomy), animalCareDecision(snapshot, companion)));
        candidates.add(scored(scoreInventoryOrganization(snapshot, companion), inventoryDecision(snapshot, companion)));
        candidates.add(scored(scorePatrol(snapshot, companion, autonomy, dangerScore), decision("patrol-base", CompanionDirective.PATROL_AREA, "PATROL_AREA", "follow_positioning")));
        candidates.add(scored(scoreCooking(snapshot, companion), decision("cook-food", CompanionDirective.CRAFTING_ASSIST, "SMELT_ITEMS", "crafting_preparation").withTarget("food").withMode("smelt_or_cook")));
        candidates.add(scored(Math.max(IDLE_THRESHOLD, 0.35D), decision("owner-absent-observe", CompanionDirective.OBSERVE_WORLD, "OBSERVE_WORLD", "observation_reporting")));
        List<ScoredDecision> adjusted = adjustCandidateScores(companion, candidates, dangerScore, true);
        Optional<ScoredDecision> selected = selectDecision(companion, autonomy, snapshot, adjusted);
        return new DecisionContext(selected, adjusted);
    }

    private double scoreCombat(CompanionPerceptionSnapshot snapshot, CompanionEntity companion, ServerPlayerEntity owner, double dangerScore) {
        if (owner == null) {
            return -10.0D;
        }
        double successBias = companion.getMemorySystem().getActionOutcome("combat_support").successRate();
        double habitBias = companion.getHabitAnalyzer().snapshot().combatRatio() > 0.18D ? 2.0D : -0.5D;
        double ownerPressure = owner.getHealth() <= 8.0D ? 2.5D : 0.0D;
        double autonomyBias = companion.getBehaviorSettings().getAutonomy() == AutonomyLevel.INDEPENDENT ? -1.0D : 1.0D;
        return snapshot.nearbyHostileCount() * 4.0D
            + dangerScore
            + ownerPressure
            + habitBias
            + autonomyBias
            + (snapshot.isCompanionLowHealth() ? -8.0D : successBias * 2.0D);
    }

    private double scoreRegroup(CompanionPerceptionSnapshot snapshot, AutonomyLevel autonomy) {
        if (!snapshot.isOwnerFarAway()) {
            return -4.0D;
        }
        return autonomy == AutonomyLevel.INDEPENDENT ? 2.0D : 6.0D;
    }

    private double scoreTerrainCleanup(CompanionEntity companion, ServerPlayerEntity owner) {
        if (!needsTerrainCleanup(companion, owner)) {
            return -3.0D;
        }
        return companion.getPerceptionSnapshot().nearbyHazardBlocks() > 0 ? 9.0D : 5.0D;
    }

    private double scoreShelter(CompanionPerceptionSnapshot snapshot, CompanionEntity companion, ServerPlayerEntity owner, AutonomyLevel autonomy, double dangerScore) {
        if (autonomy != AutonomyLevel.INDEPENDENT || !shouldStartShelterBuild(companion, owner)) {
            return -4.0D;
        }
        double score = snapshot.isNight() ? 7.0D : 0.0D;
        if (snapshot.isCompanionLowHealth() || snapshot.isCompanionHungry()) {
            score += 4.0D;
        }
        double buildConfidence = companion.getMemorySystem().getActionOutcome("build_structure").successRate();
        double badSitePenalty = companion.getMemorySystem().findNearestPointOfInterest("bad_build_site", owner.getBlockPos(), 12.0D).isPresent() ? 2.5D : 0.0D;
        return score
            + Math.min(4.0D, dangerScore * 0.5D)
            + (buildConfidence - 0.5D) * 4.0D
            + continuityBias(companion, CompanionDirective.BUILD_STRUCTURE)
            - badSitePenalty
            - companion.getMemorySystem().countRecentActionFailuresContaining("build", 4) * 0.5D;
    }

    private double scoreFarming(CompanionPerceptionSnapshot snapshot, CompanionEntity companion, AutonomyLevel autonomy) {
        if (snapshot.nearbyCropBlocks() == 0 && snapshot.nearbyFarmlandBlocks() == 0) {
            return -3.0D;
        }
        String crop = preferredFarmingTarget(companion);
        double inventoryPenalty = this.inventoryController.estimatedFreeCapacity() <= 2 ? 2.0D : 0.0D;
        double farmConfidence = companion.getMemorySystem().getActionOutcome("farm_harvest").successRate()
            + companion.getMemorySystem().getActionOutcome("farm_plant").successRate()
            - 1.0D;
        double cropBias = companion.getMemorySystem().getActionOutcome("farm_harvest_" + crop).successRate()
            + companion.getMemorySystem().getActionOutcome("farm_plant_" + crop).successRate()
            - 1.0D;
        double strategyValueBias = companion.getMemorySystem().getStrategyValue("farm_" + crop);
        return (autonomy == AutonomyLevel.INDEPENDENT ? 4.5D : 3.0D)
            - inventoryPenalty
            + 2.0D * (snapshot.nearbyCropBlocks() > 0 ? 0.5D : 0.0D)
            + farmConfidence * 2.0D
            + cropBias
            + strategyValueBias * 3.0D
            + continuityBias(companion, CompanionDirective.FARMING_ASSIST)
            - companion.getMemorySystem().countRecentActionFailuresContaining("farm", 4) * 0.35D;
    }

    private double scoreExploration(CompanionPerceptionSnapshot snapshot, CompanionEntity companion, AutonomyLevel autonomy, double dangerScore, String target) {
        if (companion.getMemorySystem().isActionOnCooldown("explore_area", companion.getWorld().getTime())) {
            return -8.0D;
        }
        if (snapshot.nearbyHostileCount() > 0 || snapshot.isCompanionLowHealth() || snapshot.isOwnerFarAway() || dangerScore >= 3.5D) {
            return -6.0D;
        }
        double successBias = companion.getMemorySystem().getExplorationTargetConfidence(target);
        double episodeBias = target == null || target.isBlank()
            ? 0.5D
            : companion.getMemorySystem().getActionOutcome("episode_explore_" + target).successRate();
        double playerFeedbackPenalty = target == null || target.isBlank()
            ? 0.0D
            : (0.5D - companion.getMemorySystem().getActionOutcome("player_feedback_explore_" + target).successRate()) * 3.0D;
        double strategyValueBias = target == null || target.isBlank() ? 0.0D : companion.getMemorySystem().getStrategyValue("explore_" + target);
        double emptySectorPenalty = companion.getMemorySystem().getExplorationTargetMissCount(target) * 0.25D;
        double poiBias = companion.getMemorySystem().snapshotPointsOfInterest().size() < 4 ? 2.0D : 0.5D;
        double autonomyBias = autonomy == AutonomyLevel.INDEPENDENT ? 3.0D : 1.0D;
        double inventoryPenalty = this.inventoryController.isInventoryPressured() ? 3.0D : 0.0D;
        double cycleBias = companion.getBehaviorSettings().getLastWorkCycleSummary().startsWith("inventory:container-store") ? 1.5D : 0.0D;
        double targetBias = explorationTargetBias(companion, snapshot, target);
        double recentMissPenalty = companion.getMemorySystem().countRecentActionFailuresContaining("empty sector", 4) * 0.5D;
        return poiBias
            + autonomyBias
            + successBias * 2.0D
            + (episodeBias - 0.5D) * 2.5D
            + strategyValueBias * 3.0D
            + targetBias
            + continuityBias(companion, CompanionDirective.EXPLORE_AREA)
            - inventoryPenalty
            + cycleBias
            - playerFeedbackPenalty
            - emptySectorPenalty
            - recentMissPenalty;
    }

    private double scoreGather(CompanionEntity companion, String resource, CompanionPerceptionSnapshot snapshot, AutonomyLevel autonomy, double dangerScore) {
        if (companion.getMemorySystem().isActionOnCooldown("gather_" + resource, companion.getWorld().getTime())
            || companion.getMemorySystem().isActionOnCooldown("gather_resource", companion.getWorld().getTime())) {
            return -8.0D;
        }
        if (snapshot.isCompanionLowHealth() || snapshot.isCompanionHungry() && !"food".equals(resource) || dangerScore >= 6.0D) {
            return -4.0D;
        }
        double successBias = companion.getMemorySystem().getActionOutcome("gather_" + resource).successRate();
        double familyBias = "food".equals(resource) ? companion.getMemorySystem().getAverageSuccessRate("farm_") : companion.getMemorySystem().getAverageSuccessRate("gather_");
        double inventoryPenalty = this.inventoryController.isInventoryPressured() && !"food".equals(resource) ? 4.0D : 0.0D;
        double rareBudgetPenalty = this.inventoryController.shouldPreserveRareMaterialBudgetFor(resource) ? 3.5D : 0.0D;
        double bulkPenalty = this.inventoryController.isLowValueBulkResource(resource) && this.inventoryController.estimatedFreeCapacity() <= 3 ? 1.5D : 0.0D;
        double cycleBias = companion.getBehaviorSettings().getLastWorkCycleSummary().startsWith("inventory:container-store")
            || companion.getBehaviorSettings().getLastWorkCycleSummary().startsWith("inventory:owner-handoff")
            || companion.getBehaviorSettings().getLastWorkCycleSummary().startsWith("observe")
            ? 1.5D : 0.0D;
        double playerPreferenceBias = companion.getPlayerPreferenceModel().gatherBias(resource) - 0.5D;
        double episodeBias = companion.getMemorySystem().getActionOutcome("episode_gather_" + resource).successRate() - 0.5D;
        double strategyValueBias = companion.getMemorySystem().getStrategyValue("gather_" + resource);
        double playerFeedbackPenalty = (0.5D - companion.getMemorySystem().getActionOutcome("player_feedback_gather_" + resource).successRate()) * 3.0D;
        double storageFailurePenalty = this.inventoryController.isInventoryPressured()
            ? companion.getMemorySystem().countRecentActionFailuresContaining("container", 4) * 0.6D
            : 0.0D;
        return (autonomy == AutonomyLevel.INDEPENDENT ? 3.5D : 2.5D)
            + successBias * 2.0D
            + familyBias
            + playerPreferenceBias * 2.0D
            + episodeBias * 2.5D
            + strategyValueBias * 3.0D
            + continuityBias(companion, CompanionDirective.GATHER_RESOURCE)
            - inventoryPenalty
            - rareBudgetPenalty
            - bulkPenalty
            - storageFailurePenalty
            - playerFeedbackPenalty
            + cycleBias;
    }

    private double scoreAnimalCare(CompanionPerceptionSnapshot snapshot, CompanionEntity companion, AutonomyLevel autonomy) {
        if (snapshot.nearbyPassiveCount() <= 0) {
            return -5.0D;
        }
        double feedConfidence = companion.getMemorySystem().getActionOutcome("feed_animals").successRate();
        double breedConfidence = companion.getMemorySystem().getActionOutcome("breed_animals").successRate();
        double breedingBias = this.inventoryController.countMatchingTarget("food") >= 8 ? ANIMAL_BREED_BONUS : 0.0D;
        double autonomyBias = autonomy == AutonomyLevel.INDEPENDENT ? 1.25D : 0.5D;
        double nightPenalty = snapshot.isNight() ? 1.0D : 0.0D;
        return ANIMAL_CARE_BASE_SCORE
            + Math.min(3.0D, snapshot.nearbyPassiveCount() * 0.35D)
            + feedConfidence * 1.5D
            + breedConfidence
            + breedingBias
            + continuityBias(companion, CompanionDirective.ANIMALS_ASSIST)
            + autonomyBias
            - nightPenalty;
    }

    private double scoreInventoryOrganization(CompanionPerceptionSnapshot snapshot, CompanionEntity companion) {
        boolean inventoryPressured = this.inventoryController.isInventoryPressured();
        if (!inventoryPressured && snapshot.nearbyContainerBlocks() <= 0) {
            return -5.0D;
        }
        double sortConfidence = companion.getMemorySystem().getActionOutcome("sort_inventory").successRate();
        double storeConfidence = companion.getMemorySystem().getActionOutcome("store_items_in_container").successRate();
        double storageBias = this.inventoryController.estimatedFreeCapacity() <= 2 ? INVENTORY_FULL_BONUS : 0.0D;
        return CHEST_ORG_BASE_SCORE
            + (inventoryPressured ? storageBias : 0.0D)
            + Math.min(2.0D, snapshot.nearbyContainerBlocks() * 0.4D)
            + sortConfidence
            + storeConfidence
            + continuityBias(companion, CompanionDirective.INVENTORY_ASSIST);
    }

    private double scorePatrol(CompanionPerceptionSnapshot snapshot, CompanionEntity companion, AutonomyLevel autonomy, double dangerScore) {
        double score = PATROL_BASE_SCORE;
        if (snapshot.isNight()) {
            score += NIGHT_PATROL_BONUS;
        }
        if (snapshot.nearbyVillagerCount() > 0) {
            score += 1.0D;
        }
        score += Math.min(2.0D, snapshot.nearbyHazardBlocks() * 0.3D);
        score += Math.min(2.5D, dangerScore * 0.2D);
        score += autonomy == AutonomyLevel.INDEPENDENT ? 1.0D : 0.25D;
        return score + continuityBias(companion, CompanionDirective.PATROL_AREA);
    }

    private double scoreCooking(CompanionPerceptionSnapshot snapshot, CompanionEntity companion) {
        int rawFoodCount = this.inventoryController.countMatchingTarget("meat");
        if (rawFoodCount <= 0 && snapshot.nearbyWorkstationBlocks() <= 0) {
            return -5.0D;
        }
        double smeltConfidence = companion.getMemorySystem().getActionOutcome("smelt_items").successRate();
        return COOKING_BASE_SCORE
            + (rawFoodCount > 0 ? RAW_FOOD_BONUS : 0.0D)
            + Math.min(1.5D, snapshot.nearbyWorkstationBlocks() * 0.35D)
            + smeltConfidence
            + continuityBias(companion, CompanionDirective.CRAFTING_ASSIST);
    }

    private double scoreFollowUpReservation(CompanionEntity companion) {
        AutonomousDecision reserved = this.reservedActions.peekFirst();
        if (reserved == null) {
            return -6.0D;
        }
        double confidence = companion.getLearningSystemManager().engine().actionScoreAdjustment(actionStem(reserved.actionId()));
        return 1.0D + confidence + CHAIN_SCORE_BONUS;
    }
    private boolean needsTerrainCleanup(CompanionEntity companion, ServerPlayerEntity owner) {
        if (owner == null) {
            return false;
        }
        if (companion.getPerceptionSnapshot().nearbyHazardBlocks() > 0) {
            return true;
        }

        int solidCount = 0;
        BlockPos center = owner.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-1, 1, -1), center.add(1, 2, 1))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (!state.isAir() && !state.isReplaceable()) {
                solidCount++;
            }
        }
        return solidCount >= 3;
    }

    private boolean shouldStartShelterBuild(CompanionEntity companion, ServerPlayerEntity owner) {
        if (owner == null) {
            return false;
        }
        long dayTime = companion.getWorld().getTimeOfDay() % 24000L;
        if (dayTime < 12500L || dayTime > 23000L) {
            return false;
        }
        if (companion.squaredDistanceTo(owner) > 196.0D) {
            return false;
        }
        return companion.getPerceptionSnapshot().nearbyHostileCount() == 0;
    }

    private Optional<String> findNearbyResourceTarget(CompanionEntity companion, AutonomyLevel autonomy) {
        if (this.inventoryController.estimatedFreeCapacity() <= 0) {
            return Optional.empty();
        }
        int radius = autonomy == AutonomyLevel.INDEPENDENT ? 14 : 10;
        BlockPos origin = companion.getBlockPos();
        boolean sawLogs = false;
        boolean sawCoal = false;
        boolean sawStone = false;
        boolean sawDirt = false;
        boolean sawUtility = false;
        boolean sawFood = companion.getPerceptionSnapshot().nearbyCropBlocks() > 0;

        for (BlockPos pos : BlockPos.iterateOutwards(origin, radius, 4, radius)) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (state.isIn(BlockTags.LOGS)) {
                sawLogs = true;
                break;
            }
            if (state.isOf(Blocks.COAL_ORE) || state.isOf(Blocks.DEEPSLATE_COAL_ORE)) {
                sawCoal = true;
            } else if (state.isOf(Blocks.STONE) || state.isOf(Blocks.COBBLESTONE)) {
                sawStone = true;
            } else if (state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK) || state.isOf(Blocks.COARSE_DIRT)) {
                sawDirt = true;
            } else if (state.isOf(Blocks.CRAFTING_TABLE) || state.isOf(Blocks.FURNACE) || state.isOf(Blocks.CHEST) || state.isOf(Blocks.BARREL)) {
                sawUtility = true;
            }
        }

        List<String> candidates = new ArrayList<>();
        if (sawFood && companion.getPerceptionSnapshot().isCompanionHungry()) {
            candidates.add("food");
        }
        if (sawLogs) {
            candidates.add("wood");
        }
        if (autonomy == AutonomyLevel.INDEPENDENT && sawCoal) {
            candidates.add("coal");
        }
        if (sawStone) {
            candidates.add("stone");
        }
        if (sawDirt) {
            candidates.add("dirt");
        }
        if (sawUtility) {
            candidates.add("utility");
        }
        if (!candidates.isEmpty()) {
            return candidates.stream().max(Comparator.comparingDouble(resource ->
                companion.getPlayerPreferenceModel().gatherBias(resource)
                    + companion.getMemorySystem().getActionOutcome("gather_" + resource).successRate() * 0.35D
                    + companion.getMemorySystem().getActionOutcome("episode_gather_" + resource).successRate() * 0.45D
                    + companion.getMemorySystem().getStrategyValue("gather_" + resource) * 0.75D));
        }
        return Optional.empty();
    }
    private void applyDecision(CompanionEntity companion, DecisionContext context, long gameTime) {
        ScoredDecision scoredDecision = context.decision().orElseThrow();
        AutonomousDecision decision = scoredDecision.decision();
        if (decision == null) {
            setIdleStatus(companion, gameTime);
            return;
        }
        if (decision.key().equals(this.lastDecisionKey)
            && this.lastDecisionTick >= 0L
            && elapsedSince(gameTime, this.lastDecisionTick) < Math.max(TRANSITION_DELAY_TICKS, AUTONOMOUS_TICK_INTERVAL)) {
            return;
        }
        if (!shouldInterruptCurrentActivity(companion, decision, scoredDecision.score(), gameTime)) {
            return;
        }

        companion.getBehaviorSettings().setCurrentDirective(decision.directive());
        companion.getBehaviorSettings().setLastAutonomousDecision(decision.key());
        companion.getBehaviorSettings().setLastAutonomousDecisionScore(scoredDecision.score());
        companion.getBehaviorSettings().setLastAutonomousDecisionReason(buildDecisionReason(companion, decision, scoredDecision.score()));
        companion.getBehaviorSettings().setLastAutonomousDecisionComparison(buildDecisionComparison(context, scoredDecision));
        companion.getBehaviorSettings().setLastAutonomousCandidateSummary(buildCandidateSummary(context));
        if (decision.directive() == CompanionDirective.OBSERVE_WORLD) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("observe");
        }
        companion.getBehaviorSettings().pushDecisionHistory(
            gameTime + ":" + decision.key() + ":" + String.format(java.util.Locale.ROOT, "%.2f", scoredDecision.score())
        );
        if (!decision.target().isBlank() && "GATHER_RESOURCE".equals(decision.actionId())) {
            companion.getBehaviorSettings().setRequestedResource(decision.target());
        }
        if ("HARVEST_RIPE_CROPS".equals(decision.actionId())) {
            companion.getBehaviorSettings().setRequestedFarmingAction(decision.mode().isBlank() ? "harvest_ripe" : decision.mode());
            companion.getBehaviorSettings().setRequestedFarmingTarget(decision.target().isBlank() ? preferredFarmingTarget(companion) : decision.target());
            companion.getBehaviorSettings().setRequestedFarmingReplant(true);
        }
        if (decision.directive() == CompanionDirective.EXPLORE_AREA) {
            companion.getBehaviorSettings().setRequestedExplorationTarget(decision.explorationTarget());
        }
        if ("SORT_INVENTORY".equals(decision.actionId())) {
            companion.getBehaviorSettings().setRequestedInventoryAction("sort_inventory");
            companion.getBehaviorSettings().setRequestedInventoryTarget("carried");
        }
        if ("STORE_ITEMS_IN_CONTAINER".equals(decision.actionId())) {
            companion.getBehaviorSettings().setRequestedInventoryAction("store_in_container");
            companion.getBehaviorSettings().setRequestedInventoryTarget(decision.target().isBlank() ? "carried" : decision.target());
            companion.getBehaviorSettings().setRequestedInventoryContainerType("container");
        }
        if ("SMELT_ITEMS".equals(decision.actionId())) {
            companion.getBehaviorSettings().setRequestedCraftAction(decision.mode().isBlank() ? "smelt_or_cook" : decision.mode());
            companion.getBehaviorSettings().setRequestedCraftTarget(decision.target());
        }
        if ("FEED_ANIMALS".equals(decision.actionId())) {
            companion.getBehaviorSettings().setRequestedAnimalAction("feed_animals");
            companion.getBehaviorSettings().setRequestedAnimalTarget(decision.target());
        }
        if ("BREED_ANIMALS".equals(decision.actionId())) {
            companion.getBehaviorSettings().setRequestedAnimalAction("breed_animals");
            companion.getBehaviorSettings().setRequestedAnimalTarget(decision.target());
        }
        if (!decision.target().isBlank() && "BUILD_STRUCTURE".equals(decision.actionId())) {
            companion.getBehaviorSettings().setRequestedBuild(decision.target());
        }
        if (!decision.mode().isBlank() && "DIG_TERRAIN".equals(decision.actionId())) {
            companion.getBehaviorSettings().setRequestedTerrainTask(decision.mode());
        }
        if (!"GATHER_RESOURCE".equals(decision.actionId())) {
            companion.getBehaviorSettings().setRequestedResource("");
        }
        if (!"HARVEST_RIPE_CROPS".equals(decision.actionId())) {
            companion.getBehaviorSettings().setRequestedFarmingAction("");
            companion.getBehaviorSettings().setRequestedFarmingTarget("");
            companion.getBehaviorSettings().setRequestedFarmingReplant(false);
        }
        if (!"BUILD_STRUCTURE".equals(decision.actionId())) {
            companion.getBehaviorSettings().setRequestedBuild("");
        }
        if (!"DIG_TERRAIN".equals(decision.actionId())) {
            companion.getBehaviorSettings().setRequestedTerrainTask("");
        }
        if (decision.directive() != CompanionDirective.EXPLORE_AREA) {
            companion.getBehaviorSettings().setRequestedExplorationTarget("");
        }

        JsonObject params = buildActionParams(decision);
        if (decision.actionId() != null && !decision.actionId().isBlank()) {
            this.actionRegistry.replaceQueueWithSingleAction(
                companion,
                decision.actionId(),
                actionGoalFor(decision),
                "planner-fallback",
                params,
                companion.getBehaviorSettings().getLastAutonomousDecisionReason()
            );
        }

        updateActivityState(companion, decision, gameTime, scoredDecision.score());
        this.lastDecisionTick = gameTime;
        this.lastDecisionKey = decision.key();
        String telemetrySummary = "Planner selected: "
            + decision.key()
            + " | " + blankToDash(companion.getBehaviorSettings().getLastAutonomousDecisionReason())
            + " | " + blankToDash(companion.getBehaviorSettings().getLastAutonomousDecisionComparison())
            + " | candidates=" + blankToDash(companion.getBehaviorSettings().getLastAutonomousCandidateSummary());
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            telemetrySummary,
            2,
            gameTime,
            companion.getBlockPos()
        );
        AiCompanionMod.LOGGER.debug(
            "Autonomous activity selected: directive={}, gatherTarget={}, buildTarget={}, terrainTask={}, reason={}, comparison={}, candidates={}",
            decision.directive().name(),
            blankToDash(decision.target()),
            blankToDash(decision.mode()),
            blankToDash(decision.explorationTarget()),
            blankToDash(companion.getBehaviorSettings().getLastAutonomousDecisionReason()),
            blankToDash(companion.getBehaviorSettings().getLastAutonomousDecisionComparison()),
            blankToDash(companion.getBehaviorSettings().getLastAutonomousCandidateSummary())
        );
    }

    private JsonObject buildActionParams(AutonomousDecision decision) {
        JsonObject params = new JsonObject();
        switch (decision.actionId()) {
            case "GATHER_RESOURCE" -> params.addProperty("resource_type", decision.target());
            case "BUILD_STRUCTURE" -> params.addProperty("structure_type", decision.target());
            case "DIG_TERRAIN" -> params.addProperty("terrain_task", decision.mode());
            case "STORE_ITEMS_IN_CONTAINER", "SORT_INVENTORY" -> {
                params.addProperty("scope", decision.target().isBlank() ? "carried" : decision.target());
                params.addProperty("target", decision.target().isBlank() ? "carried" : decision.target());
            }
            case "SMELT_ITEMS" -> params.addProperty("item_target", decision.target().isBlank() ? "food" : decision.target());
            case "FEED_ANIMALS", "BREED_ANIMALS" -> params.addProperty("entity_target", decision.target().isBlank() ? "animal" : decision.target());
            default -> {
            }
        }
        if (!decision.explorationTarget().isBlank()) {
            params.addProperty("search_target", decision.explorationTarget());
        }
        return params;
    }

    private String actionGoalFor(AutonomousDecision decision) {
        return decision.goal().isBlank() ? "planner_fallback" : decision.goal();
    }

    private double decisionThreshold(AutonomyLevel autonomy) {
        return switch (autonomy) {
            case CLOSE_SUPPORT -> 4.5D;
            case BALANCED -> 2.0D;
            case INDEPENDENT -> 1.25D;
        };
    }

    private double routineBonus(CompanionEntity companion, String activityKey) {
        if (this.autoDailyRoutine == null) {
            return 0.0D;
        }
        return this.autoDailyRoutine.routineScoreBonus(companion, activityKey) * ROUTINE_WEIGHT;
    }

    static boolean shouldSkipTick(
        boolean ownerMissing,
        boolean inFirstContact,
        boolean hasActiveCombatTarget,
        long gameTime,
        long lastDecisionTick,
        AutonomyLevel autonomy
    ) {
        if ((ownerMissing && autonomy == AutonomyLevel.CLOSE_SUPPORT) || inFirstContact || hasActiveCombatTarget) {
            return true;
        }
        if (lastDecisionTick < 0L) {
            return false;
        }
        long interval = autonomy == AutonomyLevel.INDEPENDENT ? INDEPENDENT_DECISION_INTERVAL : BALANCED_DECISION_INTERVAL;
        return elapsedSince(gameTime, lastDecisionTick) < interval;
    }

    private String blankToDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private String preferredFarmingTarget(CompanionEntity companion) {
        List<String> crops = List.of("wheat", "carrot", "potato", "beetroot");
        return crops.stream()
            .max(Comparator.comparingDouble(crop ->
                companion.getMemorySystem().getActionOutcome("farm_harvest_" + crop).successRate()
                    + companion.getMemorySystem().getActionOutcome("farm_plant_" + crop).successRate()
                    + companion.getPlayerPreferenceModel().farmingBias(crop)
                    + companion.getMemorySystem().getActionOutcome("episode_farm_" + crop).successRate()
                    + companion.getMemorySystem().getStrategyValue("farm_" + crop) * 0.75D
                    - (0.5D - companion.getMemorySystem().getActionOutcome("player_feedback_farm_" + crop).successRate()) * 2.0D
                    + (crop.equals(this.inventoryController.preferredPlantingTarget()) ? 0.35D : 0.0D)))
            .orElse("nearby_crops");
    }
    private String buildDecisionReason(CompanionEntity companion, AutonomousDecision decision, double score) {
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        return switch (decision.actionId()) {
            case "COMBAT_SUPPORT" -> "danger=" + formatScore(companion.getBehaviorSettings().getLastDangerScore())
                + ", hostiles=" + snapshot.nearbyHostileCount()
                + ", owner_pressure=" + (snapshot.isOwnerFarAway() ? "far" : "near");
            case "EXPLORE_AREA" -> "target=" + blankToDash(decision.explorationTarget())
                + ", confidence=" + formatScore(companion.getMemorySystem().getExplorationTargetConfidence(decision.explorationTarget()))
                + ", score=" + formatScore(score);
            case "GATHER_RESOURCE" -> "resource=" + blankToDash(decision.target())
                + ", gather_confidence=" + formatScore(companion.getMemorySystem().getActionOutcome("gather_" + decision.target()).successRate())
                + ", free_capacity=" + this.inventoryController.estimatedFreeCapacity();
            case "HARVEST_RIPE_CROPS" -> {
                String crop = preferredFarmingTarget(companion);
                double harvest = companion.getMemorySystem().getActionOutcome("farm_harvest_" + crop).successRate();
                double plant = companion.getMemorySystem().getActionOutcome("farm_plant_" + crop).successRate();
                yield "crop=" + crop + ", harvest=" + formatScore(harvest) + ", plant=" + formatScore(plant);
            }
            case "BUILD_STRUCTURE" -> "night=" + snapshot.isNight()
                + ", build_confidence=" + formatScore(companion.getMemorySystem().getActionOutcome("build_structure").successRate())
                + ", danger=" + formatScore(companion.getBehaviorSettings().getLastDangerScore());
            case "DIG_TERRAIN" -> "hazards=" + snapshot.nearbyHazardBlocks() + ", owner_needs_cleanup=true";
            case "FOLLOW_PLAYER" -> "owner_distance=" + formatScore(snapshot.ownerDistance()) + ", regroup_needed=true";
            case "SORT_INVENTORY", "STORE_ITEMS_IN_CONTAINER" -> "free_capacity=" + this.inventoryController.estimatedFreeCapacity()
                + ", container_blocks=" + snapshot.nearbyContainerBlocks();
            case "FEED_ANIMALS", "BREED_ANIMALS" -> "animals=" + snapshot.nearbyPassiveCount()
                + ", target=" + blankToDash(decision.target());
            case "PATROL_AREA" -> "night=" + snapshot.isNight()
                + ", hazards=" + snapshot.nearbyHazardBlocks()
                + ", hostiles=" + snapshot.nearbyHostileCount();
            case "SMELT_ITEMS" -> "meat=" + this.inventoryController.countMatchingTarget("meat")
                + ", stations=" + snapshot.nearbyWorkstationBlocks();
            case "OBSERVE_WORLD", "SCAN_AREA" -> "fallback=observe, last_cycle=" + blankToDash(companion.getBehaviorSettings().getLastWorkCycleSummary());
            default -> "score=" + formatScore(score);
        };
    }

    private String buildDecisionComparison(DecisionContext context, ScoredDecision selected) {
        return context.candidates().stream()
            .filter(candidate -> candidate != selected)
            .sorted(Comparator.comparingDouble(ScoredDecision::score).reversed())
            .findFirst()
            .map(other -> "picked " + selected.decision().key()
                + "(" + formatScore(selected.score()) + ") over "
                + other.decision().key() + "(" + formatScore(other.score()) + ")")
            .orElse("picked " + selected.decision().key() + " with no close alternative");
    }

    private String buildCandidateSummary(DecisionContext context) {
        return context.candidates().stream()
            .sorted(Comparator.comparingDouble(ScoredDecision::score).reversed())
            .limit(3)
            .map(candidate -> candidate.decision().key() + "=" + formatScore(candidate.score()))
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private String formatScore(double score) {
        return String.format(java.util.Locale.ROOT, "%.2f", score);
    }

    private String preferredExplorationTarget(CompanionEntity companion, CompanionPerceptionSnapshot snapshot, AutonomyLevel autonomy) {
        if (this.curiosityDriver != null) {
            Optional<String> curiosityTarget = this.curiosityDriver.suggestedExplorationTarget();
            if (curiosityTarget.isPresent() && shouldExploreTarget(companion, curiosityTarget.get())) {
                return curiosityTarget.get();
            }
        }
        Optional<String> learnedTarget = companion.getPlayerPreferenceModel().preferredExplorationTarget();
        if (learnedTarget.isPresent()
            && shouldExploreTarget(companion, learnedTarget.get())
            && companion.getMemorySystem().getActionOutcome("player_feedback_explore_" + learnedTarget.get()).successRate() >= 0.35D
            && companion.getMemorySystem().getActionOutcome("episode_explore_" + learnedTarget.get()).successRate() >= 0.5D
            && companion.getMemorySystem().getStrategyValue("explore_" + learnedTarget.get()) >= -0.15D) {
            return learnedTarget.get();
        }
        if (shouldExploreTarget(companion, "village")
            && snapshot.nearbyVillagerCount() == 0
            && companion.getMemorySystem().findPointsOfInterest("merchant").isEmpty()
            && companion.getMemorySystem().findPointsOfInterest("workstation").size() < 2
            && autonomy != AutonomyLevel.CLOSE_SUPPORT) {
            return "village";
        }
        if (shouldExploreTarget(companion, "forest")
            && (snapshot.isCompanionHungry() || companion.getPerceptionSnapshot().nearbyCropBlocks() == 0 && companion.getMemorySystem().findPointsOfInterest("farm").isEmpty())) {
            return "forest";
        }
        if (shouldExploreTarget(companion, "cave")
            && companion.getMemorySystem().findPointsOfInterest("hazard_edge").isEmpty()
            && autonomy == AutonomyLevel.INDEPENDENT) {
            return "cave";
        }
        Optional<String> resourceScoutTarget = preferredResourceScoutTarget(
            companion.getMemorySystem(),
            companion.getWorld().getTime(),
            this.inventoryController.estimatedFreeCapacity(),
            this.inventoryController.isInventoryPressured()
        );
        if (resourceScoutTarget.isPresent() && shouldExploreTarget(companion, resourceScoutTarget.get())) {
            return resourceScoutTarget.get();
        }
        if (shouldExploreTarget(companion, "wood")
            && this.inventoryController.estimatedFreeCapacity() >= 8
            && companion.getMemorySystem().getActionOutcome("gather_wood").successRate() < 0.55D) {
            return "wood";
        }
        return "";
    }
    static Optional<String> preferredResourceScoutTargetForTest(
        dev.aicompanion.mod.memory.MemorySystem memorySystem,
        long gameTime,
        int freeCapacity,
        boolean inventoryPressured
    ) {
        return preferredResourceScoutTarget(memorySystem, gameTime, freeCapacity, inventoryPressured);
    }

    private static Optional<String> preferredResourceScoutTarget(
        dev.aicompanion.mod.memory.MemorySystem memorySystem,
        long gameTime,
        int freeCapacity,
        boolean inventoryPressured
    ) {
        if (inventoryPressured || freeCapacity < 4 || memorySystem.isActionOnCooldown("explore_area", gameTime)) {
            return Optional.empty();
        }
        return RESOURCE_SCOUT_PRIORITY.stream()
            .filter(resource -> shouldExploreForFailedResource(memorySystem, resource))
            .findFirst();
    }

    static boolean shouldExploreForFailedResourceForTest(dev.aicompanion.mod.memory.MemorySystem memorySystem, String resource) {
        return shouldExploreForFailedResource(memorySystem, resource);
    }

    private static boolean shouldExploreForFailedResource(dev.aicompanion.mod.memory.MemorySystem memorySystem, String resource) {
        if (resource == null || resource.isBlank()) {
            return false;
        }
        dev.aicompanion.mod.memory.ActionOutcomeStats stats = memorySystem.getActionOutcome("gather_" + resource);
        int recentMentions = memorySystem.countRecentActionFailuresContaining(resource, 6);
        return stats.failureCount() >= 1
            && stats.failureCount() > stats.successCount()
            && stats.successRate() < 0.45D
            && recentMentions >= 1;
    }

    private boolean shouldExploreTarget(CompanionEntity companion, String target) {
        return companion.getMemorySystem().getExplorationTargetMissCount(target) < 3;
    }

    private Optional<ScoredDecision> applyDirectiveHysteresis(
        CompanionEntity companion,
        Optional<ScoredDecision> selected,
        List<ScoredDecision> candidates,
        AutonomyLevel autonomy
    ) {
        if (selected.isEmpty()) {
            return Optional.empty();
        }
        CompanionDirective current = companion.getBehaviorSettings().getCurrentDirective();
        if (current == CompanionDirective.OBSERVE_WORLD || current == CompanionDirective.FOLLOW_PLAYER) {
            return selected;
        }
        ScoredDecision winner = selected.get();
        Optional<ScoredDecision> currentCandidate = candidates.stream()
            .filter(candidate -> candidate.decision().directive() == current)
            .max(Comparator.comparingDouble(ScoredDecision::score));
        if (currentCandidate.isEmpty()) {
            return selected;
        }
        double threshold = decisionThreshold(autonomy);
        double margin = winner.score() - currentCandidate.get().score();
        if (winner.decision().directive() != current
            && currentCandidate.get().score() >= threshold - 0.35D
            && margin < hysteresisMargin(companion)) {
            return currentCandidate;
        }
        return selected;
    }

    private double continuityBias(CompanionEntity companion, CompanionDirective directive) {
        if (companion.getBehaviorSettings().getCurrentDirective() != directive) {
            return 0.0D;
        }
        return companion.getBehaviorSettings().getLastWorkCycleSummary().contains("failed") ? 0.15D : 0.75D;
    }

    private double hysteresisMargin(CompanionEntity companion) {
        int recentSwitches = companion.getMemorySystem().countPlannerDirectiveSwitches(6);
        int streak = companion.getMemorySystem().latestPlannerDirectiveStreak(6);
        double instabilityBias = recentSwitches >= 2 && streak <= 1 ? 0.35D : 0.0D;
        return DIRECTIVE_SWITCH_MARGIN + instabilityBias;
    }

    private double explorationTargetBias(CompanionEntity companion, CompanionPerceptionSnapshot snapshot, String target) {
        if (target == null || target.isBlank()) {
            return 0.0D;
        }
        return switch (target) {
            case "village" -> companion.getMemorySystem().findPointsOfInterest("merchant").isEmpty() ? 1.5D : -0.5D;
            case "cave" -> companion.getMemorySystem().findPointsOfInterest("hazard_edge").isEmpty() ? 1.25D : 0.0D;
            case "stronghold" -> 2.0D;
            case "temple", "outpost", "fortress", "monument", "mineshaft" -> 1.35D;
            case "north", "south", "east", "west" -> 0.85D;
            case "forest", "wood" -> (snapshot.nearbyCropBlocks() == 0 ? 1.0D : 0.25D)
                + ("mobile".equals(companion.getHabitAnalyzer().snapshot().explorationStyle()) ? 0.5D : 0.0D);
            case "coal" -> autonomyCoalBias(companion);
            case "stone", "dirt", "sand" -> this.inventoryController.estimatedFreeCapacity() >= 10 ? 0.5D : -0.5D;
            default -> 0.0D;
        };
    }

    private double curiosityBonus() {
        if (this.curiosityDriver == null) {
            return 0.0D;
        }
        return this.curiosityDriver.explorationBonus() * CURIOSITY_WEIGHT;
    }

    public String currentActivityStatusCode() {
        return this.currentActivityStatus;
    }

    public List<String> recentActivityStatuses(int limit) {
        return this.activityHistory.stream()
            .limit(Math.max(1, limit))
            .toList();
    }

    public List<String> recentAutonomyEventCodes(int limit) {
        return this.eventHistory.stream()
            .limit(Math.max(1, limit))
            .toList();
    }

    public List<String> recentActivityStatCodes(int limit) {
        return this.activityStats.entrySet().stream()
            .sorted(Comparator.comparingInt((Map.Entry<String, ActivityStats> entry) -> entry.getValue().starts()).reversed()
                .thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> "autonomy:stats:key=" + entry.getKey()
                + ":starts=" + entry.getValue().starts()
                + ":success=" + entry.getValue().successes()
                + ":failure=" + entry.getValue().failures()
                + ":stalls=" + entry.getValue().stalls())
            .toList();
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound state = new NbtCompound();
        state.putString("LastDecisionKey", this.lastDecisionKey);
        state.putLong("LastDecisionTick", this.lastDecisionTick);
        state.putLong("CurrentActivityStartedAt", this.currentActivityStartedAt);
        state.putLong("LastOutcomeFeedbackTick", this.lastOutcomeFeedbackTick);
        state.putString("CurrentActivityStatus", this.currentActivityStatus);
        NbtList history = new NbtList();
        for (String entry : this.activityHistory) {
            history.add(net.minecraft.nbt.NbtString.of(entry));
        }
        state.put("History", history);
        NbtList events = new NbtList();
        for (String entry : this.eventHistory) {
            events.add(net.minecraft.nbt.NbtString.of(entry));
        }
        state.put("Events", events);
        NbtList stats = new NbtList();
        for (Map.Entry<String, ActivityStats> entry : this.activityStats.entrySet()) {
            NbtCompound statEntry = new NbtCompound();
            statEntry.putString("Key", entry.getKey());
            statEntry.putInt("Starts", entry.getValue().starts());
            statEntry.putInt("Successes", entry.getValue().successes());
            statEntry.putInt("Failures", entry.getValue().failures());
            statEntry.putInt("Stalls", entry.getValue().stalls());
            statEntry.putLong("LastStartedAt", entry.getValue().lastStartedAt());
            statEntry.putLong("TotalDurationTicks", entry.getValue().totalDurationTicks());
            stats.add(statEntry);
        }
        state.put("Stats", stats);
        NbtList reserved = new NbtList();
        for (AutonomousDecision decision : this.reservedActions) {
            NbtCompound entry = new NbtCompound();
            entry.putString("Key", decision.key());
            entry.putString("Directive", decision.directive().name());
            entry.putString("ActionId", decision.actionId());
            entry.putString("Goal", decision.goal());
            entry.putString("Target", decision.target());
            entry.putString("Mode", decision.mode());
            entry.putString("ExplorationTarget", decision.explorationTarget());
            reserved.add(entry);
        }
        state.put("Reserved", reserved);
        nbt.put(NBT_KEY_AUTONOMOUS, state);
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt == null || !nbt.contains(NBT_KEY_AUTONOMOUS, NbtElement.COMPOUND_TYPE)) {
            return;
        }
        NbtCompound state = nbt.getCompound(NBT_KEY_AUTONOMOUS);
        this.lastDecisionKey = state.getString("LastDecisionKey");
        this.lastDecisionTick = state.getLong("LastDecisionTick");
        this.currentActivityStartedAt = state.getLong("CurrentActivityStartedAt");
        this.lastOutcomeFeedbackTick = state.getLong("LastOutcomeFeedbackTick");
        this.currentActivityStatus = state.getString("CurrentActivityStatus");
        this.activityHistory.clear();
        for (NbtElement element : state.getList("History", NbtElement.STRING_TYPE)) {
            this.activityHistory.addLast(element.asString());
        }
        this.eventHistory.clear();
        for (NbtElement element : state.getList("Events", NbtElement.STRING_TYPE)) {
            this.eventHistory.addLast(element.asString());
        }
        this.activityStats.clear();
        for (NbtElement element : state.getList("Stats", NbtElement.COMPOUND_TYPE)) {
            NbtCompound entry = (NbtCompound) element;
            ActivityStats stats = new ActivityStats();
            stats.restore(
                entry.getInt("Starts"),
                entry.getInt("Successes"),
                entry.getInt("Failures"),
                entry.getInt("Stalls"),
                entry.getLong("LastStartedAt"),
                entry.getLong("TotalDurationTicks")
            );
            this.activityStats.put(entry.getString("Key"), stats);
        }
        this.reservedActions.clear();
        for (NbtElement element : state.getList("Reserved", NbtElement.COMPOUND_TYPE)) {
            NbtCompound entry = (NbtCompound) element;
            this.reservedActions.addLast(new AutonomousDecision(
                entry.getString("Key"),
                CompanionDirective.valueOf(entry.getString("Directive")),
                entry.getString("ActionId"),
                entry.getString("Goal"),
                entry.getString("Target"),
                entry.getString("Mode"),
                entry.getString("ExplorationTarget")
            ));
        }
    }

    private double autonomyCoalBias(CompanionEntity companion) {
        if (companion.getBehaviorSettings().getAutonomy() != AutonomyLevel.INDEPENDENT) {
            return -0.25D;
        }
        return this.inventoryController.estimatedFreeCapacity() >= 10 ? 0.75D : 0.0D;
    }

    static Optional<String> chainedFollowUpForTest(String completedActionId, boolean hasContainer) {
        AutonomousActivityController controller = new AutonomousActivityController(null, null, null, null);
        return controller.followUpDecision(completedActionId, hasContainer).map(AutonomousDecision::key);
    }

    static boolean allowsActionForAutonomyForTest(AutonomyLevel autonomy, String actionId, boolean ownerMissing) {
        AutonomousActivityController controller = new AutonomousActivityController(null, null, null, null);
        return controller.allowedByAutonomy(autonomy, decision("test", CompanionDirective.OBSERVE_WORLD, actionId, "test"), ownerMissing);
    }

    static String idleDecisionKeyForTest(boolean ownerFar, boolean night, int recentUniqueActions) {
        AutonomousActivityController controller = new AutonomousActivityController(null, null, null, null);
        return controller.idleDecision(ownerFar, night, recentUniqueActions).key();
    }

    private void debugScores(CompanionEntity companion, DecisionContext context, long gameTime) {
        if (this.lastDebugTick >= 0L && elapsedSince(gameTime, this.lastDebugTick) < SCORE_DEBUG_INTERVAL) {
            return;
        }
        this.lastDebugTick = gameTime;
        AiCompanionMod.LOGGER.debug("Autonomous scores {}", buildCandidateSummary(context));
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            EVENT_KEY_PREFIX + "scores:" + buildCandidateSummary(context),
            1,
            gameTime,
            companion.getBlockPos()
        );
    }

    private void monitorCurrentActivity(CompanionEntity companion, long gameTime) {
        if (this.lastMonitorTick >= 0L && elapsedSince(gameTime, this.lastMonitorTick) < MONITOR_INTERVAL) {
            return;
        }
        this.lastMonitorTick = gameTime;
        BlockPos currentPos = companion.getBlockPos();
        if (!currentPos.equals(this.lastProgressPos)) {
            this.lastProgressPos = currentPos.toImmutable();
            this.lastProgressTick = gameTime;
        }
        if (this.lastProgressTick >= 0L && elapsedSince(gameTime, this.lastProgressTick) >= STALL_THRESHOLD_TICKS) {
            String stalledStatus = "autonomy:monitor:stalled:key=" + normalize(this.lastDecisionKey) + ":ticks=" + (gameTime - this.lastProgressTick);
            if (!stalledStatus.equals(this.currentActivityStatus)) {
                this.currentActivityStatus = stalledStatus;
                rememberActivity(this.currentActivityStatus);
                this.activityStats.computeIfAbsent(normalize(this.lastDecisionKey), ignored -> new ActivityStats()).recordStall();
                companion.getBehaviorSettings().setLastWorkCycleSummary(this.currentActivityStatus);
                publishEvent(companion, "stalled", this.lastDecisionKey, gameTime);
            }
        }
    }

    private void updateActivityState(CompanionEntity companion, AutonomousDecision decision, long gameTime, double score) {
        if (!this.lastDecisionKey.isBlank() && !normalize(this.lastDecisionKey).equals(normalize(decision.key()))) {
            publishEvent(companion, "switch", decision.key(), gameTime);
        }
        this.currentActivityStartedAt = gameTime;
        this.lastProgressTick = gameTime;
        this.lastProgressPos = companion.getBlockPos().toImmutable();
        this.currentActivityStatus = "autonomy:state:key=" + normalize(decision.key())
            + ":action=" + normalize(decision.actionId())
            + ":score=" + formatScore(score)
            + ":reason=" + sanitizeForStatus(companion.getBehaviorSettings().getLastAutonomousDecisionReason());
        rememberActivity(this.currentActivityStatus);
        companion.getBehaviorSettings().setLastWorkCycleSummary(this.currentActivityStatus);
        this.activityStats.computeIfAbsent(normalize(decision.key()), ignored -> new ActivityStats()).recordStart(gameTime);
        queueFollowUps(decision, companion.getPerceptionSnapshot().nearbyContainerBlocks() > 0);
        publishEvent(companion, "start", decision.key(), gameTime);
    }

    private void setIdleStatus(CompanionEntity companion, long gameTime) {
        AutonomousDecision idle = idleDecision(companion, companion.getPerceptionSnapshot());
        this.currentActivityStatus = "autonomy:state:key=" + normalize(idle.key()) + ":action=" + normalize(idle.actionId()) + ":score=0.15";
        rememberActivity(this.currentActivityStatus);
        companion.getBehaviorSettings().setLastWorkCycleSummary(this.currentActivityStatus);
        publishEvent(companion, "idle", idle.key(), gameTime);
    }

    private void rememberActivity(String status) {
        if (status == null || status.isBlank()) {
            return;
        }
        this.activityHistory.addFirst(status);
        while (this.activityHistory.size() > HISTORY_SIZE) {
            this.activityHistory.removeLast();
        }
    }

    private void rememberEvent(String status) {
        if (status == null || status.isBlank()) {
            return;
        }
        this.eventHistory.addFirst(status);
        while (this.eventHistory.size() > EVENT_HISTORY_SIZE) {
            this.eventHistory.removeLast();
        }
    }

    private void queueFollowUps(AutonomousDecision decision, boolean hasContainer) {
        if (decision == null) {
            return;
        }
        this.reservedActions.clear();
        followUpDecision(decision.actionId(), hasContainer).ifPresent(next -> {
            this.reservedActions.addLast(next);
            while (this.reservedActions.size() > MAX_CHAIN_LENGTH) {
                this.reservedActions.removeLast();
            }
        });
    }

    private Optional<AutonomousDecision> followUpDecision(String completedActionId, boolean hasContainer) {
        String normalized = normalize(completedActionId);
        return switch (normalized) {
            case "gather_resource" -> hasContainer
                ? Optional.of(decision("store-items", CompanionDirective.INVENTORY_ASSIST, "STORE_ITEMS_IN_CONTAINER", "inventory_storage").withTarget("carried"))
                : Optional.of(decision("sort-items", CompanionDirective.INVENTORY_ASSIST, "SORT_INVENTORY", "inventory_storage").withTarget("carried"));
            case "harvest_ripe_crops" -> Optional.of(decision("cook-food", CompanionDirective.CRAFTING_ASSIST, "SMELT_ITEMS", "crafting_preparation").withTarget("food").withMode("smelt_or_cook"));
            case "explore_area" -> Optional.of(decision("scan-report", CompanionDirective.OBSERVE_WORLD, "SCAN_AREA", "observation_reporting"));
            default -> Optional.empty();
        };
    }

    private boolean shouldInterruptCurrentActivity(CompanionEntity companion, AutonomousDecision next, double nextScore, long gameTime) {
        if (this.currentActivityStartedAt >= 0L
            && elapsedSince(gameTime, this.currentActivityStartedAt) < MIN_ACTIVITY_TICKS
            && !normalize(next.key()).equals(normalize(this.lastDecisionKey))) {
            return false;
        }
        if (currentEfficiency(nextScore, companion) < EFFICIENCY_THRESHOLD && !normalize(next.key()).equals(normalize(this.lastDecisionKey))) {
            return false;
        }
        return true;
    }

    private double currentEfficiency(double nextScore, CompanionEntity companion) {
        double baseline = Math.max(IDLE_THRESHOLD, companion.getBehaviorSettings().getLastAutonomousDecisionScore());
        return baseline <= 0.0D ? 1.0D : Math.max(0.0D, Math.min(1.0D, nextScore / baseline));
    }

    private List<ScoredDecision> adjustCandidateScores(CompanionEntity companion, List<ScoredDecision> baseCandidates, double dangerScore, boolean ownerMissing) {
        List<ScoredDecision> adjusted = new ArrayList<>(baseCandidates.size());
        for (ScoredDecision candidate : baseCandidates) {
            if (candidate.decision() == null) {
                continue;
            }
            if (!allowedByAutonomy(companion.getBehaviorSettings().getAutonomy(), candidate.decision(), ownerMissing)) {
                continue;
            }
            double score = candidate.score();
            score += personalityBias(companion, candidate.decision());
            score += emotionBias(companion, candidate.decision(), dangerScore);
            score += trustBias(companion, candidate.decision());
            score += weatherBias(companion, candidate.decision());
            score += ownerSafetyBias(companion, candidate.decision(), ownerMissing);
            score += cooperationBias(companion, candidate.decision());
            score += feedbackBias(companion, candidate.decision());
            score += diversityBias(candidate.decision());
            score += goalAlignmentBias(companion, candidate.decision());
            score = applyCostValue(score, candidate.decision());
            if (dangerScore >= 8.0D && !isEmergencySafe(candidate.decision())) {
                score -= EMERGENCY_OVERRIDE_SCORE;
            }
            adjusted.add(scored(score, candidate.decision()));
        }
        return adjusted;
    }

    private Optional<ScoredDecision> selectDecision(
        CompanionEntity companion,
        AutonomyLevel autonomy,
        CompanionPerceptionSnapshot snapshot,
        List<ScoredDecision> adjusted
    ) {
        Optional<ScoredDecision> selected = adjusted.stream()
            .filter(candidate -> candidate.score() >= decisionThreshold(autonomy))
            .max(Comparator.comparingDouble(ScoredDecision::score))
            .or(() -> companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.OBSERVE_WORLD && autonomy != AutonomyLevel.INDEPENDENT
                ? Optional.of(scored(decisionThreshold(autonomy), idleDecision(companion, snapshot)))
                : Optional.empty());
        if (selected.isEmpty() && bestScore(adjusted) < IDLE_THRESHOLD) {
            selected = Optional.of(scored(IDLE_THRESHOLD, idleDecision(companion, snapshot)));
        }
        return selected;
    }

    private boolean allowedByAutonomy(AutonomyLevel autonomy, AutonomousDecision decision, boolean ownerMissing) {
        if (decision == null || decision.actionId() == null || decision.actionId().isBlank()) {
            return false;
        }
        if (ownerMissing && !allowedWhenOwnerAbsent(decision)) {
            return false;
        }
        return switch (autonomy) {
            case CLOSE_SUPPORT -> switch (decision.actionId()) {
                case "FOLLOW_PLAYER", "COMBAT_SUPPORT", "OBSERVE_WORLD", "SCAN_AREA", "PATROL_AREA", "SORT_INVENTORY", "STORE_ITEMS_IN_CONTAINER", "SMELT_ITEMS" -> true;
                default -> false;
            };
            case BALANCED -> switch (decision.actionId()) {
                case "EXPLORE_AREA", "BUILD_STRUCTURE", "DIG_TERRAIN" -> false;
                default -> true;
            };
            case INDEPENDENT -> true;
        };
    }

    private boolean allowedWhenOwnerAbsent(AutonomousDecision decision) {
        return switch (decision.actionId()) {
            case "OBSERVE_WORLD", "SCAN_AREA", "PATROL_AREA", "HARVEST_RIPE_CROPS", "SORT_INVENTORY", "STORE_ITEMS_IN_CONTAINER", "SMELT_ITEMS", "FEED_ANIMALS", "BREED_ANIMALS" -> true;
            default -> false;
        };
    }

    private double ownerSafetyBias(CompanionEntity companion, AutonomousDecision decision, boolean ownerMissing) {
        if (ownerMissing) {
            return allowedWhenOwnerAbsent(decision) ? OWNER_ABSENT_SAFE_BONUS : -EMERGENCY_OVERRIDE_SCORE;
        }
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        if (snapshot.isOwnerFarAway() && !snapshot.ownerVisible()) {
            return allowedWhenOwnerAbsent(decision) ? OWNER_FAR_SAFE_BONUS : -OWNER_FAR_RISK_PENALTY;
        }
        return 0.0D;
    }

    private double cooperationBias(CompanionEntity companion, AutonomousDecision decision) {
        return companion.getPerceptionSnapshot().playerState().map(state -> {
            double bias = 0.0D;
            if (state.sprinting()) {
                if ("COMBAT_SUPPORT".equals(decision.actionId()) || "FOLLOW_PLAYER".equals(decision.actionId()) || "PATROL_AREA".equals(decision.actionId())) {
                    bias += COOP_SCORE_BONUS;
                }
            }
            if (state.sneaking()) {
                if ("DIG_TERRAIN".equals(decision.actionId()) || "GATHER_RESOURCE".equals(decision.actionId()) || "OBSERVE_WORLD".equals(decision.actionId())) {
                    bias += COOP_SCORE_BONUS;
                }
            }
            if (state.health() <= 8.0D && ("COMBAT_SUPPORT".equals(decision.actionId()) || "FOLLOW_PLAYER".equals(decision.actionId()))) {
                bias += 0.2D;
            }
            return bias;
        }).orElse(0.0D);
    }

    private double feedbackBias(CompanionEntity companion, AutonomousDecision decision) {
        return companion.getMemorySystem().getStrategyValue("autonomy_" + actionStem(decision.actionId())) * 2.0D;
    }

    private void ingestRuntimeFeedback(CompanionEntity companion, long gameTime) {
        RuntimeTaskResult result = companion.getBehaviorSettings().getLatestVerifiedRuntimeResult().orElse(null);
        if (result == null || result.recordedAtTick() < 0L || result.recordedAtTick() <= this.lastOutcomeFeedbackTick) {
            return;
        }
        this.lastOutcomeFeedbackTick = result.recordedAtTick();
        double delta = result.success() ? SUCCESS_FEEDBACK : -FAILURE_FEEDBACK;
        String strategyKey = "autonomy_" + actionStem(result.actionId());
        String feedbackSummary = "autonomy:feedback:action=" + normalize(result.actionId())
            + ":success=" + result.success()
            + ":outcome=" + sanitizeForStatus(result.outcomeKind());
        companion.getMemorySystem().recordStrategyValue(strategyKey, delta, gameTime, companion.getBlockPos(), feedbackSummary);
        companion.getMemorySystem().recordActionOutcome(
            "autonomy_" + normalize(result.actionId()),
            result.success(),
            gameTime,
            companion.getBlockPos(),
            feedbackSummary
        );
        String statsKey = this.lastDecisionKey.isBlank() ? normalize(result.actionId()) : normalize(this.lastDecisionKey);
        this.activityStats.computeIfAbsent(statsKey, ignored -> new ActivityStats())
            .recordOutcome(result.success(), elapsedSince(result.recordedAtTick(), this.currentActivityStartedAt));
        publishEvent(companion, result.success() ? "complete" : "fail", statsKey, gameTime);
    }

    private double personalityBias(CompanionEntity companion, AutonomousDecision decision) {
        return switch (companion.getOperationalPersonalityType()) {
            case CURIOUS -> "EXPLORE_AREA".equals(decision.actionId()) ? 0.2D : 0.0D;
            case BRAVE -> "COMBAT_SUPPORT".equals(decision.actionId()) || "PATROL_AREA".equals(decision.actionId()) ? 0.2D : 0.0D;
            case CAUTIOUS -> "GATHER_RESOURCE".equals(decision.actionId()) || "HARVEST_RIPE_CROPS".equals(decision.actionId()) ? 0.2D : 0.0D;
            case LOYAL -> "BUILD_STRUCTURE".equals(decision.actionId()) ? 0.2D : 0.0D;
        };
    }

    private double emotionBias(CompanionEntity companion, AutonomousDecision decision, double dangerScore) {
        return switch (companion.getEmotionController().getCurrent()) {
            case HAPPY -> activeAction(decision) ? HAPPY_ACTIVE_BONUS : 0.0D;
            case AFRAID, ALERT -> isEmergencySafe(decision) ? AFRAID_SAFE_BONUS : -AFRAID_SAFE_BONUS * Math.min(1.0D, dangerScore / 10.0D);
            case BORED -> novelDecision(decision) ? BORED_NOVEL_BONUS : 0.0D;
            default -> 0.0D;
        };
    }

    private double trustBias(CompanionEntity companion, AutonomousDecision decision) {
        double trust = companion.getRelationshipState().trust() / 100.0D;
        if (trust >= TRUST_PLAYFUL_THRESHOLD && novelDecision(decision)) {
            return 0.1D;
        }
        if (trust >= TRUST_ADVENTUROUS_THRESHOLD && ("EXPLORE_AREA".equals(decision.actionId()) || "PATROL_AREA".equals(decision.actionId()))) {
            return 0.08D;
        }
        if (trust < 0.3D && ("EXPLORE_AREA".equals(decision.actionId()) || "PATROL_AREA".equals(decision.actionId()))) {
            return -0.12D;
        }
        return 0.0D;
    }

    private double weatherBias(CompanionEntity companion, AutonomousDecision decision) {
        String weather = companion.getPerceptionSnapshot().weather().toLowerCase(Locale.ROOT);
        if (weather.contains("thunder")) {
            return "FOLLOW_PLAYER".equals(decision.actionId()) || "PATROL_AREA".equals(decision.actionId()) ? 0.05D : -0.25D;
        }
        if (weather.contains("rain")) {
            return indoorAction(decision) ? RAIN_INDOOR_BONUS : -0.1D;
        }
        return outdoorAction(decision) ? CLEAR_OUTDOOR_BONUS : 0.0D;
    }

    private double diversityBias(AutonomousDecision decision) {
        if (decision == null) {
            return 0.0D;
        }
        long repeats = this.activityHistory.stream()
            .limit(4)
            .filter(entry -> entry.contains("key=" + normalize(decision.key())))
            .count();
        if (repeats <= 0) {
            return DIVERSITY_BONUS;
        }
        return -Math.min(REPETITION_PENALTY, repeats * 0.05D);
    }

    private double goalAlignmentBias(CompanionEntity companion, AutonomousDecision decision) {
        String goalContext = companion.getLongTermGoalManager().activeGoalContextCode();
        String action = actionStem(decision.actionId());
        if (goalContext.contains("category=equipment") && "gather".equals(action)) {
            return GOAL_ALIGNMENT_BONUS;
        }
        if (goalContext.contains("category=farming") && ("farm".equals(action) || "animal".equals(action))) {
            return GOAL_ALIGNMENT_BONUS;
        }
        if (goalContext.contains("category=exploration") && "explore".equals(action)) {
            return GOAL_ALIGNMENT_BONUS;
        }
        if (goalContext.contains("category=building") && ("build".equals(action) || "utility".equals(action))) {
            return GOAL_ALIGNMENT_BONUS;
        }
        if (goalContext.contains("category=economy") && ("trade".equals(action) || "inventory".equals(action))) {
            return GOAL_ALIGNMENT_BONUS;
        }
        if (goalContext.contains("category=survival") && ("utility".equals(action) || "follow".equals(action) || "patrol".equals(action))) {
            return GOAL_ALIGNMENT_BONUS * 0.75D;
        }
        return 0.0D;
    }

    private double applyCostValue(double score, AutonomousDecision decision) {
        double cost = estimatedCost(decision);
        double value = estimatedValue(decision);
        return (value * VALUE_WEIGHT) - (cost * COST_WEIGHT) + score;
    }

    private double estimatedCost(AutonomousDecision decision) {
        if (decision == null) {
            return 1.0D;
        }
        return switch (decision.actionId()) {
            case "EXPLORE_AREA", "PATROL_AREA" -> 0.6D;
            case "COMBAT_SUPPORT" -> 0.8D;
            case "BUILD_STRUCTURE", "DIG_TERRAIN" -> 0.7D;
            case "SMELT_ITEMS", "SORT_INVENTORY", "FEED_ANIMALS", "BREED_ANIMALS" -> 0.2D;
            default -> 0.4D;
        };
    }

    private double estimatedValue(AutonomousDecision decision) {
        if (decision == null) {
            return 0.0D;
        }
        return switch (decision.actionId()) {
            case "COMBAT_SUPPORT" -> 1.0D;
            case "PATROL_AREA" -> 0.9D;
            case "HARVEST_RIPE_CROPS", "GATHER_RESOURCE", "SMELT_ITEMS" -> 0.8D;
            case "SORT_INVENTORY", "STORE_ITEMS_IN_CONTAINER" -> 0.7D;
            case "FEED_ANIMALS", "BREED_ANIMALS" -> 0.75D;
            case "EXPLORE_AREA" -> 0.65D;
            default -> 0.5D;
        };
    }

    private boolean isEmergencySafe(AutonomousDecision decision) {
        if (decision == null) {
            return false;
        }
        return switch (decision.actionId()) {
            case "FOLLOW_PLAYER", "OBSERVE_WORLD", "PATROL_AREA", "COMBAT_SUPPORT" -> true;
            default -> false;
        };
    }

    private boolean activeAction(AutonomousDecision decision) {
        if (decision == null) {
            return false;
        }
        return switch (decision.actionId()) {
            case "COMBAT_SUPPORT", "PATROL_AREA", "EXPLORE_AREA", "GATHER_RESOURCE", "BUILD_STRUCTURE", "DIG_TERRAIN" -> true;
            default -> false;
        };
    }

    private boolean indoorAction(AutonomousDecision decision) {
        if (decision == null) {
            return false;
        }
        return switch (decision.actionId()) {
            case "SMELT_ITEMS", "SORT_INVENTORY", "STORE_ITEMS_IN_CONTAINER" -> true;
            default -> false;
        };
    }

    private boolean outdoorAction(AutonomousDecision decision) {
        return activeAction(decision) && !indoorAction(decision);
    }

    private boolean novelDecision(AutonomousDecision decision) {
        if (decision == null) {
            return false;
        }
        return this.activityHistory.stream().limit(6).noneMatch(entry -> entry.contains("key=" + normalize(decision.key())));
    }

    private AutonomousDecision animalCareDecision(CompanionPerceptionSnapshot snapshot, CompanionEntity companion) {
        boolean shouldBreed = this.inventoryController.countMatchingTarget("food") >= 8
            && snapshot.nearbyPassiveCount() >= 2
            && companion.getMemorySystem().getActionOutcome("breed_animals").successRate()
                >= companion.getMemorySystem().getActionOutcome("feed_animals").successRate() - 0.1D;
        return decision(
            shouldBreed ? "breed-animals" : "feed-animals",
            CompanionDirective.ANIMALS_ASSIST,
            shouldBreed ? "BREED_ANIMALS" : "FEED_ANIMALS",
            "animals_husbandry"
        ).withTarget("animal");
    }

    private AutonomousDecision inventoryDecision(CompanionPerceptionSnapshot snapshot, CompanionEntity companion) {
        boolean shouldStore = snapshot.nearbyContainerBlocks() > 0 && this.inventoryController.estimatedFreeCapacity() <= 4;
        return decision(
            shouldStore ? "store-items" : "sort-items",
            CompanionDirective.INVENTORY_ASSIST,
            shouldStore ? "STORE_ITEMS_IN_CONTAINER" : "SORT_INVENTORY",
            "inventory_storage"
        ).withTarget(shouldStore ? "carried" : "carried");
    }

    private AutonomousDecision idleDecision(CompanionEntity companion, CompanionPerceptionSnapshot snapshot) {
        if (companion.getOwnerPlayer() == null) {
            return snapshot.isNight()
                ? decision("idle-patrol", CompanionDirective.PATROL_AREA, "PATROL_AREA", "follow_positioning")
                : decision("idle-observe", CompanionDirective.OBSERVE_WORLD, "OBSERVE_WORLD", "observation_reporting");
        }
        return idleDecision(snapshot.isOwnerFarAway(), snapshot.isNight(), uniqueRecentActivityCount());
    }

    private AutonomousDecision idleDecision(boolean ownerFar, boolean night, int recentUniqueActions) {
        if (night && recentUniqueActions <= 2) {
            return decision("idle-patrol", CompanionDirective.PATROL_AREA, "PATROL_AREA", "follow_positioning");
        }
        if (ownerFar) {
            return decision("idle-follow", CompanionDirective.FOLLOW_PLAYER, "FOLLOW_PLAYER", "follow_positioning");
        }
        return decision(recentUniqueActions <= 1 ? "idle-observe" : "idle-sit", CompanionDirective.OBSERVE_WORLD, "OBSERVE_WORLD", "observation_reporting");
    }

    private int uniqueRecentActivityCount() {
        return (int) this.activityHistory.stream()
            .limit(6)
            .map(entry -> {
                int start = entry.indexOf("key=");
                if (start < 0) {
                    return entry;
                }
                int end = entry.indexOf(':', start);
                return end < 0 ? entry.substring(start + 4) : entry.substring(start + 4, end);
            })
            .distinct()
            .count();
    }

    private double bestScore(List<ScoredDecision> candidates) {
        return candidates.stream().mapToDouble(ScoredDecision::score).max().orElse(Double.NEGATIVE_INFINITY);
    }

    private void publishEvent(CompanionEntity companion, String type, String key, long gameTime) {
        rememberEvent("autonomy:event:type=" + normalize(type) + ":key=" + normalize(key));
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            EVENT_KEY_PREFIX + normalize(type) + ":key=" + normalize(key),
            1,
            gameTime,
            companion.getBlockPos()
        );
    }

    private static ScoredDecision scored(double score, AutonomousDecision decision) {
        return new ScoredDecision(score, decision);
    }

    private static AutonomousDecision decision(String key, CompanionDirective directive, String actionId, String goal) {
        return new AutonomousDecision(key, directive, actionId, goal, "", "", "");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String actionStem(String actionId) {
        String normalized = normalize(actionId);
        return switch (normalized) {
            case "follow_player", "patrol_area" -> "follow";
            case "observe_world", "scan_area" -> "observe";
            case "gather_resource" -> "gather";
            case "harvest_ripe_crops" -> "farm";
            case "feed_animals", "breed_animals" -> "animal";
            case "sort_inventory", "store_items_in_container" -> "inventory";
            case "smelt_items" -> "craft";
            default -> normalized;
        };
    }

    private static String sanitizeForStatus(String value) {
        return normalize(value).replace(' ', '_').replace(',', '_').replace('|', '_');
    }

    private static long elapsedSince(long currentTick, long previousTick) {
        if (previousTick < 0L) {
            return Long.MAX_VALUE;
        }
        return Math.max(0L, currentTick - previousTick);
    }

    private record AutonomousDecision(
        String key,
        CompanionDirective directive,
        String actionId,
        String goal,
        String target,
        String mode,
        String explorationTarget
    ) {
        private AutonomousDecision withTarget(String value) {
            return new AutonomousDecision(this.key, this.directive, this.actionId, this.goal, value == null ? "" : value, this.mode, this.explorationTarget);
        }

        private AutonomousDecision withMode(String value) {
            return new AutonomousDecision(this.key, this.directive, this.actionId, this.goal, this.target, value == null ? "" : value, this.explorationTarget);
        }

        private AutonomousDecision withExplorationTarget(String value) {
            return new AutonomousDecision(this.key, this.directive, this.actionId, this.goal, this.target, this.mode, value == null ? "" : value);
        }
    }

    private record ScoredDecision(double score, AutonomousDecision decision) {
    }

    private record DecisionContext(Optional<ScoredDecision> decision, List<ScoredDecision> candidates) {
    }

    private static final class ActivityStats {
        private int starts;
        private int successes;
        private int failures;
        private int stalls;
        private long lastStartedAt;
        private long totalDurationTicks;

        private void recordStart(long gameTime) {
            this.starts++;
            this.lastStartedAt = Math.max(0L, gameTime);
        }

        private void recordOutcome(boolean success, long durationTicks) {
            if (success) {
                this.successes++;
            } else {
                this.failures++;
            }
            this.totalDurationTicks += Math.max(0L, durationTicks);
        }

        private void recordStall() {
            this.stalls++;
        }

        private void restore(int starts, int successes, int failures, int stalls, long lastStartedAt, long totalDurationTicks) {
            this.starts = Math.max(0, starts);
            this.successes = Math.max(0, successes);
            this.failures = Math.max(0, failures);
            this.stalls = Math.max(0, stalls);
            this.lastStartedAt = Math.max(0L, lastStartedAt);
            this.totalDurationTicks = Math.max(0L, totalDurationTicks);
        }

        private int starts() {
            return this.starts;
        }

        private int successes() {
            return this.successes;
        }

        private int failures() {
            return this.failures;
        }

        private int stalls() {
            return this.stalls;
        }

        private long lastStartedAt() {
            return this.lastStartedAt;
        }

        private long totalDurationTicks() {
            return this.totalDurationTicks;
        }
    }
}
