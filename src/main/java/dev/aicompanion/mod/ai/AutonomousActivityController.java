package dev.aicompanion.mod.ai;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.action.ActionRegistry;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public final class AutonomousActivityController {
    private static final long BALANCED_DECISION_INTERVAL = 200L;
    private static final long INDEPENDENT_DECISION_INTERVAL = 120L;
    private static final double DIRECTIVE_SWITCH_MARGIN = 0.85D;
    private static final List<String> RESOURCE_SCOUT_PRIORITY = List.of("food", "wood", "coal", "stone", "utility", "sand", "dirt");

    private long lastDecisionTick = Long.MIN_VALUE;
    private String lastDecisionKey = "";
    private final InventoryController inventoryController;
    private final ActionRegistry actionRegistry;

    public AutonomousActivityController(InventoryController inventoryController, ActionRegistry actionRegistry) {
        this.inventoryController = inventoryController;
        this.actionRegistry = actionRegistry;
    }

    public void tick(CompanionEntity companion) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        AutonomyLevel autonomy = companion.getBehaviorSettings().getAutonomy();
        long gameTime = companion.getWorld().getTime();
        if (shouldSkipTick(owner == null, companion.isInFirstContactSequence(), companion.getTarget() != null, gameTime, this.lastDecisionTick, autonomy)) {
            return;
        }

        DecisionContext decisionContext = chooseDecision(companion, owner, autonomy);
        if (decisionContext.decision().isEmpty()) {
            return;
        }

        applyDecision(companion, decisionContext, gameTime);
    }

    private DecisionContext chooseDecision(CompanionEntity companion, ServerPlayerEntity owner, AutonomyLevel autonomy) {
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        double dangerScore = companion.getBehaviorSettings().getLastDangerScore();
        String preferredExploreTarget = preferredExplorationTarget(companion, snapshot, autonomy);
        List<ScoredDecision> candidates = new ArrayList<>();
        candidates.add(new ScoredDecision(scoreCombat(snapshot, companion, owner, dangerScore), new AutonomousDecision("combat-support", CompanionDirective.COMBAT_SUPPORT, "", "", "", "")));
        candidates.add(new ScoredDecision(scoreRegroup(snapshot, autonomy), new AutonomousDecision("regroup-owner", CompanionDirective.FOLLOW_PLAYER, "", "", "", "")));
        candidates.add(new ScoredDecision(scoreTerrainCleanup(companion, owner), new AutonomousDecision("dig-near-owner", CompanionDirective.DIG_TERRAIN, "", "", "flatten near player", "")));
        candidates.add(new ScoredDecision(scoreShelter(snapshot, companion, owner, autonomy, dangerScore), new AutonomousDecision("build-shelter", CompanionDirective.BUILD_STRUCTURE, "", "small_shelter", "", "")));
        candidates.add(new ScoredDecision(scoreFarming(snapshot, companion, autonomy), new AutonomousDecision("farm-nearby", CompanionDirective.FARMING_ASSIST, "", "", "", "")));
        candidates.add(new ScoredDecision(
            scoreExploration(snapshot, companion, autonomy, dangerScore, preferredExploreTarget),
            new AutonomousDecision(
                preferredExploreTarget.isBlank() ? "explore-area" : "explore-" + preferredExploreTarget,
                CompanionDirective.EXPLORE_AREA,
                "",
                "",
                "",
                preferredExploreTarget
            )
        ));

        findNearbyResourceTarget(companion, autonomy).ifPresent(resource ->
            candidates.add(new ScoredDecision(scoreGather(companion, resource, snapshot, autonomy, dangerScore), new AutonomousDecision("gather-" + resource, CompanionDirective.GATHER_RESOURCE, resource, "", "", "")))
        );

        Optional<ScoredDecision> selected = candidates.stream()
            .filter(candidate -> candidate.score() >= decisionThreshold(autonomy))
            .max(Comparator.comparingDouble(ScoredDecision::score))
            .or(() -> companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.OBSERVE_WORLD && autonomy != AutonomyLevel.INDEPENDENT
                ? Optional.of(new ScoredDecision(decisionThreshold(autonomy), new AutonomousDecision("observe", CompanionDirective.OBSERVE_WORLD, "", "", "", "")))
                : Optional.empty());
        Optional<ScoredDecision> stabilized = applyDirectiveHysteresis(companion, selected, candidates, autonomy);
        return new DecisionContext(stabilized, candidates);
    }

    private double scoreCombat(CompanionPerceptionSnapshot snapshot, CompanionEntity companion, ServerPlayerEntity owner, double dangerScore) {
        double successBias = companion.getMemorySystem().getActionOutcome("combat_support").successRate();
        double habitBias = companion.getHabitAnalyzer().snapshot().combatRatio() > 0.18F ? 2.0D : -0.5D;
        double ownerPressure = owner.getHealth() <= 8.0F ? 2.5D : 0.0D;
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
    private boolean needsTerrainCleanup(CompanionEntity companion, ServerPlayerEntity owner) {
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
        if (decision.key().equals(this.lastDecisionKey) && gameTime - this.lastDecisionTick < 400L) {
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
        if (!decision.gatherTarget().isBlank()) {
            companion.getBehaviorSettings().setRequestedResource(decision.gatherTarget());
        }
        if (decision.directive() == CompanionDirective.FARMING_ASSIST) {
            companion.getBehaviorSettings().setRequestedFarmingAction("harvest_ripe");
            companion.getBehaviorSettings().setRequestedFarmingTarget(preferredFarmingTarget(companion));
            companion.getBehaviorSettings().setRequestedFarmingReplant(true);
        }
        if (decision.directive() == CompanionDirective.EXPLORE_AREA) {
            companion.getBehaviorSettings().setRequestedExplorationTarget(decision.explorationTarget());
        }
        if (!decision.buildTarget().isBlank()) {
            companion.getBehaviorSettings().setRequestedBuild(decision.buildTarget());
        }
        if (!decision.terrainTask().isBlank()) {
            companion.getBehaviorSettings().setRequestedTerrainTask(decision.terrainTask());
        }
        if (decision.directive() != CompanionDirective.GATHER_RESOURCE) {
            companion.getBehaviorSettings().setRequestedResource("");
        }
        if (decision.directive() != CompanionDirective.FARMING_ASSIST) {
            companion.getBehaviorSettings().setRequestedFarmingAction("");
            companion.getBehaviorSettings().setRequestedFarmingTarget("");
            companion.getBehaviorSettings().setRequestedFarmingReplant(false);
        }
        if (decision.directive() != CompanionDirective.BUILD_STRUCTURE) {
            companion.getBehaviorSettings().setRequestedBuild("");
        }
        if (decision.directive() != CompanionDirective.DIG_TERRAIN) {
            companion.getBehaviorSettings().setRequestedTerrainTask("");
        }
        if (decision.directive() != CompanionDirective.EXPLORE_AREA) {
            companion.getBehaviorSettings().setRequestedExplorationTarget("");
        }

        JsonObject params = buildActionParams(decision);
        String actionId = actionIdFor(decision.directive());
        if (actionId != null) {
            this.actionRegistry.replaceQueueWithSingleAction(
                companion,
                actionId,
                actionGoalFor(decision),
                "planner-fallback",
                params,
                companion.getBehaviorSettings().getLastAutonomousDecisionReason()
            );
        }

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
        AiCompanionMod.LOGGER.info(
            "Autonomous activity selected: directive={}, gatherTarget={}, buildTarget={}, terrainTask={}, reason={}, comparison={}, candidates={}",
            decision.directive().name(),
            blankToDash(decision.gatherTarget()),
            blankToDash(decision.buildTarget()),
            blankToDash(decision.terrainTask()),
            blankToDash(companion.getBehaviorSettings().getLastAutonomousDecisionReason()),
            blankToDash(companion.getBehaviorSettings().getLastAutonomousDecisionComparison()),
            blankToDash(companion.getBehaviorSettings().getLastAutonomousCandidateSummary())
        );
    }

    private JsonObject buildActionParams(AutonomousDecision decision) {
        JsonObject params = new JsonObject();
        if (!decision.gatherTarget().isBlank()) {
            params.addProperty("resource_type", decision.gatherTarget());
        }
        if (!decision.buildTarget().isBlank()) {
            params.addProperty("structure_type", decision.buildTarget());
        }
        if (!decision.terrainTask().isBlank()) {
            params.addProperty("terrain_task", decision.terrainTask());
        }
        if (!decision.explorationTarget().isBlank()) {
            params.addProperty("search_target", decision.explorationTarget());
        }
        return params;
    }

    private String actionIdFor(CompanionDirective directive) {
        return switch (directive) {
            case FOLLOW_PLAYER -> "FOLLOW_PLAYER";
            case WAIT -> "WAIT";
            case OBSERVE_WORLD -> "OBSERVE_WORLD";
            case EXPLORE_AREA -> "EXPLORE_AREA";
            case COMBAT_SUPPORT -> "COMBAT_SUPPORT";
            case GATHER_RESOURCE -> "GATHER_RESOURCE";
            case BUILD_STRUCTURE -> "BUILD_STRUCTURE";
            case DIG_TERRAIN -> "DIG_TERRAIN";
            default -> null;
        };
    }

    private String actionGoalFor(AutonomousDecision decision) {
        return switch (decision.directive()) {
            case FOLLOW_PLAYER -> "follow_positioning";
            case OBSERVE_WORLD -> "observation_reporting";
            case EXPLORE_AREA -> "exploration_navigation";
            case COMBAT_SUPPORT -> "protection_combat";
            case GATHER_RESOURCE -> "gathering_resources";
            case BUILD_STRUCTURE -> "building_placing";
            case DIG_TERRAIN -> "mining_digging";
            default -> "planner_fallback";
        };
    }

    private double decisionThreshold(AutonomyLevel autonomy) {
        return switch (autonomy) {
            case CLOSE_SUPPORT -> 4.5D;
            case BALANCED -> 2.0D;
            case INDEPENDENT -> 1.25D;
        };
    }

    static boolean shouldSkipTick(
        boolean ownerMissing,
        boolean inFirstContact,
        boolean hasActiveCombatTarget,
        long gameTime,
        long lastDecisionTick,
        AutonomyLevel autonomy
    ) {
        if (ownerMissing || inFirstContact || hasActiveCombatTarget) {
            return true;
        }
        long interval = autonomy == AutonomyLevel.INDEPENDENT ? INDEPENDENT_DECISION_INTERVAL : BALANCED_DECISION_INTERVAL;
        return gameTime - lastDecisionTick < interval;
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
        return switch (decision.directive()) {
            case COMBAT_SUPPORT -> "danger=" + formatScore(companion.getBehaviorSettings().getLastDangerScore())
                + ", hostiles=" + snapshot.nearbyHostileCount()
                + ", owner_pressure=" + (snapshot.isOwnerFarAway() ? "far" : "near");
            case EXPLORE_AREA -> "target=" + blankToDash(decision.explorationTarget())
                + ", confidence=" + formatScore(companion.getMemorySystem().getExplorationTargetConfidence(decision.explorationTarget()))
                + ", score=" + formatScore(score);
            case GATHER_RESOURCE -> "resource=" + blankToDash(decision.gatherTarget())
                + ", gather_confidence=" + formatScore(companion.getMemorySystem().getActionOutcome("gather_" + decision.gatherTarget()).successRate())
                + ", free_capacity=" + this.inventoryController.estimatedFreeCapacity();
            case FARMING_ASSIST -> {
                String crop = preferredFarmingTarget(companion);
                double harvest = companion.getMemorySystem().getActionOutcome("farm_harvest_" + crop).successRate();
                double plant = companion.getMemorySystem().getActionOutcome("farm_plant_" + crop).successRate();
                yield "crop=" + crop + ", harvest=" + formatScore(harvest) + ", plant=" + formatScore(plant);
            }
            case BUILD_STRUCTURE -> "night=" + snapshot.isNight()
                + ", build_confidence=" + formatScore(companion.getMemorySystem().getActionOutcome("build_structure").successRate())
                + ", danger=" + formatScore(companion.getBehaviorSettings().getLastDangerScore());
            case DIG_TERRAIN -> "hazards=" + snapshot.nearbyHazardBlocks() + ", owner_needs_cleanup=true";
            case FOLLOW_PLAYER -> "owner_distance=" + formatScore(snapshot.ownerDistance()) + ", regroup_needed=true";
            case OBSERVE_WORLD -> "fallback=observe, last_cycle=" + blankToDash(companion.getBehaviorSettings().getLastWorkCycleSummary());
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
            case "forest", "wood" -> (snapshot.nearbyCropBlocks() == 0 ? 1.0D : 0.25D)
                + ("mobile".equals(companion.getHabitAnalyzer().snapshot().explorationStyle()) ? 0.5D : 0.0D);
            case "coal" -> autonomyCoalBias(companion);
            case "stone", "dirt", "sand" -> this.inventoryController.estimatedFreeCapacity() >= 10 ? 0.5D : -0.5D;
            default -> 0.0D;
        };
    }

    private double autonomyCoalBias(CompanionEntity companion) {
        if (companion.getBehaviorSettings().getAutonomy() != AutonomyLevel.INDEPENDENT) {
            return -0.25D;
        }
        return this.inventoryController.estimatedFreeCapacity() >= 10 ? 0.75D : 0.0D;
    }

    private record AutonomousDecision(
        String key,
        CompanionDirective directive,
        String gatherTarget,
        String buildTarget,
        String terrainTask,
        String explorationTarget
    ) {
    }

    private record ScoredDecision(double score, AutonomousDecision decision) {
    }

    private record DecisionContext(Optional<ScoredDecision> decision, List<ScoredDecision> candidates) {
    }
}





