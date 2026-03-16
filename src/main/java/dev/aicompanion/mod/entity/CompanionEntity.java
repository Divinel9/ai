package dev.aicompanion.mod.entity;

import dev.aicompanion.mod.ai.CompanionBrain;
import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.behavior.AggressionLevel;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.behavior.RuntimeTaskResult;
import dev.aicompanion.mod.behavior.Talkativeness;
import dev.aicompanion.mod.dialogue.FirstContactLineGenerator;
import dev.aicompanion.mod.item.DataChipItem;
import dev.aicompanion.mod.learning.DemonstrationStore;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.memory.PlayerHabitAnalyzer;
import dev.aicompanion.mod.memory.LearningEpisodeTracker;
import dev.aicompanion.mod.memory.PostTaskSatisfactionTracker;
import dev.aicompanion.mod.memory.PlayerPreferenceModel;
import dev.aicompanion.mod.relationship.RelationshipState;
import dev.aicompanion.mod.task.CompanionTaskQueue;
import java.util.UUID;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class CompanionEntity extends PathAwareEntity {
    private static final String OWNER_UUID_KEY = "OwnerUuid";
    private static final String ACTIVATION_TICKS_KEY = "ActivationTicks";
    private static final String FIRST_LINE_SENT_KEY = "FirstLineSent";
    private static final String ACTIVATION_PLAYER_UUID_KEY = "ActivationPlayerUuid";
    private static final String DIRECTIVE_KEY = "Directive";
    private static final String TALKATIVENESS_KEY = "Talkativeness";
    private static final String AGGRESSION_KEY = "Aggression";
    private static final String AUTONOMY_KEY = "Autonomy";
    private static final String ASK_BEFORE_BUILDING_KEY = "AskBeforeBuilding";
    private static final String LEARNING_MODE_KEY = "LearningMode";
    private static final String STANDBY_MODE_KEY = "StandbyMode";
    private static final String VOICE_REPLIES_ENABLED_KEY = "VoiceRepliesEnabled";
    private static final String SUBTITLE_REPLIES_ENABLED_KEY = "SubtitleRepliesEnabled";
    private static final String REQUESTED_FOLLOW_DISTANCE_OVERRIDE_KEY = "RequestedFollowDistanceOverride";
    private static final String REQUESTED_GUARD_ANCHOR_X_KEY = "RequestedGuardAnchorX";
    private static final String REQUESTED_GUARD_ANCHOR_Y_KEY = "RequestedGuardAnchorY";
    private static final String REQUESTED_GUARD_ANCHOR_Z_KEY = "RequestedGuardAnchorZ";
    private static final String REQUESTED_GUARD_RADIUS_KEY = "RequestedGuardRadius";
    private static final String REQUESTED_GUARD_LOCATION_KEY = "RequestedGuardLocation";
    private static final String REQUESTED_BUILD_KEY = "RequestedBuild";
    private static final String REQUESTED_RESOURCE_KEY = "RequestedResource";
    private static final String REQUESTED_RESOURCE_AMOUNT_KEY = "RequestedResourceAmount";
    private static final String REQUESTED_TERRAIN_TASK_KEY = "RequestedTerrainTask";
    private static final String REQUESTED_TERRAIN_ANCHOR_X_KEY = "RequestedTerrainAnchorX";
    private static final String REQUESTED_TERRAIN_ANCHOR_Y_KEY = "RequestedTerrainAnchorY";
    private static final String REQUESTED_TERRAIN_ANCHOR_Z_KEY = "RequestedTerrainAnchorZ";
    private static final String REQUESTED_INVENTORY_ACTION_KEY = "RequestedInventoryAction";
    private static final String REQUESTED_INVENTORY_TARGET_KEY = "RequestedInventoryTarget";
    private static final String REQUESTED_INVENTORY_AMOUNT_KEY = "RequestedInventoryAmount";
    private static final String REQUESTED_INVENTORY_CONTAINER_TYPE_KEY = "RequestedInventoryContainerType";
    private static final String REQUESTED_CRAFT_ACTION_KEY = "RequestedCraftAction";
    private static final String REQUESTED_CRAFT_TARGET_KEY = "RequestedCraftTarget";
    private static final String REQUESTED_FARMING_ACTION_KEY = "RequestedFarmingAction";
    private static final String REQUESTED_FARMING_TARGET_KEY = "RequestedFarmingTarget";
    private static final String REQUESTED_FARMING_REPLANT_KEY = "RequestedFarmingReplant";
    private static final String REQUESTED_RECOVERY_MODE_KEY = "RequestedRecoveryMode";
    private static final String REQUESTED_COMBAT_TARGET_KEY = "RequestedCombatTarget";
    private static final String REQUESTED_COMBAT_NEARBY_ONLY_KEY = "RequestedCombatNearbyOnly";
    private static final String REQUESTED_ANIMAL_ACTION_KEY = "RequestedAnimalAction";
    private static final String REQUESTED_ANIMAL_TARGET_KEY = "RequestedAnimalTarget";
    private static final String REQUESTED_TRADE_ACTION_KEY = "RequestedTradeAction";
    private static final String REQUESTED_TRADE_TARGET_KEY = "RequestedTradeTarget";
    private static final String REQUESTED_UTILITY_ACTION_KEY = "RequestedUtilityAction";
    private static final String REQUESTED_UTILITY_TARGET_KEY = "RequestedUtilityTarget";
    private static final String REQUESTED_EXPLORATION_TARGET_KEY = "RequestedExplorationTarget";
    private static final String LAST_AUTONOMOUS_DECISION_KEY = "LastAutonomousDecision";
    private static final String LAST_AUTONOMOUS_DECISION_SCORE_KEY = "LastAutonomousDecisionScore";
    private static final String LAST_AUTONOMOUS_DECISION_REASON_KEY = "LastAutonomousDecisionReason";
    private static final String LAST_AUTONOMOUS_DECISION_COMPARISON_KEY = "LastAutonomousDecisionComparison";
    private static final String LAST_AUTONOMOUS_CANDIDATE_SUMMARY_KEY = "LastAutonomousCandidateSummary";
    private static final String LAST_DANGER_SCORE_KEY = "LastDangerScore";
    private static final String LAST_INVENTORY_SUMMARY_KEY = "LastInventorySummary";
    private static final String ACTIVE_RUNTIME_INVENTORY_BASELINE_SUMMARY_KEY = "ActiveRuntimeInventoryBaselineSummary";
    private static final String ACTIVE_RUNTIME_DESTINATION_BASELINE_SUMMARY_KEY = "ActiveRuntimeDestinationBaselineSummary";
    private static final String LAST_RUNTIME_INVENTORY_DELTA_SUMMARY_KEY = "LastRuntimeInventoryDeltaSummary";
    private static final String LAST_RUNTIME_DESTINATION_DELTA_SUMMARY_KEY = "LastRuntimeDestinationDeltaSummary";
    private static final String LAST_WORK_CYCLE_SUMMARY_KEY = "LastWorkCycleSummary";
    private static final String LAST_VERIFIED_RUNTIME_TASK_ID_KEY = "LastVerifiedRuntimeTaskId";
    private static final String LAST_VERIFIED_RUNTIME_ACTION_ID_KEY = "LastVerifiedRuntimeActionId";
    private static final String LAST_VERIFIED_RUNTIME_SUCCESS_KEY = "LastVerifiedRuntimeSuccess";
    private static final String LAST_VERIFIED_RUNTIME_DETAIL_KEY = "LastVerifiedRuntimeDetail";
    private static final String LAST_VERIFIED_RUNTIME_OUTCOME_KIND_KEY = "LastVerifiedRuntimeOutcomeKind";
    private static final String LAST_VERIFIED_RUNTIME_RECORDED_AT_TICK_KEY = "LastVerifiedRuntimeRecordedAtTick";
    private static final String LAST_DIALOGUE_REPLY_KEY = "LastDialogueReply";
    private static final String LAST_DIALOGUE_CONTEXT_SUMMARY_KEY = "LastDialogueContextSummary";
    private static final String LAST_PLAYER_COMMAND_TICK_KEY = "LastPlayerCommandTick";
    private static final String DECISION_HISTORY_KEY = "DecisionHistory";
    private static final String COMPLETED_PLANNER_RETRIEVED_MEMORIES_KEY = "CompletedPlannerRetrievedMemories";
    private static final String PLANNER_RELIED_MEMORY_COMPONENT_KEYS = "PlannerReliedMemoryComponentKeys";
    private static final String PLANNER_RELIED_MEMORY_COMPONENT_SUMMARIES = "PlannerReliedMemoryComponentSummaries";
    private static final String PLANNER_RETRIEVED_BUNDLE_KEY = "PlannerRetrievedBundleKey";
    private static final String PLANNER_RETRIEVED_BUNDLE_SUMMARY_KEY = "PlannerRetrievedBundleSummary";
    private static final String COMPLETED_PLANNER_RETRIEVED_BUNDLE_KEY = "CompletedPlannerRetrievedBundleKey";
    private static final String COMPLETED_PLANNER_RETRIEVED_BUNDLE_SUMMARY_KEY = "CompletedPlannerRetrievedBundleSummary";
    private static final String COMPLETED_PLANNER_RELIED_MEMORY_COMPONENT_KEYS = "CompletedPlannerReliedMemoryComponentKeys";
    private static final String COMPLETED_PLANNER_RELIED_MEMORY_COMPONENT_SUMMARIES = "CompletedPlannerReliedMemoryComponentSummaries";
    private static final String MEMORY_SYSTEM_KEY = "MemorySystem";
    private static final String HABIT_ANALYZER_KEY = "HabitAnalyzer";
    private static final String PLAYER_PREFERENCE_MODEL_KEY = "PlayerPreferenceModel";
    private static final String LEARNING_EPISODE_TRACKER_KEY = "LearningEpisodeTracker";
    private static final String POST_TASK_SATISFACTION_TRACKER_KEY = "PostTaskSatisfactionTracker";
    private static final String TEACH_MODE_KEY = "TeachMode";
    private static final String RELATIONSHIP_STATE_KEY = "RelationshipState";
    private static final String TASK_QUEUE_KEY = "TaskQueue";
    private static final String DEMONSTRATION_STORE_KEY = "DemonstrationStore";
    private static final int LOOK_AT_PLAYER_END_TICK = 40;
    private static final int SCAN_END_TICK = 80;
    private static final int FIRST_CONTACT_END_TICK = 120;

    private UUID ownerUuid;
    private UUID activationPlayerUuid;
    private int activationTicks = -1;
    private boolean firstLineSent;
    private final CompanionBrain brain = new CompanionBrain();
    private CompanionPerceptionSnapshot perceptionSnapshot = CompanionPerceptionSnapshot.empty();
    private final CompanionBehaviorSettings behaviorSettings = new CompanionBehaviorSettings();
    private final MemorySystem memorySystem = new MemorySystem();
    private final PlayerHabitAnalyzer habitAnalyzer = new PlayerHabitAnalyzer();
    private final PlayerPreferenceModel playerPreferenceModel = new PlayerPreferenceModel();
    private final LearningEpisodeTracker learningEpisodeTracker = new LearningEpisodeTracker();
    private final PostTaskSatisfactionTracker postTaskSatisfactionTracker = new PostTaskSatisfactionTracker();
    private final RelationshipState relationshipState = new RelationshipState();
    private final CompanionTaskQueue taskQueue = new CompanionTaskQueue();
    private final DemonstrationStore demonstrationStore = new DemonstrationStore();

    public CompanionEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.experiencePoints = 0;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return PathAwareEntity.createMobAttributes()
            .add(EntityAttributes.MAX_HEALTH, 20.0D)
            .add(EntityAttributes.MOVEMENT_SPEED, 0.28D)
            .add(EntityAttributes.FOLLOW_RANGE, 32.0D)
            .add(EntityAttributes.ATTACK_DAMAGE, 2.0D);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new MeleeAttackGoal(this, 1.15D, true));
        this.goalSelector.add(2, new CompanionFollowOwnerGoal(this, 1.05D));
        this.goalSelector.add(6, new CompanionThinkingPauseGoal(this));
        this.goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(8, new LookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();

        if (this.getWorld().isClient()) {
            return;
        }

        this.brain.tickServer(this);
        if (this.activationTicks < 0) {
            return;
        }

        PlayerEntity player = this.getActivationPlayer();
        if (player == null) {
            this.activationTicks = -1;
            return;
        }

        this.activationTicks++;
        if (this.activationTicks <= LOOK_AT_PLAYER_END_TICK) {
            this.getLookControl().lookAt(player, 30.0F, 30.0F);
            return;
        }

        if (this.activationTicks <= SCAN_END_TICK) {
            double angle = (this.activationTicks - LOOK_AT_PLAYER_END_TICK) * 0.25D;
            double offsetX = Math.cos(angle) * 4.0D;
            double offsetZ = Math.sin(angle) * 4.0D;
            this.getLookControl().lookAt(this.getX() + offsetX, this.getEyeY(), this.getZ() + offsetZ);
            return;
        }

        if (this.activationTicks <= FIRST_CONTACT_END_TICK) {
            this.getLookControl().lookAt(player, 30.0F, 30.0F);
            if (!this.firstLineSent) {
                this.firstLineSent = true;
                this.sayFirstLine((ServerPlayerEntity) player);
            }
            return;
        }

        this.activationTicks = -1;
    }

    public void setOwner(PlayerEntity owner) {
        this.ownerUuid = owner.getUuid();
    }

    public UUID getOwnerUuid() {
        return this.ownerUuid;
    }

    public void beginFirstContact(ServerPlayerEntity player) {
        this.setOwner(player);
        this.activationPlayerUuid = player.getUuid();
        this.activationTicks = 0;
        this.firstLineSent = false;
    }

    public void restoreFromDataChip(ServerPlayerEntity player, NbtCompound data) {
        this.readCustomDataFromNbt(data);
        this.setOwner(player);
        this.activationPlayerUuid = null;
        this.activationTicks = -1;
        this.firstLineSent = true;
    }

    public void writeDataChipData(NbtCompound nbt) {
        this.writeCustomDataToNbt(nbt);
        if (this.hasCustomName()) {
            nbt.putString("CustomNameString", this.getCustomName().getString());
        }
    }

    public ServerPlayerEntity getOwnerPlayer() {
        if (!(this.getWorld() instanceof ServerWorld serverWorld) || this.ownerUuid == null) {
            return null;
        }
        return serverWorld.getServer().getPlayerManager().getPlayer(this.ownerUuid);
    }

    private PlayerEntity getActivationPlayer() {
        if (!(this.getWorld() instanceof ServerWorld serverWorld) || this.activationPlayerUuid == null) {
            return null;
        }
        return serverWorld.getServer().getPlayerManager().getPlayer(this.activationPlayerUuid);
    }

    private void sayFirstLine(ServerPlayerEntity player) {
        String generated = FirstContactLineGenerator.generate((ServerWorld) this.getWorld(), this.getBlockPos(), player, this.getRandom());
        player.sendMessage(Text.literal("<" + this.getDisplayName().getString() + "> " + generated), false);
    }

    @Override
    public boolean damage(net.minecraft.server.world.ServerWorld world, net.minecraft.entity.damage.DamageSource source, float amount) {
        return super.damage(world, source, amount);
    }

    @Override
    protected void initDataTracker(net.minecraft.entity.data.DataTracker.Builder builder) {
        super.initDataTracker(builder);
    }

    @Override
    public void onDeath(net.minecraft.entity.damage.DamageSource damageSource) {
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            this.dropStack(serverWorld, DataChipItem.createFromCompanion(this));
        }
        super.onDeath(damageSource);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        if (this.ownerUuid != null) {
            nbt.putUuid(OWNER_UUID_KEY, this.ownerUuid);
        }
        if (this.activationPlayerUuid != null) {
            nbt.putUuid(ACTIVATION_PLAYER_UUID_KEY, this.activationPlayerUuid);
        }
        nbt.putInt(ACTIVATION_TICKS_KEY, this.activationTicks);
        nbt.putBoolean(FIRST_LINE_SENT_KEY, this.firstLineSent);
        nbt.putString(DIRECTIVE_KEY, this.behaviorSettings.getCurrentDirective().name());
        nbt.putString(TALKATIVENESS_KEY, this.behaviorSettings.getTalkativeness().name());
        nbt.putString(AGGRESSION_KEY, this.behaviorSettings.getAggression().name());
        nbt.putString(AUTONOMY_KEY, this.behaviorSettings.getAutonomy().name());
        nbt.putBoolean(ASK_BEFORE_BUILDING_KEY, this.behaviorSettings.isAskBeforeBuilding());
        nbt.putBoolean(LEARNING_MODE_KEY, this.behaviorSettings.isLearningMode());
        nbt.putBoolean(TEACH_MODE_KEY, this.behaviorSettings.isTeachMode());
        nbt.putBoolean(STANDBY_MODE_KEY, this.behaviorSettings.isStandbyMode());
        nbt.putBoolean(VOICE_REPLIES_ENABLED_KEY, this.behaviorSettings.isVoiceRepliesEnabled());
        nbt.putBoolean(SUBTITLE_REPLIES_ENABLED_KEY, this.behaviorSettings.isSubtitleRepliesEnabled());
        nbt.putDouble(REQUESTED_FOLLOW_DISTANCE_OVERRIDE_KEY, this.behaviorSettings.getRequestedFollowDistanceOverride());
        if (this.behaviorSettings.hasRequestedGuardAnchor()) {
            BlockPos anchor = this.behaviorSettings.getRequestedGuardAnchor();
            nbt.putInt(REQUESTED_GUARD_ANCHOR_X_KEY, anchor.getX());
            nbt.putInt(REQUESTED_GUARD_ANCHOR_Y_KEY, anchor.getY());
            nbt.putInt(REQUESTED_GUARD_ANCHOR_Z_KEY, anchor.getZ());
        }
        nbt.putDouble(REQUESTED_GUARD_RADIUS_KEY, this.behaviorSettings.getRequestedGuardRadius());
        nbt.putString(REQUESTED_GUARD_LOCATION_KEY, this.behaviorSettings.getRequestedGuardLocation());
        nbt.putString(REQUESTED_BUILD_KEY, this.behaviorSettings.getRequestedBuild());
        nbt.putString(REQUESTED_RESOURCE_KEY, this.behaviorSettings.getRequestedResource());
        nbt.putInt(REQUESTED_RESOURCE_AMOUNT_KEY, this.behaviorSettings.getRequestedResourceAmount());
        nbt.putString(REQUESTED_TERRAIN_TASK_KEY, this.behaviorSettings.getRequestedTerrainTask());
        if (this.behaviorSettings.getRequestedTerrainAnchor() != null) {
            BlockPos terrainAnchor = this.behaviorSettings.getRequestedTerrainAnchor();
            nbt.putInt(REQUESTED_TERRAIN_ANCHOR_X_KEY, terrainAnchor.getX());
            nbt.putInt(REQUESTED_TERRAIN_ANCHOR_Y_KEY, terrainAnchor.getY());
            nbt.putInt(REQUESTED_TERRAIN_ANCHOR_Z_KEY, terrainAnchor.getZ());
        }
        nbt.putString(REQUESTED_INVENTORY_ACTION_KEY, this.behaviorSettings.getRequestedInventoryAction());
        nbt.putString(REQUESTED_INVENTORY_TARGET_KEY, this.behaviorSettings.getRequestedInventoryTarget());
        nbt.putInt(REQUESTED_INVENTORY_AMOUNT_KEY, this.behaviorSettings.getRequestedInventoryAmount());
        nbt.putString(REQUESTED_INVENTORY_CONTAINER_TYPE_KEY, this.behaviorSettings.getRequestedInventoryContainerType());
        nbt.putString(REQUESTED_CRAFT_ACTION_KEY, this.behaviorSettings.getRequestedCraftAction());
        nbt.putString(REQUESTED_CRAFT_TARGET_KEY, this.behaviorSettings.getRequestedCraftTarget());
        nbt.putString(REQUESTED_FARMING_ACTION_KEY, this.behaviorSettings.getRequestedFarmingAction());
        nbt.putString(REQUESTED_FARMING_TARGET_KEY, this.behaviorSettings.getRequestedFarmingTarget());
        nbt.putBoolean(REQUESTED_FARMING_REPLANT_KEY, this.behaviorSettings.isRequestedFarmingReplant());
        nbt.putString(REQUESTED_RECOVERY_MODE_KEY, this.behaviorSettings.getRequestedRecoveryMode());
        nbt.putString(REQUESTED_COMBAT_TARGET_KEY, this.behaviorSettings.getRequestedCombatTarget());
        nbt.putBoolean(REQUESTED_COMBAT_NEARBY_ONLY_KEY, this.behaviorSettings.isRequestedCombatNearbyOnly());
        nbt.putString(REQUESTED_ANIMAL_ACTION_KEY, this.behaviorSettings.getRequestedAnimalAction());
        nbt.putString(REQUESTED_ANIMAL_TARGET_KEY, this.behaviorSettings.getRequestedAnimalTarget());
        nbt.putString(REQUESTED_TRADE_ACTION_KEY, this.behaviorSettings.getRequestedTradeAction());
        nbt.putString(REQUESTED_TRADE_TARGET_KEY, this.behaviorSettings.getRequestedTradeTarget());
        nbt.putString(REQUESTED_UTILITY_ACTION_KEY, this.behaviorSettings.getRequestedUtilityAction());
        nbt.putString(REQUESTED_UTILITY_TARGET_KEY, this.behaviorSettings.getRequestedUtilityTarget());
        nbt.putString(REQUESTED_EXPLORATION_TARGET_KEY, this.behaviorSettings.getRequestedExplorationTarget());
        nbt.putString(LAST_AUTONOMOUS_DECISION_KEY, this.behaviorSettings.getLastAutonomousDecision());
        nbt.putDouble(LAST_AUTONOMOUS_DECISION_SCORE_KEY, this.behaviorSettings.getLastAutonomousDecisionScore());
        nbt.putString(LAST_AUTONOMOUS_DECISION_REASON_KEY, this.behaviorSettings.getLastAutonomousDecisionReason());
        nbt.putString(LAST_AUTONOMOUS_DECISION_COMPARISON_KEY, this.behaviorSettings.getLastAutonomousDecisionComparison());
        nbt.putString(LAST_AUTONOMOUS_CANDIDATE_SUMMARY_KEY, this.behaviorSettings.getLastAutonomousCandidateSummary());
        nbt.putDouble(LAST_DANGER_SCORE_KEY, this.behaviorSettings.getLastDangerScore());
        nbt.putString(LAST_INVENTORY_SUMMARY_KEY, this.behaviorSettings.getLastInventorySummary());
        nbt.putString(ACTIVE_RUNTIME_INVENTORY_BASELINE_SUMMARY_KEY, this.behaviorSettings.getActiveRuntimeInventoryBaselineSummary());
        nbt.putString(ACTIVE_RUNTIME_DESTINATION_BASELINE_SUMMARY_KEY, this.behaviorSettings.getActiveRuntimeDestinationBaselineSummary());
        nbt.putString(LAST_RUNTIME_INVENTORY_DELTA_SUMMARY_KEY, this.behaviorSettings.getLastRuntimeInventoryDeltaSummary());
        nbt.putString(LAST_RUNTIME_DESTINATION_DELTA_SUMMARY_KEY, this.behaviorSettings.getLastRuntimeDestinationDeltaSummary());
        nbt.putString(LAST_WORK_CYCLE_SUMMARY_KEY, this.behaviorSettings.getLastWorkCycleSummary());
        this.behaviorSettings.getLatestVerifiedRuntimeResult().ifPresent(result -> {
            nbt.putString(LAST_VERIFIED_RUNTIME_TASK_ID_KEY, result.taskId());
            nbt.putString(LAST_VERIFIED_RUNTIME_ACTION_ID_KEY, result.actionId());
            nbt.putBoolean(LAST_VERIFIED_RUNTIME_SUCCESS_KEY, result.success());
            nbt.putString(LAST_VERIFIED_RUNTIME_DETAIL_KEY, result.detail());
            nbt.putString(LAST_VERIFIED_RUNTIME_OUTCOME_KIND_KEY, result.outcomeKind());
            nbt.putLong(LAST_VERIFIED_RUNTIME_RECORDED_AT_TICK_KEY, result.recordedAtTick());
        });
        nbt.putString(LAST_DIALOGUE_REPLY_KEY, this.behaviorSettings.getLastDialogueReply());
        nbt.putString(LAST_DIALOGUE_CONTEXT_SUMMARY_KEY, this.behaviorSettings.getLastDialogueContextSummary());
        nbt.putLong(LAST_PLAYER_COMMAND_TICK_KEY, this.behaviorSettings.getLastPlayerCommandTick());
        net.minecraft.nbt.NbtList decisionHistory = new net.minecraft.nbt.NbtList();
        for (String entry : this.behaviorSettings.getDecisionHistory()) {
            decisionHistory.add(net.minecraft.nbt.NbtString.of(entry));
        }
        nbt.put(DECISION_HISTORY_KEY, decisionHistory);
        net.minecraft.nbt.NbtList reliedComponentKeys = new net.minecraft.nbt.NbtList();
        for (String entry : this.behaviorSettings.getPlannerReliedMemoryComponentKeys()) {
            reliedComponentKeys.add(net.minecraft.nbt.NbtString.of(entry));
        }
        nbt.put(PLANNER_RELIED_MEMORY_COMPONENT_KEYS, reliedComponentKeys);
        net.minecraft.nbt.NbtList reliedComponentSummaries = new net.minecraft.nbt.NbtList();
        for (String entry : this.behaviorSettings.getPlannerReliedMemoryComponentSummaries()) {
            reliedComponentSummaries.add(net.minecraft.nbt.NbtString.of(entry));
        }
        nbt.put(PLANNER_RELIED_MEMORY_COMPONENT_SUMMARIES, reliedComponentSummaries);
        nbt.putString(PLANNER_RETRIEVED_BUNDLE_KEY, this.behaviorSettings.getPlannerRetrievedBundleKey());
        nbt.putString(PLANNER_RETRIEVED_BUNDLE_SUMMARY_KEY, this.behaviorSettings.getPlannerRetrievedBundleSummary());
        net.minecraft.nbt.NbtList completedRetrievedMemories = new net.minecraft.nbt.NbtList();
        for (String entry : this.behaviorSettings.getCompletedPlannerRetrievedMemories()) {
            completedRetrievedMemories.add(net.minecraft.nbt.NbtString.of(entry));
        }
        nbt.put(COMPLETED_PLANNER_RETRIEVED_MEMORIES_KEY, completedRetrievedMemories);
        net.minecraft.nbt.NbtList completedReliedComponentKeys = new net.minecraft.nbt.NbtList();
        for (String entry : this.behaviorSettings.getCompletedPlannerReliedMemoryComponentKeys()) {
            completedReliedComponentKeys.add(net.minecraft.nbt.NbtString.of(entry));
        }
        nbt.put(COMPLETED_PLANNER_RELIED_MEMORY_COMPONENT_KEYS, completedReliedComponentKeys);
        net.minecraft.nbt.NbtList completedReliedComponentSummaries = new net.minecraft.nbt.NbtList();
        for (String entry : this.behaviorSettings.getCompletedPlannerReliedMemoryComponentSummaries()) {
            completedReliedComponentSummaries.add(net.minecraft.nbt.NbtString.of(entry));
        }
        nbt.put(COMPLETED_PLANNER_RELIED_MEMORY_COMPONENT_SUMMARIES, completedReliedComponentSummaries);
        nbt.putString(COMPLETED_PLANNER_RETRIEVED_BUNDLE_KEY, this.behaviorSettings.getCompletedPlannerRetrievedBundleKey());
        nbt.putString(COMPLETED_PLANNER_RETRIEVED_BUNDLE_SUMMARY_KEY, this.behaviorSettings.getCompletedPlannerRetrievedBundleSummary());
        NbtCompound memoryNbt = new NbtCompound();
        this.memorySystem.writeNbt(memoryNbt);
        nbt.put(MEMORY_SYSTEM_KEY, memoryNbt);
        NbtCompound habitNbt = new NbtCompound();
        this.habitAnalyzer.writeNbt(habitNbt);
        nbt.put(HABIT_ANALYZER_KEY, habitNbt);
        NbtCompound preferenceNbt = new NbtCompound();
        this.playerPreferenceModel.writeNbt(preferenceNbt);
        nbt.put(PLAYER_PREFERENCE_MODEL_KEY, preferenceNbt);
        NbtCompound learningEpisodeNbt = new NbtCompound();
        this.learningEpisodeTracker.writeNbt(learningEpisodeNbt);
        nbt.put(LEARNING_EPISODE_TRACKER_KEY, learningEpisodeNbt);
        NbtCompound postTaskSatisfactionNbt = new NbtCompound();
        this.postTaskSatisfactionTracker.writeNbt(postTaskSatisfactionNbt);
        nbt.put(POST_TASK_SATISFACTION_TRACKER_KEY, postTaskSatisfactionNbt);
        NbtCompound relationshipNbt = new NbtCompound();
        this.relationshipState.writeNbt(relationshipNbt);
        nbt.put(RELATIONSHIP_STATE_KEY, relationshipNbt);
        NbtCompound taskQueueNbt = new NbtCompound();
        this.taskQueue.writeNbt(taskQueueNbt);
        nbt.put(TASK_QUEUE_KEY, taskQueueNbt);
        NbtCompound demonstrationNbt = new NbtCompound();
        this.demonstrationStore.writeNbt(demonstrationNbt);
        nbt.put(DEMONSTRATION_STORE_KEY, demonstrationNbt);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.containsUuid(OWNER_UUID_KEY)) {
            this.ownerUuid = nbt.getUuid(OWNER_UUID_KEY);
        }
        if (nbt.containsUuid(ACTIVATION_PLAYER_UUID_KEY)) {
            this.activationPlayerUuid = nbt.getUuid(ACTIVATION_PLAYER_UUID_KEY);
        }
        this.activationTicks = nbt.getInt(ACTIVATION_TICKS_KEY);
        this.firstLineSent = nbt.getBoolean(FIRST_LINE_SENT_KEY);
        if (nbt.contains(DIRECTIVE_KEY)) {
            this.behaviorSettings.setCurrentDirective(CompanionDirective.valueOf(nbt.getString(DIRECTIVE_KEY)));
        }
        if (nbt.contains(TALKATIVENESS_KEY)) {
            this.behaviorSettings.setTalkativeness(Talkativeness.valueOf(nbt.getString(TALKATIVENESS_KEY)));
        }
        if (nbt.contains(AGGRESSION_KEY)) {
            this.behaviorSettings.setAggression(AggressionLevel.valueOf(nbt.getString(AGGRESSION_KEY)));
        }
        if (nbt.contains(AUTONOMY_KEY)) {
            this.behaviorSettings.setAutonomy(AutonomyLevel.valueOf(nbt.getString(AUTONOMY_KEY)));
        }
        this.behaviorSettings.setAskBeforeBuilding(nbt.getBoolean(ASK_BEFORE_BUILDING_KEY));
        this.behaviorSettings.setLearningMode(nbt.getBoolean(LEARNING_MODE_KEY));
        this.behaviorSettings.setTeachMode(nbt.getBoolean(TEACH_MODE_KEY));
        this.behaviorSettings.setStandbyMode(nbt.getBoolean(STANDBY_MODE_KEY));
        if (nbt.contains(VOICE_REPLIES_ENABLED_KEY)) {
            this.behaviorSettings.setVoiceRepliesEnabled(nbt.getBoolean(VOICE_REPLIES_ENABLED_KEY));
        }
        if (nbt.contains(SUBTITLE_REPLIES_ENABLED_KEY)) {
            this.behaviorSettings.setSubtitleRepliesEnabled(nbt.getBoolean(SUBTITLE_REPLIES_ENABLED_KEY));
        }
        this.behaviorSettings.setRequestedFollowDistanceOverride(
            nbt.contains(REQUESTED_FOLLOW_DISTANCE_OVERRIDE_KEY) ? nbt.getDouble(REQUESTED_FOLLOW_DISTANCE_OVERRIDE_KEY) : -1.0D
        );
        if (nbt.contains(REQUESTED_GUARD_ANCHOR_X_KEY) && nbt.contains(REQUESTED_GUARD_ANCHOR_Y_KEY) && nbt.contains(REQUESTED_GUARD_ANCHOR_Z_KEY)) {
            this.behaviorSettings.setRequestedGuardAnchor(new BlockPos(
                nbt.getInt(REQUESTED_GUARD_ANCHOR_X_KEY),
                nbt.getInt(REQUESTED_GUARD_ANCHOR_Y_KEY),
                nbt.getInt(REQUESTED_GUARD_ANCHOR_Z_KEY)
            ));
        } else {
            this.behaviorSettings.setRequestedGuardAnchor(null);
        }
        this.behaviorSettings.setRequestedGuardRadius(
            nbt.contains(REQUESTED_GUARD_RADIUS_KEY) ? nbt.getDouble(REQUESTED_GUARD_RADIUS_KEY) : 6.0D
        );
        this.behaviorSettings.setRequestedGuardLocation(nbt.getString(REQUESTED_GUARD_LOCATION_KEY));
        this.behaviorSettings.setRequestedBuild(nbt.getString(REQUESTED_BUILD_KEY));
        this.behaviorSettings.setRequestedResource(nbt.getString(REQUESTED_RESOURCE_KEY));
        this.behaviorSettings.setRequestedResourceAmount(nbt.getInt(REQUESTED_RESOURCE_AMOUNT_KEY));
        this.behaviorSettings.setRequestedTerrainTask(nbt.getString(REQUESTED_TERRAIN_TASK_KEY));
        if (nbt.contains(REQUESTED_TERRAIN_ANCHOR_X_KEY) && nbt.contains(REQUESTED_TERRAIN_ANCHOR_Y_KEY) && nbt.contains(REQUESTED_TERRAIN_ANCHOR_Z_KEY)) {
            this.behaviorSettings.setRequestedTerrainAnchor(new BlockPos(
                nbt.getInt(REQUESTED_TERRAIN_ANCHOR_X_KEY),
                nbt.getInt(REQUESTED_TERRAIN_ANCHOR_Y_KEY),
                nbt.getInt(REQUESTED_TERRAIN_ANCHOR_Z_KEY)
            ));
        } else {
            this.behaviorSettings.setRequestedTerrainAnchor(null);
        }
        this.behaviorSettings.setRequestedInventoryAction(nbt.getString(REQUESTED_INVENTORY_ACTION_KEY));
        this.behaviorSettings.setRequestedInventoryTarget(nbt.getString(REQUESTED_INVENTORY_TARGET_KEY));
        this.behaviorSettings.setRequestedInventoryAmount(nbt.getInt(REQUESTED_INVENTORY_AMOUNT_KEY));
        this.behaviorSettings.setRequestedInventoryContainerType(nbt.getString(REQUESTED_INVENTORY_CONTAINER_TYPE_KEY));
        this.behaviorSettings.setRequestedCraftAction(nbt.getString(REQUESTED_CRAFT_ACTION_KEY));
        this.behaviorSettings.setRequestedCraftTarget(nbt.getString(REQUESTED_CRAFT_TARGET_KEY));
        this.behaviorSettings.setRequestedFarmingAction(nbt.getString(REQUESTED_FARMING_ACTION_KEY));
        this.behaviorSettings.setRequestedFarmingTarget(nbt.getString(REQUESTED_FARMING_TARGET_KEY));
        this.behaviorSettings.setRequestedFarmingReplant(nbt.getBoolean(REQUESTED_FARMING_REPLANT_KEY));
        this.behaviorSettings.setRequestedRecoveryMode(nbt.getString(REQUESTED_RECOVERY_MODE_KEY));
        this.behaviorSettings.setRequestedCombatTarget(nbt.getString(REQUESTED_COMBAT_TARGET_KEY));
        this.behaviorSettings.setRequestedCombatNearbyOnly(nbt.getBoolean(REQUESTED_COMBAT_NEARBY_ONLY_KEY));
        this.behaviorSettings.setRequestedAnimalAction(nbt.getString(REQUESTED_ANIMAL_ACTION_KEY));
        this.behaviorSettings.setRequestedAnimalTarget(nbt.getString(REQUESTED_ANIMAL_TARGET_KEY));
        this.behaviorSettings.setRequestedTradeAction(nbt.getString(REQUESTED_TRADE_ACTION_KEY));
        this.behaviorSettings.setRequestedTradeTarget(nbt.getString(REQUESTED_TRADE_TARGET_KEY));
        this.behaviorSettings.setRequestedUtilityAction(nbt.getString(REQUESTED_UTILITY_ACTION_KEY));
        this.behaviorSettings.setRequestedUtilityTarget(nbt.getString(REQUESTED_UTILITY_TARGET_KEY));
        this.behaviorSettings.setRequestedExplorationTarget(nbt.getString(REQUESTED_EXPLORATION_TARGET_KEY));
        this.behaviorSettings.setLastAutonomousDecision(nbt.getString(LAST_AUTONOMOUS_DECISION_KEY));
        this.behaviorSettings.setLastAutonomousDecisionScore(nbt.getDouble(LAST_AUTONOMOUS_DECISION_SCORE_KEY));
        this.behaviorSettings.setLastAutonomousDecisionReason(nbt.getString(LAST_AUTONOMOUS_DECISION_REASON_KEY));
        this.behaviorSettings.setLastAutonomousDecisionComparison(nbt.getString(LAST_AUTONOMOUS_DECISION_COMPARISON_KEY));
        this.behaviorSettings.setLastAutonomousCandidateSummary(nbt.getString(LAST_AUTONOMOUS_CANDIDATE_SUMMARY_KEY));
        this.behaviorSettings.setLastDangerScore(nbt.getDouble(LAST_DANGER_SCORE_KEY));
        this.behaviorSettings.setLastInventorySummary(nbt.getString(LAST_INVENTORY_SUMMARY_KEY));
        if (nbt.contains(ACTIVE_RUNTIME_INVENTORY_BASELINE_SUMMARY_KEY)) {
            this.behaviorSettings.setActiveRuntimeInventoryBaselineSummary(nbt.getString(ACTIVE_RUNTIME_INVENTORY_BASELINE_SUMMARY_KEY));
        }
        if (nbt.contains(ACTIVE_RUNTIME_DESTINATION_BASELINE_SUMMARY_KEY)) {
            this.behaviorSettings.setActiveRuntimeDestinationBaselineSummary(nbt.getString(ACTIVE_RUNTIME_DESTINATION_BASELINE_SUMMARY_KEY));
        }
        if (nbt.contains(LAST_RUNTIME_INVENTORY_DELTA_SUMMARY_KEY)) {
            this.behaviorSettings.setLastRuntimeInventoryDeltaSummary(nbt.getString(LAST_RUNTIME_INVENTORY_DELTA_SUMMARY_KEY));
        }
        if (nbt.contains(LAST_RUNTIME_DESTINATION_DELTA_SUMMARY_KEY)) {
            this.behaviorSettings.setLastRuntimeDestinationDeltaSummary(nbt.getString(LAST_RUNTIME_DESTINATION_DELTA_SUMMARY_KEY));
        }
        this.behaviorSettings.setLastWorkCycleSummary(nbt.getString(LAST_WORK_CYCLE_SUMMARY_KEY));
        if (nbt.contains(LAST_VERIFIED_RUNTIME_TASK_ID_KEY) && nbt.contains(LAST_VERIFIED_RUNTIME_ACTION_ID_KEY)) {
            this.behaviorSettings.setLatestVerifiedRuntimeResult(new RuntimeTaskResult(
                nbt.getString(LAST_VERIFIED_RUNTIME_TASK_ID_KEY),
                nbt.getString(LAST_VERIFIED_RUNTIME_ACTION_ID_KEY),
                nbt.getBoolean(LAST_VERIFIED_RUNTIME_SUCCESS_KEY),
                nbt.getString(LAST_VERIFIED_RUNTIME_DETAIL_KEY),
                nbt.getString(LAST_VERIFIED_RUNTIME_OUTCOME_KIND_KEY),
                nbt.contains(LAST_VERIFIED_RUNTIME_RECORDED_AT_TICK_KEY) ? nbt.getLong(LAST_VERIFIED_RUNTIME_RECORDED_AT_TICK_KEY) : -1L
            ));
        }
        this.behaviorSettings.setLastDialogueReply(nbt.getString(LAST_DIALOGUE_REPLY_KEY));
        this.behaviorSettings.setLastDialogueContextSummary(nbt.getString(LAST_DIALOGUE_CONTEXT_SUMMARY_KEY));
        if (nbt.contains(LAST_PLAYER_COMMAND_TICK_KEY)) {
            this.behaviorSettings.setLastPlayerCommandTick(nbt.getLong(LAST_PLAYER_COMMAND_TICK_KEY));
        }
        if (nbt.contains(DECISION_HISTORY_KEY)) {
            java.util.ArrayList<String> entries = new java.util.ArrayList<>();
            net.minecraft.nbt.NbtList historyList = nbt.getList(DECISION_HISTORY_KEY, net.minecraft.nbt.NbtElement.STRING_TYPE);
            for (int i = 0; i < historyList.size(); i++) {
                entries.add(historyList.getString(i));
            }
            this.behaviorSettings.setDecisionHistory(entries);
        }
        if (nbt.contains(PLANNER_RELIED_MEMORY_COMPONENT_KEYS)) {
            java.util.ArrayList<String> entries = new java.util.ArrayList<>();
            net.minecraft.nbt.NbtList componentList = nbt.getList(PLANNER_RELIED_MEMORY_COMPONENT_KEYS, net.minecraft.nbt.NbtElement.STRING_TYPE);
            for (int i = 0; i < componentList.size(); i++) {
                entries.add(componentList.getString(i));
            }
            this.behaviorSettings.setPlannerReliedMemoryComponentKeys(entries);
        }
        if (nbt.contains(PLANNER_RELIED_MEMORY_COMPONENT_SUMMARIES)) {
            java.util.ArrayList<String> entries = new java.util.ArrayList<>();
            net.minecraft.nbt.NbtList componentList = nbt.getList(PLANNER_RELIED_MEMORY_COMPONENT_SUMMARIES, net.minecraft.nbt.NbtElement.STRING_TYPE);
            for (int i = 0; i < componentList.size(); i++) {
                entries.add(componentList.getString(i));
            }
            this.behaviorSettings.setPlannerReliedMemoryComponentSummaries(entries);
        }
        if (nbt.contains(PLANNER_RETRIEVED_BUNDLE_KEY)) {
            this.behaviorSettings.setPlannerRetrievedBundleKey(nbt.getString(PLANNER_RETRIEVED_BUNDLE_KEY));
        }
        if (nbt.contains(PLANNER_RETRIEVED_BUNDLE_SUMMARY_KEY)) {
            this.behaviorSettings.setPlannerRetrievedBundleSummary(nbt.getString(PLANNER_RETRIEVED_BUNDLE_SUMMARY_KEY));
        }
        if (nbt.contains(COMPLETED_PLANNER_RETRIEVED_MEMORIES_KEY)) {
            java.util.ArrayList<String> entries = new java.util.ArrayList<>();
            net.minecraft.nbt.NbtList memoryList = nbt.getList(COMPLETED_PLANNER_RETRIEVED_MEMORIES_KEY, net.minecraft.nbt.NbtElement.STRING_TYPE);
            for (int i = 0; i < memoryList.size(); i++) {
                entries.add(memoryList.getString(i));
            }
            this.behaviorSettings.setCompletedPlannerRetrievedMemories(entries);
        }
        if (nbt.contains(COMPLETED_PLANNER_RELIED_MEMORY_COMPONENT_KEYS)) {
            java.util.ArrayList<String> entries = new java.util.ArrayList<>();
            net.minecraft.nbt.NbtList componentList = nbt.getList(COMPLETED_PLANNER_RELIED_MEMORY_COMPONENT_KEYS, net.minecraft.nbt.NbtElement.STRING_TYPE);
            for (int i = 0; i < componentList.size(); i++) {
                entries.add(componentList.getString(i));
            }
            this.behaviorSettings.setCompletedPlannerReliedMemoryComponentKeys(entries);
        }
        if (nbt.contains(COMPLETED_PLANNER_RELIED_MEMORY_COMPONENT_SUMMARIES)) {
            java.util.ArrayList<String> entries = new java.util.ArrayList<>();
            net.minecraft.nbt.NbtList componentList = nbt.getList(COMPLETED_PLANNER_RELIED_MEMORY_COMPONENT_SUMMARIES, net.minecraft.nbt.NbtElement.STRING_TYPE);
            for (int i = 0; i < componentList.size(); i++) {
                entries.add(componentList.getString(i));
            }
            this.behaviorSettings.setCompletedPlannerReliedMemoryComponentSummaries(entries);
        }
        if (nbt.contains(COMPLETED_PLANNER_RETRIEVED_BUNDLE_KEY)) {
            this.behaviorSettings.setCompletedPlannerRetrievedBundleKey(nbt.getString(COMPLETED_PLANNER_RETRIEVED_BUNDLE_KEY));
        }
        if (nbt.contains(COMPLETED_PLANNER_RETRIEVED_BUNDLE_SUMMARY_KEY)) {
            this.behaviorSettings.setCompletedPlannerRetrievedBundleSummary(nbt.getString(COMPLETED_PLANNER_RETRIEVED_BUNDLE_SUMMARY_KEY));
        }
        if (nbt.contains(MEMORY_SYSTEM_KEY)) {
            this.memorySystem.readNbt(nbt.getCompound(MEMORY_SYSTEM_KEY));
        }
        if (nbt.contains(HABIT_ANALYZER_KEY)) {
            this.habitAnalyzer.readNbt(nbt.getCompound(HABIT_ANALYZER_KEY));
        }
        if (nbt.contains(PLAYER_PREFERENCE_MODEL_KEY)) {
            this.playerPreferenceModel.readNbt(nbt.getCompound(PLAYER_PREFERENCE_MODEL_KEY));
        }
        if (nbt.contains(LEARNING_EPISODE_TRACKER_KEY)) {
            this.learningEpisodeTracker.readNbt(nbt.getCompound(LEARNING_EPISODE_TRACKER_KEY));
        }
        if (nbt.contains(POST_TASK_SATISFACTION_TRACKER_KEY)) {
            this.postTaskSatisfactionTracker.readNbt(nbt.getCompound(POST_TASK_SATISFACTION_TRACKER_KEY));
        }
        if (nbt.contains(RELATIONSHIP_STATE_KEY)) {
            this.relationshipState.readNbt(nbt.getCompound(RELATIONSHIP_STATE_KEY));
        }
        if (nbt.contains(TASK_QUEUE_KEY)) {
            this.taskQueue.readNbt(nbt.getCompound(TASK_QUEUE_KEY));
        }
        if (nbt.contains(DEMONSTRATION_STORE_KEY)) {
            this.demonstrationStore.readNbt(nbt.getCompound(DEMONSTRATION_STORE_KEY));
        }
        if (nbt.contains("CustomNameString")) {
            this.setCustomName(Text.literal(nbt.getString("CustomNameString")));
        }
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    public boolean isPersistent() {
        return true;
    }

    public boolean isInFirstContactSequence() {
        return this.activationTicks >= 0;
    }

    public CompanionPerceptionSnapshot getPerceptionSnapshot() {
        return this.perceptionSnapshot;
    }

    public void setPerceptionSnapshot(CompanionPerceptionSnapshot perceptionSnapshot) {
        this.perceptionSnapshot = perceptionSnapshot;
    }

    public double getDesiredFollowDistance() {
        double requestedOverride = this.behaviorSettings.getRequestedFollowDistanceOverride();
        if (requestedOverride > 0.0D) {
            return requestedOverride;
        }
        if (this.perceptionSnapshot.playerState().isPresent()) {
            var playerState = this.perceptionSnapshot.playerState().get();
            if (playerState.sneaking()) {
                return 2.5D;
            }
            if (playerState.sprinting() || this.perceptionSnapshot.nearbyHostileCount() > 0) {
                return 6.0D;
            }
        }
        return 4.0D;
    }

    public CompanionBehaviorSettings getBehaviorSettings() {
        return this.behaviorSettings;
    }

    public MemorySystem getMemorySystem() {
        return this.memorySystem;
    }

    public PlayerHabitAnalyzer getHabitAnalyzer() {
        return this.habitAnalyzer;
    }

    public PlayerPreferenceModel getPlayerPreferenceModel() {
        return this.playerPreferenceModel;
    }

    public LearningEpisodeTracker getLearningEpisodeTracker() {
        return this.learningEpisodeTracker;
    }

    public PostTaskSatisfactionTracker getPostTaskSatisfactionTracker() {
        return this.postTaskSatisfactionTracker;
    }

    public RelationshipState getRelationshipState() {
        return this.relationshipState;
    }

    public CompanionTaskQueue getTaskQueue() {
        return this.taskQueue;
    }

    public DemonstrationStore getDemonstrationStore() {
        return this.demonstrationStore;
    }
}
