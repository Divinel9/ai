package dev.aicompanion.mod.behavior;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;

public final class CompanionBehaviorSettings {
    private static final int MAX_DECISION_HISTORY = 8;

    private CompanionDirective currentDirective = CompanionDirective.OBSERVE_WORLD;
    private Talkativeness talkativeness = Talkativeness.MEDIUM;
    private AggressionLevel aggression = AggressionLevel.DEFENSIVE;
    private AutonomyLevel autonomy = AutonomyLevel.INDEPENDENT;
    private dev.aicompanion.mod.ai.personality.SocialStyle socialStyle = dev.aicompanion.mod.ai.personality.SocialStyle.ADAPTIVE;
    private boolean askBeforeBuilding = true;
    private boolean learningMode;
    private boolean teachMode;
    private boolean standbyMode;
    private boolean voiceRepliesEnabled = true;
    private boolean subtitleRepliesEnabled = true;
    private double requestedFollowDistanceOverride = -1.0D;
    private String requestedMovementDirection = "";
    private String requestedMovementModifier = "";
    private BlockPos requestedGuardAnchor;
    private double requestedGuardRadius = 6.0D;
    private String requestedGuardLocation = "";
    private String requestedBuild = "";
    private String requestedResource = "";
    private int requestedResourceAmount;
    private String requestedTerrainTask = "";
    private BlockPos requestedTerrainAnchor;
    private String requestedInventoryAction = "";
    private String requestedInventoryTarget = "";
    private int requestedInventoryAmount;
    private String requestedInventoryContainerType = "";
    private String requestedInventoryStorageCategory = "";
    private String requestedInventoryStorageReason = "";
    private String requestedInventoryStorageTarget = "";
    private String requestedCraftAction = "";
    private String requestedCraftTarget = "";
    private String requestedFarmingAction = "";
    private String requestedFarmingTarget = "";
    private boolean requestedFarmingReplant;
    private String requestedRecoveryMode = "";
    private String requestedCombatTarget = "";
    private boolean requestedCombatNearbyOnly;
    private String requestedCombatItem = "";
    private String requestedCombatPower = "";
    private String requestedAnimalAction = "";
    private String requestedAnimalTarget = "";
    private String requestedTradeAction = "";
    private String requestedTradeTarget = "";
    private String requestedUtilityAction = "";
    private String requestedUtilityTarget = "";
    private String requestedExplorationTarget = "";
    private boolean requestedLeadMode;
    private String lastAutonomousDecision = "";
    private double lastAutonomousDecisionScore;
    private String lastAutonomousDecisionReason = "";
    private String lastAutonomousDecisionComparison = "";
    private String lastAutonomousCandidateSummary = "";
    private double lastDangerScore;
    private String lastInventorySummary = "empty";
    private String activeRuntimeInventoryBaselineSummary = "";
    private String activeRuntimeDestinationBaselineSummary = "";
    private String lastRuntimeInventoryDeltaSummary = "";
    private String lastRuntimeDestinationDeltaSummary = "";
    private String lastWorkCycleSummary = "";
    private String activeRuntimeTaskId = "";
    private String activeRuntimeActionId = "";
    private RuntimeTaskResult lastRuntimeResult;
    private RuntimeTaskResult latestVerifiedRuntimeResult;
    private String lastDialogueReply = "";
    private String lastDialogueContextSummary = "";
    private BlockPos lastMovementAnchor;
    private BlockPos lastMovementTarget;
    private CompanionDirective preferredIdleDirective = CompanionDirective.OBSERVE_WORLD;
    private long playerCommandHoldUntilTick = Long.MIN_VALUE;
    private long lastPlayerCommandTick = Long.MIN_VALUE;
    private final List<String> decisionHistory = new ArrayList<>();
    private final List<String> plannerRetrievedMemories = new ArrayList<>();
    private final List<String> completedPlannerRetrievedMemories = new ArrayList<>();
    private final List<String> plannerReliedMemoryComponentKeys = new ArrayList<>();
    private final List<String> plannerReliedMemoryComponentSummaries = new ArrayList<>();
    private final List<String> completedPlannerReliedMemoryComponentKeys = new ArrayList<>();
    private final List<String> completedPlannerReliedMemoryComponentSummaries = new ArrayList<>();
    private final List<String> plannerActionClusterBindings = new ArrayList<>();
    private final List<String> completedPlannerActionClusterBindings = new ArrayList<>();
    private String plannerRetrievedBundleKey = "";
    private String plannerRetrievedBundleSummary = "";
    private String completedPlannerRetrievedBundleKey = "";
    private String completedPlannerRetrievedBundleSummary = "";

    public CompanionDirective getCurrentDirective() {
        return this.currentDirective;
    }

    public void setCurrentDirective(CompanionDirective currentDirective) {
        this.currentDirective = currentDirective;
    }

    public CompanionDirective getPreferredIdleDirective() {
        return this.preferredIdleDirective;
    }

    public void setPreferredIdleDirective(CompanionDirective preferredIdleDirective) {
        if (preferredIdleDirective == null) {
            return;
        }
        this.preferredIdleDirective = switch (preferredIdleDirective) {
            case FOLLOW_PLAYER, WAIT, OBSERVE_WORLD, GUARD_AREA, PATROL_AREA -> preferredIdleDirective;
            default -> this.preferredIdleDirective;
        };
    }

    public void markRecentPlayerCommand(long gameTime, long holdTicks) {
        this.lastPlayerCommandTick = Math.max(this.lastPlayerCommandTick, gameTime);
        if (holdTicks <= 0L) {
            return;
        }
        this.playerCommandHoldUntilTick = Math.max(this.playerCommandHoldUntilTick, gameTime + holdTicks);
    }

    public boolean hasRecentPlayerCommandHold(long gameTime) {
        return gameTime <= this.playerCommandHoldUntilTick;
    }

    public long getPlayerCommandHoldUntilTick() {
        return this.playerCommandHoldUntilTick;
    }

    public long getLastPlayerCommandTick() {
        return this.lastPlayerCommandTick;
    }

    public void setLastPlayerCommandTick(long lastPlayerCommandTick) {
        this.lastPlayerCommandTick = lastPlayerCommandTick;
    }

    public CompanionDirective resolvePostTaskDirective(boolean ownerFarAway) {
        return switch (this.preferredIdleDirective) {
            case WAIT, OBSERVE_WORLD, GUARD_AREA, PATROL_AREA, FOLLOW_PLAYER -> this.preferredIdleDirective;
            default -> ownerFarAway ? CompanionDirective.FOLLOW_PLAYER : CompanionDirective.OBSERVE_WORLD;
        };
    }

    public Talkativeness getTalkativeness() {
        return this.talkativeness;
    }

    public void setTalkativeness(Talkativeness talkativeness) {
        this.talkativeness = talkativeness;
    }

    public AggressionLevel getAggression() {
        return this.aggression;
    }

    public void setAggression(AggressionLevel aggression) {
        this.aggression = aggression;
    }

    public AutonomyLevel getAutonomy() {
        return this.autonomy;
    }

    public void setAutonomy(AutonomyLevel autonomy) {
        this.autonomy = autonomy;
    }

    public dev.aicompanion.mod.ai.personality.SocialStyle getSocialStyle() {
        return this.socialStyle;
    }

    public void setSocialStyle(dev.aicompanion.mod.ai.personality.SocialStyle socialStyle) {
        this.socialStyle = socialStyle == null ? dev.aicompanion.mod.ai.personality.SocialStyle.ADAPTIVE : socialStyle;
    }

    public boolean isAskBeforeBuilding() {
        return this.askBeforeBuilding;
    }

    public void setAskBeforeBuilding(boolean askBeforeBuilding) {
        this.askBeforeBuilding = askBeforeBuilding;
    }

    public boolean isLearningMode() {
        return this.learningMode;
    }

    public void setLearningMode(boolean learningMode) {
        this.learningMode = learningMode;
    }

    public boolean isTeachMode() {
        return this.teachMode;
    }

    public void setTeachMode(boolean teachMode) {
        this.teachMode = teachMode;
    }

    public boolean isStandbyMode() {
        return this.standbyMode;
    }

    public void setStandbyMode(boolean standbyMode) {
        this.standbyMode = standbyMode;
    }

    public boolean isVoiceRepliesEnabled() {
        return this.voiceRepliesEnabled;
    }

    public void setVoiceRepliesEnabled(boolean voiceRepliesEnabled) {
        this.voiceRepliesEnabled = voiceRepliesEnabled;
    }

    public boolean isSubtitleRepliesEnabled() {
        return this.subtitleRepliesEnabled;
    }

    public void setSubtitleRepliesEnabled(boolean subtitleRepliesEnabled) {
        this.subtitleRepliesEnabled = subtitleRepliesEnabled;
    }

    public double getRequestedFollowDistanceOverride() {
        return this.requestedFollowDistanceOverride;
    }

    public void setRequestedFollowDistanceOverride(double requestedFollowDistanceOverride) {
        this.requestedFollowDistanceOverride = requestedFollowDistanceOverride > 0.0D ? requestedFollowDistanceOverride : -1.0D;
    }

    public String getRequestedMovementDirection() {
        return this.requestedMovementDirection;
    }

    public void setRequestedMovementDirection(String requestedMovementDirection) {
        this.requestedMovementDirection = requestedMovementDirection == null ? "" : requestedMovementDirection;
    }

    public String getRequestedMovementModifier() {
        return this.requestedMovementModifier;
    }

    public void setRequestedMovementModifier(String requestedMovementModifier) {
        this.requestedMovementModifier = requestedMovementModifier == null ? "" : requestedMovementModifier;
    }

    public BlockPos getRequestedGuardAnchor() {
        return this.requestedGuardAnchor == null ? null : this.requestedGuardAnchor.toImmutable();
    }

    public void setRequestedGuardAnchor(BlockPos requestedGuardAnchor) {
        this.requestedGuardAnchor = requestedGuardAnchor == null ? null : requestedGuardAnchor.toImmutable();
    }

    public boolean hasRequestedGuardAnchor() {
        return this.requestedGuardAnchor != null;
    }

    public double getRequestedGuardRadius() {
        return this.requestedGuardRadius;
    }

    public void setRequestedGuardRadius(double requestedGuardRadius) {
        this.requestedGuardRadius = requestedGuardRadius > 0.0D ? requestedGuardRadius : 6.0D;
    }

    public String getRequestedGuardLocation() {
        return this.requestedGuardLocation;
    }

    public void setRequestedGuardLocation(String requestedGuardLocation) {
        this.requestedGuardLocation = requestedGuardLocation == null ? "" : requestedGuardLocation;
    }


    public String getRequestedBuild() {
        return this.requestedBuild;
    }

    public void setRequestedBuild(String requestedBuild) {
        this.requestedBuild = requestedBuild;
    }

    public String getRequestedResource() {
        return this.requestedResource;
    }

    public void setRequestedResource(String requestedResource) {
        this.requestedResource = requestedResource;
    }

    public int getRequestedResourceAmount() {
        return this.requestedResourceAmount;
    }

    public void setRequestedResourceAmount(int requestedResourceAmount) {
        this.requestedResourceAmount = Math.max(0, requestedResourceAmount);
    }

    public String getRequestedTerrainTask() {
        return this.requestedTerrainTask;
    }

    public void setRequestedTerrainTask(String requestedTerrainTask) {
        this.requestedTerrainTask = requestedTerrainTask;
    }

    public BlockPos getRequestedTerrainAnchor() {
        return this.requestedTerrainAnchor == null ? null : this.requestedTerrainAnchor.toImmutable();
    }

    public void setRequestedTerrainAnchor(BlockPos requestedTerrainAnchor) {
        this.requestedTerrainAnchor = requestedTerrainAnchor == null ? null : requestedTerrainAnchor.toImmutable();
    }

    public String getRequestedInventoryAction() {
        return this.requestedInventoryAction;
    }

    public void setRequestedInventoryAction(String requestedInventoryAction) {
        this.requestedInventoryAction = requestedInventoryAction == null ? "" : requestedInventoryAction;
    }

    public String getRequestedInventoryTarget() {
        return this.requestedInventoryTarget;
    }

    public void setRequestedInventoryTarget(String requestedInventoryTarget) {
        this.requestedInventoryTarget = requestedInventoryTarget == null ? "" : requestedInventoryTarget;
    }

    public int getRequestedInventoryAmount() {
        return this.requestedInventoryAmount;
    }

    public void setRequestedInventoryAmount(int requestedInventoryAmount) {
        this.requestedInventoryAmount = Math.max(0, requestedInventoryAmount);
    }

    public String getRequestedInventoryContainerType() {
        return this.requestedInventoryContainerType;
    }

    public void setRequestedInventoryContainerType(String requestedInventoryContainerType) {
        this.requestedInventoryContainerType = requestedInventoryContainerType == null ? "" : requestedInventoryContainerType;
    }

    public String getRequestedInventoryStorageCategory() {
        return this.requestedInventoryStorageCategory;
    }

    public void setRequestedInventoryStorageCategory(String requestedInventoryStorageCategory) {
        this.requestedInventoryStorageCategory = requestedInventoryStorageCategory == null ? "" : requestedInventoryStorageCategory;
    }

    public String getRequestedInventoryStorageReason() {
        return this.requestedInventoryStorageReason;
    }

    public void setRequestedInventoryStorageReason(String requestedInventoryStorageReason) {
        this.requestedInventoryStorageReason = requestedInventoryStorageReason == null ? "" : requestedInventoryStorageReason;
    }

    public String getRequestedInventoryStorageTarget() {
        return this.requestedInventoryStorageTarget;
    }

    public void setRequestedInventoryStorageTarget(String requestedInventoryStorageTarget) {
        this.requestedInventoryStorageTarget = requestedInventoryStorageTarget == null ? "" : requestedInventoryStorageTarget;
    }

    public String getRequestedCraftAction() {
        return this.requestedCraftAction;
    }

    public void setRequestedCraftAction(String requestedCraftAction) {
        this.requestedCraftAction = requestedCraftAction == null ? "" : requestedCraftAction;
    }

    public String getRequestedCraftTarget() {
        return this.requestedCraftTarget;
    }

    public void setRequestedCraftTarget(String requestedCraftTarget) {
        this.requestedCraftTarget = requestedCraftTarget == null ? "" : requestedCraftTarget;
    }

    public String getRequestedFarmingAction() {
        return this.requestedFarmingAction;
    }

    public void setRequestedFarmingAction(String requestedFarmingAction) {
        this.requestedFarmingAction = requestedFarmingAction == null ? "" : requestedFarmingAction;
    }

    public String getRequestedFarmingTarget() {
        return this.requestedFarmingTarget;
    }

    public void setRequestedFarmingTarget(String requestedFarmingTarget) {
        this.requestedFarmingTarget = requestedFarmingTarget == null ? "" : requestedFarmingTarget;
    }

    public boolean isRequestedFarmingReplant() {
        return this.requestedFarmingReplant;
    }

    public void setRequestedFarmingReplant(boolean requestedFarmingReplant) {
        this.requestedFarmingReplant = requestedFarmingReplant;
    }

    public String getRequestedRecoveryMode() {
        return this.requestedRecoveryMode;
    }

    public void setRequestedRecoveryMode(String requestedRecoveryMode) {
        this.requestedRecoveryMode = requestedRecoveryMode == null ? "" : requestedRecoveryMode;
    }

    public String getRequestedCombatTarget() {
        return this.requestedCombatTarget;
    }

    public void setRequestedCombatTarget(String requestedCombatTarget) {
        this.requestedCombatTarget = requestedCombatTarget == null ? "" : requestedCombatTarget;
    }

    public boolean isRequestedCombatNearbyOnly() {
        return this.requestedCombatNearbyOnly;
    }

    public void setRequestedCombatNearbyOnly(boolean requestedCombatNearbyOnly) {
        this.requestedCombatNearbyOnly = requestedCombatNearbyOnly;
    }

    public String getRequestedCombatItem() {
        return this.requestedCombatItem;
    }

    public void setRequestedCombatItem(String requestedCombatItem) {
        this.requestedCombatItem = requestedCombatItem == null ? "" : requestedCombatItem;
    }

    public String getRequestedCombatPower() {
        return this.requestedCombatPower;
    }

    public void setRequestedCombatPower(String requestedCombatPower) {
        this.requestedCombatPower = requestedCombatPower == null ? "" : requestedCombatPower;
    }

    public String getRequestedAnimalAction() {
        return this.requestedAnimalAction;
    }

    public void setRequestedAnimalAction(String requestedAnimalAction) {
        this.requestedAnimalAction = requestedAnimalAction == null ? "" : requestedAnimalAction;
    }

    public String getRequestedAnimalTarget() {
        return this.requestedAnimalTarget;
    }

    public void setRequestedAnimalTarget(String requestedAnimalTarget) {
        this.requestedAnimalTarget = requestedAnimalTarget == null ? "" : requestedAnimalTarget;
    }

    public String getRequestedTradeAction() {
        return this.requestedTradeAction;
    }

    public void setRequestedTradeAction(String requestedTradeAction) {
        this.requestedTradeAction = requestedTradeAction == null ? "" : requestedTradeAction;
    }

    public String getRequestedTradeTarget() {
        return this.requestedTradeTarget;
    }

    public void setRequestedTradeTarget(String requestedTradeTarget) {
        this.requestedTradeTarget = requestedTradeTarget == null ? "" : requestedTradeTarget;
    }

    public String getRequestedUtilityAction() {
        return this.requestedUtilityAction;
    }

    public void setRequestedUtilityAction(String requestedUtilityAction) {
        this.requestedUtilityAction = requestedUtilityAction == null ? "" : requestedUtilityAction;
    }

    public String getRequestedUtilityTarget() {
        return this.requestedUtilityTarget;
    }

    public void setRequestedUtilityTarget(String requestedUtilityTarget) {
        this.requestedUtilityTarget = requestedUtilityTarget == null ? "" : requestedUtilityTarget;
    }

    public String getLastDialogueReply() {
        return this.lastDialogueReply;
    }

    public void setLastDialogueReply(String lastDialogueReply) {
        this.lastDialogueReply = lastDialogueReply == null ? "" : lastDialogueReply;
    }

    public String getLastDialogueContextSummary() {
        return this.lastDialogueContextSummary;
    }

    public void setLastDialogueContextSummary(String lastDialogueContextSummary) {
        this.lastDialogueContextSummary = lastDialogueContextSummary == null ? "" : lastDialogueContextSummary;
    }

    public BlockPos getLastMovementAnchor() {
        return this.lastMovementAnchor == null ? null : this.lastMovementAnchor.toImmutable();
    }

    public void setLastMovementAnchor(BlockPos lastMovementAnchor) {
        this.lastMovementAnchor = lastMovementAnchor == null ? null : lastMovementAnchor.toImmutable();
    }

    public BlockPos getLastMovementTarget() {
        return this.lastMovementTarget == null ? null : this.lastMovementTarget.toImmutable();
    }

    public void setLastMovementTarget(BlockPos lastMovementTarget) {
        this.lastMovementTarget = lastMovementTarget == null ? null : lastMovementTarget.toImmutable();
    }

    public String getRequestedExplorationTarget() {
        return this.requestedExplorationTarget;
    }

    public void setRequestedExplorationTarget(String requestedExplorationTarget) {
        this.requestedExplorationTarget = requestedExplorationTarget == null ? "" : requestedExplorationTarget;
    }

    public boolean isRequestedLeadMode() {
        return this.requestedLeadMode;
    }

    public void setRequestedLeadMode(boolean requestedLeadMode) {
        this.requestedLeadMode = requestedLeadMode;
    }

    public String getLastAutonomousDecision() {
        return this.lastAutonomousDecision;
    }

    public void setLastAutonomousDecision(String lastAutonomousDecision) {
        this.lastAutonomousDecision = lastAutonomousDecision == null ? "" : lastAutonomousDecision;
    }

    public double getLastAutonomousDecisionScore() {
        return this.lastAutonomousDecisionScore;
    }

    public void setLastAutonomousDecisionScore(double lastAutonomousDecisionScore) {
        this.lastAutonomousDecisionScore = Math.max(0.0D, lastAutonomousDecisionScore);
    }

    public String getLastAutonomousDecisionReason() {
        return this.lastAutonomousDecisionReason;
    }

    public void setLastAutonomousDecisionReason(String lastAutonomousDecisionReason) {
        this.lastAutonomousDecisionReason = lastAutonomousDecisionReason == null ? "" : lastAutonomousDecisionReason;
    }

    public String getLastAutonomousDecisionComparison() {
        return this.lastAutonomousDecisionComparison;
    }

    public void setLastAutonomousDecisionComparison(String lastAutonomousDecisionComparison) {
        this.lastAutonomousDecisionComparison = lastAutonomousDecisionComparison == null ? "" : lastAutonomousDecisionComparison;
    }

    public String getLastAutonomousCandidateSummary() {
        return this.lastAutonomousCandidateSummary;
    }

    public void setLastAutonomousCandidateSummary(String lastAutonomousCandidateSummary) {
        this.lastAutonomousCandidateSummary = lastAutonomousCandidateSummary == null ? "" : lastAutonomousCandidateSummary;
    }

    public double getLastDangerScore() {
        return this.lastDangerScore;
    }

    public void setLastDangerScore(double lastDangerScore) {
        this.lastDangerScore = Math.max(0.0D, lastDangerScore);
    }

    public String getLastInventorySummary() {
        return this.lastInventorySummary;
    }

    public void setLastInventorySummary(String lastInventorySummary) {
        this.lastInventorySummary = lastInventorySummary == null || lastInventorySummary.isBlank() ? "empty" : lastInventorySummary;
    }

    public String getActiveRuntimeInventoryBaselineSummary() {
        return this.activeRuntimeInventoryBaselineSummary;
    }

    public void setActiveRuntimeInventoryBaselineSummary(String activeRuntimeInventoryBaselineSummary) {
        this.activeRuntimeInventoryBaselineSummary = activeRuntimeInventoryBaselineSummary == null ? "" : activeRuntimeInventoryBaselineSummary;
    }

    public void captureRuntimeInventoryBaseline(String inventorySummary) {
        if (this.activeRuntimeTaskId.isBlank() || this.activeRuntimeActionId.isBlank() || !this.activeRuntimeInventoryBaselineSummary.isBlank()) {
            return;
        }
        this.activeRuntimeInventoryBaselineSummary = inventorySummary == null || inventorySummary.isBlank() ? "empty" : inventorySummary;
    }

    public String getActiveRuntimeDestinationBaselineSummary() {
        return this.activeRuntimeDestinationBaselineSummary;
    }

    public void setActiveRuntimeDestinationBaselineSummary(String activeRuntimeDestinationBaselineSummary) {
        this.activeRuntimeDestinationBaselineSummary = activeRuntimeDestinationBaselineSummary == null ? "" : activeRuntimeDestinationBaselineSummary;
    }

    public String getLastRuntimeInventoryDeltaSummary() {
        return this.lastRuntimeInventoryDeltaSummary;
    }

    public void setLastRuntimeInventoryDeltaSummary(String lastRuntimeInventoryDeltaSummary) {
        this.lastRuntimeInventoryDeltaSummary = lastRuntimeInventoryDeltaSummary == null ? "" : lastRuntimeInventoryDeltaSummary;
    }

    public String getLastRuntimeDestinationDeltaSummary() {
        return this.lastRuntimeDestinationDeltaSummary;
    }

    public void setLastRuntimeDestinationDeltaSummary(String lastRuntimeDestinationDeltaSummary) {
        this.lastRuntimeDestinationDeltaSummary = lastRuntimeDestinationDeltaSummary == null ? "" : lastRuntimeDestinationDeltaSummary;
    }

    public void beginRuntimeTask(String taskId, String actionId) {
        if (taskId == null || taskId.isBlank() || actionId == null || actionId.isBlank()) {
            return;
        }
        if (!taskId.equals(this.activeRuntimeTaskId)) {
            this.lastRuntimeResult = null;
            this.activeRuntimeInventoryBaselineSummary = "";
            this.activeRuntimeDestinationBaselineSummary = "";
            this.lastRuntimeInventoryDeltaSummary = "";
            this.lastRuntimeDestinationDeltaSummary = "";
        }
        this.activeRuntimeTaskId = taskId;
        this.activeRuntimeActionId = actionId;
    }

    public void recordRuntimeActionResultForActiveTask(boolean success, String detail) {
        recordRuntimeActionResultForActiveTask(success, detail, -1L);
    }

    public void recordRuntimeActionResultForActiveTask(boolean success, String detail, long recordedAtTick) {
        recordRuntimeActionResultForActiveTask(success, detail, success ? "completed" : "failed", recordedAtTick);
    }

    public void recordRuntimeActionResultForActiveTask(boolean success, String detail, String outcomeKind, long recordedAtTick) {
        if (this.activeRuntimeTaskId.isBlank() || this.activeRuntimeActionId.isBlank()) {
            return;
        }
        RuntimeTaskResult result = new RuntimeTaskResult(this.activeRuntimeTaskId, this.activeRuntimeActionId, success, detail, outcomeKind, recordedAtTick);
        this.lastRuntimeResult = result;
        this.latestVerifiedRuntimeResult = result;
    }

    public Optional<RuntimeTaskResult> getLastRuntimeResult() {
        return Optional.ofNullable(this.lastRuntimeResult);
    }

    public Optional<RuntimeTaskResult> getLatestVerifiedRuntimeResult() {
        return Optional.ofNullable(this.latestVerifiedRuntimeResult);
    }

    public void setLatestVerifiedRuntimeResult(RuntimeTaskResult latestVerifiedRuntimeResult) {
        this.latestVerifiedRuntimeResult = latestVerifiedRuntimeResult;
    }

    public boolean hasTerminalRuntimeResultFor(String taskId, String actionId) {
        return this.lastRuntimeResult != null && this.lastRuntimeResult.matches(taskId, actionId);
    }

    public boolean wasLastRuntimeResultSuccessful() {
        return this.lastRuntimeResult != null && this.lastRuntimeResult.success();
    }

    public boolean wasLastRuntimeResultFailure() {
        return this.lastRuntimeResult != null && !this.lastRuntimeResult.success();
    }

    public String getLastRuntimeDetail() {
        return this.lastRuntimeResult == null ? "" : this.lastRuntimeResult.detail();
    }

    public void clearLastRuntimeResult() {
        this.lastRuntimeResult = null;
        this.activeRuntimeInventoryBaselineSummary = "";
        this.activeRuntimeDestinationBaselineSummary = "";
    }

    public String getLastWorkCycleSummary() {
        return this.lastWorkCycleSummary;
    }

    public void setLastWorkCycleSummary(String lastWorkCycleSummary) {
        this.lastWorkCycleSummary = lastWorkCycleSummary == null ? "" : lastWorkCycleSummary;
    }

    public List<String> getPlannerRetrievedMemories() {
        return List.copyOf(this.plannerRetrievedMemories);
    }

    public void setPlannerRetrievedMemories(List<String> memories) {
        this.plannerRetrievedMemories.clear();
        if (memories == null) {
            return;
        }
        for (String memory : memories) {
            if (memory != null && !memory.isBlank()) {
                this.plannerRetrievedMemories.add(memory);
            }
        }
    }

    public void clearPlannerRetrievedMemories() {
        this.plannerRetrievedMemories.clear();
        this.plannerReliedMemoryComponentKeys.clear();
        this.plannerReliedMemoryComponentSummaries.clear();
        this.plannerActionClusterBindings.clear();
        this.plannerRetrievedBundleKey = "";
        this.plannerRetrievedBundleSummary = "";
    }

    public String getPlannerRetrievedBundleKey() {
        return this.plannerRetrievedBundleKey;
    }

    public void setPlannerRetrievedBundleKey(String plannerRetrievedBundleKey) {
        this.plannerRetrievedBundleKey = plannerRetrievedBundleKey == null ? "" : plannerRetrievedBundleKey;
    }

    public String getPlannerRetrievedBundleSummary() {
        return this.plannerRetrievedBundleSummary;
    }

    public void setPlannerRetrievedBundleSummary(String plannerRetrievedBundleSummary) {
        this.plannerRetrievedBundleSummary = plannerRetrievedBundleSummary == null ? "" : plannerRetrievedBundleSummary;
    }

    public void markPlannerRetrievedMemoriesCompleted() {
        this.completedPlannerRetrievedMemories.clear();
        this.completedPlannerRetrievedMemories.addAll(this.plannerRetrievedMemories);
        this.completedPlannerReliedMemoryComponentKeys.clear();
        this.completedPlannerReliedMemoryComponentKeys.addAll(this.plannerReliedMemoryComponentKeys);
        this.completedPlannerReliedMemoryComponentSummaries.clear();
        this.completedPlannerReliedMemoryComponentSummaries.addAll(this.plannerReliedMemoryComponentSummaries);
        this.completedPlannerActionClusterBindings.clear();
        this.completedPlannerActionClusterBindings.addAll(this.plannerActionClusterBindings);
        this.completedPlannerRetrievedBundleKey = this.plannerRetrievedBundleKey;
        this.completedPlannerRetrievedBundleSummary = this.plannerRetrievedBundleSummary;
        this.plannerRetrievedMemories.clear();
        this.plannerReliedMemoryComponentKeys.clear();
        this.plannerReliedMemoryComponentSummaries.clear();
        this.plannerActionClusterBindings.clear();
        this.plannerRetrievedBundleKey = "";
        this.plannerRetrievedBundleSummary = "";
    }

    public List<String> getCompletedPlannerRetrievedMemories() {
        return List.copyOf(this.completedPlannerRetrievedMemories);
    }

    public void clearCompletedPlannerRetrievedMemories() {
        this.completedPlannerRetrievedMemories.clear();
        this.completedPlannerReliedMemoryComponentKeys.clear();
        this.completedPlannerReliedMemoryComponentSummaries.clear();
        this.completedPlannerActionClusterBindings.clear();
        this.completedPlannerRetrievedBundleKey = "";
        this.completedPlannerRetrievedBundleSummary = "";
    }

    public String getCompletedPlannerRetrievedBundleKey() {
        return this.completedPlannerRetrievedBundleKey;
    }

    public void setCompletedPlannerRetrievedBundleKey(String completedPlannerRetrievedBundleKey) {
        this.completedPlannerRetrievedBundleKey = completedPlannerRetrievedBundleKey == null ? "" : completedPlannerRetrievedBundleKey;
    }

    public String getCompletedPlannerRetrievedBundleSummary() {
        return this.completedPlannerRetrievedBundleSummary;
    }

    public void setCompletedPlannerRetrievedBundleSummary(String completedPlannerRetrievedBundleSummary) {
        this.completedPlannerRetrievedBundleSummary = completedPlannerRetrievedBundleSummary == null ? "" : completedPlannerRetrievedBundleSummary;
    }

    public void setCompletedPlannerRetrievedMemories(List<String> memories) {
        this.completedPlannerRetrievedMemories.clear();
        if (memories == null) {
            return;
        }
        for (String memory : memories) {
            if (memory != null && !memory.isBlank()) {
                this.completedPlannerRetrievedMemories.add(memory);
            }
        }
    }

    public List<String> getPlannerReliedMemoryComponentKeys() {
        return List.copyOf(this.plannerReliedMemoryComponentKeys);
    }

    public void setPlannerReliedMemoryComponentKeys(List<String> keys) {
        replaceStrings(this.plannerReliedMemoryComponentKeys, keys);
    }

    public List<String> getPlannerReliedMemoryComponentSummaries() {
        return List.copyOf(this.plannerReliedMemoryComponentSummaries);
    }

    public void setPlannerReliedMemoryComponentSummaries(List<String> summaries) {
        replaceStrings(this.plannerReliedMemoryComponentSummaries, summaries);
    }

    public List<String> getPlannerActionClusterBindings() {
        return List.copyOf(this.plannerActionClusterBindings);
    }

    public void setPlannerActionClusterBindings(List<String> bindings) {
        replaceStrings(this.plannerActionClusterBindings, bindings);
    }

    public List<String> getCompletedPlannerReliedMemoryComponentKeys() {
        return List.copyOf(this.completedPlannerReliedMemoryComponentKeys);
    }

    public void setCompletedPlannerReliedMemoryComponentKeys(List<String> keys) {
        replaceStrings(this.completedPlannerReliedMemoryComponentKeys, keys);
    }

    public List<String> getCompletedPlannerReliedMemoryComponentSummaries() {
        return List.copyOf(this.completedPlannerReliedMemoryComponentSummaries);
    }

    public void setCompletedPlannerReliedMemoryComponentSummaries(List<String> summaries) {
        replaceStrings(this.completedPlannerReliedMemoryComponentSummaries, summaries);
    }

    public List<String> getCompletedPlannerActionClusterBindings() {
        return List.copyOf(this.completedPlannerActionClusterBindings);
    }

    public void setCompletedPlannerActionClusterBindings(List<String> bindings) {
        replaceStrings(this.completedPlannerActionClusterBindings, bindings);
    }

    private void replaceStrings(List<String> target, List<String> values) {
        target.clear();
        if (values == null) {
            return;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                target.add(value);
            }
        }
    }

    public void pushDecisionHistory(String entry) {
        if (entry == null || entry.isBlank()) {
            return;
        }
        this.decisionHistory.add(entry);
        while (this.decisionHistory.size() > MAX_DECISION_HISTORY) {
            this.decisionHistory.removeFirst();
        }
    }

    public List<String> getDecisionHistory() {
        return List.copyOf(this.decisionHistory);
    }

    public void setDecisionHistory(List<String> entries) {
        this.decisionHistory.clear();
        if (entries == null) {
            return;
        }
        for (String entry : entries) {
            if (entry != null && !entry.isBlank()) {
                this.decisionHistory.add(entry);
            }
        }
        while (this.decisionHistory.size() > MAX_DECISION_HISTORY) {
            this.decisionHistory.removeFirst();
        }
    }
}

