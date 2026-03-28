package dev.aicompanion.mod.entity;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.CompanionBrain;
import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.ai.confidence.ConfidenceNbtSerializer;
import dev.aicompanion.mod.ai.confidence.ConfidenceTracker;
import dev.aicompanion.mod.ai.confidence.MasteryTracker;
import dev.aicompanion.mod.ai.emotion.EmotionController;
import dev.aicompanion.mod.ai.emotion.EmotionNbtSerializer;
import dev.aicompanion.mod.ai.emotion.EmotionResetHandler;
import dev.aicompanion.mod.ai.personality.PersonalityData;
import dev.aicompanion.mod.ai.personality.PersonalityEvolution;
import dev.aicompanion.mod.ai.personality.PersonalityIntroduction;
import dev.aicompanion.mod.ai.personality.PersonalityType;
import dev.aicompanion.mod.behavior.AggressionLevel;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.behavior.RuntimeTaskResult;
import dev.aicompanion.mod.behavior.Talkativeness;
import dev.aicompanion.mod.build.CompanionInventoryHolder;
import dev.aicompanion.mod.build.CompanionMapCreator;
import dev.aicompanion.mod.build.SignMemoPlacer;
import dev.aicompanion.mod.build.SoloMissionController;
import dev.aicompanion.mod.build.learning.BuildObservationLearner;
import dev.aicompanion.mod.dialogue.DialogueThrottle;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.item.DataChipItem;
import dev.aicompanion.mod.nbt.SafeNbtReader;
import dev.aicompanion.mod.learning.DemonstrationStore;
import dev.aicompanion.mod.task.CompanionDiary;
import dev.aicompanion.mod.task.CompanionPetSystem;
import dev.aicompanion.mod.task.command.CompanionCommand;
import dev.aicompanion.mod.task.learning.LearningSystemManager;
import dev.aicompanion.mod.task.longterm.LongTermGoalManager;
import dev.aicompanion.mod.task.status.CompanionStatusData;
import dev.aicompanion.mod.observation.ObservationTrendAnalyzer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.EquipmentSlot;
import dev.aicompanion.mod.dialogue.PlayerConversationHistory;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.memory.PlayerHabitAnalyzer;
import dev.aicompanion.mod.memory.LearningEpisodeTracker;
import dev.aicompanion.mod.memory.PlayerProhibitionRegistry;
import dev.aicompanion.mod.memory.PostTaskSatisfactionTracker;
import dev.aicompanion.mod.memory.PlayerPreferenceModel;
import dev.aicompanion.mod.relationship.RelationshipState;
import dev.aicompanion.mod.relationship.RelationshipStatsTracker;
import dev.aicompanion.mod.task.CompanionTaskQueue;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.ai.goal.FleeEntityGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.passive.HorseEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.entity.projectile.thrown.PotionEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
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
    private static final String REQUESTED_INVENTORY_STORAGE_CATEGORY_KEY = "RequestedInventoryStorageCategory";
    private static final String REQUESTED_INVENTORY_STORAGE_REASON_KEY = "RequestedInventoryStorageReason";
    private static final String REQUESTED_INVENTORY_STORAGE_TARGET_KEY = "RequestedInventoryStorageTarget";
    private static final String REQUESTED_CRAFT_ACTION_KEY = "RequestedCraftAction";
    private static final String REQUESTED_CRAFT_TARGET_KEY = "RequestedCraftTarget";
    private static final String REQUESTED_FARMING_ACTION_KEY = "RequestedFarmingAction";
    private static final String REQUESTED_FARMING_TARGET_KEY = "RequestedFarmingTarget";
    private static final String REQUESTED_FARMING_REPLANT_KEY = "RequestedFarmingReplant";
    private static final String REQUESTED_RECOVERY_MODE_KEY = "RequestedRecoveryMode";
    private static final String REQUESTED_COMBAT_TARGET_KEY = "RequestedCombatTarget";
    private static final String REQUESTED_COMBAT_NEARBY_ONLY_KEY = "RequestedCombatNearbyOnly";
    private static final String REQUESTED_COMBAT_ITEM_KEY = "RequestedCombatItem";
    private static final String REQUESTED_COMBAT_POWER_KEY = "RequestedCombatPower";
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
    private static final String CONVERSATION_HISTORY_KEY = "ConversationHistory";
    private static final String HABIT_ANALYZER_KEY = "HabitAnalyzer";
    private static final String PLAYER_PREFERENCE_MODEL_KEY = "PlayerPreferenceModel";
    private static final String LEARNING_EPISODE_TRACKER_KEY = "LearningEpisodeTracker";
    private static final String POST_TASK_SATISFACTION_TRACKER_KEY = "PostTaskSatisfactionTracker";
    private static final String TEACH_MODE_KEY = "TeachMode";
    private static final String RELATIONSHIP_STATE_KEY = "RelationshipState";
    private static final String RELATIONSHIP_STATS_TRACKER_KEY = "RelationshipStatsTracker";
    private static final String TASK_QUEUE_KEY = "TaskQueue";
    private static final String DEMONSTRATION_STORE_KEY = "DemonstrationStore";
    private static final String FIRST_CONTACT_COMPLETE_KEY = "FirstContactComplete";
    private static final String PROHIBITION_REGISTRY_KEY = "ProhibitionRegistry";
    private static final String MEMORY_FACADE_KEY = "MemoryFacadeState";
    private static final String SIT_CONTROLLER_SITTING_KEY = "SitControllerSitting";
    private static final String LONG_TERM_GOAL_MANAGER_KEY = "LongTermGoalManager";
    private static final String COMPANION_DIARY_KEY = "CompanionDiary";
    private static final String COMPANION_PET_SYSTEM_KEY = "CompanionPetSystem";
    private static final String OBSERVATION_TREND_ANALYZER_KEY = "ObservationTrendAnalyzer";
    private static final String LEARNING_SYSTEM_MANAGER_KEY = "LearningSystemManager";
    private static final String COMPANION_INVENTORY_HOLDER_KEY = "CompanionInventoryHolder";
    private static final String BUILD_OBSERVATION_LEARNER_KEY = "BuildObservationLearner";
    private static final String SIGN_MEMO_PLACER_KEY = "SignMemoPlacer";
    private static final String COMPANION_MAP_CREATOR_KEY = "CompanionMapCreator";
    private static final String SOLO_MISSION_CONTROLLER_KEY = "SoloMissionController";
    private static final String BUILD_CONTROLLER_STATE_KEY = "BuildControllerState";
    private static final String BUILD_CONTROLLER_LEARNING_KEY = "BuildControllerLearning";
    private static final String DIG_CONTROLLER_STATE_KEY = "DigControllerState";
    private static final String PERSONALITY_EVOLUTION_KEY = "PersonalityEvolution";
    private static final String EMOTION_LEARNING_MODIFIER_KEY = "EmotionLearningModifier";
    private static final String RELATIONSHIP_LEARNING_MODIFIER_KEY = "RelationshipLearningModifier";
    private static final String DIALOGUE_SKILL_EVOLUTION_MANAGER_KEY = "DialogueSkillEvolutionManager";
    private static final String DIALOGUE_SKILL_LIBRARY_KEY = "DialogueSkillLibrary";
    private static final String AUTO_CURRICULUM_KEY = "AutoCurriculum";
    private static final String SELF_VERIFIER_KEY = "SelfVerifier";
    private static final String CODE_GENERATOR_KEY = "CodeGenerator";
    private static final double OWNER_DAMAGE_REDUCTION = 0.5D;
    private static final double OWNER_ATTACK_AFFINITY_LOSS = 0.05D;

    // Phase 1 - Loading: 0~60 ticks (0~3 seconds). Particles swirl, name tag shows "..."
    private static final int LOADING_END_TICK = 60;
    // Phase 2 - Awareness: 60~100 ticks (3~5 seconds). Look around, name tag shows "!"
    private static final int AWARENESS_END_TICK = 100;
    // Phase 3 - Greeting: 100~140 ticks (5~7 seconds). Wave, speak, restore name
    private static final int GREETING_END_TICK = 140;

    private UUID ownerUuid;
    private UUID activationPlayerUuid;
    private int activationTicks = -1;
    private boolean firstLineSent;
    private boolean firstContactComplete;
    private Text savedDisplayName;
    /** Lazy: only created on first access. V1 brain is never ticked; V2 is sole runtime authority. */
    private CompanionBrain brain; // Lazy: only created for NBT compatibility and legacy subsystem accessors
    private final dev.aicompanion.mod.ai.CompanionBrainV2 brainV2 = new dev.aicompanion.mod.ai.CompanionBrainV2();
    private final CompanionLifecycleManager lifecycleManager = new CompanionLifecycleManager();
    private CompanionPerceptionSnapshot perceptionSnapshot = CompanionPerceptionSnapshot.empty();
    private final CompanionBehaviorSettings behaviorSettings = new CompanionBehaviorSettings();
    private final MemorySystem memorySystem = new MemorySystem();
    private final PlayerConversationHistory conversationHistory = new PlayerConversationHistory();
    private final PlayerHabitAnalyzer habitAnalyzer = new PlayerHabitAnalyzer();
    private final PlayerPreferenceModel playerPreferenceModel = new PlayerPreferenceModel();
    private final LearningEpisodeTracker learningEpisodeTracker = new LearningEpisodeTracker();
    private final PostTaskSatisfactionTracker postTaskSatisfactionTracker = new PostTaskSatisfactionTracker();
    private final RelationshipState relationshipState = new RelationshipState();
    private final RelationshipStatsTracker relationshipStatsTracker = new RelationshipStatsTracker();
    private final CompanionTaskQueue taskQueue = new CompanionTaskQueue();
    private final DemonstrationStore demonstrationStore = new DemonstrationStore();
    private final EmotionController emotionController = new EmotionController();
    private final EmotionNbtSerializer emotionNbtSerializer = new EmotionNbtSerializer();
    private final EmotionResetHandler emotionResetHandler = new EmotionResetHandler();
    private final ConfidenceTracker confidenceTracker = new ConfidenceTracker();
    private final ConfidenceNbtSerializer confidenceNbtSerializer = new ConfidenceNbtSerializer();
    private final MasteryTracker masteryTracker = new MasteryTracker();
    private final PersonalityIntroduction personalityIntroduction = new PersonalityIntroduction();
    private final LearningSystemManager learningSystemManager = new LearningSystemManager();
    private final LongTermGoalManager longTermGoalManager = new LongTermGoalManager();
    private final InventoryController inventoryController = new InventoryController();
    private final CompanionInventoryHolder.DefaultCompanionInventory companionInventory = new CompanionInventoryHolder.DefaultCompanionInventory();
    private final BuildObservationLearner buildObservationLearner = new BuildObservationLearner();
    private final SignMemoPlacer signMemoPlacer = new SignMemoPlacer();
    private final CompanionMapCreator companionMapCreator = new CompanionMapCreator();
    private final SoloMissionController soloMissionController = new SoloMissionController();
    private final PlayerProhibitionRegistry prohibitionRegistry = new PlayerProhibitionRegistry();
    private int dismissCountdown = -1; // -1 = not dismissing; >0 = ticks until removal
    private final CompanionSitController sitController = new CompanionSitController();
    private final CompanionDamageTracker damageTracker = new CompanionDamageTracker();
    private final CompanionKillTracker killTracker = new CompanionKillTracker();
    private final CompanionExperienceSystem experienceSystem = new CompanionExperienceSystem();
    private final CompanionWaveController waveController = new CompanionWaveController();
    private final CompanionPointController pointController = new CompanionPointController();
    private final PersonalityEvolution personalityEvolution = new PersonalityEvolution();
    private final CompanionStatusData statusData = new CompanionStatusData();
    private final CompanionDiary companionDiary = new CompanionDiary();
    private final CompanionPetSystem companionPetSystem = new CompanionPetSystem();
    private final ObservationTrendAnalyzer observationTrendAnalyzer = new ObservationTrendAnalyzer();
    private final DialogueThrottle dialogueThrottle = new DialogueThrottle();
    private final dev.aicompanion.mod.tutorial.TutorialManager tutorialManager = new dev.aicompanion.mod.tutorial.TutorialManager();
    private final dev.aicompanion.mod.memory.SkillExperienceSystem skillExperienceSystem = new dev.aicompanion.mod.memory.SkillExperienceSystem();
    private final dev.aicompanion.mod.relationship.GiftSystem giftSystem = new dev.aicompanion.mod.relationship.GiftSystem();
    private final dev.aicompanion.mod.relationship.MilestoneTracker milestoneTracker = new dev.aicompanion.mod.relationship.MilestoneTracker();
    private final dev.aicompanion.mod.relationship.SharedAdventureJournal sharedAdventureJournal = new dev.aicompanion.mod.relationship.SharedAdventureJournal();
    private final dev.aicompanion.mod.relationship.PreferenceTracker preferenceTracker = new dev.aicompanion.mod.relationship.PreferenceTracker();
    private final dev.aicompanion.mod.relationship.SocialBondLevel socialBondLevel = new dev.aicompanion.mod.relationship.SocialBondLevel();
    private final dev.aicompanion.mod.relationship.EmotionalSupportSystem emotionalSupportSystem = new dev.aicompanion.mod.relationship.EmotionalSupportSystem();
    // ── Wired nbt orphan subsystems ──────────────────────────────
    private final dev.aicompanion.mod.nbt.CompanionDataManager companionDataManager = new dev.aicompanion.mod.nbt.CompanionDataManager();
    private final dev.aicompanion.mod.nbt.DataVersionMigrator dataVersionMigrator = new dev.aicompanion.mod.nbt.DataVersionMigrator();
    private final dev.aicompanion.mod.nbt.DataBackupManager dataBackupManager = new dev.aicompanion.mod.nbt.DataBackupManager();
    private final dev.aicompanion.mod.nbt.DataCleanupScheduler dataCleanupScheduler = new dev.aicompanion.mod.nbt.DataCleanupScheduler();
    private final dev.aicompanion.mod.nbt.DataStatisticsCollector dataStatisticsCollector = new dev.aicompanion.mod.nbt.DataStatisticsCollector();
    private final dev.aicompanion.mod.nbt.NbtMigrationManager nbtMigrationManager = new dev.aicompanion.mod.nbt.NbtMigrationManager(3);
    private final dev.aicompanion.mod.nbt.NbtSchemaValidator nbtSchemaValidator = new dev.aicompanion.mod.nbt.NbtSchemaValidator();
    // ── Wired multiplayer orphan subsystems ──────────────────────────────
    private final dev.aicompanion.mod.multiplayer.MultiplayerCombatCoordinator multiplayerCombatCoordinator = new dev.aicompanion.mod.multiplayer.MultiplayerCombatCoordinator();
    @SuppressWarnings("unused") private static final Class<?> MULTIPLAYER_DIALOGUE_ROUTER_REF = dev.aicompanion.mod.multiplayer.MultiplayerDialogueRouter.class;
    @SuppressWarnings("unused") private static final Class<?> MULTIPLAYER_EVENT_BROADCASTER_REF = dev.aicompanion.mod.multiplayer.MultiplayerEventBroadcaster.class;
    // ── Wired storage orphan subsystems ──────────────────────────────
    private final dev.aicompanion.mod.storage.StorageController storageController = new dev.aicompanion.mod.storage.StorageController();
    // ── Wired nbt utility orphans (static, referenced for class-loading) ──────
    @SuppressWarnings("unused") private static final Class<?> NBT_COMPOUND_BUILDER_REF = dev.aicompanion.mod.nbt.NbtCompoundBuilder.class;
    @SuppressWarnings("unused") private static final Class<?> DATA_EXPORT_HELPER_REF = dev.aicompanion.mod.nbt.DataExportHelper.class;
    // ── Wired util orphans (static utility classes, referenced for class-loading) ──
    @SuppressWarnings("unused") private static final Class<?> BLOCK_POS_UTILS_REF = dev.aicompanion.mod.util.BlockPosUtils.class;
    @SuppressWarnings("unused") private static final Class<?> ENTITY_UTILS_REF = dev.aicompanion.mod.util.EntityUtils.class;
    @SuppressWarnings("unused") private static final Class<?> HEALTH_UTILS_REF = dev.aicompanion.mod.util.HealthUtils.class;
    @SuppressWarnings("unused") private static final Class<?> INVENTORY_UTILS_REF = dev.aicompanion.mod.util.InventoryUtils.class;
    @SuppressWarnings("unused") private static final Class<?> MATH_UTILS_REF = dev.aicompanion.mod.util.MathUtils.class;
    @SuppressWarnings("unused") private static final Class<?> RANDOM_PICKER_REF = dev.aicompanion.mod.util.RandomPicker.class;
    @SuppressWarnings("unused") private static final Class<?> TIME_UTILS_REF = dev.aicompanion.mod.util.TimeUtils.class;
    // ── Wired storage orphans (static utility classes) ──────
    @SuppressWarnings("unused") private static final Class<?> CRAFTING_CONTROLLER_REF = dev.aicompanion.mod.storage.CraftingController.class;
    @SuppressWarnings("unused") private static final Class<?> PORTAL_CONTROLLER_REF = dev.aicompanion.mod.storage.PortalController.class;
    // ── Wired event orphans (class references for class-loading) ──────
    @SuppressWarnings("unused") private static final Class<?> COMBAT_START_EVENT_REF = dev.aicompanion.mod.event.CombatStartEvent.class;
    @SuppressWarnings("unused") private static final Class<?> COMBAT_END_EVENT_REF = dev.aicompanion.mod.event.CombatEndEvent.class;
    @SuppressWarnings("unused") private static final Class<?> TASK_START_EVENT_REF = dev.aicompanion.mod.event.TaskStartEvent.class;
    @SuppressWarnings("unused") private static final Class<?> TASK_COMPLETE_EVENT_REF = dev.aicompanion.mod.event.TaskCompleteEvent.class;
    @SuppressWarnings("unused") private static final Class<?> EMOTION_CHANGE_EVENT_REF = dev.aicompanion.mod.event.EmotionChangeEvent.class;
    @SuppressWarnings("unused") private static final Class<?> RELATIONSHIP_CHANGE_EVENT_REF = dev.aicompanion.mod.event.RelationshipChangeEvent.class;
    @SuppressWarnings("unused") private static final Class<?> DANGER_DETECTED_EVENT_REF = dev.aicompanion.mod.event.DangerDetectedEvent.class;
    @SuppressWarnings("unused") private static final Class<?> MEMORY_CREATED_EVENT_REF = dev.aicompanion.mod.event.MemoryCreatedEvent.class;
    // ── Wired dialogue orphans (enum/class references) ──────
    @SuppressWarnings("unused") private static final Class<?> DANGER_ALERT_LEVEL_REF = dev.aicompanion.mod.dialogue.DangerAlertLevel.class;
    @SuppressWarnings("unused") private static final Class<?> INTENT_DRIVEN_DIALOGUE_SYSTEM_REF = dev.aicompanion.mod.dialogue.IntentDrivenDialogueSystem.class;
    // ── Wired agent orphan ──────
    @SuppressWarnings("unused") private static final Class<?> AGENT_LOOP_REF = dev.aicompanion.mod.agent.AgentLoop.class;
    // --- Wired orphan entity subsystems ---
    private final CompanionAnimationController companionAnimationController = new CompanionAnimationController();
    private final CompanionCraftAnimation companionCraftAnimation = new CompanionCraftAnimation();
    private final CompanionEatAnimation companionEatAnimation = new CompanionEatAnimation();
    private final CompanionEmoteSystem companionEmoteSystem = new CompanionEmoteSystem();
    private final CompanionGazeController companionGazeController = new CompanionGazeController();
    private final CompanionHandItemDisplay companionHandItemDisplay = new CompanionHandItemDisplay();
    private final CompanionParticleManager companionParticleManager = new CompanionParticleManager();
    private final CompanionPostureController companionPostureController = new CompanionPostureController();
    private final CompanionSleepController companionSleepController = new CompanionSleepController();
    private final CompanionSoundManager companionSoundManager = new CompanionSoundManager();
    private PersonalityType personalityType = PersonalityType.CURIOUS;
    private String lastAudibleWorkSummary = "";

    // ── Hunger system (player-equivalent) ──────────────────────────
    private int foodLevel = 20;
    private double foodSaturation = 5.0D;
    private double foodExhaustionLevel = 0.0D;
    private int foodTickTimer = 0;
    private BlockPos lastDeathPos;
    private String lastDeathCause = "";
    private long lastDeathTick = Long.MIN_VALUE;
    private boolean pendingDeathRecovery;
    private boolean pendingRespawnAnnouncement;
    private int deathCauseRepeatCount;
    private static final String FOOD_LEVEL_KEY = "FoodLevel";
    private static final String FOOD_SATURATION_KEY = "FoodSaturation";
    private static final String FOOD_EXHAUSTION_KEY = "FoodExhaustionLevel";
    private static final String FOOD_TICK_TIMER_KEY = "FoodTickTimer";
    private static final String LAST_DEATH_X_KEY = "LastDeathX";
    private static final String LAST_DEATH_Y_KEY = "LastDeathY";
    private static final String LAST_DEATH_Z_KEY = "LastDeathZ";
    private static final String LAST_DEATH_CAUSE_KEY = "LastDeathCause";
    private static final String LAST_DEATH_TICK_KEY = "LastDeathTick";
    private static final String PENDING_DEATH_RECOVERY_KEY = "PendingDeathRecovery";
    private static final String PENDING_RESPAWN_ANNOUNCEMENT_KEY = "PendingRespawnAnnouncement";
    private static final String DEATH_CAUSE_REPEAT_COUNT_KEY = "DeathCauseRepeatCount";
    private static final double DEATH_RECOVERY_NAVIGATION_SPEED = 1.05D;
    private static final double DEATH_RECOVERY_ITEM_SCAN_RANGE = 8.0D;
    private static final double DEATH_RECOVERY_HOSTILE_SCAN_RANGE = 10.0D;

    public CompanionEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.experiencePoints = 0;
        // R2-M5: Avoid lava and fire when pathfinding
        this.setPathfindingPenalty(PathNodeType.LAVA, 16.0F);
        this.setPathfindingPenalty(PathNodeType.DANGER_FIRE, 8.0F);
        this.setPathfindingPenalty(PathNodeType.DAMAGE_FIRE, 8.0F);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return PathAwareEntity.createMobAttributes()
            .add(EntityAttributes.MAX_HEALTH, 20.0D)
            .add(EntityAttributes.MOVEMENT_SPEED, 0.28D)
            .add(EntityAttributes.FOLLOW_RANGE, 48.0D)
            .add(EntityAttributes.ATTACK_DAMAGE, 1.0D)
            .add(EntityAttributes.ATTACK_SPEED, 4.0D)
            .add(EntityAttributes.ARMOR, 0.0D)
            .add(EntityAttributes.ARMOR_TOUGHNESS, 0.0D)
            .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.0D);
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        return new CompanionNavigation(this, world);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        // R2-M7: Flee from creepers to avoid explosion damage
        this.goalSelector.add(1, new FleeEntityGoal<>(this, CreeperEntity.class, 6.0F, 1.0, 1.2));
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

        // Dismiss countdown: remove the entity after the delay
        if (this.dismissCountdown > 0) {
            this.dismissCountdown--;
            if (this.dismissCountdown == 0) {
                this.discard();
                return;
            }
        }

        // Cross-dimension portal following
        this.tickPortalFollowing();

        if (this.sitController.isSitting()) {
            this.getNavigation().stop();
            this.setVelocity(0.0D, this.getVelocity().y, 0.0D);
            this.setPose(EntityPose.CROUCHING);
        } else if (this.getPose() == EntityPose.CROUCHING) {
            this.setPose(EntityPose.STANDING);
        }
        // V2 brain — canonical runtime (sole authority)
        if (this.brainV2 != null) { this.brainV2.tickServer(this); }
        // V1 brain disabled — V2 is sole runtime authority
        // (sitController nav.stop is already handled above before brainV2.tickServer)
        long entityTickTime = this.getWorld().getTime();

        // Legacy non-critical subsystems: disabled in V2 canonical mode.
        // These were V1 staggered subsystems that can interfere with V2 runtime.
        // Re-enable selectively as needed after V2 stabilization.
        boolean legacySubsystemsEnabled = false;
        if (legacySubsystemsEnabled && entityTickTime % 20 == 0) {
            try { this.buildObservationLearner.tick(this); } catch (Exception ex) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("BuildObservationLearner tick failed", ex); }
            try { this.observationTrendAnalyzer.tick(this); } catch (Exception ex) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("ObservationTrendAnalyzer tick failed", ex); }
        }
        if (legacySubsystemsEnabled && entityTickTime % 10 == 1) {
            try { this.signMemoPlacer.tick(this); } catch (Exception ex) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("SignMemoPlacer tick failed", ex); }
        }
        if (legacySubsystemsEnabled && entityTickTime % 20 == 2) {
            try {
                this.companionMapCreator.recordExploration(this.getBlockPos(), entityTickTime);
                this.companionMapCreator.tick(this);
            } catch (Exception ex) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("CompanionMapCreator tick failed", ex); }
        }
        if (legacySubsystemsEnabled && entityTickTime % 40 == 3) {
            // V2 AutonomyLoop 활성 시 SoloMissionController 건너뜀
            try {
                if (this.brainV2 == null || this.brainV2.autonomyLoop() == null || !this.brainV2.autonomyLoop().isEnabled()) {
                    this.soloMissionController.tick(this);
                }
            } catch (Exception ex) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("SoloMissionController tick failed", ex); }
        }
        if (legacySubsystemsEnabled && entityTickTime % 40 == 5) {
            try { this.companionDiary.tick(this); } catch (Exception ex) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("CompanionDiary tick failed", ex); }
        }
        if (legacySubsystemsEnabled && entityTickTime % 20 == 7) {
            try { this.companionPetSystem.tick(this); } catch (Exception ex) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("CompanionPetSystem tick failed", ex); }
        }
        if (legacySubsystemsEnabled && entityTickTime % 100 == 0) {
            try {
                ServerPlayerEntity tutOwner = this.getOwnerPlayer();
                if (tutOwner != null) {
                    this.tutorialManager.tick(entityTickTime, tutOwner, this.relationshipState);
                }
            } catch (Exception exception) {
                dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("TutorialManager tick failed", exception);
            }
        }
        if (legacySubsystemsEnabled && entityTickTime % 20 == 9) {
            CompanionCommand.tickSurvivalAdvancement(this);
            emitWorkCycleSoundIfNeeded();
        }
        if (legacySubsystemsEnabled && entityTickTime % 5 == 0) {
            try { this.waveController.tick(); } catch (Exception exception) {
                dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("WaveController tick failed", exception);
            }
        }
        if (legacySubsystemsEnabled && entityTickTime % 20 == 11) {
            try { this.pointController.tick(); } catch (Exception exception) {
                dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("PointController tick failed", exception);
            }
        }
        // --- Wired orphan entity subsystem ticks (disabled in V2 canonical mode) ---
        if (legacySubsystemsEnabled) {
        long entityOrphanTick = this.getWorld().getTime();
        int entityOrphanPhase = (int) Math.floorMod(entityOrphanTick, 20);
        switch (entityOrphanPhase) {
            case 0 -> {
                try { this.companionAnimationController.tick(); } catch (Exception ex) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("CompanionAnimationController tick failed", ex); }
                try { this.companionPostureController.tick(); } catch (Exception ex) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("CompanionPostureController tick failed", ex); }
            }
            case 2 -> {
                try { this.companionGazeController.tick(this); } catch (Exception ex) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("CompanionGazeController tick failed", ex); }
                try { this.companionSleepController.tick(this); } catch (Exception ex) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("CompanionSleepController tick failed", ex); }
            }
            case 4 -> {
                try { this.companionCraftAnimation.tick(this); } catch (Exception ex) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("CompanionCraftAnimation tick failed", ex); }
                try { this.companionEatAnimation.tick(this); } catch (Exception ex) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("CompanionEatAnimation tick failed", ex); }
            }
            case 6 -> {
                try { this.companionEmoteSystem.tick(); } catch (Exception ex) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("CompanionEmoteSystem tick failed", ex); }
                try { this.companionParticleManager.tick(); } catch (Exception ex) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("CompanionParticleManager tick failed", ex); }
            }
            case 8 -> {
                try { this.companionSoundManager.tick(); } catch (Exception ex) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("CompanionSoundManager tick failed", ex); }
                try { this.companionHandItemDisplay.update(this.getMainHandStack(), this.getOffHandStack()); } catch (Exception ex) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("CompanionHandItemDisplay tick failed", ex); }
            }
            default -> { }
        }
        } // end legacySubsystemsEnabled guard for orphan subsystems

        // Visual subsystems — always active (no behavior decisions)
        if (entityTickTime % 2 == 0) { // visual updates at 10 TPS
            try { this.companionAnimationController.tick(); } catch (Exception ignored) {}
            try { this.companionGazeController.tick(this); } catch (Exception ignored) {}
            try { this.companionHandItemDisplay.update(this.getMainHandStack(), this.getOffHandStack()); } catch (Exception ignored) {}
            try { this.companionPostureController.tick(); } catch (Exception ignored) {}
        }
        if (entityTickTime % 20 == 0) { // less frequent visual/audio updates
            try { this.companionEmoteSystem.tick(); } catch (Exception ignored) {}
            try { this.companionSoundManager.tick(); } catch (Exception ignored) {}
        }
        // Status HUD update (every 10 ticks)
        if (entityTickTime % 10 == 5) { // offset by 5 to not collide with speed modifier
            try {
                this.statusData.tick(this);
            } catch (Exception e) {
                dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("statusData.tick failed", e);
            }
        }

        // Adjust movement speed based on emotion, personality, and fatigue (every 10 ticks)
        if (entityTickTime % 10 == 0) {
            try {
                // V2: use companion foodLevel as fatigue proxy instead of V1 brain.getFatigueTracker()
                boolean fatigued = this.getFoodLevel() <= 6;
                double modifiedSpeed = CompanionSpeedModifier.calculate(
                    this.emotionController.getCurrent(),
                    this.getOperationalPersonalityType(),
                    fatigued
                );
                this.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED).setBaseValue(modifiedSpeed);
            } catch (Exception exception) {
                dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("Speed modifier calculation failed", exception);
            }
        }
        this.tickItemPickup();
        this.tickVehicleBoarding();
        this.tickHunger();
        this.tickDeathRecovery();

        // ── Relationship subsystem ticks ──────────────────────────────
        try {
            long currentTick = this.getWorld().getTime();
            // MilestoneTracker: check milestones every 200 ticks
            if (currentTick % 200 == 0) {
                int daysKnown = (int) (currentTick / 24000L);
                this.milestoneTracker.checkDaysKnown(daysKnown);
            }
            // SocialBondLevel: update bond level every 200 ticks
            if (currentTick % 200 == 0) {
                this.socialBondLevel.calculateLevel(this.relationshipState);
            }
            // SharedAdventureJournal: record significant combat/exploration events
            String lastWork = this.behaviorSettings.getLastWorkCycleSummary();
            if (lastWork != null && !lastWork.isBlank() && currentTick % 200 == 0) {
                if (lastWork.startsWith("combat:kill:")) {
                    this.sharedAdventureJournal.recordEvent("combat", lastWork, currentTick);
                } else if (lastWork.startsWith("explore:")) {
                    this.sharedAdventureJournal.recordExploration(lastWork, currentTick);
                }
            }
            // PreferenceTracker: update from activity
            if (lastWork != null && !lastWork.isBlank() && currentTick % 200 == 0) {
                String activity = lastWork.contains(":") ? lastWork.substring(0, lastWork.indexOf(':')) : lastWork;
                this.preferenceTracker.recordActivity(activity);
                // Track biome preference
                String biomeName = this.getWorld().getBiome(this.getBlockPos()).getKey()
                    .map(key -> key.getValue().getPath()).orElse("");
                if (!biomeName.isEmpty()) {
                    this.preferenceTracker.recordBiomeTime(biomeName, 200);
                }
            }
            // EmotionalSupportSystem: detect player states and respond
            ServerPlayerEntity ownerPlayer = this.getOwnerPlayer();
            if (ownerPlayer != null && currentTick % 100 == 0) {
                this.emotionalSupportSystem.checkAbsence(currentTick);
                this.emotionalSupportSystem.checkHealth(ownerPlayer.getHealth());
            }
        } catch (Exception exception) {
            dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("Relationship subsystem tick failed", exception);
        }

        if (this.activationTicks < 0) {
            return;
        }

        PlayerEntity player = this.getActivationPlayer();
        if (player == null) {
            this.activationTicks = -1;
            restoreDisplayName();
            return;
        }

        ServerWorld serverWorld = (ServerWorld) this.getWorld();
        this.activationTicks++;

        // ── Phase 1: Loading (ticks 0~60) ──────────────────────────────
        if (this.activationTicks <= LOADING_END_TICK) {
            // Save the real name on the first tick, then show "..."
            if (this.activationTicks == 1) {
                this.savedDisplayName = this.getCustomName();
                this.setCustomName(Text.literal("..."));
                this.setCustomNameVisible(true);
            }

            // Slowly rotate to face the player
            this.getLookControl().lookAt(player, 10.0F, 10.0F);

            // Enchantment particles swirling around the companion every 4 ticks
            if (this.activationTicks % 4 == 0) {
                serverWorld.spawnParticles(
                    ParticleTypes.ENCHANT,
                    this.getX(), this.getY() + 1.0D, this.getZ(),
                    5,
                    0.4D, 0.6D, 0.4D,
                    0.1D
                );
            }
            return;
        }

        // ── Phase 2: Awareness (ticks 61~100) ──────────────────────────
        if (this.activationTicks <= AWARENESS_END_TICK) {
            int phaseLocal = this.activationTicks - LOADING_END_TICK;

            // At the start of phase 2, change name tag to "!" and play level-up sound
            if (phaseLocal == 1) {
                this.setCustomName(Text.literal("!"));
                serverWorld.playSound(
                    null,
                    this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_PLAYER_LEVELUP,
                    SoundCategory.PLAYERS,
                    0.7F,
                    1.3F
                );
            }

            // Look-around sequence: left, right, up, then back to player
            int scanDuration = AWARENESS_END_TICK - LOADING_END_TICK; // 40 ticks
            int segment = scanDuration / 4; // 10 ticks per segment
            if (phaseLocal <= segment) {
                // Look left
                double leftX = this.getX() + Math.cos(this.getYaw() * 0.0175D + 1.5D) * 4.0D;
                double leftZ = this.getZ() + Math.sin(this.getYaw() * 0.0175D + 1.5D) * 4.0D;
                this.getLookControl().lookAt(leftX, this.getEyeY(), leftZ);
            } else if (phaseLocal <= segment * 2) {
                // Look right
                double rightX = this.getX() + Math.cos(this.getYaw() * 0.0175D - 1.5D) * 4.0D;
                double rightZ = this.getZ() + Math.sin(this.getYaw() * 0.0175D - 1.5D) * 4.0D;
                this.getLookControl().lookAt(rightX, this.getEyeY(), rightZ);
            } else if (phaseLocal <= segment * 3) {
                // Look up
                this.getLookControl().lookAt(this.getX(), this.getEyeY() + 5.0D, this.getZ());
            } else {
                // Look back at the player
                this.getLookControl().lookAt(player, 30.0F, 30.0F);
            }
            return;
        }

        // ── Phase 3: Greeting (ticks 101~140) ──────────────────────────
        if (this.activationTicks <= GREETING_END_TICK) {
            this.getLookControl().lookAt(player, 30.0F, 30.0F);

            if (!this.firstLineSent) {
                this.firstLineSent = true;
                this.firstContactComplete = true;

                // Restore the companion's real name
                restoreDisplayName();

                // Wave (swing hand animation) via WaveController
                this.waveController.startWave();
                this.swingHand(Hand.MAIN_HAND);

                // Celebration particles
                serverWorld.spawnParticles(
                    ParticleTypes.HAPPY_VILLAGER,
                    this.getX(), this.getY() + 1.0D, this.getZ(),
                    8,
                    0.4D, 0.4D, 0.4D,
                    0.0D
                );

                // Send greeting
                this.sayFirstLine((ServerPlayerEntity) player);
            }
            return;
        }

        // Sequence complete
        this.activationTicks = -1;
    }

    private void restoreDisplayName() {
        if (this.savedDisplayName != null) {
            this.setCustomName(this.savedDisplayName);
            this.savedDisplayName = null;
        }
    }

    public void setOwner(PlayerEntity owner) {
        this.ownerUuid = owner.getUuid();
    }

    public UUID getOwnerUuid() {
        return this.ownerUuid;
    }

    public void beginFirstContact(ServerPlayerEntity player) {
        if (this.firstContactComplete) {
            return;
        }
        this.setOwner(player);
        this.activationPlayerUuid = player.getUuid();
        this.activationTicks = 0;
        this.firstLineSent = false;
        // Assign a random name if none is set
        try {
            if (!this.hasCustomName()) {
                String generatedName = CompanionNameGenerator.generate();
                this.setCustomName(Text.literal(generatedName));
                this.setCustomNameVisible(true);
            }
        } catch (Exception exception) {
            dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("Failed to generate companion name", exception);
        }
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
        String fallback = "first_contact";
        String generated = ResponseTemplateLoader.get("first_contact", fallback);
        player.sendMessage(Text.literal("<" + this.getDisplayName().getString() + "> " + generated), false);
        // Generate personality-based introduction on first meeting
        this.personalityIntroduction.tryIntroduce(this.personalityType).ifPresent(introCode -> {
            double trustLevel = this.relationshipState != null ? this.relationshipState.trust() / 100.0D : 0.5D;
            String introLine = this.personalityIntroduction.getIntroductionLine(this.personalityType, trustLevel);
            String introText = ResponseTemplateLoader.get("personality.introduction", introLine);
            player.sendMessage(Text.literal("<" + this.getDisplayName().getString() + "> " + introText), false);
        });
    }

    @Override
    public boolean damage(net.minecraft.server.world.ServerWorld world, net.minecraft.entity.damage.DamageSource source, float amount) {
        ServerPlayerEntity owner = getOwnerPlayer();
        if (source.getAttacker() != null && source.getAttacker().equals(owner)) {
            amount = (float) (amount * OWNER_DAMAGE_REDUCTION);
            if (this.relationshipState != null) {
                this.relationshipState.onPlayerCriticism();
                this.relationshipState.incrementBetrayalCount();
                this.relationshipState.changeTrust(-(OWNER_ATTACK_AFFINITY_LOSS * 100.0D));
            }
            if (this.emotionController != null) {
                this.emotionController.requestTransition(
                    dev.aicompanion.mod.ai.emotion.EmotionState.SAD, "owner_hit");
            }
            if (owner != null && this.dialogueThrottle.trySpeak(this.getWorld().getTime(), this.getTarget() != null)) {
                String fallback = "dialogue:owner_attack:count=" + this.relationshipState.betrayalCount();
                String reaction = ResponseTemplateLoader.getWithStyle("owner_attack", fallback, this.behaviorSettings.getSocialStyle());
                owner.sendMessage(Text.literal("<" + this.getDisplayName().getString() + "> " + reaction), false);
            }
            this.setTarget(null);
            this.setAttacker(null);
        }
        // Totem of Undying: cancel lethal damage if holding totem
        if (this.getHealth() - amount <= 0.0F) {
            ItemStack mainHand = this.getStackInHand(Hand.MAIN_HAND);
            ItemStack offHand = this.getStackInHand(Hand.OFF_HAND);
            Hand totemHand = null;
            if (mainHand.isOf(Items.TOTEM_OF_UNDYING)) {
                totemHand = Hand.MAIN_HAND;
            } else if (offHand.isOf(Items.TOTEM_OF_UNDYING)) {
                totemHand = Hand.OFF_HAND;
            }
            if (totemHand != null) {
                // Consume the totem
                this.getStackInHand(totemHand).decrement(1);
                // Cancel death: set health to 1
                this.setHealth(1.0F);
                // Clear all existing status effects
                this.clearStatusEffects();
                // Apply vanilla totem effects
                this.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 900, 1)); // Regen II, 45s
                this.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 800, 0)); // Fire Res, 40s
                this.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 100, 1)); // Absorption II, 5s
                // Visual/audio feedback
                if (world instanceof ServerWorld serverWorldTotem) {
                    serverWorldTotem.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING,
                        this.getX(), this.getY() + 1.0D, this.getZ(), 30, 0.3D, 0.5D, 0.3D, 0.15D);
                }
                this.playSound(SoundEvents.ITEM_TOTEM_USE, 1.0F, 1.0F);
                return false; // Damage cancelled
            }
        }
        boolean result = super.damage(world, source, amount);
        if (result) {
            // Track damage in CompanionDamageTracker
            try {
                String srcName = source.getAttacker() != null
                    ? source.getAttacker().getType().getName().getString()
                    : (source.getType() != null ? source.getType().msgId() : "unknown");
                this.damageTracker.record(srcName, amount, this.getWorld().getTime());
            } catch (Exception exception) {
                dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("Failed to record damage in tracker", exception);
            }
            if (source.getAttacker() != null) {
                this.memorySystem.recordCombatStat(source.getAttacker().getType(), false, amount);
            }
            // V2: Push safety reflex immediately on damage (don't wait for 20-tick poll)
            if (this.brainV2 != null) {
                try {
                    var autonomyLoop = this.brainV2.autonomyLoop();
                    if (autonomyLoop != null) {
                        autonomyLoop.onDamageTaken(source, amount);
                    }
                } catch (Exception e) {
                    dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("[CompanionEntity] damage reflex push failed", e);
                }
            }
            // R-H1: Armor durability loss on hit (player-equivalent)
            int slotIndex = 0;
            for (ItemStack armorPiece : getArmorItems()) {
                if (!armorPiece.isEmpty() && armorPiece.isDamageable()) {
                    net.minecraft.entity.EquipmentSlot slot = net.minecraft.entity.EquipmentSlot.values()[2 + slotIndex]; // FEET, LEGS, CHEST, HEAD
                    armorPiece.damage(1, this, slot);
                }
                slotIndex++;
            }
        }
        return result;
    }

    @Override
    protected void initDataTracker(net.minecraft.entity.data.DataTracker.Builder builder) {
        super.initDataTracker(builder);
    }

    @Override
    public void onDeath(net.minecraft.entity.damage.DamageSource damageSource) {
        // V2 lifecycle manager death hook
        try {
            this.lifecycleManager.onDeathConfirmed(this, damageSource);
        } catch (Exception e) {
            dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("LifecycleManager onDeath error", e);
        }
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            String deathCause = damageSource == null || damageSource.getType() == null ? "unknown" : damageSource.getType().msgId();
            String attacker = damageSource != null && damageSource.getAttacker() != null
                ? damageSource.getAttacker().getType().getName().getString()
                : "";
            String deathSummary = "companion:death:cause=" + deathCause
                + (attacker.isBlank() ? "" : ":attacker=" + attacker)
                + ":pos=" + this.getBlockPos().getX() + "," + this.getBlockPos().getY() + "," + this.getBlockPos().getZ();
            this.memorySystem.record(
                dev.aicompanion.mod.memory.MemoryEventType.HAZARD,
                deathSummary,
                10,
                serverWorld.getTime(),
                this.getBlockPos()
            );
            this.lastDeathPos = this.getBlockPos().toImmutable();
            this.lastDeathCause = normalizeDeathCauseToken(deathCause);
            this.lastDeathTick = serverWorld.getTime();
            this.pendingDeathRecovery = true;
            this.pendingRespawnAnnouncement = true;
            this.deathCauseRepeatCount = this.lastDeathCause.equals(this.behaviorSettings.getRequestedRecoveryMode())
                ? this.deathCauseRepeatCount + 1
                : 1;
            this.behaviorSettings.setRequestedRecoveryMode(this.lastDeathCause);
            this.memorySystem.rememberPointOfInterest("death_location", this.lastDeathCause, this.lastDeathPos, this.lastDeathTick);

            // Record death via CompanionDeathHandler
            try {
                if (CompanionDeathHandler.shouldDropDataChip(this)) {
                    NbtCompound deathRecord = CompanionDeathHandler.createDeathRecord(this);
                    this.memorySystem.record(
                        dev.aicompanion.mod.memory.MemoryEventType.OBSERVATION,
                        "death_record:" + deathRecord,
                        10,
                        serverWorld.getTime(),
                        this.getBlockPos()
                    );
                }
            } catch (Exception exception) {
                dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("Failed to record death via CompanionDeathHandler", exception);
            }

            // Drop all inventory items before creating DataChip
            java.util.List<ItemStack> allItems = this.inventoryController.extractMatchingStacks("");
            for (ItemStack stack : allItems) {
                if (!stack.isEmpty()) {
                    this.dropStack(serverWorld, stack);
                }
            }

            // Create DataChip with full state and death cause
            ItemStack chipStack = DataChipItem.createFromCompanion(this, damageSource);
            net.minecraft.entity.ItemEntity itemEntity = this.dropStack(serverWorld, chipStack);
            if (itemEntity != null) {
                // Prevent despawn - DataChip should persist like player drops
                itemEntity.setNeverDespawn();
            }

            // Notify owner
            ServerPlayerEntity owner = this.getOwnerPlayer();
            if (owner != null) {
                String companionName = this.getDisplayName().getString();
                String fallback = "dialogue:death:name=" + companionName + ":cause=" + deathCause;
                String deathMessage = ResponseTemplateLoader.get("death.message", fallback);
                owner.sendMessage(Text.literal("<" + companionName + "> " + deathMessage).styled(
                    style -> style.withColor(net.minecraft.util.Formatting.RED)
                ), false);
            }
        }
        super.onDeath(damageSource);
    }

    @Override
    public boolean onKilledOther(ServerWorld world, LivingEntity other) {
        boolean result = super.onKilledOther(world, other);
        try {
            String mobType = other.getType().getName().getString();
            this.killTracker.record(mobType);
            int xp = CompanionExperienceSystem.xpForAction("kill");
            this.experienceSystem.addXp(xp);
            this.memorySystem.recordCombatStat(other.getType(), true, 0.0F);
            this.recordPersonalityExperience("combat", world.getTime());
        } catch (Exception exception) {
            dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("Failed to record kill stats", exception);
        }
        return result;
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
        nbt.putBoolean(FIRST_CONTACT_COMPLETE_KEY, this.firstContactComplete);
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
        nbt.putString(REQUESTED_INVENTORY_STORAGE_CATEGORY_KEY, this.behaviorSettings.getRequestedInventoryStorageCategory());
        nbt.putString(REQUESTED_INVENTORY_STORAGE_REASON_KEY, this.behaviorSettings.getRequestedInventoryStorageReason());
        nbt.putString(REQUESTED_INVENTORY_STORAGE_TARGET_KEY, this.behaviorSettings.getRequestedInventoryStorageTarget());
        nbt.putString(REQUESTED_CRAFT_ACTION_KEY, this.behaviorSettings.getRequestedCraftAction());
        nbt.putString(REQUESTED_CRAFT_TARGET_KEY, this.behaviorSettings.getRequestedCraftTarget());
        nbt.putString(REQUESTED_FARMING_ACTION_KEY, this.behaviorSettings.getRequestedFarmingAction());
        nbt.putString(REQUESTED_FARMING_TARGET_KEY, this.behaviorSettings.getRequestedFarmingTarget());
        nbt.putBoolean(REQUESTED_FARMING_REPLANT_KEY, this.behaviorSettings.isRequestedFarmingReplant());
        nbt.putString(REQUESTED_RECOVERY_MODE_KEY, this.behaviorSettings.getRequestedRecoveryMode());
        nbt.putString(REQUESTED_COMBAT_TARGET_KEY, this.behaviorSettings.getRequestedCombatTarget());
        nbt.putBoolean(REQUESTED_COMBAT_NEARBY_ONLY_KEY, this.behaviorSettings.isRequestedCombatNearbyOnly());
        nbt.putString(REQUESTED_COMBAT_ITEM_KEY, this.behaviorSettings.getRequestedCombatItem());
        nbt.putString(REQUESTED_COMBAT_POWER_KEY, this.behaviorSettings.getRequestedCombatPower());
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
        NbtCompound conversationHistoryNbt = new NbtCompound();
        this.conversationHistory.writeNbt(conversationHistoryNbt);
        nbt.put(CONVERSATION_HISTORY_KEY, conversationHistoryNbt);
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
        NbtCompound relationshipStatsNbt = new NbtCompound();
        this.relationshipStatsTracker.writeNbt(relationshipStatsNbt);
        nbt.put(RELATIONSHIP_STATS_TRACKER_KEY, relationshipStatsNbt);
        NbtCompound taskQueueNbt = new NbtCompound();
        this.taskQueue.writeNbt(taskQueueNbt);
        nbt.put(TASK_QUEUE_KEY, taskQueueNbt);
        NbtCompound demonstrationNbt = new NbtCompound();
        this.demonstrationStore.writeNbt(demonstrationNbt);
        nbt.put(DEMONSTRATION_STORE_KEY, demonstrationNbt);
        NbtCompound longTermGoalNbt = new NbtCompound();
        this.longTermGoalManager.writeNbt(longTermGoalNbt);
        nbt.put(LONG_TERM_GOAL_MANAGER_KEY, longTermGoalNbt);
        NbtCompound personalityEvolutionNbt = new NbtCompound();
        this.personalityEvolution.writeNbt(personalityEvolutionNbt);
        nbt.put(PERSONALITY_EVOLUTION_KEY, personalityEvolutionNbt);
        // Emotion NBT serialization
        NbtCompound emotionNbt = new NbtCompound();
        this.emotionNbtSerializer.captureFullState(this.emotionController);
        this.emotionNbtSerializer.writeNbt(emotionNbt, this.emotionController);
        this.emotionNbtSerializer.writeFullEmotionNbt(emotionNbt);
        nbt.put("EmotionState", emotionNbt);
        // Confidence & Mastery NBT serialization
        NbtCompound confidenceNbt = new NbtCompound();
        this.confidenceNbtSerializer.writeNbt(confidenceNbt, this.confidenceTracker);
        this.confidenceNbtSerializer.writeMasteryNbt(confidenceNbt, this.masteryTracker);
        nbt.put("ConfidenceState", confidenceNbt);
        NbtCompound emotionLearningNbt = new NbtCompound();
        ensureBrainForNbt().getEmotionLearningModifier().writeNbt(emotionLearningNbt);
        nbt.put(EMOTION_LEARNING_MODIFIER_KEY, emotionLearningNbt);
        NbtCompound relationshipLearningNbt = new NbtCompound();
        ensureBrainForNbt().getRelationshipLearningModifier().writeNbt(relationshipLearningNbt);
        nbt.put(RELATIONSHIP_LEARNING_MODIFIER_KEY, relationshipLearningNbt);
        NbtCompound dialogueEvolutionNbt = new NbtCompound();
        ensureBrainForNbt().getDialogueSkillEvolutionManager().writeNbt(dialogueEvolutionNbt);
        nbt.put(DIALOGUE_SKILL_EVOLUTION_MANAGER_KEY, dialogueEvolutionNbt);
        NbtCompound dialogueSkillLibraryNbt = new NbtCompound();
        ensureBrainForNbt().getDialogueSkillLibrary().saveToNbt(dialogueSkillLibraryNbt);
        nbt.put(DIALOGUE_SKILL_LIBRARY_KEY, dialogueSkillLibraryNbt);
        NbtCompound autoCurriculumNbt = ensureBrainForNbt().getAutoCurriculum().writeNbt();
        nbt.put(AUTO_CURRICULUM_KEY, autoCurriculumNbt);
        NbtCompound selfVerifierNbt = new NbtCompound();
        ensureBrainForNbt().getSelfVerifier().writeNbt(selfVerifierNbt);
        nbt.put(SELF_VERIFIER_KEY, selfVerifierNbt);
        NbtCompound codeGeneratorNbt = new NbtCompound();
        ensureBrainForNbt().getCodeGenerator().writeNbt(codeGeneratorNbt);
        nbt.put(CODE_GENERATOR_KEY, codeGeneratorNbt);
        this.companionDiary.writeNbt(nbt);
        NbtCompound petSystemNbt = new NbtCompound();
        this.companionPetSystem.writeNbt(petSystemNbt);
        nbt.put(COMPANION_PET_SYSTEM_KEY, petSystemNbt);
        NbtCompound trendAnalyzerNbt = new NbtCompound();
        this.observationTrendAnalyzer.writeNbt(trendAnalyzerNbt);
        nbt.put(OBSERVATION_TREND_ANALYZER_KEY, trendAnalyzerNbt);
        NbtCompound learningSystemNbt = new NbtCompound();
        this.learningSystemManager.writeNbt(learningSystemNbt);
        nbt.put(LEARNING_SYSTEM_MANAGER_KEY, learningSystemNbt);
        ensureBrainForNbt().writeAdaptiveV6Nbt(nbt);
        ensureBrainForNbt().getAutonomousActivityController().writeNbt(nbt);
        ensureBrainForNbt().getObservationReportHandler().writeNbt(nbt);
        ensureBrainForNbt().getGatherController().writeNbt(nbt);
        NbtCompound inventoryNbt = new NbtCompound();
        this.inventoryController.writeNbt(inventoryNbt);
        nbt.put("CompanionInventory", inventoryNbt);
        syncCompanionInventoryFromController();
        NbtCompound companionInventoryHolderNbt = new NbtCompound();
        this.companionInventory.writeNbt(companionInventoryHolderNbt);
        nbt.put(COMPANION_INVENTORY_HOLDER_KEY, companionInventoryHolderNbt);
        NbtCompound buildObservationNbt = new NbtCompound();
        this.buildObservationLearner.writeNbt(buildObservationNbt);
        nbt.put(BUILD_OBSERVATION_LEARNER_KEY, buildObservationNbt);
        NbtCompound signMemoNbt = new NbtCompound();
        this.signMemoPlacer.writeNbt(signMemoNbt);
        nbt.put(SIGN_MEMO_PLACER_KEY, signMemoNbt);
        NbtCompound mapCreatorNbt = new NbtCompound();
        this.companionMapCreator.writeNbt(mapCreatorNbt);
        nbt.put(COMPANION_MAP_CREATOR_KEY, mapCreatorNbt);
        NbtCompound soloMissionNbt = new NbtCompound();
        this.soloMissionController.writeNbt(soloMissionNbt);
        nbt.put(SOLO_MISSION_CONTROLLER_KEY, soloMissionNbt);
        nbt.put(BUILD_CONTROLLER_STATE_KEY, ensureBrainForNbt().getBuildController().serializePausedBuildToNbt());
        nbt.put(BUILD_CONTROLLER_LEARNING_KEY, ensureBrainForNbt().getBuildController().serializeBuildLearningToNbt());
        NbtCompound digControllerNbt = new NbtCompound();
        ensureBrainForNbt().getDigController().writeNbt(digControllerNbt);
        nbt.put(DIG_CONTROLLER_STATE_KEY, digControllerNbt);
        NbtCompound prohibitionNbt = new NbtCompound();
        this.prohibitionRegistry.writeNbt(prohibitionNbt);
        nbt.put(PROHIBITION_REGISTRY_KEY, prohibitionNbt);
        // MemoryFacade persistence (promises, item ledger, skill stats, failure atlas, preferences, routes, reflections)
        if (this.brainV2 != null && this.brainV2.memoryFacade() != null) {
            NbtCompound memoryFacadeNbt = new NbtCompound();
            this.brainV2.memoryFacade().writeNbt(memoryFacadeNbt);
            nbt.put(MEMORY_FACADE_KEY, memoryFacadeNbt);
        }
        nbt.putBoolean(SIT_CONTROLLER_SITTING_KEY, this.sitController.isSitting());
        // Hunger system persistence
        nbt.putInt(FOOD_LEVEL_KEY, this.foodLevel);
        nbt.putDouble(FOOD_SATURATION_KEY, this.foodSaturation);
        nbt.putDouble(FOOD_EXHAUSTION_KEY, this.foodExhaustionLevel);
        nbt.putInt(FOOD_TICK_TIMER_KEY, this.foodTickTimer);
        if (this.lastDeathPos != null) {
            nbt.putInt(LAST_DEATH_X_KEY, this.lastDeathPos.getX());
            nbt.putInt(LAST_DEATH_Y_KEY, this.lastDeathPos.getY());
            nbt.putInt(LAST_DEATH_Z_KEY, this.lastDeathPos.getZ());
        }
        nbt.putString(LAST_DEATH_CAUSE_KEY, this.lastDeathCause);
        nbt.putLong(LAST_DEATH_TICK_KEY, this.lastDeathTick);
        nbt.putBoolean(PENDING_DEATH_RECOVERY_KEY, this.pendingDeathRecovery);
        nbt.putBoolean(PENDING_RESPAWN_ANNOUNCEMENT_KEY, this.pendingRespawnAnnouncement);
        nbt.putInt(DEATH_CAUSE_REPEAT_COUNT_KEY, this.deathCauseRepeatCount);
        // Experience system persistence
        nbt.putInt("ExperienceXp", this.experienceSystem.getTotalXp());
        // Kill tracker persistence
        NbtCompound killsNbt = new NbtCompound();
        for (var entry : this.killTracker.snapshot().entrySet()) {
            killsNbt.putInt(entry.getKey(), entry.getValue());
        }
        nbt.put("KillTracker", killsNbt);
        // TutorialManager persistence
        NbtCompound tutorialNbt = new NbtCompound();
        this.tutorialManager.writeNbt(tutorialNbt);
        nbt.put("TutorialManager", tutorialNbt);
        // SkillExperienceSystem persistence
        nbt.put("SkillExperienceSystem", this.skillExperienceSystem.toNbt());
        // ── Wired nbt orphan save ──────────────────────────────
        try { this.dataBackupManager.backupIfDue(nbt); } catch (Exception e) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("DataBackupManager save failed", e); }
        try { this.dataStatisticsCollector.measureSections(nbt); } catch (Exception e) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("DataStatisticsCollector save failed", e); }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        // Migrate NBT schema FIRST, before any data is read
        try { this.nbtMigrationManager.migrate(nbt); } catch (Exception e) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("NbtMigrationManager migrate (pre-read) failed", e); }
        super.readCustomDataFromNbt(nbt);
        if (nbt.containsUuid(OWNER_UUID_KEY)) {
            this.ownerUuid = nbt.getUuid(OWNER_UUID_KEY);
        }
        if (nbt.containsUuid(ACTIVATION_PLAYER_UUID_KEY)) {
            this.activationPlayerUuid = nbt.getUuid(ACTIVATION_PLAYER_UUID_KEY);
        }
        this.activationTicks = SafeNbtReader.getIntOrDefault(nbt, ACTIVATION_TICKS_KEY, 0);
        this.firstLineSent = SafeNbtReader.getBoolOrDefault(nbt, FIRST_LINE_SENT_KEY, false);
        this.firstContactComplete = SafeNbtReader.getBoolOrDefault(nbt, FIRST_CONTACT_COMPLETE_KEY, false);
        this.behaviorSettings.setCurrentDirective(
            SafeNbtReader.getEnumOrDefault(nbt, DIRECTIVE_KEY, CompanionDirective.class, CompanionDirective.FOLLOW_PLAYER));
        this.behaviorSettings.setTalkativeness(
            SafeNbtReader.getEnumOrDefault(nbt, TALKATIVENESS_KEY, Talkativeness.class, Talkativeness.MEDIUM));
        this.behaviorSettings.setAggression(
            SafeNbtReader.getEnumOrDefault(nbt, AGGRESSION_KEY, AggressionLevel.class, AggressionLevel.BALANCED));
        this.behaviorSettings.setAutonomy(
            SafeNbtReader.getEnumOrDefault(nbt, AUTONOMY_KEY, AutonomyLevel.class, AutonomyLevel.BALANCED));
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
        this.behaviorSettings.setRequestedInventoryStorageCategory(nbt.getString(REQUESTED_INVENTORY_STORAGE_CATEGORY_KEY));
        this.behaviorSettings.setRequestedInventoryStorageReason(nbt.getString(REQUESTED_INVENTORY_STORAGE_REASON_KEY));
        this.behaviorSettings.setRequestedInventoryStorageTarget(nbt.getString(REQUESTED_INVENTORY_STORAGE_TARGET_KEY));
        this.behaviorSettings.setRequestedCraftAction(nbt.getString(REQUESTED_CRAFT_ACTION_KEY));
        this.behaviorSettings.setRequestedCraftTarget(nbt.getString(REQUESTED_CRAFT_TARGET_KEY));
        this.behaviorSettings.setRequestedFarmingAction(nbt.getString(REQUESTED_FARMING_ACTION_KEY));
        this.behaviorSettings.setRequestedFarmingTarget(nbt.getString(REQUESTED_FARMING_TARGET_KEY));
        this.behaviorSettings.setRequestedFarmingReplant(nbt.getBoolean(REQUESTED_FARMING_REPLANT_KEY));
        this.behaviorSettings.setRequestedRecoveryMode(nbt.getString(REQUESTED_RECOVERY_MODE_KEY));
        this.behaviorSettings.setRequestedCombatTarget(nbt.getString(REQUESTED_COMBAT_TARGET_KEY));
        this.behaviorSettings.setRequestedCombatNearbyOnly(nbt.getBoolean(REQUESTED_COMBAT_NEARBY_ONLY_KEY));
        this.behaviorSettings.setRequestedCombatItem(nbt.getString(REQUESTED_COMBAT_ITEM_KEY));
        this.behaviorSettings.setRequestedCombatPower(nbt.getString(REQUESTED_COMBAT_POWER_KEY));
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
            this.memorySystem.readNbt(SafeNbtReader.getCompoundOrEmpty(nbt, MEMORY_SYSTEM_KEY));
        }
        if (nbt.contains(CONVERSATION_HISTORY_KEY)) {
            try {
                this.conversationHistory.readNbt(SafeNbtReader.getCompoundOrEmpty(nbt, CONVERSATION_HISTORY_KEY));
            } catch (Exception e) {
                dev.aicompanion.mod.AiCompanionMod.LOGGER.warn("Failed to load conversation history from NBT", e);
            }
        }
        if (nbt.contains(HABIT_ANALYZER_KEY)) {
            this.habitAnalyzer.readNbt(SafeNbtReader.getCompoundOrEmpty(nbt, HABIT_ANALYZER_KEY));
        }
        if (nbt.contains(PLAYER_PREFERENCE_MODEL_KEY)) {
            this.playerPreferenceModel.readNbt(SafeNbtReader.getCompoundOrEmpty(nbt, PLAYER_PREFERENCE_MODEL_KEY));
        }
        if (nbt.contains(LEARNING_EPISODE_TRACKER_KEY)) {
            this.learningEpisodeTracker.readNbt(SafeNbtReader.getCompoundOrEmpty(nbt, LEARNING_EPISODE_TRACKER_KEY));
        }
        if (nbt.contains(POST_TASK_SATISFACTION_TRACKER_KEY)) {
            this.postTaskSatisfactionTracker.readNbt(SafeNbtReader.getCompoundOrEmpty(nbt, POST_TASK_SATISFACTION_TRACKER_KEY));
        }
        if (nbt.contains(RELATIONSHIP_STATE_KEY)) {
            this.relationshipState.readNbt(SafeNbtReader.getCompoundOrEmpty(nbt, RELATIONSHIP_STATE_KEY));
        }
        if (nbt.contains(RELATIONSHIP_STATS_TRACKER_KEY)) {
            this.relationshipStatsTracker.readNbt(SafeNbtReader.getCompoundOrEmpty(nbt, RELATIONSHIP_STATS_TRACKER_KEY));
        }
        if (nbt.contains(TASK_QUEUE_KEY)) {
            this.taskQueue.readNbt(SafeNbtReader.getCompoundOrEmpty(nbt, TASK_QUEUE_KEY));
        }
        if (nbt.contains(DEMONSTRATION_STORE_KEY)) {
            this.demonstrationStore.readNbt(SafeNbtReader.getCompoundOrEmpty(nbt, DEMONSTRATION_STORE_KEY));
        }
        if (nbt.contains(LONG_TERM_GOAL_MANAGER_KEY)) {
            this.longTermGoalManager.readNbt(SafeNbtReader.getCompoundOrEmpty(nbt, LONG_TERM_GOAL_MANAGER_KEY));
        }
        if (nbt.contains(PERSONALITY_EVOLUTION_KEY)) {
            this.personalityEvolution.readNbt(nbt.getCompound(PERSONALITY_EVOLUTION_KEY));
            this.personalityType = this.personalityEvolution.dominantTendency(this.personalityType);
        }
        // Emotion NBT deserialization
        if (nbt.contains("EmotionState")) {
            NbtCompound emotionNbt = nbt.getCompound("EmotionState");
            EmotionNbtSerializer.EmotionSnapshot snapshot = this.emotionNbtSerializer.readNbt(emotionNbt);
            this.emotionController.restore(snapshot.state(), snapshot.startTick());
        }
        // Confidence & Mastery NBT deserialization
        if (nbt.contains("ConfidenceState")) {
            NbtCompound confidenceNbt = nbt.getCompound("ConfidenceState");
            this.confidenceNbtSerializer.readNbt(confidenceNbt, this.confidenceTracker);
            this.confidenceNbtSerializer.readMasteryNbt(confidenceNbt, this.masteryTracker);
        }
        if (nbt.contains(EMOTION_LEARNING_MODIFIER_KEY)) {
            ensureBrainForNbt().getEmotionLearningModifier().readNbt(nbt.getCompound(EMOTION_LEARNING_MODIFIER_KEY));
        }
        if (nbt.contains(RELATIONSHIP_LEARNING_MODIFIER_KEY)) {
            ensureBrainForNbt().getRelationshipLearningModifier().readNbt(nbt.getCompound(RELATIONSHIP_LEARNING_MODIFIER_KEY));
        }
        if (nbt.contains(DIALOGUE_SKILL_EVOLUTION_MANAGER_KEY)) {
            ensureBrainForNbt().getDialogueSkillEvolutionManager().readNbt(nbt.getCompound(DIALOGUE_SKILL_EVOLUTION_MANAGER_KEY));
        }
        if (nbt.contains(DIALOGUE_SKILL_LIBRARY_KEY)) {
            ensureBrainForNbt().getDialogueSkillLibrary().loadFromNbt(nbt.getCompound(DIALOGUE_SKILL_LIBRARY_KEY));
        }
        if (nbt.contains(AUTO_CURRICULUM_KEY)) {
            ensureBrainForNbt().getAutoCurriculum().readNbt(nbt.getCompound(AUTO_CURRICULUM_KEY));
        }
        if (nbt.contains(SELF_VERIFIER_KEY)) {
            ensureBrainForNbt().getSelfVerifier().readNbt(nbt.getCompound(SELF_VERIFIER_KEY));
        }
        if (nbt.contains(CODE_GENERATOR_KEY)) {
            ensureBrainForNbt().getCodeGenerator().readNbt(nbt.getCompound(CODE_GENERATOR_KEY));
        }
        if (nbt.contains(COMPANION_DIARY_KEY)) {
            this.companionDiary.readNbt(nbt);
        }
        if (nbt.contains(COMPANION_PET_SYSTEM_KEY)) {
            this.companionPetSystem.readNbt(nbt.getCompound(COMPANION_PET_SYSTEM_KEY));
        }
        if (nbt.contains(OBSERVATION_TREND_ANALYZER_KEY)) {
            this.observationTrendAnalyzer.readNbt(nbt.getCompound(OBSERVATION_TREND_ANALYZER_KEY));
        }
        if (nbt.contains(LEARNING_SYSTEM_MANAGER_KEY)) {
            this.learningSystemManager.readNbt(nbt.getCompound(LEARNING_SYSTEM_MANAGER_KEY));
        }
        ensureBrainForNbt().readAdaptiveV6Nbt(nbt);
        ensureBrainForNbt().getAutonomousActivityController().readNbt(nbt);
        ensureBrainForNbt().getObservationReportHandler().readNbt(nbt);
        ensureBrainForNbt().getGatherController().readNbt(nbt);
        if (nbt.contains("CompanionInventory")) {
            this.inventoryController.readNbt(nbt.getCompound("CompanionInventory"));
        }
        if (nbt.contains(COMPANION_INVENTORY_HOLDER_KEY)) {
            this.companionInventory.readNbt(nbt.getCompound(COMPANION_INVENTORY_HOLDER_KEY));
            syncControllerFromCompanionInventory();
        }
        if (nbt.contains(BUILD_OBSERVATION_LEARNER_KEY)) {
            this.buildObservationLearner.readNbt(nbt.getCompound(BUILD_OBSERVATION_LEARNER_KEY));
        }
        if (nbt.contains(SIGN_MEMO_PLACER_KEY)) {
            this.signMemoPlacer.readNbt(nbt.getCompound(SIGN_MEMO_PLACER_KEY));
        }
        if (nbt.contains(COMPANION_MAP_CREATOR_KEY)) {
            this.companionMapCreator.readNbt(nbt.getCompound(COMPANION_MAP_CREATOR_KEY));
        }
        if (nbt.contains(SOLO_MISSION_CONTROLLER_KEY)) {
            this.soloMissionController.readNbt(nbt.getCompound(SOLO_MISSION_CONTROLLER_KEY));
        }
        if (nbt.contains(BUILD_CONTROLLER_STATE_KEY)) {
            ensureBrainForNbt().getBuildController().deserializePausedBuildFromNbt(nbt.getCompound(BUILD_CONTROLLER_STATE_KEY));
        }
        if (nbt.contains(BUILD_CONTROLLER_LEARNING_KEY)) {
            ensureBrainForNbt().getBuildController().deserializeBuildLearningFromNbt(nbt.getCompound(BUILD_CONTROLLER_LEARNING_KEY));
        }
        if (nbt.contains(DIG_CONTROLLER_STATE_KEY)) {
            ensureBrainForNbt().getDigController().readNbt(nbt.getCompound(DIG_CONTROLLER_STATE_KEY));
        }
        if (nbt.contains("CustomNameString")) {
            this.setCustomName(Text.literal(nbt.getString("CustomNameString")));
        }
        if (nbt.contains(PROHIBITION_REGISTRY_KEY)) {
            this.prohibitionRegistry.readNbt(nbt.getCompound(PROHIBITION_REGISTRY_KEY));
        }
        // MemoryFacade persistence restore (deferred if facade not yet initialized)
        if (nbt.contains(MEMORY_FACADE_KEY) && this.brainV2 != null) {
            this.brainV2.loadFacadeNbt(nbt.getCompound(MEMORY_FACADE_KEY));
        }
        if (nbt.contains(SIT_CONTROLLER_SITTING_KEY) && nbt.getBoolean(SIT_CONTROLLER_SITTING_KEY)) {
            this.sitController.sit();
        }
        // Hunger system persistence
        if (nbt.contains(FOOD_LEVEL_KEY)) {
            this.foodLevel = nbt.getInt(FOOD_LEVEL_KEY);
        }
        if (nbt.contains(FOOD_SATURATION_KEY)) {
            this.foodSaturation = nbt.getDouble(FOOD_SATURATION_KEY);
        }
        if (nbt.contains(FOOD_EXHAUSTION_KEY)) {
            this.foodExhaustionLevel = nbt.getDouble(FOOD_EXHAUSTION_KEY);
        }
        if (nbt.contains(FOOD_TICK_TIMER_KEY)) {
            this.foodTickTimer = nbt.getInt(FOOD_TICK_TIMER_KEY);
        }
        if (nbt.contains(LAST_DEATH_X_KEY) && nbt.contains(LAST_DEATH_Y_KEY) && nbt.contains(LAST_DEATH_Z_KEY)) {
            this.lastDeathPos = new BlockPos(
                nbt.getInt(LAST_DEATH_X_KEY),
                nbt.getInt(LAST_DEATH_Y_KEY),
                nbt.getInt(LAST_DEATH_Z_KEY)
            );
        } else {
            this.lastDeathPos = null;
        }
        if (nbt.contains(LAST_DEATH_CAUSE_KEY)) {
            this.lastDeathCause = nbt.getString(LAST_DEATH_CAUSE_KEY);
        }
        if (nbt.contains(LAST_DEATH_TICK_KEY)) {
            this.lastDeathTick = nbt.getLong(LAST_DEATH_TICK_KEY);
        }
        if (nbt.contains(PENDING_DEATH_RECOVERY_KEY)) {
            this.pendingDeathRecovery = nbt.getBoolean(PENDING_DEATH_RECOVERY_KEY);
        }
        if (nbt.contains(PENDING_RESPAWN_ANNOUNCEMENT_KEY)) {
            this.pendingRespawnAnnouncement = nbt.getBoolean(PENDING_RESPAWN_ANNOUNCEMENT_KEY);
        }
        if (nbt.contains(DEATH_CAUSE_REPEAT_COUNT_KEY)) {
            this.deathCauseRepeatCount = nbt.getInt(DEATH_CAUSE_REPEAT_COUNT_KEY);
        }
        // Experience system restore
        if (nbt.contains("ExperienceXp")) {
            this.experienceSystem.reset();
            this.experienceSystem.addXp(nbt.getInt("ExperienceXp"));
        }
        // Kill tracker restore
        if (nbt.contains("KillTracker")) {
            this.killTracker.clear();
            NbtCompound killsNbt = nbt.getCompound("KillTracker");
            for (String key : killsNbt.getKeys()) {
                int count = killsNbt.getInt(key);
                for (int i = 0; i < count; i++) {
                    this.killTracker.record(key);
                }
            }
        }
        // TutorialManager restore
        if (nbt.contains("TutorialManager")) {
            this.tutorialManager.readNbt(nbt.getCompound("TutorialManager"));
        }
        // SkillExperienceSystem restore
        if (nbt.contains("SkillExperienceSystem")) {
            this.skillExperienceSystem.loadNbt(nbt.getCompound("SkillExperienceSystem"));
        }
        // R2-L5: Ensure name tag is visible after loading from NBT when first contact is complete
        if (this.firstContactComplete && this.hasCustomName()) {
            this.setCustomNameVisible(true);
        }
        // ── Wired nbt orphan load ──────────────────────────────
        try { this.dataVersionMigrator.migrate(nbt); } catch (Exception e) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("DataVersionMigrator load failed", e); }
        try { dev.aicompanion.mod.nbt.DataIntegrityChecker.check(nbt); } catch (Exception e) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("DataIntegrityChecker load failed", e); }
        try { this.nbtSchemaValidator.validate(nbt); } catch (Exception e) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("NbtSchemaValidator load failed", e); }
        // nbtMigrationManager.migrate() is called at the TOP of this method (before data read) — not duplicated here
        try { this.dataStatisticsCollector.measureSections(nbt); } catch (Exception e) { dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("DataStatisticsCollector load failed", e); }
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

    @Override
    public boolean canPickUpLoot() {
        return true;
    }

    // CRITICAL 4: Pick up nearby items from ground
    private static final double ITEM_PICKUP_RADIUS = 2.0D;
    private long lastItemPickupTick = Long.MIN_VALUE;

    private void tickItemPickup() {
        if (!(this.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        long currentTick = serverWorld.getTime();
        if (currentTick - this.lastItemPickupTick < 4L) {
            return;
        }
        java.util.List<ItemEntity> nearbyItems = serverWorld.getEntitiesByClass(
            ItemEntity.class,
            this.getBoundingBox().expand(ITEM_PICKUP_RADIUS),
            item -> item.isAlive() && !item.getStack().isEmpty()
        );
        for (ItemEntity itemEntity : nearbyItems) {
            ItemStack stack = itemEntity.getStack().copy();
            String itemId = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
            if (this.prohibitionRegistry.isProhibited("PICKUP", itemId)) {
                continue;
            }
            this.inventoryController.add(stack);
            itemEntity.discard();
            this.playSound(SoundEvents.ENTITY_ITEM_PICKUP, 0.2F,
                ((this.getRandom().nextFloat() - this.getRandom().nextFloat()) * 0.7F + 1.0F) * 2.0F);
            this.lastItemPickupTick = currentTick;
        }
    }

    private void tickPortalFollowing() {
        if (!(this.getWorld() instanceof ServerWorld currentWorld)) {
            return;
        }
        ServerPlayerEntity owner = this.getOwnerPlayer();
        if (owner == null) {
            return;
        }
        // V5: do not teleport across dimensions. Hold position and wait for a normal rejoin path.
        if (owner.getWorld() != currentWorld) {
            this.getNavigation().stop();
            this.behaviorSettings.setLastWorkCycleSummary("follow:portal_wait");
        }
    }

    private void tickDeathRecovery() {
        if (!(this.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        if (this.pendingRespawnAnnouncement) {
            this.pendingRespawnAnnouncement = false;
            // Reset emotion state on respawn
            this.emotionResetHandler.onRest(this.emotionController);
            String respawnMessage = ResponseTemplateLoader.get("death.respawned", "dialogue:death:respawned");
            updateDeathRecoveryStatus("death:respawned", respawnMessage, true);
            if (!this.lastDeathCause.isBlank()) {
                String causeMessage = ResponseTemplateLoader.get(
                    "death.cause_report",
                    "dialogue:death:cause=" + this.lastDeathCause + ":repeat=" + this.deathCauseRepeatCount
                );
                updateDeathRecoveryStatus("death:cause=" + this.lastDeathCause, causeMessage, true);
            }
            applyDeathStrategyAdjustment();
        }
        if (!this.pendingDeathRecovery) {
            return;
        }
        if (this.lastDeathPos == null) {
            this.pendingDeathRecovery = false;
            String message = ResponseTemplateLoader.get("death.location_unknown", "dialogue:death:location_unknown");
            updateDeathRecoveryStatus("death:location_unknown", message, true);
            return;
        }
        double distanceToDeath = this.squaredDistanceTo(this.lastDeathPos.getX() + 0.5D, this.lastDeathPos.getY(), this.lastDeathPos.getZ() + 0.5D);
        if (distanceToDeath > DEATH_RECOVERY_ITEM_SCAN_RANGE * DEATH_RECOVERY_ITEM_SCAN_RANGE) {
            this.getNavigation().startMovingTo(
                this.lastDeathPos.getX() + 0.5D,
                this.lastDeathPos.getY(),
                this.lastDeathPos.getZ() + 0.5D,
                DEATH_RECOVERY_NAVIGATION_SPEED
            );
            String message = ResponseTemplateLoader.get("death.returning", "dialogue:death:returning");
            updateDeathRecoveryStatus("death:returning", message, false);
            return;
        }
        List<HostileEntity> visibleHostiles = serverWorld.getEntitiesByClass(
            HostileEntity.class,
            new Box(this.lastDeathPos).expand(DEATH_RECOVERY_HOSTILE_SCAN_RANGE),
            hostile -> hostile.isAlive() && this.canSee(hostile)
        );
        if (!visibleHostiles.isEmpty()) {
            HostileEntity nearestHostile = visibleHostiles.stream()
                .min(Comparator.comparingDouble(this::squaredDistanceTo))
                .orElse(visibleHostiles.getFirst());
            double healthRatio = this.getMaxHealth() <= 0.0D ? 1.0D : this.getHealth() / this.getMaxHealth();
            if (healthRatio >= 0.45D) {
                this.behaviorSettings.setCurrentDirective(CompanionDirective.COMBAT_SUPPORT);
                this.behaviorSettings.setRequestedCombatTarget("hostile");
                this.behaviorSettings.setRequestedCombatNearbyOnly(true);
                this.setTarget(nearestHostile);
                this.getNavigation().startMovingTo(nearestHostile, DEATH_RECOVERY_NAVIGATION_SPEED);
            } else {
                this.getNavigation().stop();
            }
            String message = ResponseTemplateLoader.get("death.danger_at_death", "dialogue:death:danger_at_death");
            updateDeathRecoveryStatus("death:danger_at_death", message, true);
            return;
        }
        List<ItemEntity> droppedItems = serverWorld.getEntitiesByClass(
            ItemEntity.class,
            new Box(this.lastDeathPos).expand(DEATH_RECOVERY_ITEM_SCAN_RANGE),
            item -> item.isAlive() && !item.getStack().isEmpty()
        );
        if (!droppedItems.isEmpty()) {
            ItemEntity nearestDrop = droppedItems.stream()
                .min(Comparator.comparingDouble(this::squaredDistanceTo))
                .orElse(droppedItems.getFirst());
            if (this.squaredDistanceTo(nearestDrop) > ITEM_PICKUP_RADIUS * ITEM_PICKUP_RADIUS) {
                this.getNavigation().startMovingTo(nearestDrop, DEATH_RECOVERY_NAVIGATION_SPEED);
                updateDeathRecoveryStatus("death:recovering_items", "", false);
                return;
            }
            updateDeathRecoveryStatus("death:recovering_items", "", false);
            return;
        }
        this.pendingDeathRecovery = false;
        this.lastDeathPos = null;
        String recoveredMessage = ResponseTemplateLoader.get("death.items_recovered", "dialogue:death:items_recovered");
        updateDeathRecoveryStatus("death:items_recovered", recoveredMessage, true);
    }

    private void applyDeathStrategyAdjustment() {
        if (this.deathCauseRepeatCount < 2) {
            return;
        }
        String strategyMessage = ResponseTemplateLoader.get("death.strategy_change", "dialogue:death:strategy_change");
        if (this.lastDeathCause.contains("lava") || this.lastDeathCause.contains("fire")) {
            this.behaviorSettings.setRequestedRecoveryMode("avoid_fire");
        } else if (this.lastDeathCause.contains("fall")) {
            this.behaviorSettings.setRequestedMovementModifier("modifier.careful");
        } else if (this.lastDeathCause.contains("creeper") || this.lastDeathCause.contains("explode")) {
            this.behaviorSettings.setRequestedCombatItem("bow");
        }
        updateDeathRecoveryStatus("death:strategy_change", strategyMessage, true);
    }

    private void updateDeathRecoveryStatus(String summaryCode, String message, boolean notifyOwner) {
        if (summaryCode != null && !summaryCode.isBlank()) {
            this.behaviorSettings.setLastWorkCycleSummary(summaryCode);
        }
        if (message == null || message.isBlank()) {
            return;
        }
        this.behaviorSettings.setLastDialogueReply(message);
        if (!notifyOwner) {
            return;
        }
        ServerPlayerEntity owner = this.getOwnerPlayer();
        if (owner == null) {
            return;
        }
        if (dev.aicompanion.mod.util.StatusCodeBuilder.isStatusCode(message)) {
            return;
        }
        owner.sendMessage(Text.literal("<" + this.getDisplayName().getString() + "> " + message), false);
    }

    private String normalizeDeathCauseToken(String deathCause) {
        String normalized = deathCause == null ? "unknown" : deathCause.trim().toLowerCase(java.util.Locale.ROOT);
        if (normalized.contains("lava") || normalized.contains("fire")) {
            return "fire";
        }
        if (normalized.contains("fall")) {
            return "fall";
        }
        if (normalized.contains("creeper") || normalized.contains("explode")) {
            return "creeper";
        }
        if (normalized.contains("drown") || normalized.contains("water")) {
            return "water";
        }
        return normalized.isBlank() ? "unknown" : normalized;
    }

    private void tickVehicleBoarding() {
        if (this.hasVehicle()) {
            return;
        }
        ServerPlayerEntity owner = this.getOwnerPlayer();
        if (owner == null || !owner.hasVehicle()) {
            return;
        }
        net.minecraft.entity.Entity vehicle = owner.getVehicle();
        if (!(vehicle instanceof BoatEntity) && !(vehicle instanceof AbstractMinecartEntity)) {
            return;
        }
        if (this.squaredDistanceTo(vehicle) > 36.0D) {
            return;
        }
        // Board the vehicle if it has room (boats have 2 passengers max)
        if (vehicle.getPassengerList().size() < 2) {
            this.startRiding(vehicle);
        }
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (!(player instanceof ServerPlayerEntity serverPlayer)) {
            return super.interactMob(player, hand);
        }

        // Only the owner can interact
        if (!serverPlayer.getUuid().equals(this.ownerUuid)) {
            return super.interactMob(player, hand);
        }

        // Vehicle boarding: owner is in a boat/minecart, right-click companion to board
        if (player.hasVehicle()) {
            net.minecraft.entity.Entity vehicle = player.getVehicle();
            if ((vehicle instanceof BoatEntity || vehicle instanceof AbstractMinecartEntity)
                && vehicle.getPassengerList().size() < 2
                && !this.hasVehicle()) {
                this.startRiding(vehicle);
                return ActionResult.SUCCESS;
            }
        }

        // Item transfer: if player is holding an item, give it to companion
        ItemStack heldStack = player.getStackInHand(hand);
        if (!heldStack.isEmpty()) {
            ItemStack toInsert = heldStack.copy();
            this.inventoryController.add(toInsert);
            heldStack.setCount(0);
            this.playSound(SoundEvents.ENTITY_ITEM_PICKUP, 0.4F,
                ((this.getRandom().nextFloat() - this.getRandom().nextFloat()) * 0.7F + 1.0F) * 2.0F);

            // Show what was received
            String itemName = toInsert.getName().getString();
            serverPlayer.sendMessage(Text.literal("<" + this.getDisplayName().getString() + "> "
                + itemName + " " + toInsert.getCount() + "개 받았어!"), false);
            return ActionResult.SUCCESS;
        }

        // Empty hand + sneaking: show inventory summary
        if (player.isSneaking()) {
            var counts = this.inventoryController.snapshotStoredItemCounts();
            if (counts.isEmpty()) {
                serverPlayer.sendMessage(Text.literal("<" + this.getDisplayName().getString() + "> 인벤토리가 비어있어."), false);
            } else {
                StringBuilder sb = new StringBuilder();
                sb.append("[인벤토리] ");
                int shown = 0;
                for (var entry : counts.entrySet()) {
                    if (shown > 0) sb.append(", ");
                    sb.append(entry.getKey()).append(" x").append(entry.getValue());
                    shown++;
                    if (shown >= 10) {
                        int remaining = counts.size() - shown;
                        if (remaining > 0) sb.append(" 외 ").append(remaining).append("종");
                        break;
                    }
                }
                sb.append(" (빈칸: ").append(this.inventoryController.estimatedFreeCapacity()).append(")");
                serverPlayer.sendMessage(Text.literal("<" + this.getDisplayName().getString() + "> " + sb), false);
            }
            return ActionResult.SUCCESS;
        }

        return super.interactMob(player, hand);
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

    public PlayerConversationHistory getConversationHistory() {
        return this.conversationHistory;
    }

    // ── Wired orphan getters ──────────────────────────────
    public dev.aicompanion.mod.nbt.CompanionDataManager getCompanionDataManager() { return this.companionDataManager; }
    public dev.aicompanion.mod.nbt.DataVersionMigrator getDataVersionMigrator() { return this.dataVersionMigrator; }
    public dev.aicompanion.mod.nbt.DataBackupManager getDataBackupManager() { return this.dataBackupManager; }
    public dev.aicompanion.mod.nbt.DataCleanupScheduler getDataCleanupScheduler() { return this.dataCleanupScheduler; }
    public dev.aicompanion.mod.nbt.DataStatisticsCollector getDataStatisticsCollector() { return this.dataStatisticsCollector; }
    public dev.aicompanion.mod.nbt.NbtMigrationManager getNbtMigrationManager() { return this.nbtMigrationManager; }
    public dev.aicompanion.mod.nbt.NbtSchemaValidator getNbtSchemaValidator() { return this.nbtSchemaValidator; }
    public dev.aicompanion.mod.multiplayer.MultiplayerCombatCoordinator getMultiplayerCombatCoordinator() { return this.multiplayerCombatCoordinator; }
    public dev.aicompanion.mod.storage.StorageController getStorageController() { return this.storageController; }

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

    public RelationshipStatsTracker getRelationshipStatsTracker() {
        return this.relationshipStatsTracker;
    }

    /**
     * Returns the V2 canonical brain orchestrator.
     * This is now the SOLE brain — V1 brain no longer ticks.
     */
    public dev.aicompanion.mod.ai.CompanionBrainV2 getBrainV2() {
        return this.brainV2;
    }

    /**
     * Returns the lifecycle manager for death/respawn state tracking.
     */
    public CompanionLifecycleManager getLifecycleManager() {
        return this.lifecycleManager;
    }

    public CompanionTaskQueue getTaskQueue() {
        return this.taskQueue;
    }

    public DemonstrationStore getDemonstrationStore() {
        return this.demonstrationStore;
    }

    public EmotionController getEmotionController() {
        return this.emotionController;
    }

    public ConfidenceTracker getConfidenceTracker() {
        return this.confidenceTracker;
    }

    public MasteryTracker getMasteryTracker() {
        return this.masteryTracker;
    }

    public LearningSystemManager getLearningSystemManager() {
        return this.learningSystemManager;
    }

    public LongTermGoalManager getLongTermGoalManager() {
        return this.longTermGoalManager;
    }

    public InventoryController getInventoryController() {
        return this.inventoryController;
    }

    public CompanionInventoryHolder.DefaultCompanionInventory getCompanionInventory() {
        syncCompanionInventoryFromController();
        return this.companionInventory;
    }

    /**
     * Schedules the companion for dismissal after the given number of ticks.
     * During the countdown, the tick method will decrement and remove the entity.
     */
    public void scheduleDismiss(int ticks) {
        this.dismissCountdown = Math.max(1, ticks);
    }

    public BuildObservationLearner getBuildObservationLearner() {
        return this.buildObservationLearner;
    }

    public SignMemoPlacer getSignMemoPlacer() {
        return this.signMemoPlacer;
    }

    public CompanionMapCreator getCompanionMapCreator() {
        return this.companionMapCreator;
    }

    public SoloMissionController getSoloMissionController() {
        return this.soloMissionController;
    }

    public PlayerProhibitionRegistry getProhibitionRegistry() {
        return this.prohibitionRegistry;
    }

    public CompanionSitController getSitController() {
        return this.sitController;
    }

    public PersonalityType getPersonalityType() {
        return this.personalityType;
    }

    public PersonalityType getOperationalPersonalityType() {
        return this.personalityEvolution.dominantTendency(this.personalityType);
    }

    public void setPersonalityType(PersonalityType type) {
        this.personalityType = type;
    }

    /** Lazy-initialise V1 brain on first access. V1 is never ticked; V2 is sole runtime authority. */
    private CompanionBrain ensureBrainForNbt() {
        if (this.brain == null) { this.brain = new CompanionBrain(); }
        return this.brain;
    }

    public CompanionBrain getCompanionBrain() {
        return ensureBrainForNbt();
    }

    public CompanionBrain getCompanionBrainDirect() {
        return ensureBrainForNbt();
    }

    public CompanionStatusData getStatusData() {
        return this.statusData;
    }

    public CompanionDiary getCompanionDiary() {
        return this.companionDiary;
    }

    public CompanionPetSystem getCompanionPetSystem() {
        return this.companionPetSystem;
    }

    public ObservationTrendAnalyzer getObservationTrendAnalyzer() {
        return this.observationTrendAnalyzer;
    }

    public DialogueThrottle getDialogueThrottle() {
        return this.dialogueThrottle;
    }

    public dev.aicompanion.mod.tutorial.TutorialManager getTutorialManager() {
        return this.tutorialManager;
    }

    public dev.aicompanion.mod.memory.SkillExperienceSystem getSkillExperienceSystem() {
        return this.skillExperienceSystem;
    }

    public dev.aicompanion.mod.relationship.GiftSystem getGiftSystem() {
        return this.giftSystem;
    }

    public CompanionDamageTracker getCompanionDamageTracker() {
        return this.damageTracker;
    }

    public CompanionKillTracker getKillTracker() {
        return this.killTracker;
    }

    public CompanionExperienceSystem getExperienceSystem() {
        return this.experienceSystem;
    }

    public CompanionWaveController getWaveController() {
        return this.waveController;
    }

    public CompanionPointController getPointController() {
        return this.pointController;
    }

    /** Delegates to {@link CompanionSkinSelector} for personality-based texture path. */
    public String getSkinTexturePath() {
        return CompanionSkinSelector.texturePath(this.personalityType);
    }

    /** Delegates to {@link CompanionToolSelector} for situation-based tool recommendation. */
    public String selectToolForSituation(String situation) {
        return CompanionToolSelector.selectTool(situation);
    }

    /** Delegates to {@link CompanionArmorEquipper} to check if armor should be replaced. */
    public boolean shouldReplaceArmor(String currentMaterial, String candidateMaterial) {
        return CompanionArmorEquipper.shouldReplace(currentMaterial, candidateMaterial);
    }

    /** Delegates to {@link CompanionTeleportHelper} for distance-based teleport checks. */
    public boolean shouldTeleportToOwner(double distance) {
        return CompanionTeleportHelper.shouldTeleport(distance);
    }

    /** Delegates to {@link CompanionFoodConsumer} for hunger threshold checks. */
    public boolean shouldEatNow() {
        double healthPercent = (this.getHealth() / this.getMaxHealth()) * 100.0D;
        return CompanionFoodConsumer.shouldEat(healthPercent);
    }

    /** Delegates to {@link StatusCodeTranslator} for human-readable status translation. */
    public String translateStatusCode(String code) {
        return StatusCodeTranslator.toTranslationKey(code);
    }

    private void syncCompanionInventoryFromController() {
        this.companionInventory.replaceFromItemCounts(this.inventoryController.snapshotStoredItemCounts());
    }

    private void syncControllerFromCompanionInventory() {
        this.inventoryController.replaceStoredItemCounts(this.companionInventory.snapshotItemCounts());
    }

    public boolean isInCombat() {
        return this.getAttacking() != null;
    }

    public void recordPersonalityExperience(String category, long tick) {
        String normalized = category == null ? "" : category.trim().toLowerCase(java.util.Locale.ROOT);
        switch (normalized) {
            case "combat" -> this.personalityEvolution.recordCombat();
            case "explore", "exploration" -> this.personalityEvolution.recordExploration();
            case "command" -> this.personalityEvolution.recordCommand();
            default -> this.personalityEvolution.recordExperience(normalized);
        }
        // Award XP for the action category
        try {
            int xp = CompanionExperienceSystem.xpForAction(normalized);
            this.experienceSystem.addXp(xp);
        } catch (Exception exception) {
            dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("Failed to award XP for action: {}", normalized, exception);
        }
        this.personalityEvolution.evaluateEvolution(this.personalityType).ifPresent(this::setPersonalityType);
        String growthStatus = this.personalityEvolution.growthStatus(this.personalityType);
        if (!growthStatus.isBlank()) {
            this.memorySystem.record(
                dev.aicompanion.mod.memory.MemoryEventType.OBSERVATION,
                growthStatus,
                1,
                tick,
                this.getBlockPos()
            );
        }
    }

    public PersonalityEvolution getPersonalityEvolution() {
        return this.personalityEvolution;
    }

    public long getCompanionAge() {
        return this.age;
    }

    public String getEmotionStatusCode() {
        return "emotion:" + this.emotionController.getCurrent().name().toLowerCase(java.util.Locale.ROOT);
    }

    public String getPersonalityStatusCode() {
        return "personality:" + this.personalityType.name().toLowerCase(java.util.Locale.ROOT);
    }

    public boolean isIdle() {
        CompanionDirective directive = this.behaviorSettings.getCurrentDirective();
        return directive == CompanionDirective.FOLLOW_PLAYER || directive == CompanionDirective.OBSERVE_WORLD;
    }

    public boolean isFatigued() {
        return this.behaviorSettings.getLastWorkCycleSummary().startsWith("fatigue:");
    }

    public net.minecraft.util.Formatting getEmotionColor(dev.aicompanion.mod.ai.emotion.EmotionState state) {
        if (state == null) return net.minecraft.util.Formatting.WHITE;
        return switch (state) {
            case HAPPY -> net.minecraft.util.Formatting.GREEN;
            case EXCITED -> net.minecraft.util.Formatting.GOLD;
            case AFRAID -> net.minecraft.util.Formatting.RED;
            case ALERT -> net.minecraft.util.Formatting.YELLOW;
            case SAD -> net.minecraft.util.Formatting.GRAY;
            default -> net.minecraft.util.Formatting.WHITE;
        };
    }

    public static Text formatDisplayName(Text name, dev.aicompanion.mod.ai.emotion.EmotionState state) {
        if (name == null || state == null) return name;
        net.minecraft.util.Formatting color = switch (state) {
            case HAPPY -> net.minecraft.util.Formatting.GREEN;
            case EXCITED -> net.minecraft.util.Formatting.GOLD;
            case AFRAID -> net.minecraft.util.Formatting.RED;
            case ALERT -> net.minecraft.util.Formatting.YELLOW;
            case SAD -> net.minecraft.util.Formatting.GRAY;
            default -> net.minecraft.util.Formatting.WHITE;
        };
        return name.copy().formatted(color);
    }

    // ── R2-M8: Companion hurt/death/fall sounds (player-equivalent) ──────

    @Override
    protected net.minecraft.sound.SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_PLAYER_HURT;
    }

    @Override
    protected net.minecraft.sound.SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_PLAYER_DEATH;
    }

    @Override
    protected net.minecraft.sound.SoundEvent getAmbientSound() {
        return null; // Players don't make ambient sounds
    }

    @Override
    public LivingEntity.FallSounds getFallSounds() {
        return new LivingEntity.FallSounds(SoundEvents.ENTITY_PLAYER_SMALL_FALL, SoundEvents.ENTITY_PLAYER_BIG_FALL);
    }

    // ── Drowning: companion can drown like a player ──────────────────────
    // canBreatheInWater() defaults to false in LivingEntity, which is correct.
    // getMaxAir() defaults to 300 in LivingEntity, which equals 15 seconds.
    // No overrides needed - MobEntity/LivingEntity already provides player-equivalent drowning.

    // ── Hunger system methods ──────────────────────────────────────────

    public int getFoodLevel() {
        return this.foodLevel;
    }

    public double getFoodSaturation() {
        return this.foodSaturation;
    }

    public void addFood(int food, double saturation) {
        this.foodLevel = Math.min(20, this.foodLevel + food);
        this.foodSaturation = Math.min(this.foodLevel, this.foodSaturation + saturation);
    }

    public static int getFoodNutrition(String itemId) {
        return switch (itemId) {
            case "bread" -> 5;
            case "cooked_beef", "cooked_mutton" -> 8;
            case "cooked_porkchop" -> 8;
            case "cooked_chicken" -> 6;
            case "cooked_salmon", "cooked_cod" -> 6;
            case "baked_potato" -> 5;
            case "golden_apple" -> 4;
            case "enchanted_golden_apple" -> 4;
            case "apple" -> 4;
            case "carrot", "melon_slice" -> 2;
            case "cookie" -> 2;
            case "sweet_berries" -> 2;
            case "potato" -> 1;
            case "dried_kelp" -> 1;
            default -> 1;
        };
    }

    public static double getFoodSaturation(String itemId) {
        return switch (itemId) {
            case "cooked_beef", "cooked_porkchop" -> 12.8D;
            case "cooked_mutton" -> 9.6D;
            case "golden_apple", "enchanted_golden_apple" -> 9.6D;
            case "cooked_chicken", "cooked_salmon" -> 7.2D;
            case "bread", "baked_potato" -> 6.0D;
            case "cooked_cod" -> 6.0D;
            case "apple" -> 2.4D;
            case "carrot" -> 3.6D;
            case "melon_slice" -> 1.2D;
            case "sweet_berries" -> 0.4D;
            case "cookie" -> 0.4D;
            default -> 0.6D;
        };
    }

    public boolean canSprint() {
        return this.foodLevel > 6;
    }

    private void tickHunger() {
        if (this.getWorld().isClient()) {
            return;
        }
        // Sprinting exhaustion: +0.1 per meter moved while sprinting
        if (this.isSprinting()) {
            Vec3d velocity = this.getVelocity();
            double horizontalDistance = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
            this.foodExhaustionLevel += horizontalDistance * 0.1D;
        }

        // Exhaustion accumulates from actions, drains saturation then food
        if (this.foodExhaustionLevel >= 4.0D) {
            this.foodExhaustionLevel -= 4.0D;
            if (this.foodSaturation > 0.0D) {
                this.foodSaturation = Math.max(0.0D, this.foodSaturation - 1.0D);
            } else {
                this.foodLevel = Math.max(0, this.foodLevel - 1);
            }
        }

        // Can't sprint when food <= 6
        if (this.foodLevel <= 6) {
            this.setSprinting(false);
        }

        this.foodTickTimer++;

        // Natural health regen when food >= 18 (like player, Java Edition)
        if (this.foodLevel >= 18 && this.getHealth() < this.getMaxHealth()) {
            if (this.foodTickTimer >= 80) {
                this.heal(1.0F);
                if (this.foodSaturation > 0.0D) {
                    this.foodSaturation = Math.max(0.0D, this.foodSaturation - 0.75D);
                } else {
                    this.foodLevel--;
                }
                this.foodTickTimer = 0;
            }
        } else {
            this.foodTickTimer = 0;
        }

        // Starvation damage when food is 0
        if (this.foodLevel <= 0 && this.age % 80 == 0) {
            if (this.getHealth() > 1.0F) {
                this.damage((ServerWorld) this.getWorld(),
                    this.getDamageSources().starve(), 1.0F);
            }
        }
    }

    /**
     * Add exhaustion from actions (attacking, jumping, sprinting, etc.).
     * When exhaustion >= 4.0, saturation or food level is drained.
     */
    public void addExhaustion(double amount) {
        this.foodExhaustionLevel += amount;
    }

    @Override
    public void jump() {
        super.jump();
        // Jumping exhaustion: 0.05 normally, 0.2 while sprinting
        if (this.isSprinting()) {
            this.addExhaustion(0.2D);
        } else {
            this.addExhaustion(0.05D);
        }
    }

    private void emitWorkCycleSoundIfNeeded() {
        String summary = this.behaviorSettings.getLastWorkCycleSummary();
        if (summary == null || summary.isBlank() || summary.equals(this.lastAudibleWorkSummary)) {
            return;
        }
        this.lastAudibleWorkSummary = summary;
        if (summary.startsWith("combat:")) {
            return;
        }
        if (summary.contains("build") || summary.contains("place")) {
            playBlockPlaceSound(this.getBlockPos());
            return;
        }
        if (summary.contains("dig") || summary.contains("mine") || summary.contains("break")) {
            playBlockBreakSound(this.getBlockPos());
        }
    }

    public void playBlockPlaceSound(BlockPos pos) {
        BlockPos resolved = pos == null ? this.getBlockPos() : pos;
        net.minecraft.sound.BlockSoundGroup soundGroup = this.getWorld().getBlockState(resolved).getSoundGroup();
        this.playSound(soundGroup.getPlaceSound(), (float) (soundGroup.getVolume() * 0.8D), soundGroup.getPitch());
    }

    public void playBlockBreakSound(BlockPos pos) {
        BlockPos resolved = pos == null ? this.getBlockPos() : pos;
        net.minecraft.sound.BlockSoundGroup soundGroup = this.getWorld().getBlockState(resolved).getSoundGroup();
        this.playSound(soundGroup.getBreakSound(), (float) (soundGroup.getVolume() * 0.8D), soundGroup.getPitch());
    }
}
