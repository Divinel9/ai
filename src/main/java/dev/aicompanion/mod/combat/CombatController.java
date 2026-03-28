package dev.aicompanion.mod.combat;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.util.StatusCodeBuilder;
import dev.aicompanion.mod.ai.confidence.ConfidenceBehaviorModifier;
import dev.aicompanion.mod.ai.confidence.ConfidenceCombatDecision;
import dev.aicompanion.mod.ai.confidence.MasteryStatusEmitter;
import dev.aicompanion.mod.ai.confidence.MasteryTracker;
import dev.aicompanion.mod.ai.personality.PersonalityCombatBias;
import dev.aicompanion.mod.ai.personality.PersonalityRiskThreshold;
import dev.aicompanion.mod.behavior.AggressionLevel;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.dialogue.skill.Skill;
import dev.aicompanion.mod.dialogue.skill.SkillContext;
import dev.aicompanion.mod.dialogue.skill.SkillLibrary;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import dev.aicompanion.mod.combat.strategy.AdaptiveCombatStyle;
import dev.aicompanion.mod.combat.strategy.CombatAIIntegrator;
import dev.aicompanion.mod.combat.strategy.CombatCommunication;
import dev.aicompanion.mod.combat.strategy.CombatDisengageDecision;
import dev.aicompanion.mod.combat.strategy.CombatItemUsage;
import dev.aicompanion.mod.combat.strategy.BossLootPredictor;
import dev.aicompanion.mod.combat.strategy.BossPhaseTracker;
import dev.aicompanion.mod.combat.strategy.DefensiveStrategy;
import dev.aicompanion.mod.combat.strategy.ElderGuardianStrategy;
import dev.aicompanion.mod.combat.strategy.EnderDragonStrategy;
import dev.aicompanion.mod.combat.strategy.EnvironmentCombat;
import dev.aicompanion.mod.combat.strategy.EvasionStrategy;
import dev.aicompanion.mod.combat.strategy.GroupFormationManager;
import dev.aicompanion.mod.combat.strategy.LureCombatStrategy;
import dev.aicompanion.mod.combat.strategy.MobSpecificStrategy;
import dev.aicompanion.mod.combat.strategy.MultiTargetCombat;
import dev.aicompanion.mod.combat.strategy.PostCombatBehavior;
import dev.aicompanion.mod.combat.strategy.TerrainCombatStrategy;
import dev.aicompanion.mod.combat.strategy.TargetPrioritizer;
import dev.aicompanion.mod.combat.strategy.TeamCombatStrategy;
import dev.aicompanion.mod.combat.strategy.WardenStrategy;
import dev.aicompanion.mod.combat.strategy.WitherBossStrategy;
import dev.aicompanion.mod.combat.strategy.WeaponSelector;
import dev.aicompanion.mod.combat.strategy.CombatInventoryManager;
import dev.aicompanion.mod.combat.strategy.CombatStatsTracker;
import dev.aicompanion.mod.combat.strategy.CombatExperienceTracker;
import dev.aicompanion.mod.entity.CompanionFollowOwnerGoal;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.observation.SoundDetectionSystem;
import dev.aicompanion.mod.task.command.CompanionCommand;
import dev.aicompanion.mod.observation.threat.CombatThreatScorer;
import dev.aicompanion.mod.voice.CombatVoiceTrigger;
import dev.aicompanion.mod.voice.VoiceEmotionTone;
import java.util.ArrayDeque;
import net.minecraft.util.math.Box;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.phase.Phase;
import net.minecraft.entity.boss.dragon.phase.PhaseType;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.mob.WitchEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.entity.projectile.WitherSkullEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.item.ArrowItem;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.TridentItem;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.world.RaycastContext;

public final class CombatController {
    private static final double SCAN_RANGE = CombatTargeting.NEARBY_TARGET_RANGE;
    private static final double COMBAT_SIGHT_RANGE = 24.0D;
    private static final double COMBAT_FOV_DEGREES = 120.0D;
    private static final double COMBAT_HALF_FOV_DEGREES = COMBAT_FOV_DEGREES / 2.0D;
    private static final double DARK_LIGHT_THRESHOLD = 4.0D;
    private static final double DARK_SIGHT_MULTIPLIER = 0.5D;
    private static final double INVISIBLE_SIGHT_MULTIPLIER = 0.5D;
    private static final double UNDERWATER_SIGHT_RANGE = 8.0D;
    private static final double NETHER_SIGHT_RANGE = 16.0D;
    private static final double SOUL_SAND_SIGHT_RANGE = 12.0D;
    private static final double HEIGHT_ADVANTAGE_BLOCKS = 3.0D;
    private static final double HEIGHT_SIGHT_BONUS = 1.2D;
    private static final double VISIBLE_TARGET_BONUS = 50.0D;
    private static final double HEAVY_ARMOR_THREAT_BONUS = 30.0D;
    private static final double COMBAT_RESUME_RANGE = 16.0D;
    private static final long ALERT_AFTER_HIT_TICKS = 60L;
    private static final long ALERT_MODE_DURATION_TICKS = 200L;
    private static final long LOST_TARGET_SEARCH_TICKS = 100L;
    private static final long SEARCH_TIMEOUT_TICKS = 100L;
    private static final long POST_COMBAT_SCAN_TICKS = 40L;
    private static final double POST_COMBAT_SCAN_STEP_DEGREES = 18.0D;
    private static final double SOUND_TURN_STEP_DEGREES = 36.0D;
    private static final long SOUND_MEMORY_TICKS = 600L;
    private static final int MAX_RECENT_SOUNDS = 10;
    private static final int HIGH_CONFIDENCE_COUNT = 3;
    private static final int LOW_CONFIDENCE_COUNT = 1;
    private static final double SOUND_APPROACH_MAX_DIST = 10.0D;
    private static final double ALERT_SPEED_MULTIPLIER = 0.6D;
    private static final double LAST_SEEN_ARRIVE_DIST = 3.0D;
    private static final double LOST_TARGET_SEARCH_RADIUS = 8.0D;
    private static final int MOB_SWARM_THRESHOLD = 3;
    private static final double NIGHT_BASE_SCAN_RANGE = SCAN_RANGE;
    private static final double ATTACK_REACH = 3.5D;
    private static final double THREAT_SPACING_BUFFER = 0.75D;
    private static final double CLOSE_REENGAGE_RANGE = 4.25D;
    private static final double CLOSE_REPOSITION_RANGE = 5.25D;
    private static final double CLOSE_VERTICAL_REPOSITION_RANGE = 6.0D;
    private static final double CLOSE_REPOSITION_OFFSET = 1.75D;
    private static final double MAX_VERTICAL_REPOSITION_DELTA = 2.6D;
    private static final String MODIFIER_FAST = "modifier.fast";
    private static final String MODIFIER_SLOW = "modifier.slow";
    private static final String MODIFIER_CAREFUL = "modifier.careful";
    private static final double FAST_ENGAGEMENT_DISTANCE_ADJUSTMENT = -0.35D;
    private static final double SLOW_ENGAGEMENT_DISTANCE_ADJUSTMENT = 0.25D;
    private static final double CAREFUL_ENGAGEMENT_DISTANCE_ADJUSTMENT = 0.65D;
    private static final double FAST_REENGAGE_RANGE_ADJUSTMENT = 0.45D;
    private static final double SLOW_REENGAGE_RANGE_ADJUSTMENT = -0.2D;
    private static final double CAREFUL_REENGAGE_RANGE_ADJUSTMENT = -0.45D;
    private static final double FAST_PURSUIT_RANGE_MULTIPLIER = 1.15D;
    private static final double SLOW_PURSUIT_RANGE_MULTIPLIER = 0.92D;
    private static final double CAREFUL_PURSUIT_RANGE_MULTIPLIER = 0.82D;
    private static final double FAST_SAFE_ENGAGE_SCAN_RANGE_MULTIPLIER = 1.12D;
    private static final double SLOW_SAFE_ENGAGE_SCAN_RANGE_MULTIPLIER = 0.95D;
    private static final double CAREFUL_SAFE_ENGAGE_SCAN_RANGE_MULTIPLIER = 0.85D;
    private static final double FAST_OWNER_THREAT_RANGE_MULTIPLIER = 1.1D;
    private static final double SLOW_OWNER_THREAT_RANGE_MULTIPLIER = 0.96D;
    private static final double CAREFUL_OWNER_THREAT_RANGE_MULTIPLIER = 0.9D;
    private static final double FAST_CREEPER_DANGER_RANGE_MULTIPLIER = 0.92D;
    private static final double SLOW_CREEPER_DANGER_RANGE_MULTIPLIER = 1.06D;
    private static final double CAREFUL_CREEPER_DANGER_RANGE_MULTIPLIER = 1.18D;
    private static final double FAST_RETREAT_THRESHOLD_ADJUSTMENT = -0.03D;
    private static final double SLOW_RETREAT_THRESHOLD_ADJUSTMENT = 0.02D;
    private static final double CAREFUL_RETREAT_THRESHOLD_ADJUSTMENT = 0.05D;
    private static final double FAST_CROWD_PRESSURE_THRESHOLD_ADJUSTMENT = 1.5D;
    private static final double SLOW_CROWD_PRESSURE_THRESHOLD_ADJUSTMENT = -0.5D;
    private static final double CAREFUL_CROWD_PRESSURE_THRESHOLD_ADJUSTMENT = -1.5D;
    private static final float FAST_OWNER_FRAGILITY_HEALTH_ADJUSTMENT = -1.0F;
    private static final float SLOW_OWNER_FRAGILITY_HEALTH_ADJUSTMENT = 0.5F;
    private static final float CAREFUL_OWNER_FRAGILITY_HEALTH_ADJUSTMENT = 1.5F;
    private static final float FAST_OWNER_CRITICAL_HEALTH_ADJUSTMENT = -0.75F;
    private static final float SLOW_OWNER_CRITICAL_HEALTH_ADJUSTMENT = 0.5F;
    private static final float CAREFUL_OWNER_CRITICAL_HEALTH_ADJUSTMENT = 1.25F;
    private static final double CONFIDENCE_TEMPO_WEIGHT = 0.35D;
    private static final double MASTERY_TEMPO_WEIGHT = 0.3D;
    private static final double READINESS_CONFIDENCE_WEIGHT = 0.3D;
    private static final double READINESS_PERSONALITY_WEIGHT = 0.2D;
    private static final double READINESS_MASTERY_WEIGHT = 0.2D;
    private static final double ATTACK_COOLDOWN_READY_PROGRESS = 0.98D;
    private static final double ARROW_DETECT_RANGE = 8.0D;
    private static final int CREEPER_SHIELD_FUSE_THRESHOLD = 20;
    private static final double CREEPER_FLEE_DISTANCE = 8.0D;
    private static final double CREEPER_SAFE_DISTANCE = 10.0D;
    private static final double CREEPER_DETECT_RANGE = 12.0D;
    private static final int MANUAL_ATTACK_COOLDOWN_TICKS = 12;
    private static final int WEAK_RANGED_CHARGE_TICKS = 5;
    private static final int MEDIUM_RANGED_CHARGE_TICKS = 10;
    private static final int STRONG_RANGED_CHARGE_TICKS = 20;
    private static final int CROSSBOW_RANGED_CHARGE_TICKS = 25;
    private static final int RECENT_SWING_FAILURE_TICKS = 40;
    private static final int RECENT_NAVIGATION_PRESSURE_TICKS = 40;
    private static final int RECENT_VERIFIED_HIT_RESET_TICKS = 24;
    private static final int CREEPER_VERIFIED_HIT_RESET_TICKS = 10;
    private static final int RANGED_VERIFIED_HIT_RESET_TICKS = 20;
    private static final int CLOSE_REPOSITION_COOLDOWN_TICKS = 10;
    private static final int CLOSE_OBSTRUCTION_REPOSITION_TICKS = 4;
    private static final int NO_TARGET_ABORT_TICKS = 20;
    private static final int LOST_TARGET_PURSUIT_ABORT_TICKS = 60;
    private static final int UNREACHABLE_ABORT_TICKS = 30;
    public static final double AGGRESSIVE_ATTACK_MODIFIER = 1.2D;
    public static final double DEFENSIVE_DEFENSE_MODIFIER = 1.3D;
    public static final double SUPPORT_HEAL_RANGE = 8.0D;
    private static final double SAFE_RETREAT_DIST = 2.0D;
    private static final double ENEMY_CLOSE_DIST = 5.0D;
    private static final float BASE_COMBAT_COOP_GAIN = 2.0F;
    private static final long IMMEDIATE_COMBAT_CALLOUT_COOLDOWN_TICKS = 20L;
    private static final long MIN_IMMEDIATE_COMBAT_CALLOUT_COOLDOWN_TICKS = 8L;
    private static final long MAX_IMMEDIATE_COMBAT_CALLOUT_COOLDOWN_TICKS = 60L;
    private static final int HELP_REQUEST_VISIBLE_HOSTILES = 3;
    private static final int HELP_REQUEST_VISIBLE_HOSTILES_MIN = 2;
    private static final int HELP_REQUEST_VISIBLE_HOSTILES_MAX = 5;
    private static final double OWNER_SUPPORT_REJOIN_DISTANCE = 2.0D;
    private static final int INTERRUPT_THRESHOLD_PER_MIN = 5;
    private static final String SUMMARY_SHIELD_BLOCK = "combat:shield:block";
    private static final String SUMMARY_SHIELD_DISABLED = "combat:shield:disabled";
    private static final String SUMMARY_SHIELD_RAISED = "combat:shield:raised";
    private static final String SUMMARY_ENGAGE = "combat:engage";
    private static final String SUMMARY_KILL = "combat:kill";
    private static final String SUMMARY_SEARCH = "combat:search";
    private static final String SUMMARY_PURSUIT = "combat:pursuit";
    private static final String SUMMARY_ABORT = "combat:abort";
    private static final String SUMMARY_RETREAT = "combat:retreat";
    private static final String SUMMARY_HELP_REQUEST = "combat:help_request";
    private static final String SUMMARY_OWNER_OUT_OF_SIGHT_SUPPORT = "combat:owner_out_of_sight_support";
    private static final String SUMMARY_SOUND_GENERIC = "combat:sound:generic";
    private static final String SUMMARY_SOUND_FOOTSTEP = "combat:sound:footstep";
    private static final String SUMMARY_SOUND_DANGER = "combat:sound:danger";
    private static final String SUMMARY_LOST_TARGET_SEARCH = "combat:lost_target:search";
    private static final String SUMMARY_LOST_TARGET_GONE = "combat:lost_target:gone";
    private static final String SUMMARY_CREEPER_REPOSITION = "combat:creeper:reposition";
    private static final String SUMMARY_CREEPER_RANGED_READY = "combat:creeper:ranged_ready";
    private static final String SUMMARY_CREEPER_RETREAT_PREFIX = "combat:creeper:retreat";
    private static final String SUMMARY_COOLDOWN_PREFIX = "combat:cooldown:progress=";
    private static final String DIALOGUE_COMBAT_RETREAT = "dialogue:combat:retreat";
    private static final String DIALOGUE_COMBAT_SOUND_GENERIC = "dialogue:combat:sound:generic";
    private static final String DIALOGUE_COMBAT_SOUND_FOOTSTEP = "dialogue:combat:sound:footstep";
    private static final String DIALOGUE_COMBAT_SOUND_DANGER = "dialogue:combat:sound:danger";
    private static final String DIALOGUE_COMBAT_LOST_TARGET_SEARCH = "dialogue:combat:lost_target:search";
    private static final String DIALOGUE_COMBAT_LOST_TARGET_GONE = "dialogue:combat:lost_target:gone";
    private static final String DIALOGUE_COMBAT_ENGAGE = "dialogue:combat:callout:engage";
    private static final String DIALOGUE_COMBAT_VICTORY = "dialogue:combat:callout:victory";
    private static final String DIALOGUE_COMBAT_SEARCH = "dialogue:combat:search";
    private static final String DIALOGUE_COMBAT_PURSUIT = "dialogue:combat:pursuit";
    private static final String DIALOGUE_COMBAT_ABORT = "dialogue:combat:abort";
    private static final String DIALOGUE_COMBAT_HELP_REQUEST = "dialogue:combat:help_request";
    private static final String DIALOGUE_COMBAT_OWNER_OUT_OF_SIGHT_SUPPORT = "dialogue:combat:owner_out_of_sight_support";
    private static final String DIALOGUE_SHIELD_DISABLED = "dialogue:combat:shield:disabled";
    private static final String DIALOGUE_SHIELD_BLOCK = "dialogue:combat:shield:block";
    private static final String DIALOGUE_SHIELD_RAISED = "dialogue:combat:shield:raised";
    private static final String DIALOGUE_CREEPER_REPOSITION = "dialogue:combat:creeper:reposition";
    private static final String DIALOGUE_CREEPER_RANGED_READY = "dialogue:combat:creeper:ranged_ready";
    private static final String DIALOGUE_CREEPER_RETREAT = "dialogue:combat:creeper:retreat";
    private static final String DIALOGUE_COOLDOWN_PREFIX = "dialogue:combat:cooldown:progress=";
    private static final String TEMPLATE_RETREAT = "combat.callout.retreat";
    private static final String TEMPLATE_SOUND_GENERIC = "combat.sound.generic";
    private static final String TEMPLATE_SOUND_FOOTSTEP = "combat.sound.footstep";
    private static final String TEMPLATE_SOUND_DANGER = "combat.sound.danger";
    private static final String TEMPLATE_LOST_TARGET_SEARCH = "combat.lost_target.search";
    private static final String TEMPLATE_LOST_TARGET_GONE = "combat.lost_target.gone";
    private static final String TEMPLATE_ENGAGE = "combat.callout.engage";
    private static final String TEMPLATE_VICTORY = "combat.callout.victory";
    private static final String TEMPLATE_SEARCH = "combat.callout.search";
    private static final String TEMPLATE_PURSUIT = "combat.callout.pursuit";
    private static final String TEMPLATE_ABORT = "combat.callout.abort";
    private static final String TEMPLATE_HELP_REQUEST = "combat.callout.help_request";
    private static final String TEMPLATE_OWNER_OUT_OF_SIGHT_SUPPORT = "combat.callout.owner_out_of_sight_support";
    private static final String TEMPLATE_SHIELD_DISABLED = "combat.callout.shield.disabled";
    private static final String TEMPLATE_SHIELD_BLOCK = "combat.callout.shield.block";
    private static final String TEMPLATE_SHIELD_RAISED = "combat.callout.shield.raised";
    private static final String TEMPLATE_COOLDOWN = "combat.callout.cooldown";
    private static final String TEMPLATE_CREEPER_RETREAT = "combat.callout.creeper.retreat";
    private static final String TEMPLATE_CREEPER_REPOSITION = "combat.callout.creeper.reposition";
    private static final String TEMPLATE_CREEPER_RANGED_READY = "combat.callout.creeper.ranged_ready";
    private static final String SUMMARY_NO_ARROWS = "combat:no_arrows";
    private static final String SUMMARY_TRIDENT_RECOVERY = "combat:trident:recover";
    private static final String SUMMARY_TRIDENT_LOST = "combat:trident:lost";
    private static final String SUMMARY_RANGED_CHARGE_PREFIX = "combat:ranged:charge:";
    private static final String SUMMARY_RANGED_FIRE_PREFIX = "combat:ranged:fire:";
    private static final double RANGED_PROJECTILE_SPEED = 2.8D;
    private static final double CROSSBOW_PROJECTILE_SPEED = 3.15D;
    private static final double TRIDENT_PROJECTILE_SPEED = 2.5D;
    private static final double RANGED_PROJECTILE_DIVERGENCE = 4.0D;
    private static final double TRIDENT_RECOVERY_RANGE = 24.0D;
    private static final double TRIDENT_THROW_RANGE = 8.0D;
    private final PersonalityCombatBias personalityCombatBias = new PersonalityCombatBias();
    private final PersonalityRiskThreshold personalityRiskThreshold = new PersonalityRiskThreshold();
    private final ConfidenceCombatDecision confidenceCombatDecision = new ConfidenceCombatDecision();
    private final ConfidenceBehaviorModifier confidenceBehaviorModifier = new ConfidenceBehaviorModifier();
    private final CombatAIIntegrator combatAIIntegrator = new CombatAIIntegrator();
    private final MultiTargetCombat multiTargetCombat = new MultiTargetCombat();
    private final CombatDisengageDecision combatDisengageDecision = new CombatDisengageDecision();
    private final AdaptiveCombatStyle adaptiveCombatStyle = new AdaptiveCombatStyle();
    private final CombatCommunication combatCommunication = new CombatCommunication();
    private final CombatItemUsage combatItemUsage = new CombatItemUsage();
    private final CombatInventoryManager combatInventoryManager = new CombatInventoryManager();
    private final CombatStatsTracker combatStatsTracker = new CombatStatsTracker();
    private final CombatExperienceTracker combatExperienceTracker = new CombatExperienceTracker();
    private final CombatThreatScorer combatThreatScorer = new CombatThreatScorer();
    private final DefensiveStrategy defensiveStrategy = new DefensiveStrategy();
    private final EvasionStrategy evasionStrategy = new EvasionStrategy();
    private final EnvironmentCombat environmentCombat = new EnvironmentCombat();
    private final ElderGuardianStrategy elderGuardianStrategy = new ElderGuardianStrategy();
    private final EnderDragonStrategy enderDragonStrategy = new EnderDragonStrategy();
    private final LureCombatStrategy lureCombatStrategy = new LureCombatStrategy();
    private final MobSpecificStrategy mobSpecificStrategy = new MobSpecificStrategy();
    private final PostCombatBehavior postCombatBehavior = new PostCombatBehavior();
    private final TerrainCombatStrategy terrainCombatStrategy = new TerrainCombatStrategy();
    private final TeamCombatStrategy teamCombatStrategy = new TeamCombatStrategy();
    private final TargetPrioritizer targetPrioritizer = new TargetPrioritizer();
    private final WardenStrategy wardenStrategy = new WardenStrategy();
    private final WitherBossStrategy witherBossStrategy = new WitherBossStrategy();
    private final WeaponSelector weaponSelector = new WeaponSelector();
    private final CombatVoiceTrigger combatVoiceTrigger = new CombatVoiceTrigger();
    private final CombatDialogueEmitter combatDialogueEmitter = new CombatDialogueEmitter();
    private final CombatModeTransitionEmitter combatModeTransitionEmitter = new CombatModeTransitionEmitter();
    private final CriticalDangerHandler criticalDangerHandler = new CriticalDangerHandler();
    private final CombatProgressReporter combatProgressReporter = new CombatProgressReporter();
    private final CombatVictoryEmitter combatVictoryEmitter = new CombatVictoryEmitter();
    private final CombatDefeatEmitter combatDefeatEmitter = new CombatDefeatEmitter();
    private final MasteryStatusEmitter masteryStatusEmitter = new MasteryStatusEmitter();
    private final SoundDetectionSystem soundDetectionSystem = new SoundDetectionSystem();
    private final Deque<SoundDetectionSystem.SoundEvent> recentSoundEvents = new ArrayDeque<>();

    // Integrated orphaned combat subsystems
    private final CombatFatigueTracker combatFatigueTracker = new CombatFatigueTracker();
    private final CombatDodgeController combatDodgeController = new CombatDodgeController();
    private final CombatFormationController combatFormationController = new CombatFormationController();
    private final CombatHealingController combatHealingController = new CombatHealingController();
    private final CombatPotionController combatPotionController = new CombatPotionController();
    private final CombatShieldController combatShieldController = new CombatShieldController();
    private final CombatAmbushDetector combatAmbushDetector = new CombatAmbushDetector();
    private final CombatTrapController combatTrapController = new CombatTrapController();
    private final CombatTerrainExploiter combatTerrainExploiter = new CombatTerrainExploiter();
    private final CombatEscortController combatEscortController = new CombatEscortController();
    private final CombatAllyCoordinator combatAllyCoordinator = new CombatAllyCoordinator();
    private final CombatItemPickupController combatItemPickupController = new CombatItemPickupController();
    private final CombatArenaDetector combatArenaDetector = new CombatArenaDetector();
    private final CombatComboTracker combatComboTracker = new CombatComboTracker();
    private final CombatPostAnalyzer combatPostAnalyzer = new CombatPostAnalyzer();
    private final CombatWeaponSwapController combatWeaponSwapController = new CombatWeaponSwapController();
    private final CombatRewardCalculator combatRewardCalculator = new CombatRewardCalculator();
    private final CombatSummaryGenerator combatSummaryGenerator = new CombatSummaryGenerator();
    private final CombatHighlightRecorder combatHighlightRecorder = new CombatHighlightRecorder();
    private final LootReportEmitter lootReportEmitter = new LootReportEmitter();
    private final BossLootPredictor bossLootPredictor = new BossLootPredictor();
    private final dev.aicompanion.mod.combat.skill.CombatSkillSelector combatSkillSelector = new dev.aicompanion.mod.combat.skill.CombatSkillSelector();
    private final CombatNarrationGenerator combatNarrationGenerator = new CombatNarrationGenerator();
    private final CreeperAlertEmitter creeperAlertEmitter = new CreeperAlertEmitter();
    private final NewEnemyReactionEmitter newEnemyReactionEmitter = new NewEnemyReactionEmitter();
    private final CombatExperienceBragger combatExperienceBragger = new CombatExperienceBragger();
    private final CombatSubsystemIntegrator combatSubsystemIntegrator = new CombatSubsystemIntegrator();
    private final ProtectionDialogueEmitter protectionDialogueEmitter = new ProtectionDialogueEmitter();
    private final java.util.Set<String> encounteredEnemyTypes = new java.util.HashSet<>();
    private final BossPhaseTracker bossPhaseTracker = new BossPhaseTracker();
    private final dev.aicompanion.mod.combat.strategy.BossPatternRecognizer bossPatternRecognizer = new dev.aicompanion.mod.combat.strategy.BossPatternRecognizer();
    private final dev.aicompanion.mod.combat.strategy.RangedCombatController rangedCombatController = new dev.aicompanion.mod.combat.strategy.RangedCombatController();
    private final dev.aicompanion.mod.combat.strategy.GroupFormationManager groupFormationManager = new dev.aicompanion.mod.combat.strategy.GroupFormationManager();
    private final dev.aicompanion.mod.combat.strategy.CombatRetreatPlanner combatRetreatPlanner = new dev.aicompanion.mod.combat.strategy.CombatRetreatPlanner();
    private final dev.aicompanion.mod.memory.CombatLearningEngine combatLearningEngine = new dev.aicompanion.mod.memory.CombatLearningEngine();
    // --- Wired orphan combat subsystems ---
    private final BossMobDetector bossMobDetector = new BossMobDetector();
    private final CombatAggroManager combatAggroManager = new CombatAggroManager();
    private final CombatAoeDamagePredictor combatAoeDamagePredictor = new CombatAoeDamagePredictor();
    private final CombatArmorEfficiencyCalc combatArmorEfficiencyCalc = new CombatArmorEfficiencyCalc();
    private final CombatBlockPlaceDefense combatBlockPlaceDefense = new CombatBlockPlaceDefense();
    private final CombatBossTimerDisplay combatBossTimerDisplay = new CombatBossTimerDisplay();
    private final CombatCaveSpecialist combatCaveSpecialist = new CombatCaveSpecialist();
    private final CombatCriticalHitDetector combatCriticalHitDetector = new CombatCriticalHitDetector();
    private final CombatDamageTypeAnalyzer combatDamageTypeAnalyzer = new CombatDamageTypeAnalyzer();
    private final CombatDeathAnalysis combatDeathAnalysis = new CombatDeathAnalysis();
    private final CombatDefensivePosture combatDefensivePosture = new CombatDefensivePosture();
    private final CombatEnchantmentAnalyzer combatEnchantmentAnalyzer = new CombatEnchantmentAnalyzer();
    private final CombatEndSpecialist combatEndSpecialist = new CombatEndSpecialist();
    private final CombatEnviroDamageTracker combatEnviroDamageTracker = new CombatEnviroDamageTracker();
    private final CombatFlankingDetector combatFlankingDetector = new CombatFlankingDetector();
    private final CombatFoodBuffManager combatFoodBuffManager = new CombatFoodBuffManager();
    private final CombatKillStreakTracker combatKillStreakTracker = new CombatKillStreakTracker();
    private final CombatLootPriority combatLootPriority = new CombatLootPriority();
    private final CombatMeleePatternAnalyzer combatMeleePatternAnalyzer = new CombatMeleePatternAnalyzer();
    private final CombatMinibossHandler combatMinibossHandler = new CombatMinibossHandler();
    private final CombatMobWeaknessDatabase combatMobWeaknessDatabase = new CombatMobWeaknessDatabase();
    private final CombatMountedCombat combatMountedCombat = new CombatMountedCombat();
    private final CombatNetherSpecialist combatNetherSpecialist = new CombatNetherSpecialist();
    private final CombatOceanSpecialist combatOceanSpecialist = new CombatOceanSpecialist();
    private final CombatParryController combatParryController = new CombatParryController();
    private final CombatPhantomCounter combatPhantomCounter = new CombatPhantomCounter();
    private final CombatPotionEffectTracker combatPotionEffectTracker = new CombatPotionEffectTracker();
    private final CombatPvEScorecard combatPvEScorecard = new CombatPvEScorecard();
    private final CombatRaidDefender combatRaidDefender = new CombatRaidDefender();
    private final CombatRangedAimAssist combatRangedAimAssist = new CombatRangedAimAssist();
    private final CombatReviveAssist combatReviveAssist = new CombatReviveAssist();
    private final CombatSiegeController combatSiegeController = new CombatSiegeController();
    private final CombatSoundCueDetector combatSoundCueDetector = new CombatSoundCueDetector();
    private final CombatSpawnPrediction combatSpawnPrediction = new CombatSpawnPrediction();
    private final CombatTacticalRetreat combatTacticalRetreat = new CombatTacticalRetreat();
    private final CombatTargetLockController combatTargetLockController = new CombatTargetLockController();
    private final CombatThreatLevelIndicator combatThreatLevelIndicator = new CombatThreatLevelIndicator();
    private final CombatUnderwaterCombat combatUnderwaterCombat = new CombatUnderwaterCombat();
    private final CombatVisibilityChecker combatVisibilityChecker = new CombatVisibilityChecker();
    private final CombatWeaponDurabilityAlert combatWeaponDurabilityAlert = new CombatWeaponDurabilityAlert();
    private long combatEngageStartTick = Long.MIN_VALUE;
    private double combatSessionDamageDealt;
    private double combatSessionDamageTaken;
    private int combatSessionKillCount;
    private int combatSubsystemTickCounter;

    private long lastRetreatTick;
    private long disengageUntilTick;
    private UUID lastTargetUuid;
    private String lastTargetTypeKey = "";
    private CombatMode lastCombatMode;
    private float lastObservedTargetHealth = Float.NaN;
    private int noTargetTicks;
    private int unreachableTicks;
    private long lastManualAttackTick;
    private long lastSwingFailureTick;
    private long lastNavigationPressureTick;
    private long lastVerifiedHitTick;
    private long lastCloseRepositionTick;
    private long lastWeaponSwapTick = Long.MIN_VALUE;
    private long rangedChargeStartedTick = Long.MIN_VALUE;
    private String lastCombatStrategySummary = "";
    private UUID rangedChargeTargetUuid;
    private String rangedChargeWeaponType = "";
    private CombatStance combatStance = CombatStance.DEFENSIVE;
    private int shieldBlockTicksRemaining;
    private int shieldCooldownTicks = 0;
    private double attackCooldownProgress = 1.0D;
    private static final int SHIELD_BLOCK_DURATION = 20;
    private static final int SHIELD_DISABLE_TICKS = 100; // 5 seconds, axe disables shield
    private String lastImmediateCombatCallout = "";
    private long lastImmediateCombatCalloutTick = Long.MIN_VALUE;
    private long lastProcessedPlayerCommandTick = Long.MIN_VALUE;
    private UUID savedCombatTargetUuid;
    private String savedCombatTargetTypeKey = "";
    private long savedCombatStateTick = Long.MIN_VALUE;
    private int combatInterruptCount;
    private long combatInterruptWindowStartTick = Long.MIN_VALUE;
    private UUID lastSeenTargetUuid;
    private BlockPos lastSeenTargetPos;
    private long lastSeenTargetTick = Long.MIN_VALUE;
    private long alertModeUntilTick = Long.MIN_VALUE;
    private String alertDirectionHint = "";
    private BlockPos alertApproxSource;
    private String lastSoundStatus = "sound:state=quiet";
    private long postCombatScanUntilTick = Long.MIN_VALUE;
    private boolean postCombatFinishExplicitCombat;
    private float combatStartHealth;

    /**
     * Called when the companion takes damage, to raise the shield if available.
     * If hit by an axe while blocking, the shield is disabled for 5 seconds (100 ticks).
     */
    public void onDamageTaken(CompanionEntity companion, net.minecraft.entity.damage.DamageSource source) {
        // Track damage taken for combat summary
        if (source != null) {
            this.combatSessionDamageTaken += source.getAttacker() != null ? 1.0D : 0.5D;
        }
        if (source != null && source.getAttacker() instanceof net.minecraft.entity.Entity attacker) {
            rotateTowardAttacker(companion, attacker);
            if (!companion.canSee(attacker)) {
                enterAlertMode(
                    companion,
                    attacker.getBlockPos(),
                    SUMMARY_SOUND_DANGER,
                    attacker instanceof ProjectileEntity ? "ranged" : "impact",
                    ALERT_AFTER_HIT_TICKS
                );
            }
        }
        // Check if hit by axe while shield is up — disables shield for 100 ticks
        if (this.shieldBlockTicksRemaining > 0 && source.getAttacker() instanceof net.minecraft.entity.LivingEntity attacker) {
            ItemStack attackerWeapon = attacker.getMainHandStack();
            if (attackerWeapon.getItem() instanceof net.minecraft.item.AxeItem) {
                this.shieldCooldownTicks = SHIELD_DISABLE_TICKS;
                this.shieldBlockTicksRemaining = 0;
                companion.clearActiveItem();
                companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_SHIELD_DISABLED);
                publishImmediateCombatCallout(companion, companion.getOwnerPlayer(), SUMMARY_SHIELD_DISABLED, true);
                return;
            }
        }
        if (this.shieldCooldownTicks > 0) {
            return; // Shield is on cooldown, cannot raise
        }
        if (companion.getOffHandStack().isOf(Items.SHIELD)) {
            this.shieldBlockTicksRemaining = SHIELD_BLOCK_DURATION;
            companion.setCurrentHand(Hand.OFF_HAND);
            if (companion.getOffHandStack().isDamageable()) {
                companion.getOffHandStack().damage(1, companion, EquipmentSlot.OFFHAND);
            }
            companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_SHIELD_BLOCK);
            publishImmediateCombatCallout(companion, companion.getOwnerPlayer(), SUMMARY_SHIELD_BLOCK, true);
        }
    }

    /** Backward-compatible overload for callers that don't provide a DamageSource. */
    public void onDamageTaken(CompanionEntity companion) {
        onDamageTaken(companion, companion.getDamageSources().generic());
    }

    public void tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null || companion.isInFirstContactSequence()) {
            return;
        }
        try {
            this.combatSubsystemIntegrator.tick(companion);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[CombatController] Swallowed exception", e);
        }

        // Tick shield cooldown (axe disable)
        if (this.shieldCooldownTicks > 0) {
            this.shieldCooldownTicks--;
        }
        // Tick shield block countdown
        if (this.shieldBlockTicksRemaining > 0) {
            this.shieldBlockTicksRemaining--;
            if (this.shieldBlockTicksRemaining <= 0) {
                companion.clearActiveItem();
            }
        }
        updateAttackCooldownProgress(companion);
        this.combatSubsystemTickCounter++;

        // Staggered tick: fatigue check every 20 ticks, group warning every 40 ticks
        if (this.combatSubsystemTickCounter % 20 == 0) {
            try {
                this.combatFatigueTracker.checkFatigue(companion.getWorld().getTime()).ifPresent(fatigueCode -> {
                    companion.getMemorySystem().record(
                        MemoryEventType.OBSERVATION,
                        fatigueCode,
                        2,
                        companion.getWorld().getTime(),
                        companion.getBlockPos()
                    );
                });
            } catch (Exception e) {
                AiCompanionMod.LOGGER.warn("CombatFatigueTracker tick failed", e);
            }
        }
        if (this.combatSubsystemTickCounter % 40 == 0 && companion.getWorld() instanceof ServerWorld serverWorld) {
            try {
                int nearbyCount = MobGroupDetector.countNearbyHostiles(serverWorld, companion.getPos(), SCAN_RANGE);
                if (MobGroupDetector.isGroupDanger(nearbyCount)) {
                    String groupWarning = MobGroupDetector.emitGroupWarning(nearbyCount, this.lastTargetTypeKey);
                    companion.getMemorySystem().record(
                        MemoryEventType.HAZARD,
                        groupWarning,
                        3,
                        companion.getWorld().getTime(),
                        companion.getBlockPos()
                    );
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.warn("MobGroupDetector tick failed", e);
            }
            // Boss pattern recording during boss fights
            try {
                if (companion.getTarget() instanceof net.minecraft.entity.boss.WitherEntity
                    || companion.getTarget() instanceof net.minecraft.entity.boss.dragon.EnderDragonEntity
                    || companion.getTarget() instanceof net.minecraft.entity.mob.WardenEntity) {
                    String bossPattern = companion.getTarget() instanceof net.minecraft.entity.boss.WitherEntity ? "boss.wither.attack"
                        : companion.getTarget() instanceof net.minecraft.entity.boss.dragon.EnderDragonEntity ? "boss.dragon.flight"
                        : "boss.warden.sonic";
                    this.bossPatternRecognizer.recordPattern(bossPattern, companion.getWorld().getTime());
                    this.bossPatternRecognizer.recordAttackTiming(companion.getWorld().getTime());
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("BossPatternRecognizer tick failed", e);
            }
            // Staggered combat subsystems: dodge, healing, weapon swap, escort, terrain
            try {
                this.combatDodgeController.tick(companion);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CombatDodgeController tick failed", e);
            }
            try {
                boolean bossPressure = companion.getTarget() instanceof WitherEntity
                    || companion.getTarget() instanceof EnderDragonEntity
                    || companion.getTarget() instanceof WardenEntity;
                boolean hasWitherOrDarkness = companion.hasStatusEffect(StatusEffects.WITHER)
                    || companion.hasStatusEffect(StatusEffects.DARKNESS);
                CombatHealingController.HealingPlan healingPlan = this.combatHealingController.plan(
                    companion.getHealth(), companion.getMaxHealth(),
                    bossPressure, hasWitherOrDarkness, 0, 0, 0, 0
                );
                if (healingPlan.shouldHeal()) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("combat:healing:" + healingPlan.summaryCode());
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CombatHealingController tick failed", e);
            }
            try {
                String currentWeapon = companion.getMainHandStack().isEmpty() ? "none"
                    : Registries.ITEM.getId(companion.getMainHandStack().getItem()).getPath();
                String hostileType = this.lastTargetTypeKey;
                double dist = companion.getTarget() != null ? companion.distanceTo(companion.getTarget()) : 0.0D;
                boolean canSee = companion.getTarget() != null && companion.canSee(companion.getTarget());
                this.combatWeaponSwapController.plan(
                    "", currentWeapon, hostileType, dist, canSee,
                    false, false, true, false, false, false,
                    this.lastWeaponSwapTick, companion.getWorld().getTime()
                );
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CombatWeaponSwapController tick failed", e);
            }
            try {
                this.combatEscortController.tick(companion);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CombatEscortController tick failed", e);
            }
            try {
                this.combatTerrainExploiter.tick(companion);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CombatTerrainExploiter tick failed", e);
            }
            // Arena detection and trap controller
            try {
                String arenaResult = this.combatArenaDetector.tick(companion);
                if (arenaResult != null && !arenaResult.isBlank()) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary(arenaResult);
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CombatArenaDetector tick failed", e);
            }
            try {
                String potionResult = this.combatPotionController.tick(companion);
                if (potionResult != null && !potionResult.isBlank()) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary(potionResult);
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CombatPotionController tick failed", e);
            }
            try {
                String trapResult = this.combatTrapController.tick(companion);
                if (trapResult != null && !trapResult.isBlank()) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary(trapResult);
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CombatTrapController tick failed", e);
            }
            // Orphan combat subsystem staggered ticks (rotate through 10 groups every 40 ticks)
            int combatOrphanSub = (int) Math.floorMod(this.combatSubsystemTickCounter / 40, 10);
            switch (combatOrphanSub) {
                case 0 -> {
                    try { this.bossMobDetector.isBoss(this.lastTargetTypeKey); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("BossMobDetector tick failed", ex); }
                    try { this.combatAggroManager.evaluate(this.lastTargetTypeKey, this.combatSessionDamageDealt, 0.0D, companion.getOwnerPlayer() != null && companion.getOwnerPlayer().getHealth() < 10.0F); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatAggroManager tick failed", ex); }
                    try { this.combatTargetLockController.update(this.lastTargetTypeKey, companion.getTarget() != null && companion.canSee(companion.getTarget()), this.combatSessionDamageTaken > 0.0D); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatTargetLockController tick failed", ex); }
                    try { this.combatThreatLevelIndicator.evaluate(MobGroupDetector.countNearbyHostiles(serverWorld, companion.getPos(), SCAN_RANGE), false, companion.getHealth() / Math.max(1.0F, companion.getMaxHealth()), companion.getOwnerPlayer() == null); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatThreatLevelIndicator tick failed", ex); }
                }
                case 1 -> {
                    try { this.combatVisibilityChecker.check(companion.getTarget() != null ? companion.distanceTo(companion.getTarget()) : 0.0D, 0, false, false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatVisibilityChecker tick failed", ex); }
                    try { double durRatio = companion.getMainHandStack().isEmpty() ? 1.0D : (double) (companion.getMainHandStack().getMaxDamage() - companion.getMainHandStack().getDamage()) / Math.max(1, companion.getMainHandStack().getMaxDamage()); this.combatWeaponDurabilityAlert.evaluate(durRatio, false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatWeaponDurabilityAlert tick failed", ex); }
                    try { double healthRatio = companion.getHealth() / Math.max(1.0F, companion.getMaxHealth()); this.combatDefensivePosture.evaluate(healthRatio, MobGroupDetector.countNearbyHostiles(serverWorld, companion.getPos(), SCAN_RANGE), false, false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatDefensivePosture tick failed", ex); }
                }
                case 2 -> {
                    try { this.combatCriticalHitDetector.detect(false, companion.isSprinting(), false, 0.0D); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatCriticalHitDetector tick failed", ex); }
                    try { this.combatParryController.evaluate(0L, companion.getWorld().getTime(), this.shieldBlockTicksRemaining > 0); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatParryController tick failed", ex); }
                    try { this.combatKillStreakTracker.recordKill(companion.getWorld().getTime()); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatKillStreakTracker tick failed", ex); }
                    try { this.combatMobWeaknessDatabase.lookup(this.lastTargetTypeKey); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatMobWeaknessDatabase tick failed", ex); }
                }
                case 3 -> {
                    try { double healthR = companion.getHealth() / Math.max(1.0F, companion.getMaxHealth()); this.combatTacticalRetreat.plan(healthR, false, companion.getTarget() != null ? companion.distanceTo(companion.getTarget()) : 0.0D, this.attackCooldownProgress >= 0.98D); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatTacticalRetreat tick failed", ex); }
                    try { int hostileCount = MobGroupDetector.countNearbyHostiles(serverWorld, companion.getPos(), SCAN_RANGE); this.combatSpawnPrediction.predict(companion.getWorld().getLightLevel(companion.getBlockPos()), companion.getWorld().isSkyVisible(companion.getBlockPos()), false, false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatSpawnPrediction tick failed", ex); }
                    try { this.combatSoundCueDetector.detect(""); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatSoundCueDetector tick failed", ex); }
                }
                case 4 -> {
                    try { boolean isNether = companion.getWorld().getDimension().ultrawarm(); this.combatNetherSpecialist.plan(isNether, isNether, false, false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatNetherSpecialist tick failed", ex); }
                    try { boolean isEnd = companion.getWorld().getDimension().natural() && companion.getWorld().getDimension().hasSkyLight(); this.combatEndSpecialist.plan(false, false, false, false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatEndSpecialist tick failed", ex); }
                    try { this.combatCaveSpecialist.plan(false, false, !companion.getWorld().isSkyVisible(companion.getBlockPos()), false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatCaveSpecialist tick failed", ex); }
                    try { boolean inWater = companion.isSubmergedInWater(); this.combatOceanSpecialist.plan(inWater ? 5 : 0, false, false, false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatOceanSpecialist tick failed", ex); }
                }
                case 5 -> {
                    try { this.combatFoodBuffManager.choose(companion.getHealth() < companion.getMaxHealth() * 0.3F, this.combatSubsystemTickCounter > 200, false, 0); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatFoodBuffManager tick failed", ex); }
                    try { this.combatMeleePatternAnalyzer.analyze(20L, 0, false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatMeleePatternAnalyzer tick failed", ex); }
                    try { this.combatAoeDamagePredictor.predict(3.0D, 30L, companion.getTarget() != null ? companion.distanceTo(companion.getTarget()) : 20.0D, false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatAoeDamagePredictor tick failed", ex); }
                    try { this.combatEnviroDamageTracker.record("combat", 0.0F, companion.getWorld().getTime()); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatEnviroDamageTracker tick failed", ex); }
                }
                case 6 -> {
                    try { this.combatMinibossHandler.plan(this.lastTargetTypeKey, false, false, false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatMinibossHandler tick failed", ex); }
                    try { this.combatPhantomCounter.plan(0, 0, companion.getWorld().isSkyVisible(companion.getBlockPos()), false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatPhantomCounter tick failed", ex); }
                    try { this.combatRaidDefender.plan(0, false, false, false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatRaidDefender tick failed", ex); }
                    try { this.combatSiegeController.plan(0, false, false, false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatSiegeController tick failed", ex); }
                }
                case 7 -> {
                    try { this.combatArmorEfficiencyCalc.calculate(companion.getArmor(), 0.0D, 1.0D, 0.0D); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatArmorEfficiencyCalc tick failed", ex); }
                    try { this.combatBlockPlaceDefense.plan(this.lastTargetTypeKey, 0, companion.getTarget() != null ? companion.distanceTo(companion.getTarget()) : 20.0D); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatBlockPlaceDefense tick failed", ex); }
                    try { this.combatBossTimerDisplay.render(this.combatEngageStartTick, companion.getWorld().getTime(), 0); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatBossTimerDisplay tick failed", ex); }
                    try { this.combatPvEScorecard.summarize(this.combatSessionKillCount, this.combatSessionDamageDealt, this.combatSessionDamageTaken, companion.getWorld().getTime() - this.combatEngageStartTick); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatPvEScorecard tick failed", ex); }
                }
                case 8 -> {
                    try { this.combatDamageTypeAnalyzer.analyze("generic", false, false, false, false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatDamageTypeAnalyzer tick failed", ex); }
                    try { this.combatRangedAimAssist.assist(companion.getTarget() != null ? companion.distanceTo(companion.getTarget()) : 0.0D, 0.0D, 0.0D); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatRangedAimAssist tick failed", ex); }
                    try { boolean inWater = companion.isSubmergedInWater(); this.combatUnderwaterCombat.plan(1.0D, false, false, inWater ? 5 : 0); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatUnderwaterCombat tick failed", ex); }
                    try { this.combatMountedCombat.plan(0.0D, false, false, false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatMountedCombat tick failed", ex); }
                }
                case 9 -> {
                    try { this.combatFlankingDetector.detect(0.0D, 0.0D, 0.0D); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatFlankingDetector tick failed", ex); }
                    try { this.combatReviveAssist.plan(0.0D, false, false, false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatReviveAssist tick failed", ex); }
                    try { this.combatDeathAnalysis.analyze("none", "", false, false); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatDeathAnalysis tick failed", ex); }
                    try { this.combatEnchantmentAnalyzer.analyze(java.util.Map.of()); } catch (Exception ex) { AiCompanionMod.LOGGER.debug("CombatEnchantmentAnalyzer tick failed", ex); }
                }
                default -> { }
            }

            // Group formation: auto-assign combat role based on equipment
            try {
                int formationHostileCount = MobGroupDetector.countNearbyHostiles(serverWorld, companion.getPos(), SCAN_RANGE);
                if (formationHostileCount >= 2 && companion.getOwnerPlayer() != null) {
                    var role = this.groupFormationManager.autoAssignRole(
                        companion.getMainHandStack(),
                        companion.getOffHandStack(),
                        companion.getArmorItems().iterator().hasNext() ? companion.getArmorItems().iterator().next() : net.minecraft.item.ItemStack.EMPTY
                    );
                    if (this.groupFormationManager.shouldSwitchFormation(
                        companion.getHealth() / Math.max(1.0F, companion.getMaxHealth()), formationHostileCount)) {
                        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:formation:defensive:" + role.name().toLowerCase());
                    }
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("GroupFormationManager tick failed", e);
            }
        }

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            clearTracking(companion);
            return;
        }

        // Diagnostic log every 20 ticks
        if (this.combatSubsystemTickCounter % 20 == 0) {
            int nearbyMobCount = 0;
            if (companion.getWorld() instanceof ServerWorld sw) {
                nearbyMobCount = (int) sw.getEntitiesByClass(
                    MobEntity.class,
                    companion.getBoundingBox().expand(SCAN_RANGE),
                    e -> e.isAlive() && e instanceof HostileEntity
                ).size();
            }
            AiCompanionMod.LOGGER.info("COMBAT: directive={}, aggression={}, target={}, requestedTarget={}, nearbyHostiles={}",
                companion.getBehaviorSettings().getCurrentDirective().name(),
                companion.getBehaviorSettings().getAggression().name(),
                companion.getTarget() != null ? companion.getTarget().getType().getName().getString() : "null",
                companion.getBehaviorSettings().getRequestedCombatTarget(),
                nearbyMobCount);
        }

        if (shouldInterruptForPlayerCommand(companion)) {
            AiCompanionMod.LOGGER.info("Combat: interrupted for player command, disengaging");
            disengageCombat(companion, owner);
            return;
        }
        resumeCombatIfNeeded(companion, owner);

        if (companion.getWorld().getTime() < this.disengageUntilTick
            && companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.COMBAT_SUPPORT) {
            companion.setTarget(null);
            return;
        }

        maintainShieldPosture(companion);

        MobEntity currentTarget = companion.getTarget() instanceof MobEntity hostile && isCombatThreat(hostile) ? hostile : null;
        if (handleLostTargetSearch(companion, owner, currentTarget)) {
            return;
        }
        if (processSoundAlerts(companion, owner, currentTarget)) {
            return;
        }
        handleAmbushAwareness(companion, owner);
        if (handlePostCombatScan(companion, owner)) {
            return;
        }

        CombatMode currentMode = resolveCurrentCombatMode(companion.getHealth() / companion.getMaxHealth());
        this.combatModeTransitionEmitter.emitModeChange(this.lastCombatMode, currentMode).ifPresent(code ->
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                code,
                1,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            )
        );
        this.lastCombatMode = currentMode;

        // If player explicitly commanded this target, NEVER retreat — only retreat on auto-detected combat
        String requestedTarget = companion.getBehaviorSettings().getRequestedCombatTarget();
        boolean playerExplicitlyCommanded = requestedTarget != null && !requestedTarget.isBlank() && !"hostile".equals(requestedTarget);
        if (!playerExplicitlyCommanded && shouldRetreat(companion, owner)) {
            retreat(companion, owner);
            return;
        }

        if (handleOwnerSupportVisibilityGap(companion, owner)) {
            return;
        }
        handleEscortMode(companion, owner);

        MobEntity target = selectTarget(companion, owner);
        if (target == null) {
            // DEBUG: 왜 타겟을 못 찾는지 로그
            String reqTarget = companion.getBehaviorSettings().getRequestedCombatTarget();
            CompanionDirective dir = companion.getBehaviorSettings().getCurrentDirective();
            AiCompanionMod.LOGGER.debug("Combat selectTarget=null: directive={}, requestedTarget={}, scanRange={}",
                dir.name(), reqTarget, currentScanRange(companion));
            handleMissingTarget(companion, currentTarget);
            return;
        }

        this.noTargetTicks = 0;
        AiCompanionMod.LOGGER.debug("Combat target found: type={}, distance={}, pos={}",
            target.getType().getName().getString(), companion.distanceTo(target), target.getBlockPos());
        verifyTargetProgress(companion, target);

        companion.setTarget(target);
        handleAllyCoordination(companion, target);
        if (attemptRequestedRangedAttack(companion, target)) {
            this.lastObservedTargetHealth = target.getHealth();
            return;
        }
        boolean skillApplied = executeCombatSkill(companion, owner, target);
        if (skillApplied && !shouldContinueBossRuntimeAfterSkill(target)) {
            this.lastObservedTargetHealth = target.getHealth();
            return;
        }
        navigateCombatApproach(companion, owner, target);
        if (!target.getUuid().equals(this.lastTargetUuid)) {
            this.lastTargetUuid = target.getUuid();
            this.lastTargetTypeKey = hostileTypeKey(target);
            this.lastObservedTargetHealth = target.getHealth();
            this.unreachableTicks = 0;
            clearLostTargetSearch();
            AiCompanionMod.LOGGER.info("COMBAT STARTED: target={}, aggression={}, requestedTarget={}",
                hostileTypeKey(target),
                companion.getBehaviorSettings().getAggression().name(),
                companion.getBehaviorSettings().getRequestedCombatTarget());
            // Record combat session start for fatigue and summary tracking
            try {
                this.combatFatigueTracker.recordCombat(companion.getWorld().getTime());
                this.combatEngageStartTick = companion.getWorld().getTime();
                this.combatStartHealth = companion.getHealth();
                this.combatSessionDamageDealt = 0.0D;
                this.combatSessionDamageTaken = 0.0D;
            } catch (Exception e) {
                AiCompanionMod.LOGGER.warn("Combat session start tracking failed", e);
            }
            // New enemy reaction
            try {
                String typeKey = hostileTypeKey(target);
                if (this.newEnemyReactionEmitter.isNewEnemy(typeKey, this.encounteredEnemyTypes)) {
                    String reaction = this.newEnemyReactionEmitter.emitNewEnemyReaction(typeKey, this.encounteredEnemyTypes.isEmpty());
                    this.newEnemyReactionEmitter.registerEncounter(typeKey, this.encounteredEnemyTypes);
                    companion.getBehaviorSettings().setLastDialogueReply(reaction);
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("NewEnemyReactionEmitter failed", e);
            }
            // Creeper alert
            try {
                this.creeperAlertEmitter.checkCreeper(hostileTypeKey(target), companion.distanceTo(target))
                    .ifPresent(alert -> companion.getBehaviorSettings().setLastDialogueReply(alert));
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CreeperAlertEmitter failed", e);
            }
            companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_ENGAGE);
            publishImmediateCombatCallout(companion, owner, SUMMARY_ENGAGE, true);
            if (this.combatDialogueEmitter.shouldEmit(this.lastTargetTypeKey)) {
                companion.getMemorySystem().record(
                    MemoryEventType.OBSERVATION,
                    this.combatDialogueEmitter.emitEngageCode(this.lastTargetTypeKey),
                    1,
                    companion.getWorld().getTime(),
                    target.getBlockPos()
                );
            }
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                combatVoiceStatusForTarget(target instanceof CreeperEntity, true, false, companion.getOperationalPersonalityType()),
                2,
                companion.getWorld().getTime(),
                target.getBlockPos()
            );
            // R2-M6: Warn if target is a neutral mob that may aggro its group
            emitNeutralMobAggroWarning(companion, target);
            AiCompanionMod.LOGGER.info(
                "Combat dispatch: target={} distance={} aggression={}",
                target.getType().getName().getString(),
                companion.distanceTo(target),
                companion.getBehaviorSettings().getAggression().name()
            );
        }

        if (target.distanceTo(companion) > ATTACK_REACH && !companion.getNavigation().isFollowingPath()) {
            this.unreachableTicks++;
            if (shouldAbortForUnreachableTarget(this.unreachableTicks)) {
                abortExplicitCombat(companion, target.getBlockPos(), "Could not reach combat target " + target.getType().getName().getString());
                return;
            }
        } else {
            this.unreachableTicks = 0;
        }

        attemptThreatAwareSpacing(companion, owner, target);
        attemptCloseRangeReposition(companion, owner, target);
        attemptVerticalReposition(companion, owner, target);
        attemptCloseRangeReengage(companion, target);
        this.lastObservedTargetHealth = target.getHealth();

        // Staggered: emit fatigue duration warning every 60 ticks during active combat
        if (this.combatSubsystemTickCounter % 60 == 0 && this.combatEngageStartTick > Long.MIN_VALUE) {
            try {
                long combatDuration = companion.getWorld().getTime() - this.combatEngageStartTick;
                String fatigueWarning = this.combatFatigueTracker.emitFatigueWarning(combatDuration);
                if (!"combat.fatigue.none".equals(fatigueWarning)) {
                    companion.getMemorySystem().record(
                        MemoryEventType.OBSERVATION,
                        fatigueWarning,
                        2,
                        companion.getWorld().getTime(),
                        companion.getBlockPos()
                    );
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.warn("CombatFatigueTracker duration warning failed", e);
            }
        }
    }

    private boolean executeCombatSkill(CompanionEntity companion, ServerPlayerEntity owner, MobEntity target) {
        if (companion == null || owner == null || target == null || companion.getCompanionBrain() == null) {
            return false;
        }
        // Guard: V2 AutonomyLoop 활성 시 V1 SkillLibrary 직접 실행 차단
        try {
            var brainV2 = companion.getBrainV2();
            if (brainV2 != null && brainV2.autonomyLoop() != null && brainV2.autonomyLoop().isEnabled()) {
                AiCompanionMod.LOGGER.debug("[COMBAT] Skipping V1 executeCombatSkill — AutonomyLoop is active");
                return false;
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[CombatController] Swallowed exception", e); // V2 unavailable — allow legacy path
        }
        SkillLibrary library = companion.getCompanionBrain().getDialogueSkillLibrary();
        SkillContext context = new SkillContext(
            companion,
            owner,
            target,
            target.getBlockPos(),
            List.of(),
            Map.of("directive", companion.getBehaviorSettings().getCurrentDirective().name().toLowerCase(Locale.ROOT)),
            companion.getWorld().getTime()
        );
        Skill skill = library.selectCombatSkill(companion, context);
        // Fallback to CombatSkillSelector for mob-specific skill matching
        if (skill == null && target instanceof net.minecraft.entity.mob.HostileEntity hostile) {
            try {
                skill = this.combatSkillSelector.selectFor(library, hostile);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CombatSkillSelector fallback failed", e);
            }
        }
        if (skill == null || !skill.supports(companion, context)) {
            return false;
        }
        SkillResult result = library.executeSkill(skill.getName(), companion, context);
        if (!result.success()) {
            return false;
        }
        companion.getBehaviorSettings().setLastDialogueContextSummary(
            "combat:skill:name=" + skill.getName() + ":status=" + result.statusCode()
        );
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            result.statusCode(),
            1,
            companion.getWorld().getTime(),
            target.getBlockPos()
        );
        return true;
    }

    private void handleMissingTarget(CompanionEntity companion, MobEntity currentTarget) {
        if (currentTarget != null && !currentTarget.isAlive()) {
            companion.setTarget(null);
            String summary = "Won a nearby combat engagement against " + currentTarget.getType().getName().getString();
            String hostileType = hostileTypeKey(currentTarget);
            companion.getMemorySystem().recordActionOutcome(
                "combat_support",
                true,
                companion.getWorld().getTime(),
                currentTarget.getBlockPos(),
                summary
            );
            recordTypedCombatOutcome(companion, hostileType, true, currentTarget.getBlockPos());
            recordCombatCooperationGain(hostileType, companion);
            recordCombatStats(companion, hostileType, true, currentTarget, 0);
            updateCombatStrategySummary(
                companion,
                combatExperienceStatusCode(hostileType, experienceCount(hostileType)),
                currentTarget.getBlockPos()
            );
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                true,
                summary,
                combatOutcomeKind("kill", summary),
                companion.getWorld().getTime()
            );
            MasteryTracker.MasteryLevel beforeLevel = companion.getMasteryTracker().getLevel("combat");
            companion.getMasteryTracker().recordAction("combat");
            MasteryTracker.MasteryLevel afterLevel = companion.getMasteryTracker().getLevel("combat");
            companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_KILL);
            publishImmediateCombatCallout(companion, companion.getOwnerPlayer(), SUMMARY_KILL, false);
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                combatVoiceStatusForTarget(false, false, true, companion.getOperationalPersonalityType()),
                2,
                companion.getWorld().getTime(),
                currentTarget.getBlockPos()
            );
            if (afterLevel != beforeLevel) {
                companion.getMemorySystem().record(
                    MemoryEventType.OBSERVATION,
                    this.masteryStatusEmitter.emitMasteryLevelUp("combat", afterLevel),
                    1,
                    companion.getWorld().getTime(),
                    currentTarget.getBlockPos()
                );
            }
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                this.combatVictoryEmitter.emitVictoryCode(new java.util.Random(companion.getWorld().getTime())),
                1,
                companion.getWorld().getTime(),
                currentTarget.getBlockPos()
            );
            updateCombatStrategySummary(companion, postCombatStatusCode(companion.getHealth() / companion.getMaxHealth(), currentTarget.getBlockPos()), currentTarget.getBlockPos());

            // CombatLearningEngine: record encounter after kill
            try {
                String strategyUsed = this.lastCombatStrategySummary.isBlank() ? "melee" : this.lastCombatStrategySummary;
                this.combatLearningEngine.recordEncounter(hostileType, strategyUsed, true, 0.5F);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CombatLearningEngine recordEncounter failed", e);
            }
            // Post-kill: combat summary, highlight recording, loot report
            this.combatSessionKillCount++;
            try {
                long durationTicks = this.combatEngageStartTick > Long.MIN_VALUE
                    ? Math.max(1L, companion.getWorld().getTime() - this.combatEngageStartTick) : 20L;
                int damageDealt = Math.max(0, Math.round(currentTarget.getMaxHealth()));
                Map<String, Integer> predictedLoot = currentTarget instanceof net.minecraft.entity.mob.HostileEntity hostile
                    ? predictedLootEntries(hostile, hostileType) : Map.of();
                String combatSummary = this.combatSummaryGenerator.generateSummary(
                    this.combatSessionKillCount, damageDealt, this.combatSessionDamageTaken, durationTicks);
                companion.getMemorySystem().record(
                    MemoryEventType.OBSERVATION, combatSummary, 1,
                    companion.getWorld().getTime(), currentTarget.getBlockPos());

                String grade = this.combatSummaryGenerator.rateCombatPerformance(
                    this.combatSessionKillCount, this.combatSessionDamageTaken, durationTicks);
                companion.getMemorySystem().record(
                    MemoryEventType.OBSERVATION, "combat:performance_grade:" + grade, 1,
                    companion.getWorld().getTime(), currentTarget.getBlockPos());
                CombatRewardCalculator.RewardBreakdown reward = this.combatRewardCalculator.calculate(
                    hostileType,
                    this.combatSessionKillCount,
                    damageDealt,
                    this.combatSessionDamageTaken,
                    durationTicks,
                    predictedLoot);
                companion.getMemorySystem().record(
                    MemoryEventType.OBSERVATION, reward.summaryCode(), 1,
                    companion.getWorld().getTime(), currentTarget.getBlockPos());
                String topReward = combatInventoryStatusCodeFromItemId(reward.bestItemType());
                if (!topReward.isBlank()) {
                    companion.getMemorySystem().record(
                        MemoryEventType.OBSERVATION, topReward, 1,
                        companion.getWorld().getTime(), currentTarget.getBlockPos());
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.warn("CombatSummaryGenerator failed", e);
            }

            try {
                float healthRatio = companion.getHealth() / Math.max(1.0F, companion.getMaxHealth());
                String highlightType = healthRatio <= 0.2F
                    ? CombatHighlightRecorder.HIGHLIGHT_CLOSE_CALL
                    : this.combatSessionKillCount >= 3
                        ? CombatHighlightRecorder.HIGHLIGHT_STREAK
                        : null;
                if (highlightType != null) {
                    this.combatHighlightRecorder.recordHighlight(
                        highlightType,
                        "target=" + hostileType + ":health=" + String.format("%.1f", healthRatio),
                        companion.getWorld().getTime());
                    companion.getMemorySystem().record(
                        MemoryEventType.OBSERVATION, highlightType + ":target=" + hostileType, 2,
                        companion.getWorld().getTime(), currentTarget.getBlockPos());
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.warn("CombatHighlightRecorder failed", e);
            }

            try {
                String lootReport = currentTarget instanceof net.minecraft.entity.mob.HostileEntity h1
                    ? emitPredictedLootReport(h1, hostileType) : "combat:loot:none";
                companion.getMemorySystem().record(
                    MemoryEventType.OBSERVATION, lootReport, 1,
                    companion.getWorld().getTime(), currentTarget.getBlockPos());
                String lootSummary = currentTarget instanceof net.minecraft.entity.mob.HostileEntity h2
                    ? emitPredictedLootSummary(h2, hostileType) : "";
                if (!lootSummary.isBlank()) {
                    companion.getMemorySystem().record(
                        MemoryEventType.OBSERVATION, lootSummary, 1,
                        companion.getWorld().getTime(), currentTarget.getBlockPos());
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.warn("LootReportEmitter failed", e);
            }

            try {
                String postAnalysis = this.combatPostAnalyzer.analyze(
                    this.combatStartHealth,
                    companion.getHealth(),
                    Math.max(0, Math.round(currentTarget.getMaxHealth())),
                    (int) Math.round(this.combatSessionDamageTaken),
                    this.combatSessionKillCount,
                    this.combatEngageStartTick > Long.MIN_VALUE
                        ? Math.max(1L, companion.getWorld().getTime() - this.combatEngageStartTick)
                        : 20L,
                    hostileType);
                companion.getMemorySystem().record(
                    MemoryEventType.OBSERVATION, postAnalysis, 1,
                    companion.getWorld().getTime(), currentTarget.getBlockPos());
            } catch (Exception e) {
                AiCompanionMod.LOGGER.warn("CombatPostAnalyzer failed", e);
            }

            try {
                boolean nearbyItems = !companion.getWorld().getEntitiesByClass(
                    net.minecraft.entity.ItemEntity.class,
                    companion.getBoundingBox().expand(6.0D),
                    item -> item != null && item.isAlive()).isEmpty();
                CombatItemPickupController.PickupPlan pickupPlan = this.combatItemPickupController.plan(
                    nearbyItems,
                    visibleCombatThreatCount(companion),
                    companion.getHealth() / Math.max(1.0F, companion.getMaxHealth()) <= 0.35F,
                    true
                );
                if (pickupPlan.shouldCollect()) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary(pickupPlan.summaryCode());
                    beginPostCombatScan(companion);
                }
                companion.getMemorySystem().record(
                    MemoryEventType.OBSERVATION, pickupPlan.summaryCode(), 1,
                    companion.getWorld().getTime(), currentTarget.getBlockPos());
            } catch (Exception e) {
                AiCompanionMod.LOGGER.warn("CombatItemPickupController failed", e);
            }

            beginPostCombatScan(companion);
            AiCompanionMod.LOGGER.info("Combat result: target defeated uuid={}", currentTarget.getUuid());
            return;
        }

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            clearTracking(companion);
            return;
        }

        if (handleOwnerSupportVisibilityGap(companion, owner)) {
            return;
        }

        if (companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.COMBAT_SUPPORT) {
            MobEntity pursuitTarget = resolveExplicitPursuitTarget(companion, owner, currentTarget);
            if (pursuitTarget != null) {
                continueExplicitPursuit(companion, owner, pursuitTarget);
                return;
            }
            this.noTargetTicks++;
            companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_SEARCH);
            publishImmediateCombatCallout(companion, owner, SUMMARY_SEARCH, false);
            if (shouldAbortForMissingTarget(this.noTargetTicks)) {
                String requestedTarget = companion.getBehaviorSettings().getRequestedCombatTarget();
                String summary = requestedTarget == null || requestedTarget.isBlank() || "hostile".equals(requestedTarget)
                    ? "No nearby hostile remained for combat support"
                    : "No reachable hostile matched combat target " + requestedTarget;
                abortExplicitCombat(companion, companion.getBlockPos(), summary);
                return;
            }
        } else {
            this.noTargetTicks = 0;
        }

        this.lastTargetUuid = null;
        this.lastTargetTypeKey = "";
        this.lastObservedTargetHealth = Float.NaN;
        this.unreachableTicks = 0;
    }

    private boolean shouldInterruptForPlayerCommand(CompanionEntity companion) {
        if (companion == null || companion.getBehaviorSettings() == null || companion.getWorld() == null) {
            return false;
        }
        long lastPlayerCommandTick = companion.getBehaviorSettings().getLastPlayerCommandTick();
        if (lastPlayerCommandTick <= this.lastProcessedPlayerCommandTick) {
            return false;
        }
        this.lastProcessedPlayerCommandTick = lastPlayerCommandTick;
        return companion.getTarget() instanceof MobEntity
            || this.lastTargetUuid != null
            || this.savedCombatTargetUuid != null
            || this.lastSeenTargetPos != null
            || this.postCombatScanUntilTick != Long.MIN_VALUE
            || companion.getWorld().getTime() <= this.alertModeUntilTick
            || (!this.lastSoundStatus.isBlank() && !"sound:state=quiet".equals(this.lastSoundStatus));
    }

    private void disengageCombat(CompanionEntity companion, ServerPlayerEntity owner) {
        MobEntity currentTarget = companion.getTarget() instanceof MobEntity hostile && isCombatThreat(hostile) ? hostile : null;
        if (currentTarget != null) {
            this.savedCombatTargetUuid = currentTarget.getUuid();
            this.savedCombatTargetTypeKey = hostileTypeKey(currentTarget);
            this.savedCombatStateTick = companion.getWorld().getTime();
        }
        recordCombatInterrupt(companion.getWorld().getTime());
        companion.setTarget(null);
        companion.clearActiveItem();
        resetRangedCharge(companion);
        this.shieldBlockTicksRemaining = 0;
        this.attackCooldownProgress = 1.0D;
        this.lastTargetUuid = null;
        this.lastTargetTypeKey = "";
        this.lastObservedTargetHealth = Float.NaN;
        this.noTargetTicks = 0;
        this.unreachableTicks = 0;
        this.lastManualAttackTick = 0L;
        this.lastSwingFailureTick = 0L;
        this.lastNavigationPressureTick = 0L;
        this.lastVerifiedHitTick = 0L;
        this.lastCloseRepositionTick = 0L;
        clearLostTargetSearch();
        clearAlertMode();
        clearPostCombatScan();
        companion.getNavigation().stop();
        companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_ABORT);
        publishImmediateCombatCallout(companion, owner, SUMMARY_ABORT, true);
        if (owner != null && currentTarget != null && companion.distanceTo(currentTarget) <= ENEMY_CLOSE_DIST) {
            // Record danger zone for future retreat planning
            try {
                this.combatRetreatPlanner.recordDangerZone(currentTarget.getBlockPos(), "combat.abort." + hostileTypeKey(currentTarget), companion.getWorld().getTime());
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("CombatRetreatPlanner danger zone recording failed", e);
            }
            // Use CombatRetreatPlanner for smart retreat direction
            Vec3d retreatVector;
            try {
                retreatVector = this.combatRetreatPlanner.calculateRetreatDirection(
                    companion.getBlockPos(),
                    List.of(currentTarget.getBlockPos()),
                    owner.getBlockPos()
                );
            } catch (Exception e) {
                retreatVector = null;
            }
            if (retreatVector == null || retreatVector.lengthSquared() < 0.001D) {
                retreatVector = companion.getPos().subtract(currentTarget.getPos());
                if (retreatVector.lengthSquared() < 0.001D) {
                    retreatVector = companion.getPos().subtract(owner.getPos());
                }
                if (retreatVector.lengthSquared() < 0.001D) {
                    retreatVector = new Vec3d(0.0D, 0.0D, 1.0D);
                }
            }
            Vec3d retreatPos = companion.getPos().add(retreatVector.normalize().multiply(SAFE_RETREAT_DIST));
            companion.getNavigation().startMovingTo(retreatPos.x, retreatPos.y, retreatPos.z, Math.max(1.15D, combatNavigationSpeed(companion)));
            return;
        }
        if (owner != null && companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.WAIT) {
            companion.getNavigation().startMovingTo(owner, Math.max(1.0D, combatNavigationSpeed(companion)));
        } else {
            companion.getNavigation().stop();
        }
    }

    private void resumeCombatIfNeeded(CompanionEntity companion, ServerPlayerEntity owner) {
        if (companion == null
            || owner == null
            || this.savedCombatTargetUuid == null
            || companion.getWorld() == null
            || companion.getWorld().getTime() <= companion.getBehaviorSettings().getPlayerCommandHoldUntilTick()
            || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        if (!(serverWorld.getEntity(this.savedCombatTargetUuid) instanceof MobEntity hostile)
            || !hostile.isAlive()
            || !isVisibleCombatTarget(companion, hostile)
            || hostile.squaredDistanceTo(owner) > COMBAT_RESUME_RANGE * COMBAT_RESUME_RANGE) {
            clearSavedCombatState();
            return;
        }
        this.lastTargetUuid = hostile.getUuid();
        this.lastTargetTypeKey = hostileTypeKey(hostile);
        this.lastObservedTargetHealth = hostile.getHealth();
        companion.setTarget(hostile);
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:resume");
        clearSavedCombatState();
    }

    private void clearSavedCombatState() {
        this.savedCombatTargetUuid = null;
        this.savedCombatTargetTypeKey = "";
        this.savedCombatStateTick = Long.MIN_VALUE;
    }

    private void beginPostCombatScan(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        this.postCombatScanUntilTick = companion.getWorld().getTime() + POST_COMBAT_SCAN_TICKS;
        this.postCombatFinishExplicitCombat = companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.COMBAT_SUPPORT;
        companion.setTarget(null);
        companion.getNavigation().stop();
    }

    private boolean handlePostCombatScan(CompanionEntity companion, ServerPlayerEntity owner) {
        if (this.postCombatScanUntilTick == Long.MIN_VALUE || companion == null || companion.getWorld() == null) {
            return false;
        }
        MobEntity visibleTarget = findVisibleCombatTarget(companion, owner);
        if (visibleTarget != null) {
            clearPostCombatScan();
            return false;
        }
        if (companion.getWorld().getTime() > this.postCombatScanUntilTick) {
            boolean finishExplicit = this.postCombatFinishExplicitCombat;
            clearPostCombatScan();
            if (finishExplicit) {
                finishExplicitCombat(companion);
            } else {
                clearTracking(companion);
            }
            return true;
        }
        companion.getNavigation().stop();
        companion.setYaw((float) (companion.getYaw() + POST_COMBAT_SCAN_STEP_DEGREES));
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:scan:post");
        return true;
    }

    private boolean handleLostTargetSearch(CompanionEntity companion, ServerPlayerEntity owner, MobEntity currentTarget) {
        long now = companion.getWorld().getTime();
        if (currentTarget == null || !currentTarget.isAlive() || isVisibleCombatTarget(companion, currentTarget)) {
            return continueLostTargetSearch(companion, owner, now);
        }
        this.lastSeenTargetUuid = currentTarget.getUuid();
        this.lastSeenTargetPos = currentTarget.getBlockPos().toImmutable();
        this.lastSeenTargetTick = now;
        companion.setTarget(null);
        companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_LOST_TARGET_SEARCH);
        publishImmediateCombatCallout(companion, owner, SUMMARY_LOST_TARGET_SEARCH, false);
        companion.getNavigation().startMovingTo(
            this.lastSeenTargetPos.getX() + 0.5D,
            this.lastSeenTargetPos.getY(),
            this.lastSeenTargetPos.getZ() + 0.5D,
            Math.max(0.8D, combatNavigationSpeed(companion) * ALERT_SPEED_MULTIPLIER)
        );
        return true;
    }

    private boolean continueLostTargetSearch(CompanionEntity companion, ServerPlayerEntity owner, long now) {
        if (this.lastSeenTargetPos == null || this.lastSeenTargetTick == Long.MIN_VALUE) {
            return false;
        }
        MobEntity visibleAlternative = findVisibleCombatTarget(companion, owner);
        if (visibleAlternative != null) {
            companion.setTarget(visibleAlternative);
            this.lastTargetUuid = visibleAlternative.getUuid();
            this.lastTargetTypeKey = hostileTypeKey(visibleAlternative);
            this.lastObservedTargetHealth = visibleAlternative.getHealth();
            clearLostTargetSearch();
            return false;
        }
        MobEntity reacquired = findVisibleTargetNearLastSeen(companion);
        if (reacquired != null) {
            companion.setTarget(reacquired);
            this.lastTargetUuid = reacquired.getUuid();
            this.lastTargetTypeKey = hostileTypeKey(reacquired);
            this.lastObservedTargetHealth = reacquired.getHealth();
            clearLostTargetSearch();
            return false;
        }
        if (now - this.lastSeenTargetTick > LOST_TARGET_SEARCH_TICKS + SEARCH_TIMEOUT_TICKS) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_LOST_TARGET_GONE);
            publishImmediateCombatCallout(companion, owner, SUMMARY_LOST_TARGET_GONE, false);
            clearLostTargetSearch();
            return true;
        }
        double targetX = this.lastSeenTargetPos.getX() + 0.5D;
        double targetY = this.lastSeenTargetPos.getY();
        double targetZ = this.lastSeenTargetPos.getZ() + 0.5D;
        if (companion.squaredDistanceTo(targetX, targetY, targetZ) > LAST_SEEN_ARRIVE_DIST * LAST_SEEN_ARRIVE_DIST) {
            companion.getNavigation().startMovingTo(
                targetX,
                targetY,
                targetZ,
                Math.max(0.8D, combatNavigationSpeed(companion) * ALERT_SPEED_MULTIPLIER)
            );
        } else {
            companion.getNavigation().stop();
            companion.getLookControl().lookAt(targetX, targetY + 1.0D, targetZ);
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_LOST_TARGET_SEARCH);
        return true;
    }

    private MobEntity findVisibleCombatTarget(CompanionEntity companion, ServerPlayerEntity owner) {
        if (companion == null || companion.getWorld() == null) {
            return null;
        }
        double scanRange = currentScanRange(companion);
        List<MobEntity> hostiles = companion.getWorld()
            .getEntitiesByClass(
                MobEntity.class,
                companion.getBoundingBox().expand(scanRange),
                hostile -> hostile.isAlive()
                    && isCombatThreat(hostile)
                    && isVisibleCombatTarget(companion, hostile)
                    && (owner == null || isSafeToEngage(companion, hostile, owner))
            );
        if (hostiles.isEmpty()) {
            return null;
        }
        if (owner == null) {
            return hostiles.stream()
                .min(Comparator.comparingDouble(companion::squaredDistanceTo))
                .orElse(null);
        }
        return prioritizeTargetsForEngagement(hostiles, companion, owner).stream()
            .max(Comparator.comparingDouble(hostile ->
                scoreTarget(companion, owner, hostile)
                    + ThreatPriorityCalculator.computeScore(hostile, companion)
                    + contextualTargetPriority(companion, owner, hostile, hostiles)
                    + personalityStyleBonus(companion, owner, hostile)))
            .orElse(null);
    }

    private MobEntity findVisibleTargetNearLastSeen(CompanionEntity companion) {
        if (this.lastSeenTargetPos == null) {
            return null;
        }
        return companion.getWorld()
            .getEntitiesByClass(
                MobEntity.class,
                new net.minecraft.util.math.Box(this.lastSeenTargetPos).expand(LOST_TARGET_SEARCH_RADIUS),
                hostile -> hostile.isAlive()
                    && isCombatThreat(hostile)
                    && isVisibleCombatTarget(companion, hostile)
            )
            .stream()
            .min(Comparator.comparingDouble(companion::squaredDistanceTo))
            .orElse(null);
    }

    private void clearLostTargetSearch() {
        this.lastSeenTargetUuid = null;
        this.lastSeenTargetPos = null;
        this.lastSeenTargetTick = Long.MIN_VALUE;
    }

    private void clearPostCombatScan() {
        this.postCombatScanUntilTick = Long.MIN_VALUE;
        this.postCombatFinishExplicitCombat = false;
    }

    private boolean processSoundAlerts(CompanionEntity companion, ServerPlayerEntity owner, MobEntity currentTarget) {
        long currentTick = companion.getWorld().getTime();
        if (currentTarget != null && isVisibleCombatTarget(companion, currentTarget)) {
            clearAlertMode();
            return false;
        }
        if (findVisibleCombatTarget(companion, owner) != null) {
            clearAlertMode();
            return false;
        }
        List<net.minecraft.entity.Entity> allEntities = companion.getWorld().getOtherEntities(
            companion,
            companion.getBoundingBox().expand(Math.max(currentScanRange(companion), COMBAT_SIGHT_RANGE)),
            entity -> entity != null && entity.isAlive()
        );
        List<net.minecraft.entity.Entity> visibleEntities = allEntities.stream()
            .filter(entity -> entity instanceof MobEntity hostile && isVisibleCombatTarget(companion, hostile))
            .toList();
        List<SoundDetectionSystem.SoundEvent> sounds = this.soundDetectionSystem.captureWorldSounds(companion, allEntities, visibleEntities);
        rememberRecentSounds(sounds, currentTick);
        if (!sounds.isEmpty()) {
            SoundDetectionSystem.SoundEvent strongest = sounds.stream()
                .max(Comparator.comparingDouble(this::soundThreatScore))
                .orElse(null);
            if (strongest != null) {
                String summary = summaryForSoundEvent(strongest, currentTick);
                enterAlertMode(companion, strongest.approxSource(), summary, strongest.directionHint(), ALERT_MODE_DURATION_TICKS);
                companion.getEmotionController().onDangerSound(summary, currentTick);
                publishImmediateCombatCallout(companion, owner, summary, SoundDetectionSystem.SoundCategory.EXPLOSION == strongest.category());
                if (SoundDetectionSystem.SoundCategory.EXPLOSION == strongest.category()) {
                    fleeFromSound(companion, strongest.approxSource());
                    return true;
                }
            }
        }
        if (currentTick > this.alertModeUntilTick || this.alertApproxSource == null) {
            return false;
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary(this.lastSoundStatus);
        rotateTowardDirectionHint(companion, this.alertDirectionHint);
        if (companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.WAIT) {
            return getSoundConfidence(this.alertDirectionHint, currentTick) >= LOW_CONFIDENCE_COUNT;
        }
        if (getSoundConfidence(this.alertDirectionHint, currentTick) >= HIGH_CONFIDENCE_COUNT) {
            return approachAlertSource(companion);
        }
        return getSoundConfidence(this.alertDirectionHint, currentTick) >= LOW_CONFIDENCE_COUNT;
    }

    private void rememberRecentSounds(List<SoundDetectionSystem.SoundEvent> sounds, long currentTick) {
        if (sounds != null) {
            for (SoundDetectionSystem.SoundEvent event : sounds) {
                if (event != null) {
                    this.recentSoundEvents.addFirst(event);
                }
            }
        }
        while (this.recentSoundEvents.size() > MAX_RECENT_SOUNDS) {
            this.recentSoundEvents.removeLast();
        }
        while (!this.recentSoundEvents.isEmpty() && currentTick - this.recentSoundEvents.getLast().tick() > SOUND_MEMORY_TICKS) {
            this.recentSoundEvents.removeLast();
        }
    }

    private void handleAmbushAwareness(CompanionEntity companion, ServerPlayerEntity owner) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        List<MobEntity> nearbyHostiles = companion.getWorld().getEntitiesByClass(
            MobEntity.class,
            companion.getBoundingBox().expand(8.0D),
            hostile -> hostile != null && hostile.isAlive() && isCombatThreat(hostile)
        );
        long currentTick = companion.getWorld().getTime();
        int recentDangerSounds = (int) this.recentSoundEvents.stream()
            .filter(event -> currentTick - event.tick() <= 80L)
            .count();
        int unseenNearbyHostiles = (int) nearbyHostiles.stream()
            .filter(hostile -> !companion.canSee(hostile))
            .count();
        double nearestUnseenDistance = nearbyHostiles.stream()
            .filter(hostile -> !companion.canSee(hostile))
            .mapToDouble(companion::distanceTo)
            .min()
            .orElse(Double.POSITIVE_INFINITY);
        double rearThreatAngle = nearbyHostiles.stream()
            .filter(hostile -> !companion.canSee(hostile))
            .mapToDouble(hostile -> Math.abs(normalizeDegrees(yawTo(companion.getPos(), hostile.getPos()) - companion.getYaw())))
            .max()
            .orElse(0.0D);
        CombatAmbushDetector.AmbushPlan plan = this.combatAmbushDetector.analyze(
            recentDangerSounds,
            unseenNearbyHostiles,
            nearestUnseenDistance,
            rearThreatAngle,
            owner != null && !companion.canSee(owner)
        );
        if (!plan.shouldWarn()) {
            return;
        }
        updateCombatStrategySummary(companion, plan.summaryCode(), companion.getBlockPos());
        if (plan.shouldReposition() && owner != null) {
            Vec3d anchor = ownerCombatAnchorVec(companion, owner);
            companion.getNavigation().startMovingTo(anchor.x, anchor.y, anchor.z, Math.max(1.05D, combatNavigationSpeed(companion)));
        }
    }

    private double soundThreatScore(SoundDetectionSystem.SoundEvent event) {
        if (event == null) {
            return 0.0D;
        }
        double base = switch (event.category()) {
            case EXPLOSION -> 20.0D;
            case HOSTILE_ATTACK -> 14.0D;
            case HOSTILE_FOOTSTEP -> 10.0D;
            case PLAYER -> 3.0D;
            case AMBIENT -> 1.0D;
        };
        return base + (event.confidence() * 4.0D) + event.volume();
    }

    private String summaryForSoundEvent(SoundDetectionSystem.SoundEvent event, long currentTick) {
        if (event == null) {
            return SUMMARY_SOUND_GENERIC;
        }
        int confidence = getSoundConfidence(event.directionHint(), currentTick);
        if (event.category() == SoundDetectionSystem.SoundCategory.EXPLOSION || confidence >= HIGH_CONFIDENCE_COUNT) {
            return SUMMARY_SOUND_DANGER;
        }
        if (event.category() == SoundDetectionSystem.SoundCategory.HOSTILE_FOOTSTEP) {
            return SUMMARY_SOUND_FOOTSTEP;
        }
        return SUMMARY_SOUND_GENERIC;
    }

    private int getSoundConfidence(String directionHint, long currentTick) {
        if (directionHint == null || directionHint.isBlank()) {
            return 0;
        }
        int count = 0;
        for (SoundDetectionSystem.SoundEvent event : this.recentSoundEvents) {
            if (event == null || currentTick - event.tick() > SOUND_MEMORY_TICKS) {
                continue;
            }
            if (directionHint.equals(event.directionHint())) {
                count++;
            }
        }
        return count;
    }

    private void enterAlertMode(CompanionEntity companion, BlockPos source, String summary, String directionHint, long durationTicks) {
        long now = companion.getWorld().getTime();
        this.alertModeUntilTick = Math.max(this.alertModeUntilTick, now + Math.max(0L, durationTicks));
        this.alertApproxSource = source == null ? null : source.toImmutable();
        this.alertDirectionHint = directionHint == null ? "" : directionHint.trim().toLowerCase(Locale.ROOT);
        int confidence = getSoundConfidence(this.alertDirectionHint, now);
        this.lastSoundStatus = summary
            + ":direction=" + (this.alertDirectionHint.isBlank() ? "unknown" : this.alertDirectionHint)
            + ":confidence=" + confidence;
        companion.getBehaviorSettings().setLastWorkCycleSummary(this.lastSoundStatus);
    }

    private void rotateTowardDirectionHint(CompanionEntity companion, String directionHint) {
        if (companion == null || directionHint == null || directionHint.isBlank()) {
            return;
        }
        double targetYaw = targetYawForDirectionHint(companion, directionHint);
        double yawDelta = normalizeDegrees(targetYaw - companion.getYaw());
        double clampedDelta = Math.max(-SOUND_TURN_STEP_DEGREES, Math.min(SOUND_TURN_STEP_DEGREES, yawDelta));
        companion.setYaw((float) (companion.getYaw() + clampedDelta));
        if (this.alertApproxSource != null) {
            companion.getLookControl().lookAt(
                this.alertApproxSource.getX() + 0.5D,
                this.alertApproxSource.getY() + 1.0D,
                this.alertApproxSource.getZ() + 0.5D
            );
        }
    }

    private double targetYawForDirectionHint(CompanionEntity companion, String directionHint) {
        if (companion != null && this.alertApproxSource != null) {
            Vec3d delta = Vec3d.ofCenter(this.alertApproxSource).subtract(companion.getPos());
            if (delta.lengthSquared() >= 0.0001D) {
                return Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0D;
            }
        }
        return switch (directionHint) {
            case "north" -> 180.0D;
            case "south" -> 0.0D;
            case "east" -> -90.0D;
            case "west" -> 90.0D;
            default -> companion == null ? 0.0D : companion.getYaw();
        };
    }

    private boolean approachAlertSource(CompanionEntity companion) {
        if (this.alertApproxSource == null) {
            return false;
        }
        Vec3d from = companion.getPos();
        Vec3d to = Vec3d.ofCenter(this.alertApproxSource);
        Vec3d delta = to.subtract(from);
        if (delta.lengthSquared() < 0.0001D) {
            return false;
        }
        Vec3d step = from.add(delta.normalize().multiply(Math.min(SOUND_APPROACH_MAX_DIST, delta.length())));
        companion.getNavigation().startMovingTo(
            step.x,
            step.y,
            step.z,
            Math.max(0.8D, combatNavigationSpeed(companion) * ALERT_SPEED_MULTIPLIER)
        );
        return true;
    }

    private void fleeFromSound(CompanionEntity companion, BlockPos source) {
        if (source == null) {
            return;
        }
        Vec3d away = companion.getPos().subtract(Vec3d.ofCenter(source));
        if (away.lengthSquared() < 0.0001D) {
            away = new Vec3d(0.0D, 0.0D, 1.0D);
        }
        Vec3d retreat = companion.getPos().add(away.normalize().multiply(CREEPER_SAFE_DISTANCE));
        companion.getNavigation().startMovingTo(retreat.x, retreat.y, retreat.z, Math.max(1.15D, combatNavigationSpeed(companion)));
    }

    private void clearAlertMode() {
        this.alertModeUntilTick = Long.MIN_VALUE;
        this.alertDirectionHint = "";
        this.alertApproxSource = null;
        this.lastSoundStatus = "sound:state=quiet";
    }

    public String getSoundStatus() {
        return this.lastSoundStatus;
    }

    private void recordCombatInterrupt(long currentTick) {
        if (currentTick < 0L) {
            return;
        }
        if (this.combatInterruptWindowStartTick == Long.MIN_VALUE || currentTick - this.combatInterruptWindowStartTick > 1200L) {
            this.combatInterruptWindowStartTick = currentTick;
            this.combatInterruptCount = 1;
            return;
        }
        this.combatInterruptCount++;
    }

    private MobEntity resolveExplicitPursuitTarget(CompanionEntity companion, ServerPlayerEntity owner, MobEntity currentTarget) {
        if (canContinueExplicitPursuit(companion, owner, currentTarget)) {
            return currentTarget;
        }
        if (!(companion.getWorld() instanceof ServerWorld serverWorld) || this.lastTargetUuid == null) {
            return null;
        }
        return serverWorld.getEntity(this.lastTargetUuid) instanceof MobEntity tracked && canContinueExplicitPursuit(companion, owner, tracked)
            ? tracked
            : null;
    }

    private void continueExplicitPursuit(CompanionEntity companion, ServerPlayerEntity owner, MobEntity pursuitTarget) {
        this.noTargetTicks++;
        companion.setTarget(pursuitTarget);
        companion.getNavigation().startMovingTo(pursuitTarget, combatNavigationSpeed(companion));
        companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_PURSUIT);
        publishImmediateCombatCallout(companion, owner, SUMMARY_PURSUIT, false);
        this.lastTargetUuid = pursuitTarget.getUuid();
        this.lastTargetTypeKey = hostileTypeKey(pursuitTarget);
        this.lastObservedTargetHealth = pursuitTarget.getHealth();
        if (pursuitTarget.distanceTo(companion) > ATTACK_REACH && !companion.getNavigation().isFollowingPath()) {
            this.unreachableTicks++;
        } else {
            this.unreachableTicks = 0;
        }
        if (shouldAbortForUnreachableTarget(this.unreachableTicks) || shouldAbortForLostPursuit(this.noTargetTicks)) {
            abortExplicitCombat(
                companion,
                pursuitTarget.getBlockPos(),
                "Lost combat target " + pursuitTarget.getType().getName().getString() + " before re-engaging"
            );
            return;
        }
        double pursuitRange = explicitPursuitRange(companion);
        BlockPos anchor = ownerCombatAnchor(companion, owner);
        if (pursuitTarget.squaredDistanceTo(anchor.getX() + 0.5D, anchor.getY(), anchor.getZ() + 0.5D) > pursuitRange * pursuitRange * 1.5D) {
            abortExplicitCombat(
                companion,
                pursuitTarget.getBlockPos(),
                "Combat target " + pursuitTarget.getType().getName().getString() + " moved too far from the player"
            );
        }
    }

    private void verifyTargetProgress(CompanionEntity companion, MobEntity target) {
        if (!target.getUuid().equals(this.lastTargetUuid) || Float.isNaN(this.lastObservedTargetHealth)) {
            return;
        }
        if (target.getHealth() < this.lastObservedTargetHealth - 0.5F) {
            this.lastVerifiedHitTick = companion.getWorld().getTime();
            this.lastSwingFailureTick = 0L;
            this.lastNavigationPressureTick = 0L;
            companion.getBehaviorSettings().setLastWorkCycleSummary("combat:hit");
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Verified combat hit on " + target.getType().getName().getString(),
                3,
                companion.getWorld().getTime(),
                target.getBlockPos()
            );
            this.combatProgressReporter.checkProgress(target.getHealth() / Math.max(1.0F, target.getMaxHealth()), companion.getWorld().getTime())
                .ifPresent(code -> companion.getMemorySystem().record(
                    MemoryEventType.OBSERVATION,
                    code,
                    1,
                    companion.getWorld().getTime(),
                    target.getBlockPos()
                ));
        }
    }

    private void attemptThreatAwareSpacing(CompanionEntity companion, ServerPlayerEntity owner, MobEntity target) {
        double desiredDistance = desiredEngagementDistance(companion, owner, target);
        if (!shouldAttemptThreatAwareSpacing(
            target.distanceTo(companion),
            desiredDistance,
            threatSpacingBuffer(companion),
            companion.canSee(target)
        )) {
            return;
        }
        Vec3d spacingPoint = chooseThreatAwareSpacingPoint(companion, owner, target, desiredDistance);
        if (spacingPoint == null) {
            return;
        }
        companion.getNavigation().startMovingTo(spacingPoint.x, spacingPoint.y, spacingPoint.z, Math.max(1.12D, combatNavigationSpeed(companion)));
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:spacing");
    }

    private void attemptCloseRangeReengage(CompanionEntity companion, MobEntity target) {
        if (!shouldAttemptCloseRangeReengage(
            companion.distanceTo(target),
            closeReengageRange(companion),
            companion.canSee(target),
            companion.getWorld().getTime() - this.lastManualAttackTick
        )) {
            return;
        }
        companion.getLookControl().lookAt(target, 30.0F, 30.0F);
        updateAttackCooldownProgress(companion);
        if (this.attackCooldownProgress < ATTACK_COOLDOWN_READY_PROGRESS) {
            String cooldownSummary = SUMMARY_COOLDOWN_PREFIX + String.format(Locale.ROOT, "%.2f", this.attackCooldownProgress);
            companion.getBehaviorSettings().setLastWorkCycleSummary(cooldownSummary);
            publishImmediateCombatCallout(companion, companion.getOwnerPlayer(), cooldownSummary, false);
            return;
        }
        if (companion.distanceTo(target) > ATTACK_REACH) {
            companion.getNavigation().startMovingTo(target, Math.max(1.2D, combatNavigationSpeed(companion)));
            return;
        }
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        long now = companion.getWorld().getTime();
        companion.swingHand(Hand.MAIN_HAND);
        // Critical hit: companion is falling and not on ground (like player critical hits)
        boolean isCriticalHit = !companion.isOnGround()
            && companion.getVelocity().y < 0
            && !companion.isClimbing()
            && !companion.isTouchingWater();
        if (companion.tryAttack(serverWorld, target)) {
            // Apply critical hit bonus damage (1.5x total, so add 0.5x as extra)
            if (isCriticalHit) {
                float baseDamage = (float) companion.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.ATTACK_DAMAGE);
                target.damage(serverWorld, companion.getDamageSources().mobAttack(companion), baseDamage * 0.5F);
            }
            // Sprint knockback: extra knockback when companion is sprinting
            if (companion.isSprinting()) {
                Vec3d knockbackDir = target.getPos().subtract(companion.getPos()).normalize();
                target.addVelocity(knockbackDir.x * 0.5D, 0.1D, knockbackDir.z * 0.5D);
                target.velocityModified = true;
            }
            // Exhaustion from attacking
            companion.addExhaustion(0.1D);
            this.lastManualAttackTick = now;
            this.attackCooldownProgress = 0.0D;
            this.lastSwingFailureTick = 0L;
            // Track combo on successful hit
            try {
                CombatComboTracker.ComboState comboState = this.combatComboTracker.recordHit(now);
                if (comboState.active() && comboState.comboCount() > 1) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "combat:combo:" + comboState.comboCount() + ":bonus=" + String.format("%.1f", comboState.bonusMultiplier())
                    );
                }
            } catch (Exception comboEx) {
                AiCompanionMod.LOGGER.debug("CombatComboTracker recordHit failed", comboEx);
            }
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                isCriticalHit ? "combat:pressure:critical" : "combat:pressure"
            );
        } else {
            this.lastSwingFailureTick = companion.getWorld().getTime();
        }
    }

    private void attemptCloseRangeReposition(CompanionEntity companion, ServerPlayerEntity owner, MobEntity target) {
        if (!shouldAttemptCloseRangeReposition(
            companion.distanceTo(target),
            closeRepositionRange(companion),
            companion.canSee(target),
            this.unreachableTicks,
            companion.getWorld().getTime() - this.lastCloseRepositionTick
        )) {
            return;
        }
        Vec3d reposition = chooseCloseRepositionPoint(companion, owner, target);
        if (reposition == null) {
            return;
        }
        companion.getNavigation().startMovingTo(reposition.x, reposition.y, reposition.z, Math.max(1.15D, combatNavigationSpeed(companion)));
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:reposition");
        this.lastNavigationPressureTick = companion.getWorld().getTime();
        this.lastCloseRepositionTick = companion.getWorld().getTime();
    }

    private void attemptVerticalReposition(CompanionEntity companion, ServerPlayerEntity owner, MobEntity target) {
        double verticalDelta = target.getY() - companion.getY();
        if (!shouldAttemptVerticalReposition(
            companion.distanceTo(target),
            verticalRepositionRange(companion),
            companion.canSee(target),
            verticalDelta,
            this.unreachableTicks,
            companion.getWorld().getTime() - this.lastCloseRepositionTick
        )) {
            return;
        }
        Vec3d reposition = chooseVerticalRepositionPoint(companion, owner, target, verticalDelta);
        if (reposition == null) {
            return;
        }
        companion.getNavigation().startMovingTo(reposition.x, reposition.y, reposition.z, Math.max(1.18D, combatNavigationSpeed(companion)));
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:vertical-reposition");
        this.lastNavigationPressureTick = companion.getWorld().getTime();
        this.lastCloseRepositionTick = companion.getWorld().getTime();
    }

    private Vec3d chooseCloseRepositionPoint(CompanionEntity companion, ServerPlayerEntity owner, MobEntity target) {
        Vec3d ownerAnchorPos = ownerCombatAnchorVec(companion, owner);
        Vec3d toTarget = target.getPos().subtract(companion.getPos());
        Vec3d horizontal = new Vec3d(toTarget.x, 0.0D, toTarget.z);
        if (horizontal.lengthSquared() < 0.0001D) {
            horizontal = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        Vec3d forward = horizontal.normalize();
        Vec3d lateral = new Vec3d(-forward.z, 0.0D, forward.x);
        Vec3d anchor = target.getPos().subtract(forward.multiply(Math.max(1.2D, ATTACK_REACH - 0.4D)));
        Vec3d[] candidates = new Vec3d[] {
            anchor.add(lateral.multiply(CLOSE_REPOSITION_OFFSET)),
            anchor.subtract(lateral.multiply(CLOSE_REPOSITION_OFFSET)),
            anchor
        };
        Vec3d best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Vec3d candidate : candidates) {
            if (!isWalkableCombatStandPoint(companion, BlockPos.ofFloored(candidate))) {
                continue;
            }
            double score = scoreCloseRepositionCandidate(candidate, target.getPos(), ownerAnchorPos);
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    private Vec3d chooseVerticalRepositionPoint(CompanionEntity companion, ServerPlayerEntity owner, MobEntity target, double verticalDelta) {
        Vec3d ownerAnchorPos = ownerCombatAnchorVec(companion, owner);
        Vec3d toTarget = target.getPos().subtract(companion.getPos());
        Vec3d horizontal = new Vec3d(toTarget.x, 0.0D, toTarget.z);
        if (horizontal.lengthSquared() < 0.0001D) {
            horizontal = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        Vec3d forward = horizontal.normalize();
        Vec3d lateral = new Vec3d(-forward.z, 0.0D, forward.x);
        double standY = verticalDelta > 0.0D ? target.getBlockY() - 1.0D : target.getBlockY();
        Vec3d anchor = new Vec3d(target.getX(), standY, target.getZ()).subtract(forward.multiply(Math.max(1.15D, ATTACK_REACH - 0.6D)));
        Vec3d[] candidates = new Vec3d[] {
            anchor.add(lateral.multiply(CLOSE_REPOSITION_OFFSET)),
            anchor.subtract(lateral.multiply(CLOSE_REPOSITION_OFFSET)),
            anchor,
            new Vec3d(target.getX(), standY, target.getZ())
        };
        Vec3d best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Vec3d candidate : candidates) {
            if (!isWalkableCombatStandPoint(companion, BlockPos.ofFloored(candidate))) {
                continue;
            }
            double score = scoreVerticalRepositionCandidate(candidate, target.getPos(), ownerAnchorPos, verticalDelta);
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    private Vec3d chooseThreatAwareSpacingPoint(CompanionEntity companion, ServerPlayerEntity owner, MobEntity target, double desiredDistance) {
        Vec3d ownerAnchorPos = ownerCombatAnchorVec(companion, owner);
        Vec3d away = companion.getPos().subtract(target.getPos());
        Vec3d horizontal = new Vec3d(away.x, 0.0D, away.z);
        if (horizontal.lengthSquared() < 0.0001D) {
            horizontal = companion.getPos().subtract(ownerAnchorPos);
        }
        if (horizontal.lengthSquared() < 0.0001D) {
            horizontal = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        Vec3d retreat = horizontal.normalize();
        Vec3d lateral = new Vec3d(-retreat.z, 0.0D, retreat.x);
        Vec3d anchor = target.getPos().add(retreat.multiply(desiredDistance));
        Vec3d[] candidates = new Vec3d[] {
            anchor.add(lateral.multiply(1.5D)),
            anchor.subtract(lateral.multiply(1.5D)),
            anchor
        };
        Vec3d best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Vec3d candidate : candidates) {
            if (!isWalkableCombatStandPoint(companion, BlockPos.ofFloored(candidate))) {
                continue;
            }
            double score = scoreThreatAwareSpacingCandidate(candidate, target.getPos(), ownerAnchorPos, desiredDistance);
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    private boolean isWalkableCombatStandPoint(CompanionEntity companion, BlockPos candidate) {
        var world = companion.getWorld();
        var feet = world.getBlockState(candidate);
        var head = world.getBlockState(candidate.up());
        var ground = world.getBlockState(candidate.down());
        return !feet.blocksMovement() && !head.blocksMovement() && ground.blocksMovement();
    }

    private static double scoreCloseRepositionCandidate(Vec3d candidate, Vec3d targetPos, Vec3d ownerPos) {
        double targetDistancePenalty = candidate.squaredDistanceTo(targetPos);
        double ownerDistancePenalty = candidate.squaredDistanceTo(ownerPos) * 0.08D;
        return -(targetDistancePenalty + ownerDistancePenalty);
    }

    private static double scoreVerticalRepositionCandidate(Vec3d candidate, Vec3d targetPos, Vec3d ownerPos, double verticalDelta) {
        double targetDistancePenalty = candidate.squaredDistanceTo(targetPos) * 0.9D;
        double ownerDistancePenalty = candidate.squaredDistanceTo(ownerPos) * 0.06D;
        double verticalBias = Math.abs(verticalDelta) * 0.35D;
        return -(targetDistancePenalty + ownerDistancePenalty) - verticalBias;
    }

    private static double scoreThreatAwareSpacingCandidate(Vec3d candidate, Vec3d targetPos, Vec3d ownerPos, double desiredDistance) {
        double targetDistance = Math.sqrt(candidate.squaredDistanceTo(targetPos));
        double desiredPenalty = Math.abs(targetDistance - desiredDistance) * 2.2D;
        double ownerDistancePenalty = candidate.squaredDistanceTo(ownerPos) * 0.04D;
        return -(desiredPenalty + ownerDistancePenalty);
    }

    private boolean isVisibleCombatTarget(CompanionEntity companion, MobEntity hostile) {
        if (companion == null || hostile == null || !hostile.isAlive()) {
            return false;
        }
        double sightRange = effectiveCombatSightRange(companion, hostile);
        return companion.canSee(hostile)
            && hasCombatSightLine(companion, hostile)
            && companion.squaredDistanceTo(hostile) <= sightRange * sightRange
            && isInFieldOfView(companion, hostile);
    }

    private boolean hasCombatSightLine(CompanionEntity companion, net.minecraft.entity.Entity target) {
        if (companion == null || target == null || companion.getWorld() == null) {
            return false;
        }
        Vec3d eyePos = companion.getEyePos();
        Vec3d targetEye = target.getEyePos();
        Vec3d targetCenter = target.getPos().add(0.0D, target.getHeight() * 0.5D, 0.0D);
        Vec3d targetFeet = target.getPos().add(0.0D, 0.2D, 0.0D);
        return hasClearSightLine(companion, eyePos, targetEye)
            || hasClearSightLine(companion, eyePos, targetCenter)
            || hasClearSightLine(companion, eyePos, targetFeet);
    }

    private boolean hasClearProjectilePath(CompanionEntity companion, net.minecraft.entity.Entity target) {
        if (companion == null || target == null) {
            return false;
        }
        Vec3d eyePos = companion.getEyePos();
        Vec3d targetChest = target.getPos().add(0.0D, target.getHeight() * 0.55D, 0.0D);
        Vec3d targetEye = target.getEyePos();
        return hasClearSightLine(companion, eyePos, targetChest) || hasClearSightLine(companion, eyePos, targetEye);
    }

    private boolean hasClearSightLine(CompanionEntity companion, Vec3d from, Vec3d to) {
        if (companion == null || companion.getWorld() == null || from == null || to == null) {
            return false;
        }
        HitResult hit = companion.getWorld().raycast(new RaycastContext(
            from,
            to,
            RaycastContext.ShapeType.COLLIDER,
            RaycastContext.FluidHandling.NONE,
            companion
        ));
        return hit.getType() == HitResult.Type.MISS;
    }

    private double effectiveCombatSightRange(CompanionEntity companion, MobEntity hostile) {
        double sightRange = effectiveAmbientSightRange(companion);
        if (hostile != null && hostile.hasStatusEffect(StatusEffects.INVISIBILITY)) {
            sightRange *= INVISIBLE_SIGHT_MULTIPLIER;
        }
        if (companion != null && hostile != null && companion.getY() - hostile.getY() >= HEIGHT_ADVANTAGE_BLOCKS) {
            sightRange *= HEIGHT_SIGHT_BONUS;
        }
        return Math.max(4.0D, sightRange);
    }

    private double effectiveAmbientSightRange(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return COMBAT_SIGHT_RANGE;
        }
        double sightRange = COMBAT_SIGHT_RANGE;
        if (isDarkSightPenaltyActive(companion)) {
            sightRange *= DARK_SIGHT_MULTIPLIER;
        }
        if (companion.isSubmergedInWater()) {
            sightRange = Math.min(sightRange, UNDERWATER_SIGHT_RANGE);
        }
        if (net.minecraft.world.World.NETHER.equals(companion.getWorld().getRegistryKey())) {
            sightRange = Math.min(sightRange, netherSightRange(companion));
        }
        return Math.max(6.0D, sightRange);
    }

    private boolean isDarkSightPenaltyActive(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return false;
        }
        int lightLevel = companion.getWorld().getLightLevel(companion.getBlockPos());
        boolean nightOutdoor = companion.getWorld().isSkyVisible(companion.getBlockPos())
            && NightCombatModifier.isNight(companion.getWorld().getTime());
        return lightLevel <= DARK_LIGHT_THRESHOLD && !nightOutdoor;
    }

    private double netherSightRange(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return NETHER_SIGHT_RANGE;
        }
        String biomePath = companion.getWorld()
            .getBiome(companion.getBlockPos())
            .getKey()
            .map(key -> key.getValue().getPath())
            .orElse("");
        return "soul_sand_valley".equals(biomePath) ? SOUL_SAND_SIGHT_RANGE : NETHER_SIGHT_RANGE;
    }

    private boolean isInFieldOfView(CompanionEntity companion, net.minecraft.entity.Entity target) {
        if (companion == null || target == null) {
            return false;
        }
        Vec3d toTarget = target.getPos().subtract(companion.getPos());
        Vec3d horizontal = new Vec3d(toTarget.x, 0.0D, toTarget.z);
        if (horizontal.lengthSquared() < 0.0001D) {
            return true;
        }
        double targetYaw = Math.toDegrees(Math.atan2(horizontal.z, horizontal.x)) - 90.0D;
        double yawDelta = normalizeDegrees(targetYaw - companion.getYaw());
        return Math.abs(yawDelta) <= COMBAT_HALF_FOV_DEGREES;
    }

    private static double normalizeDegrees(double degrees) {
        double wrapped = degrees % 360.0D;
        if (wrapped > 180.0D) {
            return wrapped - 360.0D;
        }
        if (wrapped < -180.0D) {
            return wrapped + 360.0D;
        }
        return wrapped;
    }

    private static double yawTo(net.minecraft.util.math.Vec3d from, net.minecraft.util.math.Vec3d to) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        return Math.toDegrees(Math.atan2(-dx, dz));
    }

    private void rotateTowardAttacker(CompanionEntity companion, net.minecraft.entity.Entity attacker) {
        if (companion == null || attacker == null || isInFieldOfView(companion, attacker)) {
            return;
        }
        Vec3d toAttacker = attacker.getPos().subtract(companion.getPos());
        if (toAttacker.lengthSquared() < 0.0001D) {
            return;
        }
        double targetYaw = Math.toDegrees(Math.atan2(toAttacker.z, toAttacker.x)) - 90.0D;
        double yawDelta = normalizeDegrees(targetYaw - companion.getYaw());
        double clampedDelta = Math.max(-90.0D, Math.min(90.0D, yawDelta));
        companion.setYaw((float) (companion.getYaw() + clampedDelta));
        companion.getLookControl().lookAt(attacker, 30.0F, 30.0F);
    }

    private static double distancePriorityScore(double companionDistance, double ownerAnchorDistance, double idealDistance) {
        return Math.max(0.0D, 12.0D - Math.abs(companionDistance - idealDistance) * 2.4D)
            + Math.max(0.0D, 8.0D - Math.abs(ownerAnchorDistance - idealDistance) * 1.2D);
    }

    private MobEntity selectTarget(CompanionEntity companion, ServerPlayerEntity owner) {
        boolean ownerUnderThreat = isOwnerUnderThreat(owner, companion);
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.COMBAT_SUPPORT
            && companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.GUARD_AREA
            && companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.PATROL_AREA
            && !ownerUnderThreat) {
            return null;
        }

        String requestedTarget = CombatTargeting.normalizeRequestedTarget(companion.getBehaviorSettings().getRequestedCombatTarget());
        double scanRange = currentScanRange(companion);
        boolean huntPassive = isPassiveAnimalTarget(requestedTarget);
        List<MobEntity> hostiles = companion.getWorld()
            .getEntitiesByClass(
                MobEntity.class,
                companion.getBoundingBox().expand(scanRange),
                hostile -> hostile.isAlive()
                    && (isCombatThreat(hostile) || (huntPassive && isPassiveAnimal(hostile)))
                    && matchesRequestedTarget(hostile, requestedTarget)
                    && matchesGuardArea(hostile, companion)
            );

        if (hostiles.isEmpty() && !requestedTarget.isBlank()) {
            return null;
        }
        if (requestedTarget.isBlank() && !ownerUnderThreat && !shouldEngageForRiskBudget(companion, owner, hostiles.size())) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("combat:risk_budget");
            return null;
        }
        // Skip confidence check when player explicitly commanded a target — always engage
        if (requestedTarget.isBlank() && !this.confidenceCombatDecision.shouldEngage(companion.getConfidenceTracker().getConfidence(), hostiles.size())) {
            return null;
        }

        CombatAIIntegrator.CombatContext combatContext = buildCombatContext(companion, owner, hostiles);
        String combatAiState = this.combatAIIntegrator.evaluateSituation(combatContext);
        String multiTargetPlan = this.multiTargetCombat.evaluateMultiThreat(
            hostiles.stream().map(entity -> (net.minecraft.entity.LivingEntity) entity).toList()
        );
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:ai:" + combatAiState + ":" + multiTargetPlan);

        // Record night combat status for awareness (staggered: only when selecting targets)
        try {
            boolean isNight = NightCombatModifier.isNight(companion.getWorld().getTime());
            if (isNight) {
                NightCombatModifier.CombatNightAdjustment nightAdj = NightCombatModifier.modifyCombat(
                    true, false, companion.getWorld().getMoonSize());
                if (nightAdj.warnMoonMobs()) {
                    companion.getMemorySystem().record(
                        MemoryEventType.HAZARD,
                        nightAdj.statusCode() + ":hostiles=" + hostiles.size(),
                        2,
                        companion.getWorld().getTime(),
                        companion.getBlockPos()
                    );
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("NightCombatModifier target selection failed", e);
        }

        return prioritizeTargetsForEngagement(hostiles, companion, owner).stream()
            .max(Comparator.comparingDouble(hostile ->
                scoreTarget(companion, owner, hostile)
                    + ThreatPriorityCalculator.computeScore(hostile, companion)
                    + contextualTargetPriority(companion, owner, hostile, hostiles)
                    + personalityStyleBonus(companion, owner, hostile)))
            .orElse(null);
    }

    private boolean isCombatThreat(MobEntity hostile) {
        return hostile instanceof HostileEntity || hostile instanceof SlimeEntity;
    }

    private static boolean isPassiveAnimal(MobEntity mob) {
        return mob instanceof net.minecraft.entity.passive.AnimalEntity;
    }

    private static final java.util.Set<String> PASSIVE_ANIMAL_TARGETS = java.util.Set.of(
        "sheep", "cow", "pig", "chicken", "rabbit", "horse", "donkey", "mule",
        "llama", "goat", "fox", "turtle", "frog", "bee", "mooshroom", "camel",
        "armadillo", "sniffer", "passive"
    );

    private static boolean isPassiveAnimalTarget(String requestedTarget) {
        if (requestedTarget == null || requestedTarget.isBlank() || "hostile".equals(requestedTarget)) {
            return false;
        }
        String normalized = requestedTarget.toLowerCase(java.util.Locale.ROOT).trim();
        return PASSIVE_ANIMAL_TARGETS.contains(normalized);
    }

    /**
     * R2-M6: Emit a warning status code when attacking a neutral mob (Angerable)
     * that may cause group aggro (e.g. zombified piglins, endermen, wolves, bees).
     * The attack still proceeds if commanded, but the warning is recorded.
     */
    private void emitNeutralMobAggroWarning(CompanionEntity companion, MobEntity target) {
        if (!(target instanceof Angerable)) {
            return;
        }
        String typeKey = hostileTypeKey(target);
        long nearbyGroupCount = companion.getWorld()
            .getEntitiesByClass(MobEntity.class, companion.getBoundingBox().expand(16.0D),
                mob -> mob.isAlive() && mob != target && mob.getType() == target.getType())
            .size();
        if (nearbyGroupCount > 0) {
            String warningCode = "combat:neutral_aggro_warning:type=" + typeKey
                + ":nearby_same=" + nearbyGroupCount;
            companion.getMemorySystem().record(
                MemoryEventType.HAZARD,
                warningCode,
                3,
                companion.getWorld().getTime(),
                target.getBlockPos()
            );
            AiCompanionMod.LOGGER.warn(
                "Neutral mob aggro warning: attacking {} with {} others of same type nearby",
                typeKey, nearbyGroupCount
            );
        }
    }

    private boolean handleCreeperThreat(CompanionEntity companion, ServerPlayerEntity owner, MobEntity target) {
        if (!(target instanceof CreeperEntity creeper)) {
            return false;
        }
        double distance = companion.distanceTo(creeper);
        if (distance <= CREEPER_FLEE_DISTANCE || creeper.getFuseSpeed() > 0) {
            maintainShieldPosture(companion);
            Vec3d retreatPoint = chooseCreeperRetreatPoint(companion, owner, creeper);
            companion.getNavigation().startMovingTo(
                retreatPoint.x,
                retreatPoint.y,
                retreatPoint.z,
                Math.max(1.25D, combatNavigationSpeed(companion))
            );
            String creeperRetreatSummary = SUMMARY_CREEPER_RETREAT_PREFIX + ":fuse=" + (creeper.getFuseSpeed() > 0 ? CREEPER_SHIELD_FUSE_THRESHOLD : 0);
            companion.getBehaviorSettings().setLastWorkCycleSummary(creeperRetreatSummary);
            publishImmediateCombatCallout(companion, owner, creeperRetreatSummary, true);
            return true;
        }
        if (distance < CREEPER_SAFE_DISTANCE) {
            Vec3d retreatPoint = chooseCreeperRetreatPoint(companion, owner, creeper);
            companion.getNavigation().startMovingTo(
                retreatPoint.x,
                retreatPoint.y,
                retreatPoint.z,
                Math.max(1.18D, combatNavigationSpeed(companion))
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_CREEPER_REPOSITION);
            publishImmediateCombatCallout(companion, owner, SUMMARY_CREEPER_REPOSITION, false);
            return true;
        }
        if (hasRangedWeapon(companion)) {
            if (!hasClearProjectilePath(companion, target)) {
                return false;
            }
            companion.getLookControl().lookAt(target, 30.0F, 30.0F);
            companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_CREEPER_RANGED_READY);
            publishImmediateCombatCallout(companion, owner, SUMMARY_CREEPER_RANGED_READY, false);
            return true;
        }
        return false;
    }

    private Vec3d chooseCreeperRetreatPoint(CompanionEntity companion, ServerPlayerEntity owner, CreeperEntity creeper) {
        Vec3d anchorPos = ownerCombatAnchorVec(companion, owner);
        Vec3d awayFromCreeper = anchorPos.subtract(creeper.getPos());
        if (awayFromCreeper.lengthSquared() < 0.001D) {
            awayFromCreeper = companion.getPos().subtract(creeper.getPos());
        }
        if (awayFromCreeper.lengthSquared() < 0.001D) {
            awayFromCreeper = new Vec3d(0.0D, 0.0D, 1.0D);
        }
        return anchorPos.add(awayFromCreeper.normalize().multiply(CREEPER_SAFE_DISTANCE));
    }

    private boolean hasRangedWeapon(CompanionEntity companion) {
        String itemName = companion.getMainHandStack().getItem().toString().toLowerCase(Locale.ROOT);
        return itemName.contains("bow") || itemName.contains("crossbow") || itemName.contains("trident");
    }

    private void navigateCombatApproach(CompanionEntity companion, ServerPlayerEntity owner, MobEntity target) {
        if (handleIncomingThreatDodge(companion, target)) {
            return;
        }
        handleCombatShieldTiming(companion, target);
        if (handleCombatPotionUsage(companion, target)) {
            return;
        }
        if (handleCombatHealing(companion, target)) {
            return;
        }
        attemptCombatWeaponSwap(companion, target);
        if (target instanceof ElderGuardianEntity elderGuardian && handleElderGuardianApproach(companion, elderGuardian)) {
            return;
        }
        if (target instanceof WardenEntity warden && handleWardenApproach(companion, warden)) {
            return;
        }
        if (target instanceof EnderDragonEntity dragon && handleEnderDragonApproach(companion, dragon)) {
            return;
        }
        if (target instanceof WitherEntity wither && handleWitherBossApproach(companion, owner, wither)) {
            return;
        }
        if (handleCreeperThreat(companion, owner, target)) {
            return;
        }
        if (hasRangedWeapon(companion) && !hasClearProjectilePath(companion, target)) {
            Vec3d reposition = chooseThreatAwareSpacingPoint(companion, owner, target, desiredEngagementDistance(companion, owner, target));
            if (reposition != null) {
                companion.getNavigation().startMovingTo(reposition.x, reposition.y, reposition.z, Math.max(1.0D, combatNavigationSpeed(companion)));
                companion.getBehaviorSettings().setLastWorkCycleSummary("combat:line_of_sight:reposition");
                return;
            }
        }
        BlockPos ownerCombatAnchor = ownerCombatAnchor(companion, owner);
        float healthRatio = companion.getHealth() / companion.getMaxHealth();
        List<MobEntity> nearbyCombatHostiles = companion.getWorld()
            .getEntitiesByClass(MobEntity.class, companion.getBoundingBox().expand(currentScanRange(companion)), hostile ->
                hostile.isAlive() && isCombatThreat(hostile) && isVisibleCombatTarget(companion, hostile));
        int nearbyHostiles = Math.max(1, nearbyCombatHostiles.size());
        String hostileType = hostileTypeKey(target);
        int sameTypeCount = (int) nearbyCombatHostiles.stream().filter(hostile -> hostileTypeKey(hostile).equals(hostileType)).count();
        DefensiveStrategy.DefenseAction defenseAction = this.defensiveStrategy.getDefenseAction(
            healthRatio,
            nearbyHostiles,
            hostileType,
            Math.max(1, sameTypeCount),
            nearbyCombatHostiles
                .isEmpty()
                ? 1
                : nearbyCombatHostiles.size()
        );
        String environment = this.environmentCombat.useEnvironment(target.getBlockPos(), companion.getWorld());
        String adaptiveStyle = combatStyleStatusCode(hostileType, this.combatStatsTracker.getWinRate(hostileType));
        updateCombatStrategySummary(companion, combatWeaponStatusCode(selectWeaponType(companion, target)), companion.getBlockPos());
        updateCombatStrategySummary(companion, adaptiveStyle, companion.getBlockPos());
        updateCombatStrategySummary(
            companion,
            combatInventoryStatusCode(this.combatInventoryManager.prioritizeInventory(List.of(
                companion.getMainHandStack(),
                companion.getOffHandStack()
            ))),
            companion.getBlockPos()
        );
        if (shouldRecommendCombatItemUse(companion, healthRatio)) {
            updateCombatStrategySummary(companion, combatItemStatusCode(healthRatio), companion.getBlockPos());
        }
        String combatAiState = this.combatAIIntegrator.evaluateSituation(buildCombatContext(companion, owner, nearbyCombatHostiles));
        String multiTargetPlan = this.multiTargetCombat.evaluateMultiThreat(
            nearbyCombatHostiles.stream()
                .map(entity -> (net.minecraft.entity.LivingEntity) entity)
                .toList()
        );
        GroupFormationManager.CombatRole formationRole = this.groupFormationManager.autoAssignRole(
            companion.getMainHandStack(),
            companion.getOffHandStack(),
            companion.getArmorItems().iterator().hasNext() ? companion.getArmorItems().iterator().next() : ItemStack.EMPTY
        );
        boolean ownerFragile = owner.getHealth() <= ownerFragilityHealthThreshold(companion);
        String mobSpecific = mobSpecificStatusCode(hostileType);
        if (!mobSpecific.isBlank()) {
            updateCombatStrategySummary(companion, mobSpecific, target.getBlockPos());
        }
        if (this.combatFormationController.shouldApplyFormation(nearbyHostiles, ownerFragile, multiTargetPlan)) {
            CombatFormationController.FormationPlan formationPlan = this.combatFormationController.planFormation(
                companion.getPos(),
                ownerCombatAnchorVec(companion, owner),
                target.getPos(),
                formationRole,
                ownerFragile,
                nearbyHostiles,
                healthRatio
            );
            Vec3d formationAnchor = formationPlan.anchor();
            companion.getNavigation().startMovingTo(
                formationAnchor.x,
                formationAnchor.y,
                formationAnchor.z,
                Math.max(1.0D, combatNavigationSpeed(companion))
            );
            updateCombatStrategySummary(companion, formationPlan.summaryCode(), BlockPos.ofFloored(formationAnchor));
            return;
        }
        if (handleCombatTrapPlan(companion, target, nearbyHostiles)) {
            return;
        }
        if (handleTerrainExploitation(companion, target)) {
            return;
        }
        if (shouldUseZigzagEvasion(hostileType, companion.distanceTo(target))) {
            List<BlockPos> path = this.evasionStrategy.getZigzagPath(companion.getBlockPos(), target.getBlockPos());
            if (path.size() >= 2) {
                BlockPos midpoint = path.get(1);
                companion.getNavigation().startMovingTo(midpoint.getX(), midpoint.getY(), midpoint.getZ(), combatNavigationSpeed(companion));
                updateCombatStrategySummary(companion, "combat:evasion:zigzag", midpoint);
                return;
            }
        }
        if (shouldUseHighGround(hostileType, companion.distanceTo(target), environment)) {
            BlockPos highGround = this.terrainCombatStrategy.findHighGround(companion.getBlockPos(), 8);
            companion.getNavigation().startMovingTo(highGround.getX(), highGround.getY(), highGround.getZ(), combatNavigationSpeed(companion));
            updateCombatStrategySummary(companion, "combat:terrain:high_ground", highGround);
            return;
        }
        if (defenseAction == DefensiveStrategy.DefenseAction.SHIELD_UP) {
            BlockPos shieldPosition = this.defensiveStrategy.getProtectAllyPosition(ownerCombatAnchor, target.getBlockPos(), hostileType);
            companion.getNavigation().startMovingTo(shieldPosition.getX(), shieldPosition.getY(), shieldPosition.getZ(), combatNavigationSpeed(companion));
            updateCombatStrategySummary(companion, defenseStatusCode(defenseAction), shieldPosition);
            return;
        }
        if ("funnel".equals(multiTargetPlan)) {
            LureCombatStrategy.LurePlan lurePlan = this.lureCombatStrategy.lureSingleTarget(target, ownerCombatAnchor);
            companion.getNavigation().startMovingTo(lurePlan.safePos().getX(), lurePlan.safePos().getY(), lurePlan.safePos().getZ(), combatNavigationSpeed(companion));
            updateCombatStrategySummary(companion, lureStatusCode(hostileTypeKey(target), lurePlan), lurePlan.safePos());
            return;
        }
        if (shouldUseFlankingApproach(combatAiState, multiTargetPlan, companion.distanceTo(target))) {
            BlockPos flank = this.teamCombatStrategy.getFlankingPosition(ownerCombatAnchor, target.getBlockPos());
            companion.getNavigation().startMovingTo(flank.getX(), flank.getY(), flank.getZ(), combatNavigationSpeed(companion));
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                this.combatCommunication.reportCombatStatus(CombatCommunication.CombatState.ENGAGING),
                2,
                companion.getWorld().getTime(),
                flank
            );
            updateCombatStrategySummary(companion, "combat:strategy:flank", flank);
            return;
        }
        updateCombatStrategySummary(companion, environmentStatusCode(environment), target.getBlockPos());
        companion.getNavigation().startMovingTo(target, combatNavigationSpeed(companion));
    }

    private boolean handleCombatTrapPlan(CompanionEntity companion, MobEntity target, int nearbyHostiles) {
        if (companion == null || target == null) {
            return false;
        }
        var trapInv = companion.getInventoryController();
        CombatTrapController.TrapPlan plan = this.combatTrapController.plan(
            companion.getTarget() != null,
            nearbyHostiles,
            false,
            false,
            false,
            false,
            true,
            trapInv != null ? trapInv.countMatchingTarget("tnt") : 0,
            trapInv != null ? trapInv.countMatchingTarget("cobweb") : 0
        );
        if (!plan.shouldAvoid() && !plan.shouldDeploy()) {
            return false;
        }
        String summary = this.combatTrapController.execute(companion, plan);
        updateCombatStrategySummary(companion, summary, companion.getBlockPos());
        return true;
    }

    private boolean handleTerrainExploitation(CompanionEntity companion, MobEntity target) {
        if (companion == null || target == null) {
            return false;
        }
        CombatTerrainExploiter.TerrainPlan plan = this.combatTerrainExploiter.plan(
            false,
            target instanceof net.minecraft.entity.mob.EndermanEntity,
            false,
            target instanceof SkeletonEntity,
            false,
            companion.getY() - target.getY(),
            true
        );
        if (!plan.shouldExploit() && !plan.shouldReposition()) {
            return false;
        }
        if (plan.summaryCode().contains("seek_high_ground")) {
            BlockPos highGround = this.terrainCombatStrategy.findHighGround(companion.getBlockPos(), 8);
            companion.getNavigation().startMovingTo(highGround.getX(), highGround.getY(), highGround.getZ(), combatNavigationSpeed(companion));
            updateCombatStrategySummary(companion, plan.summaryCode(), highGround);
            return true;
        }
        updateCombatStrategySummary(companion, plan.summaryCode(), companion.getBlockPos());
        return plan.shouldReposition();
    }

    private boolean handleIncomingThreatDodge(CompanionEntity companion, MobEntity target) {
        if (companion == null || companion.getWorld() == null) {
            return false;
        }
        List<CombatDodgeController.ThreatSnapshot> threats = companion.getWorld()
            .getOtherEntities(
                companion,
                companion.getBoundingBox().expand(CombatDodgeController.DETECT_RANGE),
                entity -> entity instanceof PersistentProjectileEntity
                    || entity instanceof WitherSkullEntity
                    || entity instanceof ProjectileEntity)
            .stream()
            .filter(entity -> !(entity instanceof ProjectileEntity projectile) || projectile.getOwner() != companion)
            .map(entity -> new CombatDodgeController.ThreatSnapshot(
                entity instanceof WitherSkullEntity ? "wither_skull" : entity instanceof net.minecraft.entity.projectile.FireballEntity ? "fireball" : "arrow",
                entity.getPos(),
                entity.getVelocity()))
            .toList();
        boolean sonicCharging = target instanceof WardenEntity warden && warden.chargingSonicBoomAnimationState.isRunning();
        Vec3d sonicSource = sonicCharging ? target.getPos() : null;
        CombatDodgeController.DodgePlan plan = this.combatDodgeController.analyzeThreats(
            companion.getPos(),
            threats,
            sonicSource,
            sonicCharging
        );
        if (!plan.shouldDodge()) {
            return false;
        }
        String summary = this.combatDodgeController.applyPlan(companion, plan, Math.max(1.25D, combatNavigationSpeed(companion)));
        updateCombatStrategySummary(companion, summary, BlockPos.ofFloored(plan.dodgeTarget()));
        return true;
    }

    private boolean handleCombatHealing(CompanionEntity companion, MobEntity target) {
        if (companion == null || target == null || companion.getInventoryController() == null) {
            return false;
        }
        CombatHealingController.HealingPlan plan = this.combatHealingController.plan(
            companion.getHealth(),
            companion.getMaxHealth(),
            target instanceof WitherEntity || target instanceof EnderDragonEntity || target instanceof WardenEntity || target instanceof ElderGuardianEntity,
            companion.hasStatusEffect(StatusEffects.WITHER) || companion.hasStatusEffect(StatusEffects.DARKNESS),
            companion.getInventoryController().countMatchingTarget("milk_bucket"),
            companion.getInventoryController().countMatchingTarget("golden_apple"),
            companion.getInventoryController().countMatchingTarget("healing_potion") + companion.getInventoryController().countMatchingTarget("potion"),
            companion.getInventoryController().countMatchingTarget("food")
        );
        if (!plan.shouldHeal()) {
            return false;
        }
        if (plan.clearsStatus()) {
            if (useMilkBucketForStatusRelief(companion)) {
                updateCombatStrategySummary(companion, plan.summaryCode(), companion.getBlockPos());
                return true;
            }
            return false;
        }
        List<ItemStack> healingItems = companion.getInventoryController().extractMatchingStacks(plan.inventoryTarget(), 1);
        if (healingItems.isEmpty()) {
            return false;
        }
        ItemStack healingItem = healingItems.getFirst().copy();
        companion.equipStack(EquipmentSlot.MAINHAND, healingItem);
        companion.setCurrentHand(Hand.MAIN_HAND);
        companion.swingHand(Hand.MAIN_HAND);
        companion.heal(plan.healAmount());
        companion.clearActiveItem();
        updateCombatStrategySummary(companion, plan.summaryCode(), companion.getBlockPos());
        return true;
    }

    private boolean handleCombatPotionUsage(CompanionEntity companion, MobEntity target) {
        if (companion == null || target == null || companion.getInventoryController() == null) {
            return false;
        }
        CombatPotionController.PotionPlan plan = this.combatPotionController.plan(
            companion.getTarget() != null,
            companion.getWorld().getDimension().ultrawarm(),
            companion.hasStatusEffect(StatusEffects.FIRE_RESISTANCE),
            companion.hasStatusEffect(StatusEffects.STRENGTH),
            companion.hasStatusEffect(StatusEffects.SPEED),
            companion.distanceTo(target),
            visibleCombatThreatCount(companion),
            companion.getInventoryController().countMatchingTarget("fire_resistance_potion"),
            companion.getInventoryController().countMatchingTarget("strength_potion"),
            companion.getInventoryController().countMatchingTarget("speed_potion"),
            companion.getInventoryController().countMatchingTarget("splash_potion")
        );
        if (!plan.shouldUse()) {
            return false;
        }
        String status = this.combatPotionController.execute(companion, plan);
        updateCombatStrategySummary(companion, status, companion.getBlockPos());
        return !"combat:potion:missing".equals(status);
    }

    private void attemptCombatWeaponSwap(CompanionEntity companion, MobEntity target) {
        if (companion == null || target == null || companion.getWorld() == null) {
            return;
        }
        var swapInv = companion.getInventoryController();
        CombatWeaponSwapController.WeaponSwapPlan plan = this.combatWeaponSwapController.plan(
            selectWeaponType(companion, target),
            classifyWeaponType(companion.getMainHandStack()),
            hostileTypeKey(target),
            companion.distanceTo(target),
            companion.canSee(target),
            hasStoredWeapon(companion, "bow"),
            hasStoredWeapon(companion, "crossbow"),
            hasStoredWeapon(companion, "sword") || matchesWeaponType(companion.getMainHandStack(), "sword"),
            hasStoredWeapon(companion, "axe"),
            hasStoredWeapon(companion, "trident"),
            swapInv != null && swapInv.countMatchingTarget("arrow") > 0,
            this.lastWeaponSwapTick,
            companion.getWorld().getTime()
        );
        if (plan.shouldSwap() && equipCombatWeapon(companion, plan.desiredWeapon())) {
            this.lastWeaponSwapTick = companion.getWorld().getTime();
        }
        updateCombatStrategySummary(companion, plan.summaryCode(), companion.getBlockPos());
    }

    private boolean handleElderGuardianApproach(CompanionEntity companion, ElderGuardianEntity elderGuardian) {
        ElderGuardianStrategy.ElderGuardianTacticalPlan plan = analyzeElderGuardianPlan(companion);
        BossPhaseTracker.BossPhaseSnapshot phaseSnapshot = this.bossPhaseTracker.trackElderGuardian(
            companion.hasStatusEffect(StatusEffects.MINING_FATIGUE),
            companion.isSubmergedInWater(),
            companion.getMaxAir() > 0
                && companion.getAir() <= Math.round(companion.getMaxAir() * ElderGuardianStrategy.LOW_AIR_RATIO),
            companion.getWorld().getTime()
        );
        updateCombatStrategySummary(companion, bossPhaseStatusCode(elderGuardianStatusCode(plan), phaseSnapshot), elderGuardian.getBlockPos());
        equipElderGuardianStrategyWeapon(companion, plan);
        if (plan.cleanseFatigue()) {
            useMilkBucketForStatusRelief(companion);
        }
        Vec3d movementTarget = this.elderGuardianStrategy.chooseMovementTarget(companion.getPos(), elderGuardian.getPos(), plan);
        companion.getNavigation().startMovingTo(
            movementTarget.x,
            movementTarget.y,
            movementTarget.z,
            Math.max(1.0D, combatNavigationSpeed(companion))
        );
        companion.getBehaviorSettings().setLastWorkCycleSummary(plan.summaryCode());
        return true;
    }

    private boolean handleWardenApproach(CompanionEntity companion, WardenEntity warden) {
        WardenStrategy.WardenTacticalPlan plan = analyzeWardenPlan(companion, warden);
        BossPhaseTracker.BossPhaseSnapshot phaseSnapshot = this.bossPhaseTracker.trackWarden(
            warden.getAnger(),
            warden.chargingSonicBoomAnimationState.isRunning(),
            companion.hasStatusEffect(StatusEffects.DARKNESS),
            companion.getWorld().getTime()
        );
        updateCombatStrategySummary(companion, bossPhaseStatusCode(wardenStatusCode(plan), phaseSnapshot), warden.getBlockPos());
        equipWardenStrategyWeapon(companion, plan);
        companion.setSneaking(plan.sneak());
        companion.setSprinting(false);
        Vec3d movementTarget = this.wardenStrategy.chooseMovementTarget(companion.getPos(), warden.getPos(), plan);
        companion.getNavigation().startMovingTo(
            movementTarget.x,
            movementTarget.y,
            movementTarget.z,
            Math.max(1.0D, combatNavigationSpeed(companion))
        );
        companion.getBehaviorSettings().setLastWorkCycleSummary(plan.summaryCode());
        return true;
    }

    private boolean handleEnderDragonApproach(CompanionEntity companion, EnderDragonEntity dragon) {
        EndCrystalEntity crystal = selectPriorityDragonCrystal(companion, dragon);
        Phase currentPhase = dragon.getPhaseManager().getCurrent();
        PhaseType<?> phaseType = currentPhase == null ? PhaseType.HOLDING_PATTERN : currentPhase.getType();
        boolean sittingOrHovering = currentPhase != null && currentPhase.isSittingOrHovering();
        BossPhaseTracker.BossPhaseSnapshot phaseSnapshot = this.bossPhaseTracker.trackDragon(
            phaseType,
            sittingOrHovering,
            companion.getWorld().getTime()
        );
        EnderDragonStrategy.DragonTacticalPlan plan = this.enderDragonStrategy.analyze(
            phaseType,
            sittingOrHovering,
            companion.distanceTo(dragon),
            crystal == null ? 0 : 1,
            companion.canSee(dragon),
            hasAvailableWeaponType(companion, "bow") || hasAvailableWeaponType(companion, "crossbow"),
            hasAvailableWeaponType(companion, "sword") || hasAvailableWeaponType(companion, "axe")
        );
        updateCombatStrategySummary(companion, bossPhaseStatusCode(enderDragonStatusCode(plan), phaseSnapshot), dragon.getBlockPos());
        equipDragonStrategyWeapon(companion, plan);
        if (plan.prioritizeCrystals() && crystal != null) {
            if (attackPriorityEndCrystal(companion, crystal)) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("combat:dragon:crystal_break");
                return true;
            }
            Vec3d crystalTarget = this.enderDragonStrategy.chooseMovementTarget(companion.getPos(), dragon.getPos(), crystal.getPos(), plan);
            companion.getNavigation().startMovingTo(crystalTarget.x, crystalTarget.y, crystalTarget.z, Math.max(1.0D, combatNavigationSpeed(companion)));
            companion.getBehaviorSettings().setLastWorkCycleSummary(plan.summaryCode());
            return true;
        }
        Vec3d movementTarget = this.enderDragonStrategy.chooseMovementTarget(companion.getPos(), dragon.getPos(), null, plan);
        if (plan.landingWindow()) {
            companion.getNavigation().startMovingTo(movementTarget.x, movementTarget.y, movementTarget.z, Math.max(1.1D, combatNavigationSpeed(companion)));
            if (companion.canSee(dragon)
                && companion.distanceTo(dragon) <= EnderDragonStrategy.LANDING_MELEE_DISTANCE
                && companion.getWorld() instanceof ServerWorld serverWorld) {
                companion.swingHand(Hand.MAIN_HAND);
                companion.tryAttack(serverWorld, dragon);
            }
            companion.getBehaviorSettings().setLastWorkCycleSummary(plan.summaryCode());
            return true;
        }
        companion.getNavigation().startMovingTo(movementTarget.x, movementTarget.y, movementTarget.z, Math.max(1.0D, combatNavigationSpeed(companion)));
        companion.getBehaviorSettings().setLastWorkCycleSummary(plan.summaryCode());
        return true;
    }

    private boolean handleWitherBossApproach(CompanionEntity companion, ServerPlayerEntity owner, WitherEntity wither) {
        WitherBossStrategy.WitherTacticalPlan plan = analyzeWitherPlan(companion, wither);
        dev.aicompanion.mod.combat.strategy.BossPatternRecognizer.WitherPhaseInfo phaseInfo = this.bossPatternRecognizer.recognizeWitherPhase(
            Math.max(0, Math.round(wither.getHealth())),
            Math.max(1, Math.round(wither.getMaxHealth()))
        );
        BossPhaseTracker.BossPhaseSnapshot phaseSnapshot = this.bossPhaseTracker.trackWither(
            wither.getHealth() / Math.max(1.0D, wither.getMaxHealth()),
            companion.getWorld().getTime()
        );
        updateCombatStrategySummary(
            companion,
            bossPhaseStatusCode(witherBossStatusCode(plan, phaseInfo.phaseCode()), phaseSnapshot),
            wither.getBlockPos()
        );
        equipWitherStrategyWeapon(companion, plan);
        if (plan.raiseShield() && hasShieldAvailable(companion) && this.shieldCooldownTicks <= 0) {
            this.shieldBlockTicksRemaining = Math.max(this.shieldBlockTicksRemaining, SHIELD_BLOCK_DURATION);
            companion.setCurrentHand(Hand.OFF_HAND);
        }
        if (!plan.dodgeSkulls() && !plan.backOff() && !plan.closeForMelee()) {
            return false;
        }
        Vec3d movementTarget = this.witherBossStrategy.chooseMovementTarget(
            companion.getPos(),
            wither.getPos(),
            ownerCombatAnchorVec(companion, owner),
            plan
        );
        companion.getNavigation().startMovingTo(
            movementTarget.x,
            movementTarget.y,
            movementTarget.z,
            Math.max(plan.phase2() ? 1.2D : 1.0D, combatNavigationSpeed(companion))
        );
        companion.getBehaviorSettings().setLastWorkCycleSummary(plan.summaryCode());
        return true;
    }

    private boolean matchesGuardArea(MobEntity hostile, CompanionEntity companion) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.GUARD_AREA
            && companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.PATROL_AREA) {
            return true;
        }
        BlockPos anchor = companion.getBehaviorSettings().getRequestedGuardAnchor();
        if (anchor == null) {
            return true;
        }
        double radius = Math.max(4.0D, companion.getBehaviorSettings().getRequestedGuardRadius() + 2.0D);
        double scanRange = currentScanRange(companion);
        return hostile.getBlockPos().isWithinDistance(anchor, radius)
            || hostile.squaredDistanceTo(companion) <= scanRange * scanRange;
    }

    private boolean shouldRetreat(CompanionEntity companion, ServerPlayerEntity owner) {
        float healthRatio = companion.getHealth() / companion.getMaxHealth();
        float ownerCriticalHealthThreshold = ownerCriticalHealthThreshold(companion);
        int nearbyHostiles = companion.getPerceptionSnapshot().nearbyHostileCount();
        List<MobEntity> combatHostiles = companion.getWorld()
            .getEntitiesByClass(MobEntity.class, companion.getBoundingBox().expand(currentScanRange(companion)), hostile ->
                hostile.isAlive() && isCombatThreat(hostile) && isVisibleCombatTarget(companion, hostile));
        if (companion.getWorld() instanceof ServerWorld serverWorld) {
            nearbyHostiles = Math.max(nearbyHostiles, MobGroupDetector.countNearbyHostiles(serverWorld, companion.getPos(), currentScanRange(companion)));
        }
        double crowdPressure = crowdPressure(companion);
        double typedConfidence = this.lastTargetTypeKey.isBlank()
            ? 0.5D
            : companion.getMemorySystem().getActionOutcome("combat_" + this.lastTargetTypeKey).successRate();
        double retreatThreshold = retreatHealthThreshold(companion);
        double severeCrowdPressureThreshold = severeCrowdPressureThreshold(companion);
        double pressuredCrowdRetreatThreshold = pressuredCrowdRetreatThreshold(companion);
        String multiTargetPlan = this.multiTargetCombat.evaluateMultiThreat(
            companion.getWorld().getEntitiesByClass(MobEntity.class, companion.getBoundingBox().expand(currentScanRange(companion)), hostile ->
                    hostile.isAlive() && isCombatThreat(hostile) && isVisibleCombatTarget(companion, hostile))
                .stream()
                .map(entity -> (net.minecraft.entity.LivingEntity) entity)
                .toList()
        );
        boolean criticalDanger = this.criticalDangerHandler.isCriticalDanger(healthRatio, isCreeperTooClose(companion));
        CombatAIIntegrator.CombatContext combatContext = buildCombatContext(companion, owner, combatHostiles);
        String combatAiState = this.combatAIIntegrator.evaluateSituation(combatContext);
        return healthRatio <= 0.35F
            || healthRatio <= retreatThreshold
            || (healthRatio <= 0.5F && nearbyHostiles >= 3)
            || (MobGroupDetector.isGroupDanger(nearbyHostiles) && healthRatio <= 0.65F)
            || owner.getHealth() <= ownerCriticalHealthThreshold
            || crowdPressure >= severeCrowdPressureThreshold
            || (crowdPressure >= pressuredCrowdRetreatThreshold && typedConfidence < 0.45D)
            || ("retreat".equals(combatAiState) && combatContext.winChance() < 0.55D)
            || "retreat".equals(multiTargetPlan)
            || criticalDanger
            || this.combatDisengageDecision.shouldDisengage(healthRatio, nearbyHostiles, (float) companion.getConfidenceTracker().getConfidence())
            || (this.combatFatigueTracker.checkFatigue(companion.getWorld().getTime())
                    .filter(f -> f.contains("exhausted")).isPresent() && healthRatio <= 0.55F);
    }

    private void retreat(CompanionEntity companion, ServerPlayerEntity owner) {
        MobEntity currentTarget = companion.getTarget() instanceof MobEntity hostile && isCombatThreat(hostile) ? hostile : null;
        int visibleThreats = visibleCombatThreatCount(companion);
        double retreatCrowdPressure = crowdPressure(companion);
        boolean ownerNeedsHelp = owner.getHealth() <= ownerCriticalHealthThreshold(companion);
        boolean helpRequest = shouldEscalateHelpRequest(companion, owner, visibleThreats, retreatCrowdPressure);
        String retreatCallout = helpRequest ? SUMMARY_HELP_REQUEST : SUMMARY_RETREAT;
        companion.setTarget(null);
        this.lastTargetUuid = null;
        this.disengageUntilTick = companion.getWorld().getTime() + 80L;
        BlockPos ownerCombatAnchor = ownerCombatAnchor(companion, owner);
        Vec3d anchorPos = new Vec3d(ownerCombatAnchor.getX() + 0.5D, ownerCombatAnchor.getY(), ownerCombatAnchor.getZ() + 0.5D);
        Vec3d retreatVector = currentTarget != null
            ? anchorPos.subtract(currentTarget.getPos())
            : companion.getPos().subtract(anchorPos);
        if (retreatVector.lengthSquared() < 0.001D) {
            retreatVector = new Vec3d(0.0D, 0.0D, 1.0D);
        }
        Vec3d retreatPos = anchorPos.add(retreatVector.normalize().multiply(3.0D));
        companion.getNavigation().startMovingTo(
            retreatPos.x,
            retreatPos.y,
            retreatPos.z,
            Math.max(1.2D, combatNavigationSpeed(companion))
        );
        updateCombatStrategySummary(
            companion,
            defenseStatusCode(DefensiveStrategy.DefenseAction.RETREAT),
            new BlockPos((int) Math.floor(retreatPos.x), (int) Math.floor(retreatPos.y), (int) Math.floor(retreatPos.z))
        );
        updateCombatStrategySummary(
            companion,
            combatExperienceStatusCode(this.lastTargetTypeKey, experienceCount(this.lastTargetTypeKey)),
            companion.getBlockPos()
        );
        if (companion.getWorld().getTime() - this.lastRetreatTick > 100) {
            this.lastRetreatTick = companion.getWorld().getTime();
            companion.getMemorySystem().record(
                MemoryEventType.HAZARD,
                "Retreated to safer positioning due to health or threat pressure",
                5,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
            companion.getMemorySystem().recordActionOutcome(
                "combat_support",
                false,
                companion.getWorld().getTime(),
                companion.getBlockPos(),
                "Disengaged from combat due to low health or heavy pressure"
            );
            String hostileType = currentTarget != null ? hostileTypeKey(currentTarget) : this.lastTargetTypeKey;
            recordTypedCombatOutcome(companion, hostileType, false, companion.getBlockPos());
            recordCombatStats(companion, hostileType, false, currentTarget, 4);
            String summary = "Disengaged from combat due to low health or heavy pressure";
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                false,
                summary,
                combatOutcomeKind("retreat", summary),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_RETREAT);
            publishImmediateCombatCallout(companion, owner, retreatCallout, true);
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                this.combatCommunication.reportCombatStatus(CombatCommunication.CombatState.RETREATING),
                3,
                companion.getWorld().getTime(),
                ownerCombatAnchor
            );
            if (this.criticalDangerHandler.isCriticalDanger(companion.getHealth() / companion.getMaxHealth(), isCreeperTooClose(companion))) {
                companion.getMemorySystem().record(
                    MemoryEventType.HAZARD,
                    this.criticalDangerHandler.emitCriticalDangerCode(),
                    4,
                    companion.getWorld().getTime(),
                    companion.getBlockPos()
                );
            }
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                this.combatDefeatEmitter.emitDefeatCode(
                    owner.getHealth() <= ownerCriticalHealthThreshold(companion) ? "overwhelming" : "low_health"
                ),
                1,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                combatVoiceStatusForTarget(false, false, false, companion.getOperationalPersonalityType()),
                2,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
            if (helpRequest) {
                companion.getMemorySystem().record(
                    MemoryEventType.OBSERVATION,
                    this.combatCommunication.reportCombatStatus(CombatCommunication.CombatState.NEED_HELP),
                    4,
                    companion.getWorld().getTime(),
                    owner.getBlockPos()
                );
            }
            if (companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.COMBAT_SUPPORT) {
                finishExplicitCombat(companion);
            }
            AiCompanionMod.LOGGER.info("Combat result: retreating to safer position near owner={}", owner.getName().getString());
        }
        this.lastTargetTypeKey = "";
        this.lastObservedTargetHealth = Float.NaN;
        this.noTargetTicks = 0;
        this.unreachableTicks = 0;
        this.lastManualAttackTick = 0L;
        this.lastSwingFailureTick = 0L;
        this.lastNavigationPressureTick = 0L;
        this.lastVerifiedHitTick = 0L;
        this.lastCloseRepositionTick = 0L;
    }

    private BlockPos ownerCombatAnchor(CompanionEntity companion, ServerPlayerEntity owner) {
        return CompanionFollowOwnerGoal.resolveFollowTarget(
            owner.getBlockPos(),
            owner.getHorizontalFacing(),
            companion.getBehaviorSettings().getRequestedMovementDirection(),
            companion.getDesiredFollowDistance()
        ).orElse(owner.getBlockPos().toImmutable());
    }

    private Vec3d ownerCombatAnchorVec(CompanionEntity companion, ServerPlayerEntity owner) {
        BlockPos anchor = ownerCombatAnchor(companion, owner);
        return new Vec3d(anchor.getX() + 0.5D, anchor.getY(), anchor.getZ() + 0.5D);
    }

    private double combatNavigationSpeed(CompanionEntity companion) {
        return attackSpeed(companion) * CompanionFollowOwnerGoal.movementSpeedMultiplier(
            companion.getBehaviorSettings().getRequestedMovementModifier()
        );
    }

    private void updateAttackCooldownProgress(CompanionEntity companion) {
        long gameTime = companion == null || companion.getWorld() == null ? 0L : companion.getWorld().getTime();
        long elapsed = Math.max(0L, gameTime - this.lastManualAttackTick);
        int cooldownTicks = weaponAttackCooldownTicks(companion);
        if (cooldownTicks <= 0) {
            this.attackCooldownProgress = 1.0D;
            return;
        }
        this.attackCooldownProgress = Math.max(0.0D, Math.min(1.0D, elapsed / (double) cooldownTicks));
    }

    private int weaponAttackCooldownTicks(CompanionEntity companion) {
        String weaponType = selectWeaponType(companion, null);
        return switch (weaponType) {
            case "axe" -> 20;
            case "bow", "crossbow", "trident" -> 18;
            case "shield" -> 14;
            case "sword" -> 12;
            default -> MANUAL_ATTACK_COOLDOWN_TICKS;
        };
    }

    private void maintainShieldPosture(CompanionEntity companion) {
        if (companion == null || !hasShieldAvailable(companion) || this.shieldCooldownTicks > 0) {
            return;
        }
        if (hasIncomingProjectileThreat(companion) || hasFusingCreeperThreat(companion)) {
            this.shieldBlockTicksRemaining = Math.max(this.shieldBlockTicksRemaining, SHIELD_BLOCK_DURATION);
            companion.setCurrentHand(Hand.OFF_HAND);
            companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_SHIELD_RAISED);
            publishImmediateCombatCallout(companion, companion.getOwnerPlayer(), SUMMARY_SHIELD_RAISED, false);
        }
    }

    private void handleCombatShieldTiming(CompanionEntity companion, MobEntity target) {
        if (companion == null || target == null) {
            return;
        }
        CombatShieldController.ShieldPlan plan = this.combatShieldController.plan(
            hostileTypeKey(target),
            companion.distanceTo(target),
            hasIncomingProjectileThreat(companion),
            target instanceof WardenEntity warden && warden.chargingSonicBoomAnimationState.isRunning(),
            hasShieldAvailable(companion),
            this.shieldCooldownTicks,
            this.shieldBlockTicksRemaining,
            target instanceof WitherEntity || target instanceof EnderDragonEntity || target instanceof WardenEntity || target instanceof ElderGuardianEntity
        );
        if (plan.shouldRaise()) {
            maintainShieldPosture(companion);
            updateCombatStrategySummary(companion, plan.summaryCode(), companion.getBlockPos());
            return;
        }
        if (plan.shouldRelease() && this.shieldBlockTicksRemaining > 0) {
            this.shieldBlockTicksRemaining = 0;
            companion.clearActiveItem();
            updateCombatStrategySummary(companion, plan.summaryCode(), companion.getBlockPos());
        }
    }

    private void publishImmediateCombatCallout(
        CompanionEntity companion,
        ServerPlayerEntity owner,
        String summaryCode,
        boolean lowLatencyPreferred
    ) {
        if (companion == null || owner == null || summaryCode == null || summaryCode.isBlank() || companion.getWorld() == null) {
            return;
        }
        String dialogueSurface = combatCalloutDialogueSurface(summaryCode);
        String templateKey = combatCalloutTemplateKey(summaryCode);
        if (dialogueSurface.isBlank() || templateKey.isBlank()) {
            return;
        }
        long currentTick = companion.getWorld().getTime();
        long cooldownTicks = immediateCombatCalloutCooldownTicks(companion, summaryCode);
        if (dialogueSurface.equals(this.lastImmediateCombatCallout)
            && currentTick - this.lastImmediateCombatCalloutTick < cooldownTicks) {
            return;
        }
        int trustLevel = companion.getRelationshipState() == null ? 0 : companion.getRelationshipState().trust();
        String spokenReply = relationAwareCombatCallout(summaryCode, templateKey, dialogueSurface, trustLevel);
        companion.getBehaviorSettings().setLastDialogueReply(spokenReply);
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            dialogueSurface,
            1,
            currentTick,
            companion.getBlockPos()
        );
        if (companion.getDialogueThrottle().trySpeak(currentTick, true)) {
            if (companion.getBehaviorSettings().isVoiceRepliesEnabled()) {
                AiCompanionMod.VOICE_SYSTEM.queueReply(
                    companion,
                    owner,
                    dialogueSurface,
                    lowLatencyPreferred,
                    combatCalloutVoiceTone(summaryCode, companion.getEmotionController().getCurrent()),
                    combatCalloutEmotion(summaryCode, companion.getEmotionController().getCurrent())
                );
            }
            if (companion.getBehaviorSettings().isSubtitleRepliesEnabled() && !StatusCodeBuilder.isStatusCode(spokenReply)) {
                try {
                    companion.getBrainV2().dialogueGenerator().enqueueSpeech(spokenReply, companion);
                } catch (Exception e) {
                    // Fallback for V2 not ready
                    dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("[SPEECH-FALLBACK] combat reply dropped: {}", spokenReply);
                }
            }
        }
        this.lastImmediateCombatCallout = dialogueSurface;
        this.lastImmediateCombatCalloutTick = currentTick;
    }

    private static String relationAwareCombatCallout(String summaryCode, String templateKey, String fallback, int trustLevel) {
        if (templateKey == null || templateKey.isBlank()) {
            return fallback == null ? "" : fallback;
        }
        if (isRelationshipScaledDangerCallout(summaryCode)) {
            return ResponseTemplateLoader.getWithRelation(templateKey, fallback, trustLevel);
        }
        return ResponseTemplateLoader.get(templateKey, fallback);
    }

    private long immediateCombatCalloutCooldownTicks(CompanionEntity companion, String summaryCode) {
        if (companion == null || !isRelationshipScaledDangerCallout(summaryCode)) {
            return IMMEDIATE_COMBAT_CALLOUT_COOLDOWN_TICKS;
        }
        double frequency = companion.getRelationshipState().getDangerAlertFrequency();
        double clampedFrequency = Math.max(0.25D, Math.min(1.5D, frequency));
        long scaledCooldown = Math.round(IMMEDIATE_COMBAT_CALLOUT_COOLDOWN_TICKS / clampedFrequency);
        return Math.max(
            MIN_IMMEDIATE_COMBAT_CALLOUT_COOLDOWN_TICKS,
            Math.min(MAX_IMMEDIATE_COMBAT_CALLOUT_COOLDOWN_TICKS, scaledCooldown)
        );
    }

    private static boolean isRelationshipScaledDangerCallout(String summaryCode) {
        if (summaryCode == null || summaryCode.isBlank()) {
            return false;
        }
        return SUMMARY_HELP_REQUEST.equals(summaryCode)
            || SUMMARY_RETREAT.equals(summaryCode)
            || SUMMARY_SOUND_GENERIC.equals(summaryCode)
            || SUMMARY_SOUND_FOOTSTEP.equals(summaryCode)
            || SUMMARY_SOUND_DANGER.equals(summaryCode)
            || SUMMARY_CREEPER_REPOSITION.equals(summaryCode)
            || summaryCode.startsWith(SUMMARY_CREEPER_RETREAT_PREFIX);
    }

    private boolean shouldEscalateHelpRequest(
        CompanionEntity companion,
        ServerPlayerEntity owner,
        int visibleThreats,
        double crowdPressure
    ) {
        if (companion == null || owner == null) {
            return false;
        }
        double loyalty = companion.getRelationshipState() == null
            ? 0.5D
            : companion.getRelationshipState().getCombatLoyalty();
        int visibleThreatThreshold = relationAwareHelpRequestVisibleThreats(loyalty);
        double crowdThreshold = relationAwareHelpRequestCrowdThreshold(companion, loyalty);
        boolean ownerCritical = owner.getHealth() <= ownerCriticalHealthThreshold(companion);
        boolean ownerFragile = owner.getHealth() <= ownerFragilityHealthThreshold(companion);
        boolean visibleOverwhelming = visibleThreats >= visibleThreatThreshold;
        boolean crowdOverwhelming = crowdPressure >= crowdThreshold;
        return ownerCritical
            || (ownerFragile && loyalty >= 0.75D)
            || visibleOverwhelming
            || crowdOverwhelming;
    }

    private static int relationAwareHelpRequestVisibleThreats(double loyalty) {
        int adjustment = (int) Math.round((0.75D - loyalty) * 4.0D);
        int threshold = HELP_REQUEST_VISIBLE_HOSTILES + adjustment;
        return Math.max(
            HELP_REQUEST_VISIBLE_HOSTILES_MIN,
            Math.min(HELP_REQUEST_VISIBLE_HOSTILES_MAX, threshold)
        );
    }

    private double relationAwareHelpRequestCrowdThreshold(CompanionEntity companion, double loyalty) {
        double baseThreshold = severeCrowdPressureThreshold(companion);
        double loyaltyAdjustment = (0.75D - loyalty) * 2.0D;
        return Math.max(1.5D, baseThreshold + loyaltyAdjustment);
    }

    private boolean handleOwnerSupportVisibilityGap(CompanionEntity companion, ServerPlayerEntity owner) {
        if (companion == null || owner == null || companion.getWorld() == null || companion.canSee(owner)) {
            return false;
        }
        boolean supportDirective = companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.COMBAT_SUPPORT;
        boolean ownerFragile = owner.getHealth() <= ownerFragilityHealthThreshold(companion);
        double loyalty = companion.getRelationshipState() == null
            ? 0.5D
            : companion.getRelationshipState().getCombatLoyalty();
        if (!supportDirective && !(ownerFragile && loyalty >= 0.8D)) {
            return false;
        }
        Vec3d ownerAnchor = ownerCombatAnchorVec(companion, owner);
        double rejoinDistance = Math.max(OWNER_SUPPORT_REJOIN_DISTANCE, companion.getDesiredFollowDistance());
        if (companion.squaredDistanceTo(ownerAnchor) <= rejoinDistance * rejoinDistance) {
            return false;
        }
        companion.setTarget(null);
        clearLostTargetSearch();
        companion.getNavigation().startMovingTo(
            ownerAnchor.x,
            ownerAnchor.y,
            ownerAnchor.z,
            Math.max(1.0D, combatNavigationSpeed(companion))
        );
        companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_OWNER_OUT_OF_SIGHT_SUPPORT);
        publishImmediateCombatCallout(companion, owner, SUMMARY_OWNER_OUT_OF_SIGHT_SUPPORT, ownerFragile);
        return true;
    }

    private static String combatCalloutDialogueSurface(String summaryCode) {
        if (summaryCode == null || summaryCode.isBlank()) {
            return "";
        }
        if (SUMMARY_SHIELD_BLOCK.equals(summaryCode)) {
            return DIALOGUE_SHIELD_BLOCK;
        }
        if (SUMMARY_SHIELD_DISABLED.equals(summaryCode)) {
            return DIALOGUE_SHIELD_DISABLED;
        }
        if (SUMMARY_SHIELD_RAISED.equals(summaryCode)) {
            return DIALOGUE_SHIELD_RAISED;
        }
        if (SUMMARY_ENGAGE.equals(summaryCode)) {
            return DIALOGUE_COMBAT_ENGAGE;
        }
        if (SUMMARY_KILL.equals(summaryCode)) {
            return DIALOGUE_COMBAT_VICTORY;
        }
        if (SUMMARY_SEARCH.equals(summaryCode)) {
            return DIALOGUE_COMBAT_SEARCH;
        }
        if (SUMMARY_PURSUIT.equals(summaryCode)) {
            return DIALOGUE_COMBAT_PURSUIT;
        }
        if (SUMMARY_ABORT.equals(summaryCode)) {
            return DIALOGUE_COMBAT_ABORT;
        }
        if (SUMMARY_RETREAT.equals(summaryCode)) {
            return DIALOGUE_COMBAT_RETREAT;
        }
        if (SUMMARY_HELP_REQUEST.equals(summaryCode)) {
            return DIALOGUE_COMBAT_HELP_REQUEST;
        }
        if (SUMMARY_OWNER_OUT_OF_SIGHT_SUPPORT.equals(summaryCode)) {
            return DIALOGUE_COMBAT_OWNER_OUT_OF_SIGHT_SUPPORT;
        }
        if (SUMMARY_SOUND_GENERIC.equals(summaryCode)) {
            return DIALOGUE_COMBAT_SOUND_GENERIC;
        }
        if (SUMMARY_SOUND_FOOTSTEP.equals(summaryCode)) {
            return DIALOGUE_COMBAT_SOUND_FOOTSTEP;
        }
        if (SUMMARY_SOUND_DANGER.equals(summaryCode)) {
            return DIALOGUE_COMBAT_SOUND_DANGER;
        }
        if (SUMMARY_LOST_TARGET_SEARCH.equals(summaryCode)) {
            return DIALOGUE_COMBAT_LOST_TARGET_SEARCH;
        }
        if (SUMMARY_LOST_TARGET_GONE.equals(summaryCode)) {
            return DIALOGUE_COMBAT_LOST_TARGET_GONE;
        }
        if (summaryCode.startsWith(SUMMARY_COOLDOWN_PREFIX)) {
            return DIALOGUE_COOLDOWN_PREFIX + summaryCode.substring(SUMMARY_COOLDOWN_PREFIX.length()).trim();
        }
        if (summaryCode.startsWith(SUMMARY_CREEPER_RETREAT_PREFIX)) {
            int fuseIndex = summaryCode.indexOf(":fuse=");
            if (fuseIndex >= 0) {
                return DIALOGUE_CREEPER_RETREAT + summaryCode.substring(fuseIndex);
            }
            return DIALOGUE_CREEPER_RETREAT;
        }
        if (SUMMARY_CREEPER_REPOSITION.equals(summaryCode)) {
            return DIALOGUE_CREEPER_REPOSITION;
        }
        if (SUMMARY_CREEPER_RANGED_READY.equals(summaryCode)) {
            return DIALOGUE_CREEPER_RANGED_READY;
        }
        return "";
    }

    private static String combatCalloutTemplateKey(String summaryCode) {
        if (summaryCode == null || summaryCode.isBlank()) {
            return "";
        }
        if (SUMMARY_SHIELD_BLOCK.equals(summaryCode)) {
            return TEMPLATE_SHIELD_BLOCK;
        }
        if (SUMMARY_SHIELD_DISABLED.equals(summaryCode)) {
            return TEMPLATE_SHIELD_DISABLED;
        }
        if (SUMMARY_SHIELD_RAISED.equals(summaryCode)) {
            return TEMPLATE_SHIELD_RAISED;
        }
        if (SUMMARY_ENGAGE.equals(summaryCode)) {
            return TEMPLATE_ENGAGE;
        }
        if (SUMMARY_KILL.equals(summaryCode)) {
            return TEMPLATE_VICTORY;
        }
        if (SUMMARY_SEARCH.equals(summaryCode)) {
            return TEMPLATE_SEARCH;
        }
        if (SUMMARY_PURSUIT.equals(summaryCode)) {
            return TEMPLATE_PURSUIT;
        }
        if (SUMMARY_ABORT.equals(summaryCode)) {
            return TEMPLATE_ABORT;
        }
        if (SUMMARY_RETREAT.equals(summaryCode)) {
            return TEMPLATE_RETREAT;
        }
        if (SUMMARY_HELP_REQUEST.equals(summaryCode)) {
            return TEMPLATE_HELP_REQUEST;
        }
        if (SUMMARY_OWNER_OUT_OF_SIGHT_SUPPORT.equals(summaryCode)) {
            return TEMPLATE_OWNER_OUT_OF_SIGHT_SUPPORT;
        }
        if (SUMMARY_SOUND_GENERIC.equals(summaryCode)) {
            return TEMPLATE_SOUND_GENERIC;
        }
        if (SUMMARY_SOUND_FOOTSTEP.equals(summaryCode)) {
            return TEMPLATE_SOUND_FOOTSTEP;
        }
        if (SUMMARY_SOUND_DANGER.equals(summaryCode)) {
            return TEMPLATE_SOUND_DANGER;
        }
        if (SUMMARY_LOST_TARGET_SEARCH.equals(summaryCode)) {
            return TEMPLATE_LOST_TARGET_SEARCH;
        }
        if (SUMMARY_LOST_TARGET_GONE.equals(summaryCode)) {
            return TEMPLATE_LOST_TARGET_GONE;
        }
        if (summaryCode.startsWith(SUMMARY_COOLDOWN_PREFIX)) {
            return TEMPLATE_COOLDOWN;
        }
        if (summaryCode.startsWith(SUMMARY_CREEPER_RETREAT_PREFIX)) {
            return TEMPLATE_CREEPER_RETREAT;
        }
        if (SUMMARY_CREEPER_REPOSITION.equals(summaryCode)) {
            return TEMPLATE_CREEPER_REPOSITION;
        }
        if (SUMMARY_CREEPER_RANGED_READY.equals(summaryCode)) {
            return TEMPLATE_CREEPER_RANGED_READY;
        }
        return "";
    }

    private static EmotionState combatCalloutEmotion(String summaryCode, EmotionState currentEmotion) {
        if (summaryCode == null || summaryCode.isBlank()) {
            return currentEmotion == null ? EmotionState.CALM : currentEmotion;
        }
        if (summaryCode.startsWith(SUMMARY_CREEPER_RETREAT_PREFIX) || SUMMARY_RETREAT.equals(summaryCode)) {
            return EmotionState.AFRAID;
        }
        if (SUMMARY_HELP_REQUEST.equals(summaryCode)) {
            return EmotionState.AFRAID;
        }
        if (SUMMARY_OWNER_OUT_OF_SIGHT_SUPPORT.equals(summaryCode)) {
            return EmotionState.ALERT;
        }
        if (SUMMARY_ENGAGE.equals(summaryCode) || SUMMARY_KILL.equals(summaryCode)) {
            return EmotionState.EXCITED;
        }
        if (SUMMARY_SEARCH.equals(summaryCode) || SUMMARY_PURSUIT.equals(summaryCode)) {
            return EmotionState.ALERT;
        }
        if (SUMMARY_SOUND_DANGER.equals(summaryCode)) {
            return EmotionState.AFRAID;
        }
        if (SUMMARY_SOUND_GENERIC.equals(summaryCode)
            || SUMMARY_SOUND_FOOTSTEP.equals(summaryCode)
            || SUMMARY_LOST_TARGET_SEARCH.equals(summaryCode)) {
            return EmotionState.ALERT;
        }
        if (SUMMARY_ABORT.equals(summaryCode)) {
            return EmotionState.SAD;
        }
        if (SUMMARY_SHIELD_BLOCK.equals(summaryCode) || SUMMARY_SHIELD_RAISED.equals(summaryCode)) {
            return EmotionState.ALERT;
        }
        return currentEmotion == null ? EmotionState.CALM : currentEmotion;
    }

    private static VoiceEmotionTone combatCalloutVoiceTone(String summaryCode, EmotionState currentEmotion) {
        if (summaryCode == null || summaryCode.isBlank()) {
            return defaultCombatVoiceTone(currentEmotion);
        }
        if (summaryCode.startsWith(SUMMARY_CREEPER_RETREAT_PREFIX) || SUMMARY_RETREAT.equals(summaryCode)) {
            return VoiceEmotionTone.URGENT;
        }
        if (SUMMARY_HELP_REQUEST.equals(summaryCode)) {
            return VoiceEmotionTone.URGENT;
        }
        if (SUMMARY_OWNER_OUT_OF_SIGHT_SUPPORT.equals(summaryCode)) {
            return VoiceEmotionTone.WORRIED;
        }
        if (SUMMARY_ENGAGE.equals(summaryCode) || SUMMARY_KILL.equals(summaryCode)) {
            return VoiceEmotionTone.EXCITED;
        }
        if (SUMMARY_SEARCH.equals(summaryCode) || SUMMARY_PURSUIT.equals(summaryCode)) {
            return VoiceEmotionTone.URGENT;
        }
        if (SUMMARY_SOUND_DANGER.equals(summaryCode)) {
            return VoiceEmotionTone.URGENT;
        }
        if (SUMMARY_SOUND_GENERIC.equals(summaryCode)
            || SUMMARY_SOUND_FOOTSTEP.equals(summaryCode)
            || SUMMARY_LOST_TARGET_SEARCH.equals(summaryCode)) {
            return VoiceEmotionTone.WORRIED;
        }
        if (SUMMARY_ABORT.equals(summaryCode)) {
            return VoiceEmotionTone.WORRIED;
        }
        if (SUMMARY_SHIELD_BLOCK.equals(summaryCode) || SUMMARY_SHIELD_RAISED.equals(summaryCode)) {
            return VoiceEmotionTone.WORRIED;
        }
        if (SUMMARY_SHIELD_DISABLED.equals(summaryCode)) {
            return VoiceEmotionTone.URGENT;
        }
        if (summaryCode.startsWith(SUMMARY_COOLDOWN_PREFIX)) {
            return VoiceEmotionTone.CALM;
        }
        return defaultCombatVoiceTone(currentEmotion);
    }

    private static VoiceEmotionTone defaultCombatVoiceTone(EmotionState emotion) {
        if (emotion == null) {
            return VoiceEmotionTone.CALM;
        }
        return switch (emotion) {
            case ALERT -> VoiceEmotionTone.URGENT;
            case AFRAID -> VoiceEmotionTone.WORRIED;
            case HAPPY -> VoiceEmotionTone.CHEERFUL;
            case TIRED -> VoiceEmotionTone.TIRED;
            case SAD -> VoiceEmotionTone.SAD;
            case EXCITED -> VoiceEmotionTone.EXCITED;
            case BORED, CALM -> VoiceEmotionTone.CALM;
        };
    }

    private boolean hasShieldAvailable(CompanionEntity companion) {
        return companion != null && companion.getOffHandStack().isOf(Items.SHIELD);
    }

    private boolean hasIncomingProjectileThreat(CompanionEntity companion) {
        return !companion.getWorld()
            .getEntitiesByClass(
                ProjectileEntity.class,
                companion.getBoundingBox().expand(ARROW_DETECT_RANGE),
                projectile -> projectile != null
                    && projectile.isAlive()
                    && companion.canSee(projectile)
                    && projectile.squaredDistanceTo(companion) <= ARROW_DETECT_RANGE * ARROW_DETECT_RANGE
            )
            .isEmpty();
    }

    private boolean hasFusingCreeperThreat(CompanionEntity companion) {
        return companion.getWorld()
            .getEntitiesByClass(
                CreeperEntity.class,
                companion.getBoundingBox().expand(CREEPER_DETECT_RANGE),
                creeper -> creeper.isAlive()
                    && companion.canSee(creeper)
                    && isInFieldOfView(companion, creeper)
                    && creeper.squaredDistanceTo(companion) <= CREEPER_DETECT_RANGE * CREEPER_DETECT_RANGE
            )
            .stream()
            .anyMatch(creeper -> creeper.getFuseSpeed() > 0 || companion.distanceTo(creeper) <= CREEPER_FLEE_DISTANCE);
    }

    private double closeReengageRange(CompanionEntity companion) {
        double adjusted = CLOSE_REENGAGE_RANGE + modifierCloseReengageRangeAdjustment(
            companion.getBehaviorSettings().getRequestedMovementModifier()
        );
        return Math.max(ATTACK_REACH + 0.2D, adjusted);
    }

    private double closeRepositionRange(CompanionEntity companion) {
        double adjusted = CLOSE_REPOSITION_RANGE + modifierCloseRepositionRangeAdjustment(
            companion.getBehaviorSettings().getRequestedMovementModifier()
        );
        return Math.max(ATTACK_REACH + 1.0D, adjusted);
    }

    private double verticalRepositionRange(CompanionEntity companion) {
        double adjusted = CLOSE_VERTICAL_REPOSITION_RANGE + modifierVerticalRepositionRangeAdjustment(
            companion.getBehaviorSettings().getRequestedMovementModifier()
        );
        return Math.max(ATTACK_REACH + 1.5D, adjusted);
    }

    private double threatSpacingBuffer(CompanionEntity companion) {
        double adjusted = THREAT_SPACING_BUFFER + modifierThreatSpacingBufferAdjustment(
            companion.getBehaviorSettings().getRequestedMovementModifier()
        );
        return Math.max(0.35D, adjusted);
    }

    private double explicitPursuitRange(CompanionEntity companion) {
        return explicitPursuitRange(
            companion.getBehaviorSettings().isRequestedCombatNearbyOnly(),
            companion.getBehaviorSettings().getRequestedMovementModifier()
        );
    }

    private double safeEngageScanRange(CompanionEntity companion) {
        double adjusted = SCAN_RANGE * modifierSafeEngageScanRangeMultiplier(
            companion.getBehaviorSettings().getRequestedMovementModifier()
        );
        return Math.max(CombatTargeting.NEARBY_TARGET_RANGE * 0.75D, adjusted);
    }

    private double ownerThreatRange(CompanionEntity companion) {
        double adjusted = SUPPORT_HEAL_RANGE * modifierOwnerThreatRangeMultiplier(
            companion.getBehaviorSettings().getRequestedMovementModifier()
        );
        return Math.max(5.5D, adjusted);
    }

    private double supportRange(CompanionEntity companion) {
        double adjusted = SUPPORT_HEAL_RANGE * modifierOwnerThreatRangeMultiplier(
            companion.getBehaviorSettings().getRequestedMovementModifier()
        );
        return Math.max(4.5D, adjusted);
    }

    private double creeperDangerSquaredDistanceThreshold(CompanionEntity companion) {
        return creeperDangerSquaredDistanceThreshold(companion.getBehaviorSettings().getRequestedMovementModifier());
    }

    private double retreatHealthThreshold(CompanionEntity companion) {
        double base = this.personalityCombatBias.getRetreatThreshold(companion.getOperationalPersonalityType());
        double adjusted = base + modifierRetreatThresholdAdjustment(
            companion.getBehaviorSettings().getRequestedMovementModifier()
        );
        return Math.min(0.6D, Math.max(0.25D, adjusted));
    }

    private double severeCrowdPressureThreshold(CompanionEntity companion) {
        return severeCrowdPressureThreshold(companion.getBehaviorSettings().getRequestedMovementModifier());
    }

    private double pressuredCrowdRetreatThreshold(CompanionEntity companion) {
        return pressuredCrowdRetreatThreshold(companion.getBehaviorSettings().getRequestedMovementModifier());
    }

    private float ownerFragilityHealthThreshold(CompanionEntity companion) {
        float adjusted = 8.0F + modifierOwnerFragilityHealthAdjustment(
            companion.getBehaviorSettings().getRequestedMovementModifier()
        );
        return Math.max(5.0F, adjusted);
    }

    private float ownerCriticalHealthThreshold(CompanionEntity companion) {
        float adjusted = 6.0F + modifierOwnerCriticalHealthAdjustment(
            companion.getBehaviorSettings().getRequestedMovementModifier()
        );
        return Math.max(3.5F, adjusted);
    }

    private static double modifierEngagementDistanceAdjustment(String movementModifier) {
        return switch (movementModifier) {
            case MODIFIER_FAST -> FAST_ENGAGEMENT_DISTANCE_ADJUSTMENT;
            case MODIFIER_SLOW -> SLOW_ENGAGEMENT_DISTANCE_ADJUSTMENT;
            case MODIFIER_CAREFUL -> CAREFUL_ENGAGEMENT_DISTANCE_ADJUSTMENT;
            default -> 0.0D;
        };
    }

    private static double modifierCloseReengageRangeAdjustment(String movementModifier) {
        return switch (movementModifier) {
            case MODIFIER_FAST -> FAST_REENGAGE_RANGE_ADJUSTMENT;
            case MODIFIER_SLOW -> SLOW_REENGAGE_RANGE_ADJUSTMENT;
            case MODIFIER_CAREFUL -> CAREFUL_REENGAGE_RANGE_ADJUSTMENT;
            default -> 0.0D;
        };
    }

    private static double modifierCloseRepositionRangeAdjustment(String movementModifier) {
        return switch (movementModifier) {
            case MODIFIER_FAST -> 0.35D;
            case MODIFIER_SLOW -> -0.15D;
            case MODIFIER_CAREFUL -> -0.35D;
            default -> 0.0D;
        };
    }

    private static double modifierVerticalRepositionRangeAdjustment(String movementModifier) {
        return switch (movementModifier) {
            case MODIFIER_FAST -> 0.3D;
            case MODIFIER_SLOW -> -0.1D;
            case MODIFIER_CAREFUL -> -0.25D;
            default -> 0.0D;
        };
    }

    private static double modifierThreatSpacingBufferAdjustment(String movementModifier) {
        return switch (movementModifier) {
            case MODIFIER_FAST -> -0.15D;
            case MODIFIER_SLOW -> 0.1D;
            case MODIFIER_CAREFUL -> 0.3D;
            default -> 0.0D;
        };
    }

    private static double modifierPursuitRangeMultiplier(String movementModifier) {
        return switch (movementModifier) {
            case MODIFIER_FAST -> FAST_PURSUIT_RANGE_MULTIPLIER;
            case MODIFIER_SLOW -> SLOW_PURSUIT_RANGE_MULTIPLIER;
            case MODIFIER_CAREFUL -> CAREFUL_PURSUIT_RANGE_MULTIPLIER;
            default -> 1.0D;
        };
    }

    private static double modifierSafeEngageScanRangeMultiplier(String movementModifier) {
        return switch (movementModifier) {
            case MODIFIER_FAST -> FAST_SAFE_ENGAGE_SCAN_RANGE_MULTIPLIER;
            case MODIFIER_SLOW -> SLOW_SAFE_ENGAGE_SCAN_RANGE_MULTIPLIER;
            case MODIFIER_CAREFUL -> CAREFUL_SAFE_ENGAGE_SCAN_RANGE_MULTIPLIER;
            default -> 1.0D;
        };
    }

    private static double modifierOwnerThreatRangeMultiplier(String movementModifier) {
        return switch (movementModifier) {
            case MODIFIER_FAST -> FAST_OWNER_THREAT_RANGE_MULTIPLIER;
            case MODIFIER_SLOW -> SLOW_OWNER_THREAT_RANGE_MULTIPLIER;
            case MODIFIER_CAREFUL -> CAREFUL_OWNER_THREAT_RANGE_MULTIPLIER;
            default -> 1.0D;
        };
    }

    private static double modifierCreeperDangerRangeMultiplier(String movementModifier) {
        return switch (movementModifier) {
            case MODIFIER_FAST -> FAST_CREEPER_DANGER_RANGE_MULTIPLIER;
            case MODIFIER_SLOW -> SLOW_CREEPER_DANGER_RANGE_MULTIPLIER;
            case MODIFIER_CAREFUL -> CAREFUL_CREEPER_DANGER_RANGE_MULTIPLIER;
            default -> 1.0D;
        };
    }

    private static double modifierRetreatThresholdAdjustment(String movementModifier) {
        return switch (movementModifier) {
            case MODIFIER_FAST -> FAST_RETREAT_THRESHOLD_ADJUSTMENT;
            case MODIFIER_SLOW -> SLOW_RETREAT_THRESHOLD_ADJUSTMENT;
            case MODIFIER_CAREFUL -> CAREFUL_RETREAT_THRESHOLD_ADJUSTMENT;
            default -> 0.0D;
        };
    }

    private static double modifierCrowdPressureThresholdAdjustment(String movementModifier) {
        return switch (movementModifier) {
            case MODIFIER_FAST -> FAST_CROWD_PRESSURE_THRESHOLD_ADJUSTMENT;
            case MODIFIER_SLOW -> SLOW_CROWD_PRESSURE_THRESHOLD_ADJUSTMENT;
            case MODIFIER_CAREFUL -> CAREFUL_CROWD_PRESSURE_THRESHOLD_ADJUSTMENT;
            default -> 0.0D;
        };
    }

    private static float modifierOwnerFragilityHealthAdjustment(String movementModifier) {
        return switch (movementModifier) {
            case MODIFIER_FAST -> FAST_OWNER_FRAGILITY_HEALTH_ADJUSTMENT;
            case MODIFIER_SLOW -> SLOW_OWNER_FRAGILITY_HEALTH_ADJUSTMENT;
            case MODIFIER_CAREFUL -> CAREFUL_OWNER_FRAGILITY_HEALTH_ADJUSTMENT;
            default -> 0.0F;
        };
    }

    private static float modifierOwnerCriticalHealthAdjustment(String movementModifier) {
        return switch (movementModifier) {
            case MODIFIER_FAST -> FAST_OWNER_CRITICAL_HEALTH_ADJUSTMENT;
            case MODIFIER_SLOW -> SLOW_OWNER_CRITICAL_HEALTH_ADJUSTMENT;
            case MODIFIER_CAREFUL -> CAREFUL_OWNER_CRITICAL_HEALTH_ADJUSTMENT;
            default -> 0.0F;
        };
    }

    private static double explicitPursuitRange(boolean nearbyOnly, String movementModifier) {
        double adjusted = CombatTargeting.pursuitRange(nearbyOnly) * modifierPursuitRangeMultiplier(movementModifier);
        return Math.max(CombatTargeting.NEARBY_TARGET_RANGE, adjusted);
    }

    private static double creeperDangerSquaredDistanceThreshold(String movementModifier) {
        double dangerRange = 4.0D * modifierCreeperDangerRangeMultiplier(movementModifier);
        return dangerRange * dangerRange;
    }

    private static double severeCrowdPressureThreshold(String movementModifier) {
        return Math.max(10.0D, 14.0D + modifierCrowdPressureThresholdAdjustment(movementModifier));
    }

    private static double pressuredCrowdRetreatThreshold(String movementModifier) {
        return Math.max(6.0D, 9.0D + modifierCrowdPressureThresholdAdjustment(movementModifier));
    }

    private boolean isOwnerUnderThreat(ServerPlayerEntity owner, CompanionEntity companion) {
        double ownerThreatRange = ownerThreatRange(companion);
        return !companion.getWorld()
            .getEntitiesByClass(
                MobEntity.class,
                owner.getBoundingBox().expand(ownerThreatRange),
                hostile -> hostile.isAlive()
                    && isCombatThreat(hostile)
                    && hostile.getTarget() == owner
                    && isVisibleCombatTarget(companion, hostile)
            )
            .isEmpty();
    }

    private boolean isSafeToEngage(CompanionEntity companion, MobEntity hostile, ServerPlayerEntity owner) {
        BlockPos ownerCombatAnchor = ownerCombatAnchor(companion, owner);
        double safeScanRange = safeEngageScanRange(companion);
        if (hostile instanceof CreeperEntity && companion.getHealth() < 12.0F) {
            return false;
        }
        if (hostile.squaredDistanceTo(ownerCombatAnchor.getX() + 0.5D, ownerCombatAnchor.getY(), ownerCombatAnchor.getZ() + 0.5D) > safeScanRange * safeScanRange
            && hostile.getTarget() != owner) {
            return false;
        }
        return !(hostile.isOnFire() && companion.getHealth() < 10.0F);
    }

    private double scoreTarget(CompanionEntity companion, ServerPlayerEntity owner, MobEntity hostile) {
        var habit = companion.getHabitAnalyzer().snapshot();
        Vec3d ownerAnchorPos = ownerCombatAnchorVec(companion, owner);
        double supportRange = supportRange(companion);
        boolean ownerFragile = owner.getHealth() <= ownerFragilityHealthThreshold(companion);
        boolean ownerNear = companion.squaredDistanceTo(ownerAnchorPos) <= supportRange * supportRange;
        double companionDistance = companion.distanceTo(hostile);
        double ownerAnchorDistance = Math.sqrt(hostile.squaredDistanceTo(ownerAnchorPos));
        double idealDistance = desiredEngagementDistance(companion, owner, hostile);
        double creeperDangerDistance = Math.sqrt(creeperDangerSquaredDistanceThreshold(companion));
        double score = 0.0D;
        if (hostile.getTarget() == owner) {
            score += 15.0D;
        }
        if (hostile.getTarget() == companion) {
            score += 10.0D;
        }
        score += isVisibleCombatTarget(companion, hostile) ? VISIBLE_TARGET_BONUS : 0.0D;
        score += dangerWeight(hostile);
        score += distancePriorityScore(companionDistance, ownerAnchorDistance, idealDistance);
        score += habit.combatRatio() > 0.18F ? 1.5D : 0.0D;
        score += ownerFragile ? 3.0D : 0.0D;
        double typedSuccess = companion.getMemorySystem().getActionOutcome("combat_" + hostileTypeKey(hostile)).successRate();
        score += (typedSuccess - 0.5D) * 4.0D;
        score += typedSuccess >= 0.65D ? 1.5D : 0.0D;
        score += visibleArmorThreatBonus(companion, hostile);
        score -= visibleSwarmPressure(companion, hostile) >= MOB_SWARM_THRESHOLD ? 4.0D : 0.0D;
        score -= !ownerNear && !ownerFragile ? 2.0D : 0.0D;
        score -= hostile instanceof CreeperEntity && companionDistance < creeperDangerDistance ? 6.0D : 0.0D;
        score -= hostile instanceof SkeletonEntity && companion.getPerceptionSnapshot().nearbyHazardBlocks() > 0 ? 2.0D : 0.0D;
        score -= companion.getHealth() < 10.0F ? dangerWeight(hostile) * 0.5D : 0.0D;
        score -= hostile instanceof CreeperEntity && !ownerFragile && companion.getHealth() < 14.0F ? 4.0D : 0.0D;
        String adaptiveStyle = this.adaptiveCombatStyle.adjustStyle(hostileTypeKey(hostile), (float) typedSuccess);
        score += "aggressive".equals(adaptiveStyle) ? 2.0D : 0.0D;
        score -= "defensive".equals(adaptiveStyle) ? 1.0D : 0.0D;
        return score;
    }

    private List<MobEntity> prioritizeTargetsForEngagement(List<MobEntity> hostiles, CompanionEntity companion, ServerPlayerEntity owner) {
        List<MobEntity> rankedByThreat = ThreatPriorityCalculator.rankByThreat(hostiles, companion);
        List<net.minecraft.entity.LivingEntity> prioritized = this.targetPrioritizer.prioritizeTargets(
            rankedByThreat.stream().map(entity -> (net.minecraft.entity.LivingEntity) entity).toList()
        );
        return IntStream.range(0, prioritized.size())
            .mapToObj(index -> (MobEntity) prioritized.get(index))
            .sorted(Comparator.comparingDouble((MobEntity hostile) ->
                scoreTarget(companion, owner, hostile)
                    + ThreatPriorityCalculator.computeScore(hostile, companion)
                    + contextualTargetPriority(companion, owner, hostile, hostiles)
                    + personalityStyleBonus(companion, owner, hostile))
                .thenComparingDouble(hostile -> -hostile.getHealth()))
            .toList();
    }

    private double contextualTargetPriority(CompanionEntity companion, ServerPlayerEntity owner, MobEntity hostile, List<MobEntity> hostiles) {
        String hostileType = hostileTypeKey(hostile);
        int sameTypeCount = (int) hostiles.stream().filter(candidate -> hostileTypeKey(candidate).equals(hostileType)).count();
        double healthPct = hostile.getMaxHealth() <= 0.0F ? 1.0D : hostile.getHealth() / hostile.getMaxHealth();
        double readiness = currentCombatReadiness(companion, hostileType);
        return this.targetPrioritizer.calculateContextualScore(
            hostileType,
            companion.distanceTo(hostile),
            healthPct,
            hostile.getTarget() == owner,
            sameTypeCount,
            Math.max(1, hostiles.size()),
            this.combatStatsTracker,
            readiness
        );
    }

    private double personalityStyleBonus(CompanionEntity companion, ServerPlayerEntity owner, MobEntity hostile) {
        return personalityStyleBonus(
            this.personalityCombatBias.getCombatStyle(companion.getOperationalPersonalityType()),
            hostile.getTarget() == owner,
            companion.distanceTo(hostile) <= ATTACK_REACH,
            hostile
        );
    }

    static double personalityStyleBonusForTest(String style, boolean targetingOwner, boolean closeRange, String hostileType) {
        String normalizedType = hostileType == null ? "" : hostileType.toLowerCase(Locale.ROOT);
        return switch (style == null ? "observant" : style) {
            case "aggressive" -> closeRange ? 8.0D : 3.0D;
            case "defensive" -> (targetingOwner || normalizedType.contains("creeper") || normalizedType.contains("skeleton")) ? 10.0D : 2.0D;
            case "protective" -> targetingOwner ? 12.0D : 0.0D;
            default -> 4.0D;
        };
    }

    private static double personalityStyleBonus(String style, boolean targetingOwner, boolean closeRange, MobEntity hostile) {
        return switch (style == null ? "observant" : style) {
            case "aggressive" -> closeRange ? 8.0D : 3.0D;
            case "defensive" -> (targetingOwner || hostile instanceof CreeperEntity || hostile instanceof SkeletonEntity) ? 10.0D : 2.0D;
            case "protective" -> targetingOwner ? 12.0D : 0.0D;
            default -> 4.0D;
        };
    }

    private double dangerWeight(MobEntity hostile) {
        if (hostile instanceof CreeperEntity) {
            return 12.0D;
        }
        if (hostile instanceof WitchEntity) {
            return 10.0D;
        }
        if (hostile instanceof SkeletonEntity) {
            return 8.0D;
        }
        if (hostile instanceof SpiderEntity) {
            return 6.0D;
        }
        return 5.0D;
    }

    private double attackSpeed(CompanionEntity companion) {
        AggressionLevel aggression = companion.getBehaviorSettings().getAggression();
        var habit = companion.getHabitAnalyzer().snapshot();
        double typedSuccess = this.lastTargetTypeKey.isBlank()
            ? 0.5D
            : companion.getMemorySystem().getActionOutcome("combat_" + this.lastTargetTypeKey).successRate();
        double typedBias = (typedSuccess - 0.5D) * 0.16D;
        double equipmentBias = preferredEquipmentBias(companion, typedSuccess);
        double habitBias = switch (habit.combatConfidence()) {
            case "battle-tested" -> 0.08D;
            case "cautious" -> -0.05D;
            default -> 0.0D;
        };
        double aggressionBase = switch (aggression) {
            case DEFENSIVE -> 1.0D + habitBias + typedBias + equipmentBias;
            case BALANCED -> 1.15D + habitBias + typedBias + equipmentBias;
            case AGGRESSIVE -> 1.3D + habitBias + typedBias + equipmentBias;
        };
        return aggressionBase * confidenceCombatTempoMultiplier(companion);
    }

    private double crowdPressure(CompanionEntity companion) {
        return companion.getWorld()
            .getEntitiesByClass(MobEntity.class, companion.getBoundingBox().expand(currentScanRange(companion)), hostile ->
                hostile.isAlive() && isCombatThreat(hostile) && isVisibleCombatTarget(companion, hostile))
            .stream()
            .mapToDouble(this::dangerWeight)
            .sum();
    }

    private int visibleCombatThreatCount(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return 0;
        }
        return companion.getWorld()
            .getEntitiesByClass(
                MobEntity.class,
                companion.getBoundingBox().expand(currentScanRange(companion)),
                hostile -> hostile.isAlive() && isCombatThreat(hostile) && isVisibleCombatTarget(companion, hostile)
            )
            .size();
    }

    private double visibleArmorThreatBonus(CompanionEntity companion, MobEntity hostile) {
        if (!isVisibleCombatTarget(companion, hostile)) {
            return 0.0D;
        }
        return hostile.getArmor() >= 15 ? HEAVY_ARMOR_THREAT_BONUS : 0.0D;
    }

    private int visibleSwarmPressure(CompanionEntity companion, MobEntity hostile) {
        if (companion == null || hostile == null || companion.getWorld() == null) {
            return 0;
        }
        String hostileType = hostileTypeKey(hostile);
        return (int) companion.getWorld()
            .getEntitiesByClass(
                MobEntity.class,
                companion.getBoundingBox().expand(currentScanRange(companion)),
                candidate -> candidate.isAlive()
                    && isCombatThreat(candidate)
                    && hostileTypeKey(candidate).equals(hostileType)
                    && isVisibleCombatTarget(companion, candidate)
            )
            .stream()
            .count();
    }

    private CombatAIIntegrator.CombatContext buildCombatContext(CompanionEntity companion, ServerPlayerEntity owner, List<MobEntity> hostiles) {
        int enemyCount = hostiles == null ? 0 : hostiles.size();
        int currentTick = companion == null || companion.getWorld() == null ? 0 : (int) companion.getWorld().getTime();
        double healthRatio = companion == null || companion.getMaxHealth() <= 0.0F ? 1.0D : companion.getHealth() / companion.getMaxHealth();
        double confidence = companion == null ? 0.5D : companion.getConfidenceTracker().getConfidence();
        if (companion == null || hostiles == null || hostiles.isEmpty()) {
            return new CombatAIIntegrator.CombatContext(enemyCount, currentTick, healthRatio, confidence);
        }
        MobEntity primaryThreat = hostiles.stream()
            .max(Comparator.comparingInt(hostile -> ThreatPriorityCalculator.computeScore(hostile, companion)))
            .orElse(hostiles.get(0));
        String primaryThreatType = hostileTypeKey(primaryThreat);
        int sameTypeCount = (int) hostiles.stream().filter(hostile -> hostileTypeKey(hostile).equals(primaryThreatType)).count();
        double nearestDistance = hostiles.stream().mapToDouble(companion::distanceTo).min().orElse(16.0D);
        double readiness = currentCombatReadiness(companion, primaryThreatType);
        int threatScore = this.combatThreatScorer.calculateThreatScore(
            companion,
            hostiles.stream().map(entity -> (net.minecraft.entity.LivingEntity) entity).toList()
        );
        double supportRange = supportRange(companion);
        int allyCount = owner != null && companion.squaredDistanceTo(ownerCombatAnchorVec(companion, owner)) <= supportRange * supportRange ? 1 : 0;
        double winChance = this.combatThreatScorer.estimateWinChance(threatScore, healthRatio, allyCount);
        double matchupConfidence = this.combatStatsTracker.estimateMatchupConfidence(primaryThreatType);
        double averageIncomingDamage = this.combatStatsTracker.getAverageDamageFrom(primaryThreatType);
        return new CombatAIIntegrator.CombatContext(
            enemyCount,
            currentTick,
            healthRatio,
            confidence,
            primaryThreatType,
            Math.max(1, sameTypeCount),
            Math.max(1, enemyCount),
            nearestDistance,
            readiness,
            threatScore,
            winChance,
            matchupConfidence,
            averageIncomingDamage
        );
    }

    private double currentCombatReadiness(CompanionEntity companion, String hostileType) {
        if (companion == null) {
            return 0.5D;
        }
        double baseReadiness = this.combatStatsTracker.assessCombatReadinessFor(
            hostileType,
            companion.getMaxHealth() <= 0.0F ? 1.0D : companion.getHealth() / companion.getMaxHealth(),
            18,
            !companion.getMainHandStack().isEmpty() || !companion.getOffHandStack().isEmpty(),
            hasAnyArmor(companion)
        );
        double confidenceAdjustment = (companion.getConfidenceTracker().getConfidence() - 0.5D) * READINESS_CONFIDENCE_WEIGHT;
        double personalityAdjustment = (this.personalityRiskThreshold.getDangerThreshold(companion.getOperationalPersonalityType()) - 0.5D)
            * READINESS_PERSONALITY_WEIGHT;
        double masteryAdjustment = (masteryCombatSpeedMultiplier(companion) - 1.0D) * READINESS_MASTERY_WEIGHT;
        return Math.max(0.0D, Math.min(1.0D, baseReadiness + confidenceAdjustment + personalityAdjustment + masteryAdjustment));
    }

    private boolean shouldEngageForRiskBudget(CompanionEntity companion, ServerPlayerEntity owner, int enemyCount) {
        if (companion == null) {
            return enemyCount <= 0;
        }
        double supportRange = supportRange(companion);
        boolean withPlayer = owner != null && companion.squaredDistanceTo(ownerCombatAnchorVec(companion, owner)) <= supportRange * supportRange;
        return this.personalityRiskThreshold.shouldEngage(companion.getOperationalPersonalityType(), enemyCount, withPlayer);
    }

    private double confidenceCombatTempoMultiplier(CompanionEntity companion) {
        if (companion == null) {
            return 1.0D;
        }
        double delayMultiplier = this.confidenceBehaviorModifier.getActionDelayMultiplier(companion.getConfidenceTracker().getConfidence());
        double confidenceTempo = 1.0D + (((1.0D / Math.max(0.6D, delayMultiplier)) - 1.0D) * CONFIDENCE_TEMPO_WEIGHT);
        double masteryTempo = 1.0D + ((masteryCombatSpeedMultiplier(companion) - 1.0D) * MASTERY_TEMPO_WEIGHT);
        return Math.max(0.8D, Math.min(1.35D, confidenceTempo * masteryTempo));
    }

    private double masteryCombatSpeedMultiplier(CompanionEntity companion) {
        if (companion == null) {
            return 1.0D;
        }
        return this.confidenceBehaviorModifier.getMasterySpeedMultiplier(companion.getMasteryTracker().getLevel("combat").name());
    }

    private boolean hasAnyArmor(CompanionEntity companion) {
        for (ItemStack stack : companion.getArmorItems()) {
            if (stack != null && !stack.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private double currentScanRange(CompanionEntity companion) {
        double baseScanRange = NIGHT_BASE_SCAN_RANGE * modifierSafeEngageScanRangeMultiplier(
            companion.getBehaviorSettings().getRequestedMovementModifier()
        );
        double adjustedNightRange = NightCombatModifier.adjustedScanRange(baseScanRange, NightCombatModifier.isNight(companion.getWorld().getTime()));
        return Math.min(adjustedNightRange, effectiveAmbientSightRange(companion));
    }

    private double preferredEquipmentBias(CompanionEntity companion, double typedSuccess) {
        boolean holdingShield = companion.getOffHandStack().isOf(net.minecraft.item.Items.SHIELD);
        boolean holdingWeapon = companion.getMainHandStack().getName().getString().toLowerCase(Locale.ROOT).contains("sword")
            || companion.getMainHandStack().getName().getString().toLowerCase(Locale.ROOT).contains("axe");
        if (!this.lastTargetTypeKey.isBlank() && (this.lastTargetTypeKey.contains("skeleton") || this.lastTargetTypeKey.contains("creeper"))) {
            return holdingShield ? 0.06D : -0.04D;
        }
        if (typedSuccess >= 0.6D) {
            return holdingWeapon ? 0.05D : -0.03D;
        }
        return 0.0D;
    }

    private void recordTypedCombatOutcome(CompanionEntity companion, String hostileTypeKey, boolean success, BlockPos pos) {
        if (hostileTypeKey == null || hostileTypeKey.isBlank()) {
            return;
        }
        companion.getMemorySystem().recordActionOutcome(
            "combat_" + hostileTypeKey,
            success,
            companion.getWorld().getTime(),
            pos,
            (success ? "Won against " : "Retreated from ") + hostileTypeKey
        );
    }

    private void recordCombatCooperationGain(String hostileTypeKey, CompanionEntity companion) {
        if (hostileTypeKey == null || hostileTypeKey.isBlank() || companion == null) {
            return;
        }
        float gain = BASE_COMBAT_COOP_GAIN;
        if (hostileTypeKey.contains("creeper")) {
            gain *= 2.0F;
        }
        companion.getRelationshipState().addCooperation(gain);
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:cooperation_gained:" + Math.round(gain));
    }

    private void abortExplicitCombat(CompanionEntity companion, BlockPos pos, String summary) {
        companion.getMemorySystem().recordActionOutcome(
            "combat_support",
            false,
            companion.getWorld().getTime(),
            pos,
            summary
        );
        recordTypedCombatOutcome(companion, this.lastTargetTypeKey, false, pos);
        recordCombatStats(companion, this.lastTargetTypeKey, false, null, 6);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
            false,
            summary,
            combatOutcomeKind("abort", summary),
            companion.getWorld().getTime()
        );
        companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_ABORT);
        publishImmediateCombatCallout(companion, companion.getOwnerPlayer(), SUMMARY_ABORT, true);
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            this.combatDefeatEmitter.emitDefeatCode(summary != null && summary.toLowerCase(Locale.ROOT).contains("too far") ? "too_far" : "overwhelming"),
            1,
            companion.getWorld().getTime(),
            pos
        );
        finishExplicitCombat(companion);
        AiCompanionMod.LOGGER.info("Combat result: aborted reason={}", summary);
    }

    static String combatOutcomeKind(String phase, String summary) {
        String normalizedPhase = phase == null ? "" : phase.toLowerCase(Locale.ROOT);
        String normalizedSummary = summary == null ? "" : summary.toLowerCase(Locale.ROOT);
        return switch (normalizedPhase) {
            case "kill" -> "target_eliminated";
            case "retreat" -> "retreated_pressure";
            case "abort" -> {
                if (normalizedSummary.contains("could not reach")) {
                    yield "target_unreachable";
                }
                if (normalizedSummary.contains("no nearby hostile remained")) {
                    yield "no_target_remaining";
                }
                if (normalizedSummary.contains("no reachable hostile matched")) {
                    yield "target_not_found";
                }
                yield "combat_aborted";
            }
            default -> normalizedSummary.isBlank() ? "combat_result" : "combat_result_recorded";
        };
    }

    private void finishExplicitCombat(CompanionEntity companion) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.COMBAT_SUPPORT) {
            return;
        }
        companion.getBehaviorSettings().setRequestedCombatTarget("");
        companion.getBehaviorSettings().setRequestedCombatItem("");
        companion.getBehaviorSettings().setRequestedCombatPower("");
        companion.getBehaviorSettings().setCurrentDirective(
            companion.getBehaviorSettings().resolvePostTaskDirective(companion.getPerceptionSnapshot().isOwnerFarAway())
        );
        companion.setTarget(null);
        clearTracking(companion);
    }

    private void clearTracking(CompanionEntity companion) {
        companion.setTarget(null);
        this.lastTargetUuid = null;
        this.lastTargetTypeKey = "";
        this.lastCombatMode = null;
        this.lastObservedTargetHealth = Float.NaN;
        this.noTargetTicks = 0;
        this.unreachableTicks = 0;
        this.lastManualAttackTick = 0L;
        this.lastSwingFailureTick = 0L;
        this.lastNavigationPressureTick = 0L;
        this.lastVerifiedHitTick = 0L;
        this.lastCloseRepositionTick = 0L;
        this.lastWeaponSwapTick = Long.MIN_VALUE;
        resetRangedCharge(companion);
        this.lastCombatStrategySummary = "";
        clearSavedCombatState();
        clearLostTargetSearch();
        clearAlertMode();
        clearPostCombatScan();
        this.combatDialogueEmitter.resetTracking();
        this.combatProgressReporter.resetCooldown();
        // Post-combat analysis
        try {
            String postAnalysis = this.combatPostAnalyzer.execute(companion);
            if (postAnalysis != null && !postAnalysis.isBlank()) {
                companion.getMemorySystem().record(
                    MemoryEventType.OBSERVATION, postAnalysis, 1,
                    companion.getWorld().getTime(), companion.getBlockPos());
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("CombatPostAnalyzer execute failed", e);
        }
        // Reset combat session tracking
        this.combatEngageStartTick = Long.MIN_VALUE;
        this.combatSessionDamageDealt = 0.0D;
        this.combatSessionDamageTaken = 0.0D;
        this.combatSessionKillCount = 0;
        this.combatStartHealth = 0.0F;
    }

    private void handleEscortMode(CompanionEntity companion, ServerPlayerEntity owner) {
        if (companion == null || owner == null || companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.COMBAT_SUPPORT) {
            return;
        }
        List<net.minecraft.entity.mob.HostileEntity> threats = companion.getWorld().getEntitiesByClass(
            net.minecraft.entity.mob.HostileEntity.class,
            companion.getBoundingBox().expand(16.0D),
            hostile -> hostile != null && hostile.isAlive());
        double nearestThreat = threats.stream()
            .mapToDouble(hostile -> Math.sqrt(hostile.squaredDistanceTo(owner)))
            .min()
            .orElse(Double.POSITIVE_INFINITY);
        boolean flanking = threats.size() >= 2;
        CombatEscortController.EscortPlan plan = this.combatEscortController.plan(
            true,
            companion.distanceTo(owner),
            !threats.isEmpty(),
            nearestThreat,
            flanking
        );
        if (plan.shouldReposition()) {
            Vec3d anchor = ownerCombatAnchorVec(companion, owner);
            companion.getNavigation().startMovingTo(anchor.x, anchor.y, anchor.z, Math.max(1.05D, combatNavigationSpeed(companion)));
            updateCombatStrategySummary(companion, plan.summaryCode(), BlockPos.ofFloored(anchor));
        }
    }

    private void handleAllyCoordination(CompanionEntity companion, MobEntity target) {
        if (companion == null) {
            return;
        }
        Box scanBox = companion.getBoundingBox().expand(16.0D);
        boolean lowHealthAlly = companion.getWorld().getEntitiesByClass(
            net.minecraft.entity.passive.WolfEntity.class,
            scanBox,
            wolf -> wolf != null && wolf.isAlive() && wolf.isTamed() && wolf.getHealth() / wolf.getMaxHealth() < 0.3F
        ).size() > 0;
        CombatAllyCoordinator.AllyPlan plan = this.combatAllyCoordinator.plan(
            this.combatAllyCoordinator.countAllies(companion),
            lowHealthAlly,
            target != null
        );
        if (plan.shouldCoordinate()) {
            updateCombatStrategySummary(companion, plan.summaryCode(), companion.getBlockPos());
        }
    }

    private void updateCombatStrategySummary(CompanionEntity companion, String statusCode, BlockPos pos) {
        if (statusCode == null || statusCode.isBlank()) {
            return;
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary(statusCode);
        if (statusCode.equals(this.lastCombatStrategySummary)) {
            return;
        }
        this.lastCombatStrategySummary = statusCode;
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            statusCode,
            1,
            companion.getWorld().getTime(),
            pos == null ? companion.getBlockPos() : pos
        );
    }

    private boolean shouldRecommendCombatItemUse(CompanionEntity companion, float healthRatio) {
        return this.combatItemUsage.shouldUseItem(companion.getMainHandStack(), healthRatio)
            || this.combatItemUsage.shouldUseItem(companion.getOffHandStack(), healthRatio);
    }

    private String selectWeaponType(CompanionEntity companion, MobEntity target) {
        if (target instanceof ElderGuardianEntity) {
            return analyzeElderGuardianPlan(companion).preferredWeapon();
        }
        if (target instanceof WardenEntity warden) {
            return analyzeWardenPlan(companion, warden).preferredWeapon();
        }
        if (target instanceof EnderDragonEntity dragon) {
            return analyzeDragonPlan(companion, dragon, countNearbyEndCrystals(companion)).preferredWeapon();
        }
        if (target instanceof WitherEntity wither) {
            return analyzeWitherPlan(companion, wither).preferredWeapon();
        }
        String requestedWeapon = requestedCombatWeaponType(companion, target);
        if (!requestedWeapon.isBlank()) {
            return requestedWeapon;
        }
        List<ItemStack> equipped = new ArrayList<>();
        companion.getHandItems().forEach(equipped::add);
        companion.getArmorItems().forEach(equipped::add);
        ItemStack selected = this.weaponSelector.selectBestWeapon(target, this.combatInventoryManager.prioritizeInventory(equipped));
        String itemName = selected.isEmpty() ? "none" : selected.getItem().toString().toLowerCase(Locale.ROOT);
        if (itemName.contains("bow")) {
            return "bow";
        }
        if (itemName.contains("crossbow")) {
            return "crossbow";
        }
        if (itemName.contains("trident")) {
            return "trident";
        }
        if (itemName.contains("axe")) {
            return "axe";
        }
        if (itemName.contains("shield")) {
            return "shield";
        }
        return itemName.contains("sword") ? "sword" : "none";
    }

    private boolean attemptRequestedRangedAttack(CompanionEntity companion, MobEntity target) {
        if (companion == null || target == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return false;
        }
        String weaponType = requestedCombatWeaponType(companion, target);
        if (weaponType.isBlank()) {
            resetRangedCharge(companion);
            return false;
        }
        if ("trident".equals(weaponType) && recoverNearbyTrident(companion, serverWorld)) {
            return true;
        }
        if (!equipCombatWeapon(companion, weaponType)) {
            if ("bow".equals(weaponType) || "crossbow".equals(weaponType)) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_NO_ARROWS);
                return true;
            }
            return false;
        }
        if ("trident".equals(weaponType) && companion.distanceTo(target) <= ATTACK_REACH) {
            resetRangedCharge(companion);
            return false;
        }
        var rangedInv = companion.getInventoryController();
        if (("bow".equals(weaponType) || "crossbow".equals(weaponType)) && (rangedInv == null || rangedInv.countMatchingTarget("arrow") <= 0)) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_NO_ARROWS);
            companion.clearActiveItem();
            resetRangedCharge(companion);
            return true;
        }
        if (!companion.canSee(target)) {
            companion.clearActiveItem();
            resetRangedCharge(companion);
            return false;
        }
        companion.getLookControl().lookAt(target, 30.0F, 30.0F);
        companion.setCurrentHand(Hand.MAIN_HAND);
        long currentTick = companion.getWorld().getTime();
        if (!weaponType.equals(this.rangedChargeWeaponType) || !target.getUuid().equals(this.rangedChargeTargetUuid)) {
            this.rangedChargeWeaponType = weaponType;
            this.rangedChargeTargetUuid = target.getUuid();
            this.rangedChargeStartedTick = currentTick;
            companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_RANGED_CHARGE_PREFIX + weaponType);
            return true;
        }
        long elapsed = Math.max(0L, currentTick - this.rangedChargeStartedTick);
        int chargeTicks = requiredRangedChargeTicks(companion, weaponType);
        if (elapsed < chargeTicks) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_RANGED_CHARGE_PREFIX + weaponType);
            return true;
        }
        boolean fired = switch (weaponType) {
            case "bow" -> fireArrowProjectile(serverWorld, companion, target, weaponType, RANGED_PROJECTILE_SPEED);
            case "crossbow" -> fireArrowProjectile(serverWorld, companion, target, weaponType, CROSSBOW_PROJECTILE_SPEED);
            case "trident" -> fireTridentProjectile(serverWorld, companion, target);
            default -> false;
        };
        if (fired) {
            companion.swingHand(Hand.MAIN_HAND);
            companion.clearActiveItem();
            this.lastManualAttackTick = currentTick;
            this.attackCooldownProgress = 0.0D;
            companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_RANGED_FIRE_PREFIX + weaponType);
        }
        resetRangedCharge(companion);
        return fired;
    }

    private boolean fireArrowProjectile(
        ServerWorld serverWorld,
        CompanionEntity companion,
        MobEntity target,
        String weaponType,
        double speed
    ) {
        var arrowInv = companion.getInventoryController();
        if (arrowInv == null) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_NO_ARROWS);
            return false;
        }
        List<ItemStack> arrows = arrowInv.extractMatchingStacks("arrow", 1);
        if (arrows.isEmpty() || !(Items.ARROW instanceof ArrowItem arrowItem)) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_NO_ARROWS);
            return false;
        }
        ItemStack arrowStack = arrows.getFirst();
        ItemStack weaponStack = companion.getMainHandStack().copy();
        PersistentProjectileEntity projectile = arrowItem.createArrow(serverWorld, arrowStack, companion, weaponStack);
        Vec3d launch = rangedLaunchVector(companion, target);
        projectile.setVelocity(
            launch.x,
            launch.y,
            launch.z,
            (float) speed,
            (float) RANGED_PROJECTILE_DIVERGENCE
        );
        projectile.setPosition(companion.getX(), companion.getEyeY() - 0.1D, companion.getZ());
        serverWorld.spawnEntity(projectile);
        if (!companion.getMainHandStack().isEmpty() && ("bow".equals(weaponType) || "crossbow".equals(weaponType))) {
            companion.getMainHandStack().damage(1, companion, EquipmentSlot.MAINHAND);
        }
        return true;
    }

    private boolean fireTridentProjectile(ServerWorld serverWorld, CompanionEntity companion, MobEntity target) {
        ItemStack weaponStack = companion.getMainHandStack().copy();
        if (weaponStack.isEmpty() || !(weaponStack.getItem() instanceof TridentItem)) {
            return false;
        }
        TridentEntity projectile = new TridentEntity(serverWorld, companion, weaponStack.copy());
        Vec3d launch = rangedLaunchVector(companion, target);
        projectile.setVelocity(
            launch.x,
            launch.y,
            launch.z,
            (float) TRIDENT_PROJECTILE_SPEED,
            (float) (RANGED_PROJECTILE_DIVERGENCE * 0.5D)
        );
        projectile.setPosition(companion.getX(), companion.getEyeY() - 0.1D, companion.getZ());
        serverWorld.spawnEntity(projectile);
        companion.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        return true;
    }

    private boolean recoverNearbyTrident(CompanionEntity companion, ServerWorld serverWorld) {
        var tridentInv = companion.getInventoryController();
        if (companion.getMainHandStack().getItem() instanceof TridentItem || (tridentInv != null && tridentInv.countMatchingTarget("trident") > 0)) {
            return false;
        }
        List<TridentEntity> tridents = serverWorld.getEntitiesByClass(
            TridentEntity.class,
            companion.getBoundingBox().expand(TRIDENT_RECOVERY_RANGE),
            entity -> entity.isAlive()
        );
        if (tridents.isEmpty()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_TRIDENT_LOST);
            return false;
        }
        TridentEntity nearest = tridents.stream()
            .min(Comparator.comparingDouble(companion::squaredDistanceTo))
            .orElse(tridents.getFirst());
        if (companion.squaredDistanceTo(nearest) > ATTACK_REACH * ATTACK_REACH) {
            companion.getNavigation().startMovingTo(nearest, Math.max(1.0D, combatNavigationSpeed(companion)));
            companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_TRIDENT_RECOVERY);
            return true;
        }
        nearest.discard();
        if (tridentInv != null) {
            tridentInv.returnStack(new ItemStack(Items.TRIDENT));
        }
        equipCombatWeapon(companion, "trident");
        companion.getBehaviorSettings().setLastWorkCycleSummary(SUMMARY_TRIDENT_RECOVERY);
        return true;
    }

    private int requiredRangedChargeTicks(CompanionEntity companion, String weaponType) {
        if ("crossbow".equals(weaponType)) {
            return CROSSBOW_RANGED_CHARGE_TICKS;
        }
        String requestedPower = companion.getBehaviorSettings().getRequestedCombatPower();
        if (requestedPower == null || requestedPower.isBlank()) {
            return STRONG_RANGED_CHARGE_TICKS;
        }
        String normalized = requestedPower.toLowerCase(Locale.ROOT);
        if (normalized.contains("weak")) {
            return WEAK_RANGED_CHARGE_TICKS;
        }
        if (normalized.contains("medium")) {
            return MEDIUM_RANGED_CHARGE_TICKS;
        }
        return STRONG_RANGED_CHARGE_TICKS;
    }

    private void resetRangedCharge(CompanionEntity companion) {
        this.rangedChargeStartedTick = Long.MIN_VALUE;
        this.rangedChargeWeaponType = "";
        this.rangedChargeTargetUuid = null;
    }

    private String requestedCombatWeaponType(CompanionEntity companion, MobEntity target) {
        String requestedItem = companion == null || companion.getBehaviorSettings() == null
            ? ""
            : companion.getBehaviorSettings().getRequestedCombatItem().toLowerCase(Locale.ROOT);
        if (requestedItem.contains("crossbow")) {
            return "crossbow";
        }
        if (requestedItem.contains("bow")) {
            return "bow";
        }
        if (requestedItem.contains("trident")) {
            return "trident";
        }
        if (target instanceof CreeperEntity && hasStoredWeapon(companion, "bow")) {
            return "bow";
        }
        if (target instanceof SkeletonEntity && hasStoredWeapon(companion, "shield")) {
            return "sword";
        }
        return "";
    }

    private boolean hasStoredWeapon(CompanionEntity companion, String target) {
        if (companion == null) return false;
        var inv = companion.getInventoryController();
        return inv != null && inv.countMatchingTarget(target) > 0;
    }

    private boolean equipCombatWeapon(CompanionEntity companion, String weaponType) {
        if (companion == null || weaponType == null || weaponType.isBlank()) {
            return false;
        }
        ItemStack current = companion.getMainHandStack();
        if (matchesWeaponType(current, weaponType)) {
            return true;
        }
        String inventoryTarget = switch (weaponType) {
            case "bow" -> "bow";
            case "crossbow" -> "crossbow";
            case "trident" -> "trident";
            case "axe" -> "axe";
            default -> "sword";
        };
        var equipInv = companion.getInventoryController();
        if (equipInv == null) {
            return false;
        }
        List<ItemStack> extracted = equipInv.extractMatchingStacks(inventoryTarget, 1);
        if (extracted.isEmpty()) {
            return false;
        }
        if (!current.isEmpty()) {
            equipInv.returnStack(current.copy());
        }
        companion.equipStack(EquipmentSlot.MAINHAND, extracted.getFirst().copy());
        return true;
    }

    private boolean matchesWeaponType(ItemStack stack, String weaponType) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return switch (weaponType) {
            case "bow" -> stack.getItem() instanceof BowItem;
            case "crossbow" -> stack.getItem() instanceof CrossbowItem;
            case "trident" -> stack.getItem() instanceof TridentItem;
            case "axe" -> stack.getItem().toString().toLowerCase(Locale.ROOT).contains("axe");
            default -> stack.getItem().toString().toLowerCase(Locale.ROOT).contains("sword");
        };
    }

    private String classifyWeaponType(ItemStack stack) {
        if (matchesWeaponType(stack, "bow")) {
            return "bow";
        }
        if (matchesWeaponType(stack, "crossbow")) {
            return "crossbow";
        }
        if (matchesWeaponType(stack, "trident")) {
            return "trident";
        }
        if (matchesWeaponType(stack, "axe")) {
            return "axe";
        }
        if (matchesWeaponType(stack, "sword")) {
            return "sword";
        }
        return "none";
    }

    private Vec3d rangedLaunchVector(CompanionEntity companion, MobEntity target) {
        Vec3d from = new Vec3d(companion.getX(), companion.getEyeY(), companion.getZ());
        Vec3d to = new Vec3d(target.getX(), target.getBodyY(0.3333333333333333D), target.getZ());
        Vec3d delta = to.subtract(from);
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        if (horizontal <= 0.0001D) {
            return new Vec3d(0.0D, 0.1D, 1.0D);
        }
        return new Vec3d(
            delta.x,
            delta.y + horizontal * 0.08D,
            delta.z
        );
    }

    private void recordCombatStats(CompanionEntity companion, String hostileType, boolean won, MobEntity target, int damageTaken) {
        String normalized = normalizeHostileTypeKey(hostileType);
        if (normalized.isBlank()) {
            return;
        }
        int damageDealt = target == null ? 0 : Math.max(0, Math.round(target.getMaxHealth() - Math.max(0.0F, target.getHealth())));
        this.combatStatsTracker.recordBattle(new CombatStatsTracker.CombatResult(normalized, won, damageDealt, damageTaken));
        this.combatExperienceTracker.recordCombat(normalized, won, damageDealt, damageTaken);
        companion.recordPersonalityExperience("combat", companion.getWorld().getTime());
        companion.getMemorySystem().recordCombatStat(target == null ? null : target.getType(), won, damageTaken);
        if (won) {
            CompanionCommand.triggerFirstKill(companion.getOwnerPlayer(), companion);
        }
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            combatStatsStatusCode(normalized),
            1,
            companion.getWorld().getTime(),
            companion.getBlockPos()
        );
        if (companion.getCompanionBrain() != null) {
            SkillLibrary skillLibrary = companion.getCompanionBrain().getDialogueSkillLibrary();
            long durationTicks = this.lastRetreatTick > 0L
                ? Math.max(1L, companion.getWorld().getTime() - this.lastRetreatTick)
                : 20L;
            companion.getCompanionBrain().getSelfVerifier().recordCombatOutcome(
                companion,
                skillLibrary,
                "combat_" + normalized,
                normalized,
                won,
                target,
                damageTaken,
                durationTicks
            );
        }
    }

    private static String environmentStatusCode(String environment) {
        String normalized = environment == null ? "cover" : environment.toLowerCase(Locale.ROOT);
        return "combat:environment:" + normalized;
    }

    private static String defenseStatusCode(DefensiveStrategy.DefenseAction action) {
        DefensiveStrategy.DefenseAction resolved = action == null ? DefensiveStrategy.DefenseAction.HOLD_LINE : action;
        return "combat:defense:" + resolved.name().toLowerCase(Locale.ROOT);
    }

    private static String lureStatusCode(String targetType, LureCombatStrategy.LurePlan plan) {
        String normalizedTarget = normalizeHostileTypeKey(targetType == null ? "" : targetType.replace("minecraft:", ""));
        int safeDistance = plan == null ? 0 : plan.safeDistance();
        return "combat:lure:" + normalizedTarget + ":safe=" + safeDistance;
    }

    private static String combatItemStatusCode(float healthRatio) {
        return healthRatio <= 0.4F ? "combat:item:heal" : "combat:item:recover";
    }

    private static String combatWeaponStatusCode(String weaponType) {
        String normalized = weaponType == null || weaponType.isBlank() ? "none" : weaponType.toLowerCase(Locale.ROOT);
        return "combat:weapon:" + normalized;
    }

    private static String combatStatsStatusCode(String hostileType) {
        String normalized = hostileType == null ? "" : hostileType.replace("minecraft:", "");
        return "combat:stats:mob=" + normalizeHostileTypeKey(normalized);
    }

    private static String combatStyleStatusCode(String hostileType, double winRate) {
        String normalized = hostileType == null ? "" : hostileType.replace("minecraft:", "");
        return "combat:style:" + normalizeHostileTypeKey(normalized) + "=" + new AdaptiveCombatStyle().adjustStyle(normalized, winRate);
    }

    private static String combatInventoryStatusCode(List<ItemStack> prioritizedInventory) {
        if (prioritizedInventory == null || prioritizedInventory.isEmpty()) {
            return "";
        }
        ItemStack top = prioritizedInventory.getFirst();
        if (top == null || top.isEmpty()) {
            return "";
        }
        return "combat:inventory:top=" + Registries.ITEM.getId(top.getItem()).getPath();
    }

    private static String combatInventoryStatusCodeFromItemId(String itemId) {
        String normalized = itemId == null || itemId.isBlank() ? "" : itemId.replace("minecraft:", "").toLowerCase(Locale.ROOT);
        return normalized.isBlank() ? "" : "combat:inventory:top=" + normalized;
    }

    private static String combatExperienceStatusCode(String hostileType, int experienceCount) {
        return "combat:experience:mob="
            + normalizeHostileTypeKey(hostileType == null ? "" : hostileType.replace("minecraft:", ""))
            + ":count="
            + Math.max(0, experienceCount);
    }

    private int experienceCount(String hostileType) {
        String normalized = normalizeHostileTypeKey(hostileType);
        return (int) this.combatExperienceTracker.records().stream()
            .filter(record -> normalizeHostileTypeKey(record.mobType()).equals(normalized))
            .count();
    }

    private static String postCombatStatusCode(float healthRatio, BlockPos combatArea) {
        PostCombatBehavior behavior = new PostCombatBehavior();
        if (behavior.shouldWaitForRecovery(healthRatio)) {
            return "combat:post_recover:wait=" + PostCombatBehavior.RECOVERY_WAIT_TICKS;
        }
        PostCombatBehavior.LootCollectionPlan plan = behavior.collectLoot(combatArea, 8);
        return "combat:post_loot:radius=" + plan.radius() + ":delay=" + plan.delayTicks();
    }

    private static String witherBossStatusCode(WitherBossStrategy.WitherTacticalPlan plan, String phaseCode) {
        if (plan == null) {
            return "combat:wither:none";
        }
        String safePhase = phaseCode == null || phaseCode.isBlank() ? plan.phaseCode() : phaseCode;
        return plan.summaryCode()
            + ":phase="
            + safePhase.replace('.', '_')
            + ":weapon="
            + plan.preferredWeapon()
            + ":distance="
            + Math.round(plan.preferredDistance() * 10.0D) / 10.0D;
    }

    private static String enderDragonStatusCode(EnderDragonStrategy.DragonTacticalPlan plan) {
        if (plan == null) {
            return "combat:dragon:none";
        }
        return plan.summaryCode()
            + ":phase="
            + plan.phaseCode().replace('.', '_')
            + ":weapon="
            + plan.preferredWeapon()
            + ":distance="
            + Math.round(plan.preferredDistance() * 10.0D) / 10.0D;
    }

    private static String wardenStatusCode(WardenStrategy.WardenTacticalPlan plan) {
        if (plan == null) {
            return "combat:warden:none";
        }
        return plan.summaryCode()
            + ":weapon="
            + plan.preferredWeapon()
            + ":distance="
            + Math.round(plan.preferredDistance() * 10.0D) / 10.0D;
    }

    private static String elderGuardianStatusCode(ElderGuardianStrategy.ElderGuardianTacticalPlan plan) {
        if (plan == null) {
            return "combat:elder_guardian:none";
        }
        return plan.summaryCode()
            + ":weapon="
            + plan.preferredWeapon()
            + ":distance="
            + Math.round(plan.preferredDistance() * 10.0D) / 10.0D;
    }

    private static String bossPhaseStatusCode(String baseStatus, BossPhaseTracker.BossPhaseSnapshot snapshot) {
        if (snapshot == null || snapshot.currentPhase().isBlank()) {
            return baseStatus;
        }
        return baseStatus
            + ":phase="
            + snapshot.currentPhase().replace('.', '_')
            + ":transitions="
            + snapshot.transitionCount();
    }

    private String emitPredictedLootReport(HostileEntity currentTarget, String hostileType) {
        BossLootPredictor.LootPrediction prediction = predictBossLoot(currentTarget, hostileType);
        if (prediction != null && !prediction.loot().isEmpty()) {
            return this.lootReportEmitter.emitLootReport(prediction.loot());
        }
        int lootItemCount = 1;
        String mobName = currentTarget.getType().getName().getString().toLowerCase(Locale.ROOT);
        boolean hasRare = mobName.contains("wither") || mobName.contains("ender")
            || mobName.contains("elder") || mobName.contains("dragon");
        return this.lootReportEmitter.emitLootReport(lootItemCount, hasRare, hostileType);
    }

    private String emitPredictedLootSummary(HostileEntity currentTarget, String hostileType) {
        BossLootPredictor.LootPrediction prediction = predictBossLoot(currentTarget, hostileType);
        if (prediction == null || prediction.summaryCode().isBlank()) {
            return "";
        }
        return prediction.summaryCode();
    }

    private Map<String, Integer> predictedLootEntries(net.minecraft.entity.mob.MobEntity currentTarget, String hostileType) {
        BossLootPredictor.LootPrediction prediction = predictBossLoot(currentTarget, hostileType);
        return prediction == null ? Map.of() : prediction.loot();
    }

    private BossLootPredictor.LootPrediction predictBossLoot(net.minecraft.entity.mob.MobEntity currentTarget, String hostileType) {
        if (currentTarget == null) {
            return null;
        }
        String bossKey = hostileType;
        if (currentTarget instanceof WitherEntity) {
            bossKey = "wither";
        } else if (currentTarget instanceof EnderDragonEntity) {
            bossKey = "ender_dragon";
        } else if (currentTarget instanceof WardenEntity) {
            bossKey = "warden";
        } else if (currentTarget instanceof ElderGuardianEntity) {
            bossKey = "elder_guardian";
        }
        BossLootPredictor.LootPrediction prediction = this.bossLootPredictor.predict(bossKey);
        if (prediction.loot().isEmpty()) {
            return null;
        }
        return prediction;
    }

    private static String mobSpecificStatusCode(String targetType) {
        String normalized = normalizeHostileTypeKey(targetType);
        MobSpecificStrategy strategy = new MobSpecificStrategy();
        if (normalized.contains("creeper")) {
            return "combat:mob_specific:creeper:weapon=" + strategy.getCreeperStrategy().preferredWeapon();
        }
        if (normalized.contains("enderman")) {
            return "combat:mob_specific:enderman:look_pitch=" + Math.round(strategy.getEndermanStrategy().minLookPitch());
        }
        if (normalized.contains("wither_skeleton")) {
            return "combat:mob_specific:wither_skeleton:shield=" + strategy.getWitherSkeletonStrategy().shield();
        }
        return "";
    }

    private static boolean shouldUseZigzagEvasion(String targetType, double distance) {
        String normalized = normalizeHostileTypeKey(targetType);
        return distance > ATTACK_REACH
            && (normalized.contains("skeleton") || normalized.contains("witch") || normalized.contains("stray"));
    }

    private static boolean shouldUseHighGround(String targetType, double distance, String environment) {
        String normalized = normalizeHostileTypeKey(targetType);
        return distance > 5.0D && ("cover".equals(environment) || normalized.contains("skeleton") || normalized.contains("witch"));
    }

    private String hostileTypeKey(MobEntity hostile) {
        String id = Registries.ENTITY_TYPE.getId(hostile.getType()).getPath().toLowerCase(Locale.ROOT);
        return normalizeHostileTypeKey(id);
    }

    static String hostileTypeKeyForTest(MobEntity hostile) {
        if (hostile == null) {
            return "";
        }
        String id = Registries.ENTITY_TYPE.getId(hostile.getType()).getPath().toLowerCase(Locale.ROOT);
        return normalizeHostileTypeKey(id);
    }

    static boolean isCombatThreatForTest(MobEntity hostile) {
        return hostile != null && (hostile instanceof HostileEntity || hostile instanceof SlimeEntity);
    }

    static boolean requestedTargetMatchesHostileTypeForTest(String hostileType, String requestedTarget) {
        return matchesRequestedTarget(hostileType, requestedTarget);
    }

    static boolean isCombatThreatClassForTest(Class<? extends MobEntity> entityClass) {
        return HostileEntity.class.isAssignableFrom(entityClass) || SlimeEntity.class.isAssignableFrom(entityClass);
    }

    static double currentScanRangeForTest(long worldTime) {
        return currentScanRangeForTest(worldTime, "");
    }

    static double currentScanRangeForTest(long worldTime, String movementModifier) {
        double baseScanRange = NIGHT_BASE_SCAN_RANGE * modifierSafeEngageScanRangeMultiplier(movementModifier);
        return NightCombatModifier.adjustedScanRange(baseScanRange, NightCombatModifier.isNight(worldTime));
    }

    static float cooperationGainForTest(String hostileTypeKey) {
        if (hostileTypeKey == null || hostileTypeKey.isBlank()) {
            return 0.0F;
        }
        return hostileTypeKey.contains("creeper") ? BASE_COMBAT_COOP_GAIN * 2.0F : BASE_COMBAT_COOP_GAIN;
    }

    static boolean shouldAbortForMissingTarget(int noTargetTicks) {
        return noTargetTicks >= NO_TARGET_ABORT_TICKS;
    }

    static boolean shouldAbortForLostPursuit(int noTargetTicks) {
        return noTargetTicks >= LOST_TARGET_PURSUIT_ABORT_TICKS;
    }

    static boolean shouldAttemptCloseRangeReengageForTest(double distance, boolean canSee, long ticksSinceLastAttack) {
        return shouldAttemptCloseRangeReengage(distance, canSee, ticksSinceLastAttack);
    }

    static boolean shouldAttemptCloseRangeRepositionForTest(double distance, boolean canSee, int unreachableTicks, long ticksSinceLastReposition) {
        return shouldAttemptCloseRangeRepositionForTest(distance, canSee, unreachableTicks, ticksSinceLastReposition, "");
    }

    static boolean shouldAttemptCloseRangeRepositionForTest(
        double distance,
        boolean canSee,
        int unreachableTicks,
        long ticksSinceLastReposition,
        String movementModifier
    ) {
        return shouldAttemptCloseRangeReposition(
            distance,
            Math.max(ATTACK_REACH + 1.0D, CLOSE_REPOSITION_RANGE + modifierCloseRepositionRangeAdjustment(movementModifier)),
            canSee,
            unreachableTicks,
            ticksSinceLastReposition
        );
    }

    static boolean shouldAttemptVerticalRepositionForTest(double distance, boolean canSee, double verticalDelta, int unreachableTicks, long ticksSinceLastReposition) {
        return shouldAttemptVerticalRepositionForTest(distance, canSee, verticalDelta, unreachableTicks, ticksSinceLastReposition, "");
    }

    static boolean shouldAttemptVerticalRepositionForTest(
        double distance,
        boolean canSee,
        double verticalDelta,
        int unreachableTicks,
        long ticksSinceLastReposition,
        String movementModifier
    ) {
        return shouldAttemptVerticalReposition(
            distance,
            Math.max(ATTACK_REACH + 1.5D, CLOSE_VERTICAL_REPOSITION_RANGE + modifierVerticalRepositionRangeAdjustment(movementModifier)),
            canSee,
            verticalDelta,
            unreachableTicks,
            ticksSinceLastReposition
        );
    }

    static boolean shouldAttemptThreatAwareSpacingForTest(String hostileType, double distance, boolean canSee) {
        return shouldAttemptThreatAwareSpacingForTest(hostileType, distance, canSee, "");
    }

    static boolean shouldAttemptThreatAwareSpacingForTest(
        String hostileType,
        double distance,
        boolean canSee,
        String movementModifier
    ) {
        return shouldAttemptThreatAwareSpacing(
            distance,
            desiredEngagementDistanceForType(normalizeHostileTypeKey(hostileType), false, false, false, false, movementModifier),
            Math.max(0.35D, THREAT_SPACING_BUFFER + modifierThreatSpacingBufferAdjustment(movementModifier)),
            canSee
        );
    }

    static double desiredEngagementDistanceForTest(String hostileType) {
        return desiredEngagementDistanceForTest(hostileType, "");
    }

    static double desiredEngagementDistanceForTest(String hostileType, String movementModifier) {
        return desiredEngagementDistanceForType(normalizeHostileTypeKey(hostileType), false, false, false, false, movementModifier);
    }

    static double desiredEngagementDistanceForContextTest(String hostileType, boolean holdingShield, boolean ownerFragile) {
        return desiredEngagementDistanceForContextTest(hostileType, holdingShield, ownerFragile, false, false, false, "");
    }

    static double desiredEngagementDistanceForContextTest(String hostileType, boolean holdingShield, boolean ownerFragile, boolean recentFailedCloseReengage) {
        return desiredEngagementDistanceForContextTest(
            hostileType,
            holdingShield,
            ownerFragile,
            recentFailedCloseReengage,
            false,
            false,
            ""
        );
    }

    static double desiredEngagementDistanceForContextTest(
        String hostileType,
        boolean holdingShield,
        boolean ownerFragile,
        boolean recentFailedCloseReengage,
        String movementModifier
    ) {
        return desiredEngagementDistanceForContextTest(
            hostileType,
            holdingShield,
            ownerFragile,
            recentFailedCloseReengage,
            false,
            false,
            movementModifier
        );
    }

    static double desiredEngagementDistanceForContextTest(
        String hostileType,
        boolean holdingShield,
        boolean ownerFragile,
        boolean recentSwingFailure,
        boolean recentNavigationPressure
    ) {
        return desiredEngagementDistanceForContextTest(
            hostileType,
            holdingShield,
            ownerFragile,
            recentSwingFailure,
            recentNavigationPressure,
            false,
            ""
        );
    }

    static double desiredEngagementDistanceForContextTest(
        String hostileType,
        boolean holdingShield,
        boolean ownerFragile,
        boolean recentSwingFailure,
        boolean recentNavigationPressure,
        boolean recentVerifiedHit
    ) {
        return desiredEngagementDistanceForContextTest(
            hostileType,
            holdingShield,
            ownerFragile,
            recentSwingFailure,
            recentNavigationPressure,
            recentVerifiedHit,
            ""
        );
    }

    static double desiredEngagementDistanceForContextTest(
        String hostileType,
        boolean holdingShield,
        boolean ownerFragile,
        boolean recentSwingFailure,
        boolean recentNavigationPressure,
        boolean recentVerifiedHit,
        String movementModifier
    ) {
        return desiredEngagementDistanceForType(
            normalizeHostileTypeKey(hostileType),
            holdingShield,
            ownerFragile,
            recentSwingFailure && !recentVerifiedHit,
            recentNavigationPressure && !recentVerifiedHit,
            movementModifier
        );
    }

    static double desiredEngagementDistanceForRecoveryAgeTest(
        String hostileType,
        boolean holdingShield,
        boolean ownerFragile,
        boolean recentSwingFailure,
        boolean recentNavigationPressure,
        int verifiedHitAgeTicks
    ) {
        return desiredEngagementDistanceForRecoveryAgeTest(
            hostileType,
            holdingShield,
            ownerFragile,
            recentSwingFailure,
            recentNavigationPressure,
            verifiedHitAgeTicks,
            ""
        );
    }

    static double desiredEngagementDistanceForRecoveryAgeTest(
        String hostileType,
        boolean holdingShield,
        boolean ownerFragile,
        boolean recentSwingFailure,
        boolean recentNavigationPressure,
        int verifiedHitAgeTicks,
        String movementModifier
    ) {
        String normalizedHostileType = normalizeHostileTypeKey(hostileType);
        boolean recentVerifiedHit = verifiedHitAgeTicks >= 0
            && verifiedHitAgeTicks <= verifiedHitSuppressionWindowForType(normalizedHostileType);
        return desiredEngagementDistanceForType(
            normalizedHostileType,
            holdingShield,
            ownerFragile,
            recentSwingFailure && !recentVerifiedHit,
            recentNavigationPressure && !recentVerifiedHit,
            movementModifier
        );
    }

    static boolean shouldAbortForUnreachableTarget(int unreachableTicks) {
        return unreachableTicks >= UNREACHABLE_ABORT_TICKS;
    }

    static boolean shouldContinueExplicitPursuitForTest(String hostileType, String requestedTarget, double companionDistance, double ownerDistance) {
        return shouldContinueExplicitPursuitForTest(hostileType, requestedTarget, false, companionDistance, ownerDistance, "");
    }

    static boolean shouldContinueExplicitPursuitForTest(
        String hostileType,
        String requestedTarget,
        double companionDistance,
        double ownerDistance,
        String movementModifier
    ) {
        return shouldContinueExplicitPursuitForTest(
            hostileType,
            requestedTarget,
            false,
            companionDistance,
            ownerDistance,
            movementModifier
        );
    }

    static boolean shouldContinueExplicitPursuitForTest(
        String hostileType,
        String requestedTarget,
        boolean nearbyOnly,
        double companionDistance,
        double ownerDistance
    ) {
        return shouldContinueExplicitPursuitForTest(
            hostileType,
            requestedTarget,
            nearbyOnly,
            companionDistance,
            ownerDistance,
            ""
        );
    }

    static boolean shouldContinueExplicitPursuitForTest(
        String hostileType,
        String requestedTarget,
        boolean nearbyOnly,
        double companionDistance,
        double ownerDistance,
        String movementModifier
    ) {
        return shouldContinueExplicitPursuit(
            normalizeHostileTypeKey(hostileType),
            CombatTargeting.normalizeRequestedTarget(requestedTarget),
            nearbyOnly,
            companionDistance,
            ownerDistance,
            movementModifier
        );
    }

    private boolean matchesRequestedTarget(MobEntity hostile, String requestedTarget) {
        return matchesRequestedTarget(hostileTypeKey(hostile), requestedTarget);
    }

    private static boolean matchesRequestedTarget(String hostileType, String requestedTarget) {
        String normalizedRequestedTarget = CombatTargeting.normalizeRequestedTarget(requestedTarget);
        if (normalizedRequestedTarget.isBlank() || normalizedRequestedTarget.equals("hostile")) {
            return true;
        }
        String normalizedHostileType = normalizeHostileTypeKey(hostileType);
        return normalizedHostileType.equals(normalizedRequestedTarget) || normalizedHostileType.contains(normalizedRequestedTarget);
    }

    private boolean canContinueExplicitPursuit(CompanionEntity companion, ServerPlayerEntity owner, MobEntity target) {
        String pursuitTarget = CombatTargeting.normalizeRequestedTarget(companion.getBehaviorSettings().getRequestedCombatTarget());
        boolean huntingPassive = isPassiveAnimalTarget(pursuitTarget);
        if (target == null
            || !target.isAlive()
            || (!isCombatThreat(target) && !(huntingPassive && isPassiveAnimal(target)))
            || !isVisibleCombatTarget(companion, target)
            || !isSafeToEngage(companion, target, owner)) {
            return false;
        }
        return shouldContinueExplicitPursuit(
            hostileTypeKey(target),
            CombatTargeting.normalizeRequestedTarget(companion.getBehaviorSettings().getRequestedCombatTarget()),
            companion.getBehaviorSettings().isRequestedCombatNearbyOnly(),
            companion.distanceTo(target),
            (float) Math.sqrt(target.squaredDistanceTo(ownerCombatAnchorVec(companion, owner))),
            companion.getBehaviorSettings().getRequestedMovementModifier()
        );
    }

    private static boolean shouldContinueExplicitPursuit(
        String normalizedHostileType,
        String normalizedRequestedTarget,
        boolean nearbyOnly,
        double companionDistance,
        double anchorDistance,
        String movementModifier
    ) {
        if (normalizedHostileType == null || normalizedHostileType.isBlank()) {
            return false;
        }
        if (!matchesRequestedTarget(normalizedHostileType, normalizedRequestedTarget)) {
            return false;
        }
        double pursuitRange = explicitPursuitRange(nearbyOnly, movementModifier);
        return companionDistance <= pursuitRange || anchorDistance <= pursuitRange;
    }

    private static boolean shouldAttemptCloseRangeReengage(double distance, boolean canSee, long ticksSinceLastAttack) {
        return shouldAttemptCloseRangeReengage(distance, CLOSE_REENGAGE_RANGE, canSee, ticksSinceLastAttack);
    }

    private static boolean shouldAttemptCloseRangeReengage(
        double distance,
        double closeReengageRange,
        boolean canSee,
        long ticksSinceLastAttack
    ) {
        return canSee && distance <= closeReengageRange && ticksSinceLastAttack >= MANUAL_ATTACK_COOLDOWN_TICKS;
    }

    private static boolean shouldAttemptCloseRangeReposition(
        double distance,
        double closeRepositionRange,
        boolean canSee,
        int unreachableTicks,
        long ticksSinceLastReposition
    ) {
        return !canSee
            && distance <= closeRepositionRange
            && unreachableTicks >= CLOSE_OBSTRUCTION_REPOSITION_TICKS
            && ticksSinceLastReposition >= CLOSE_REPOSITION_COOLDOWN_TICKS;
    }

    private static boolean shouldAttemptVerticalReposition(
        double distance,
        double verticalRepositionRange,
        boolean canSee,
        double verticalDelta,
        int unreachableTicks,
        long ticksSinceLastReposition
    ) {
        double absoluteVerticalDelta = Math.abs(verticalDelta);
        return !canSee
            && distance <= verticalRepositionRange
            && absoluteVerticalDelta >= 0.8D
            && absoluteVerticalDelta <= MAX_VERTICAL_REPOSITION_DELTA
            && unreachableTicks >= CLOSE_OBSTRUCTION_REPOSITION_TICKS
            && ticksSinceLastReposition >= CLOSE_REPOSITION_COOLDOWN_TICKS;
    }

    private static boolean shouldAttemptThreatAwareSpacing(
        double distance,
        double desiredDistance,
        double threatSpacingBuffer,
        boolean canSee
    ) {
        return canSee && desiredDistance > ATTACK_REACH && distance < desiredDistance - threatSpacingBuffer;
    }

    private static double desiredEngagementDistanceForType(String hostileTypeKey) {
        return desiredEngagementDistanceForType(hostileTypeKey, false, false, false, false, "");
    }

    private static double desiredEngagementDistanceForType(String hostileTypeKey, boolean holdingShield, boolean ownerFragile) {
        return desiredEngagementDistanceForType(hostileTypeKey, holdingShield, ownerFragile, false, false, "");
    }

    private static double desiredEngagementDistanceForType(
        String hostileTypeKey,
        boolean holdingShield,
        boolean ownerFragile,
        boolean recentSwingFailure,
        boolean recentNavigationPressure
    ) {
        return desiredEngagementDistanceForType(
            hostileTypeKey,
            holdingShield,
            ownerFragile,
            recentSwingFailure,
            recentNavigationPressure,
            ""
        );
    }

    private static double desiredEngagementDistanceForType(
        String hostileTypeKey,
        boolean holdingShield,
        boolean ownerFragile,
        boolean recentSwingFailure,
        boolean recentNavigationPressure,
        String movementModifier
    ) {
        double base = ATTACK_REACH;
        if (hostileTypeKey == null || hostileTypeKey.isBlank()) {
            return base;
        }
        if (hostileTypeKey.contains("creeper")) {
            base = 5.25D;
        } else if (hostileTypeKey.contains("skeleton") || hostileTypeKey.contains("witch")) {
            base = 4.5D;
        }
        if (holdingShield && (hostileTypeKey.contains("creeper") || hostileTypeKey.contains("skeleton") || hostileTypeKey.contains("witch"))) {
            base -= 0.45D;
        }
        if (ownerFragile && (hostileTypeKey.contains("creeper") || hostileTypeKey.contains("skeleton") || hostileTypeKey.contains("witch"))) {
            base += 0.65D;
        }
        if (recentSwingFailure && (hostileTypeKey.contains("creeper") || hostileTypeKey.contains("skeleton") || hostileTypeKey.contains("witch"))) {
            base += 0.45D;
        }
        if (recentNavigationPressure && (hostileTypeKey.contains("creeper") || hostileTypeKey.contains("skeleton") || hostileTypeKey.contains("witch"))) {
            base += 0.2D;
        }
        base += modifierEngagementDistanceAdjustment(movementModifier);
        return Math.max(ATTACK_REACH, base);
    }

    private double desiredEngagementDistance(CompanionEntity companion, ServerPlayerEntity owner, MobEntity hostile) {
        if (hostile instanceof ElderGuardianEntity) {
            return analyzeElderGuardianPlan(companion).preferredDistance();
        }
        if (hostile instanceof WardenEntity warden) {
            return analyzeWardenPlan(companion, warden).preferredDistance();
        }
        if (hostile instanceof EnderDragonEntity dragon) {
            return analyzeDragonPlan(companion, dragon, countNearbyEndCrystals(companion)).preferredDistance();
        }
        if (hostile instanceof WitherEntity wither) {
            return analyzeWitherPlan(companion, wither).preferredDistance();
        }
        String hostileTypeKey = hostileTypeKey(hostile);
        long gameTime = gameTime(companion);
        return desiredEngagementDistanceForType(
            hostileTypeKey,
            companion.getOffHandStack().isOf(net.minecraft.item.Items.SHIELD),
            owner.getHealth() <= ownerFragilityHealthThreshold(companion),
            hasRecentSwingFailure(gameTime, hostileTypeKey),
            hasRecentNavigationPressure(gameTime, hostileTypeKey),
            companion.getBehaviorSettings().getRequestedMovementModifier()
        );
    }

    private long gameTime(CompanionEntity companion) {
        return companion.getWorld().getTime();
    }

    private static boolean shouldContinueBossRuntimeAfterSkill(MobEntity target) {
        return target instanceof WitherEntity
            || target instanceof EnderDragonEntity
            || target instanceof WardenEntity
            || target instanceof ElderGuardianEntity;
    }

    private ElderGuardianStrategy.ElderGuardianTacticalPlan analyzeElderGuardianPlan(CompanionEntity companion) {
        boolean submerged = companion.isSubmergedInWater();
        boolean lowAir = companion.getMaxAir() > 0
            && companion.getAir() <= Math.round(companion.getMaxAir() * ElderGuardianStrategy.LOW_AIR_RATIO);
        var elderInv = companion.getInventoryController();
        return this.elderGuardianStrategy.analyze(
            companion.hasStatusEffect(StatusEffects.MINING_FATIGUE),
            submerged,
            lowAir,
            companion.getMainHandStack().isOf(Items.MILK_BUCKET)
                || companion.getOffHandStack().isOf(Items.MILK_BUCKET)
                || (elderInv != null && elderInv.countMatchingTarget("milk_bucket") > 0),
            companion.hasStatusEffect(StatusEffects.WATER_BREATHING),
            hasAvailableWeaponType(companion, "bow") || hasAvailableWeaponType(companion, "crossbow"),
            companion.getHealth() / Math.max(1.0F, companion.getMaxHealth())
        );
    }

    private WardenStrategy.WardenTacticalPlan analyzeWardenPlan(CompanionEntity companion, WardenEntity warden) {
        var wardenInv = companion.getInventoryController();
        return this.wardenStrategy.analyze(
            companion.distanceTo(warden),
            warden.getAnger(),
            companion.hasStatusEffect(StatusEffects.DARKNESS),
            warden.chargingSonicBoomAnimationState.isRunning(),
            hasAvailableWeaponType(companion, "bow") || hasAvailableWeaponType(companion, "crossbow"),
            companion.getMainHandStack().isOf(Items.MILK_BUCKET)
                || companion.getOffHandStack().isOf(Items.MILK_BUCKET)
                || (wardenInv != null && wardenInv.countMatchingTarget("milk_bucket") > 0),
            companion.getHealth() / Math.max(1.0F, companion.getMaxHealth())
        );
    }

    private EnderDragonStrategy.DragonTacticalPlan analyzeDragonPlan(
        CompanionEntity companion,
        EnderDragonEntity dragon,
        int visibleCrystals
    ) {
        Phase currentPhase = dragon.getPhaseManager().getCurrent();
        PhaseType<?> phaseType = currentPhase == null ? PhaseType.HOLDING_PATTERN : currentPhase.getType();
        boolean sittingOrHovering = currentPhase != null && currentPhase.isSittingOrHovering();
        return this.enderDragonStrategy.analyze(
            phaseType,
            sittingOrHovering,
            companion.distanceTo(dragon),
            visibleCrystals,
            companion.canSee(dragon),
            hasAvailableWeaponType(companion, "bow") || hasAvailableWeaponType(companion, "crossbow"),
            hasAvailableWeaponType(companion, "sword") || hasAvailableWeaponType(companion, "axe")
        );
    }

    private int countNearbyEndCrystals(CompanionEntity companion) {
        return companion.getWorld().getEntitiesByClass(
            EndCrystalEntity.class,
            companion.getBoundingBox().expand(64.0D),
            crystal -> crystal != null && crystal.isAlive()
        ).size();
    }

    private EndCrystalEntity selectPriorityDragonCrystal(CompanionEntity companion, EnderDragonEntity dragon) {
        if (dragon.connectedCrystal != null
            && dragon.connectedCrystal.isAlive()
            && dragon.connectedCrystal.squaredDistanceTo(companion) <= 64.0D * 64.0D) {
            return dragon.connectedCrystal;
        }
        List<net.minecraft.entity.Entity> crystalEntities = companion.getWorld().getEntitiesByClass(
            EndCrystalEntity.class,
            companion.getBoundingBox().expand(64.0D),
            crystal -> crystal != null && crystal.isAlive()
        ).stream()
            .map(crystal -> (net.minecraft.entity.Entity) crystal)
            .toList();
        List<net.minecraft.entity.Entity> prioritized = this.targetPrioritizer.prioritizeEndCrystals(crystalEntities);
        return prioritized.stream()
            .filter(EndCrystalEntity.class::isInstance)
            .map(EndCrystalEntity.class::cast)
            .findFirst()
            .orElse(null);
    }

    private boolean attackPriorityEndCrystal(CompanionEntity companion, EndCrystalEntity crystal) {
        if (companion.distanceTo(crystal) > EnderDragonStrategy.CRYSTAL_BREAK_DISTANCE
            || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return false;
        }
        companion.swingHand(Hand.MAIN_HAND);
        return crystal.damage(serverWorld, companion.getDamageSources().mobAttack(companion), 8.0F);
    }

    private boolean useMilkBucketForStatusRelief(CompanionEntity companion) {
        var milkInv = companion.getInventoryController();
        if (milkInv == null) {
            return false;
        }
        List<ItemStack> milkBuckets = milkInv.extractMatchingStacks("milk_bucket", 1);
        if (milkBuckets.isEmpty()) {
            return false;
        }
        ItemStack current = companion.getMainHandStack();
        if (!current.isEmpty()) {
            milkInv.returnStack(current.copy());
        }
        companion.equipStack(EquipmentSlot.MAINHAND, milkBuckets.getFirst().copy());
        companion.clearStatusEffects();
        milkInv.returnStack(new ItemStack(Items.BUCKET));
        return true;
    }

    private WitherBossStrategy.WitherTacticalPlan analyzeWitherPlan(CompanionEntity companion, WitherEntity wither) {
        return this.witherBossStrategy.analyze(
            wither.getHealth() / Math.max(1.0D, wither.getMaxHealth()),
            companion.distanceTo(wither),
            countNearbyWitherSkulls(companion),
            companion.canSee(wither),
            hasAvailableWeaponType(companion, "bow") || hasAvailableWeaponType(companion, "crossbow"),
            hasAvailableWeaponType(companion, "sword") || hasAvailableWeaponType(companion, "axe"),
            hasShieldAvailable(companion),
            companion.getHealth() / Math.max(1.0F, companion.getMaxHealth())
        );
    }

    private int countNearbyWitherSkulls(CompanionEntity companion) {
        return companion.getWorld().getEntitiesByClass(
            WitherSkullEntity.class,
            companion.getBoundingBox().expand(WitherBossStrategy.WITHER_SKULL_ALERT_RANGE),
            skull -> skull != null
                && skull.isAlive()
                && skull.squaredDistanceTo(companion)
                    <= WitherBossStrategy.WITHER_SKULL_ALERT_RANGE * WitherBossStrategy.WITHER_SKULL_ALERT_RANGE
        ).size();
    }

    private boolean hasAvailableWeaponType(CompanionEntity companion, String weaponType) {
        return matchesWeaponType(companion.getMainHandStack(), weaponType)
            || hasStoredWeapon(companion, weaponType);
    }

    private void equipWitherStrategyWeapon(CompanionEntity companion, WitherBossStrategy.WitherTacticalPlan plan) {
        if (plan == null || companion == null || "none".equals(plan.preferredWeapon())) {
            return;
        }
        if ("sword".equals(plan.preferredWeapon()) && !equipCombatWeapon(companion, "sword")) {
            equipCombatWeapon(companion, "axe");
            return;
        }
        if ("bow".equals(plan.preferredWeapon()) && !equipCombatWeapon(companion, "bow")) {
            equipCombatWeapon(companion, "crossbow");
            return;
        }
        equipCombatWeapon(companion, plan.preferredWeapon());
    }

    private void equipDragonStrategyWeapon(CompanionEntity companion, EnderDragonStrategy.DragonTacticalPlan plan) {
        if (plan == null || companion == null || "none".equals(plan.preferredWeapon())) {
            return;
        }
        if ("sword".equals(plan.preferredWeapon()) && !equipCombatWeapon(companion, "sword")) {
            equipCombatWeapon(companion, "axe");
            return;
        }
        if ("bow".equals(plan.preferredWeapon()) && !equipCombatWeapon(companion, "bow")) {
            equipCombatWeapon(companion, "crossbow");
            return;
        }
        equipCombatWeapon(companion, plan.preferredWeapon());
    }

    private void equipWardenStrategyWeapon(CompanionEntity companion, WardenStrategy.WardenTacticalPlan plan) {
        if (plan == null || companion == null || "none".equals(plan.preferredWeapon())) {
            return;
        }
        if ("bow".equals(plan.preferredWeapon()) && !equipCombatWeapon(companion, "bow")) {
            equipCombatWeapon(companion, "crossbow");
            return;
        }
        equipCombatWeapon(companion, plan.preferredWeapon());
    }

    private void equipElderGuardianStrategyWeapon(CompanionEntity companion, ElderGuardianStrategy.ElderGuardianTacticalPlan plan) {
        if (plan == null || companion == null || "none".equals(plan.preferredWeapon())) {
            return;
        }
        if ("bow".equals(plan.preferredWeapon()) && !equipCombatWeapon(companion, "bow")) {
            equipCombatWeapon(companion, "crossbow");
            return;
        }
        if ("sword".equals(plan.preferredWeapon()) && !equipCombatWeapon(companion, "sword")) {
            equipCombatWeapon(companion, "axe");
            return;
        }
        equipCombatWeapon(companion, plan.preferredWeapon());
    }

    private boolean hasRecentSwingFailure(long gameTime, String hostileTypeKey) {
        return this.lastSwingFailureTick > 0L
            && gameTime - this.lastSwingFailureTick <= RECENT_SWING_FAILURE_TICKS
            && !isPressureSuppressedByVerifiedHit(gameTime, this.lastSwingFailureTick, hostileTypeKey);
    }

    private boolean hasRecentNavigationPressure(long gameTime, String hostileTypeKey) {
        return this.lastNavigationPressureTick > 0L
            && gameTime - this.lastNavigationPressureTick <= RECENT_NAVIGATION_PRESSURE_TICKS
            && !isPressureSuppressedByVerifiedHit(gameTime, this.lastNavigationPressureTick, hostileTypeKey);
    }

    private boolean isPressureSuppressedByVerifiedHit(long gameTime, long pressureTick, String hostileTypeKey) {
        return this.lastVerifiedHitTick > pressureTick
            && this.lastVerifiedHitTick > 0L
            && gameTime - this.lastVerifiedHitTick <= verifiedHitSuppressionWindowForType(hostileTypeKey);
    }

    private static int verifiedHitSuppressionWindowForType(String hostileTypeKey) {
        if (hostileTypeKey == null || hostileTypeKey.isBlank()) {
            return RECENT_VERIFIED_HIT_RESET_TICKS;
        }
        if (hostileTypeKey.contains("creeper")) {
            return CREEPER_VERIFIED_HIT_RESET_TICKS;
        }
        if (hostileTypeKey.contains("skeleton") || hostileTypeKey.contains("witch")) {
            return RANGED_VERIFIED_HIT_RESET_TICKS;
        }
        return RECENT_VERIFIED_HIT_RESET_TICKS;
    }

    private static String normalizeHostileTypeKey(String hostileType) {
        if (hostileType == null) {
            return "";
        }
        return hostileType.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("_+", "_").replaceAll("^_|_$", "");
    }

    // ── Test-visible methods ────────────────────────────────────────────────

    static double priorityBonusForTest(String targetType, String priorityTarget, String combatMode) {
        if (targetType == null || targetType.isBlank()) {
            return 0.0D;
        }
        String normalized = normalizeHostileTypeKey(targetType);
        if (!priorityTarget.isBlank() && normalized.equals(normalizeHostileTypeKey(priorityTarget))) {
            return 36.0D;
        }
        if ("ranged".equals(combatMode)) {
            if (normalized.equals("skeleton") || normalized.equals("stray") || normalized.equals("blaze")
                || normalized.equals("ghast") || normalized.equals("pillager")) {
                return 20.0D;
            }
            return 0.0D;
        }
        return 0.0D;
    }

    static double scoreTargetForTest(
            String targetType,
            boolean isTargetBaby,
            boolean isTargetOnFire,
            double distance,
            double distanceToOwner,
            boolean isTargetInvisible,
            boolean isTargetGlowing,
            boolean isTargetHostile,
            double dangerScore,
            String priorityTarget,
            String combatMode,
            int arrowCount,
            float companionHealth) {
        return scoreTargetForTest(
            targetType,
            isTargetBaby,
            isTargetOnFire,
            distance,
            distanceToOwner,
            isTargetInvisible,
            isTargetGlowing,
            isTargetHostile,
            dangerScore,
            priorityTarget,
            combatMode,
            arrowCount,
            companionHealth,
            ""
        );
    }

    static double scoreTargetForTest(
            String targetType,
            boolean isTargetBaby,
            boolean isTargetOnFire,
            double distance,
            double distanceToOwner,
            boolean isTargetInvisible,
            boolean isTargetGlowing,
            boolean isTargetHostile,
            double dangerScore,
            String priorityTarget,
            String combatMode,
            int arrowCount,
            float companionHealth,
            String movementModifier) {
        double score = 0.0D;
        if (!isTargetHostile) {
            return score;
        }
        double idealDistance = desiredEngagementDistanceForType(
            normalizeHostileTypeKey(targetType),
            false,
            false,
            false,
            false,
            movementModifier
        );
        score += distancePriorityScore(distance, distanceToOwner, idealDistance);
        score += priorityBonusForTest(targetType, priorityTarget, combatMode);
        score += computeThreatScore(targetType, distance * distance);
        score += dangerScore * 10.0D;
        if ("creeper".equals(normalizeHostileTypeKey(targetType))) {
            score += 12.0D;
            if (companionHealth < 6.0F) {
                score += 10.0D;
            }
        }
        if (isTargetBaby) {
            score -= 5.0D;
        }
        if (isTargetOnFire) {
            score += 2.0D;
        }
        return score;
    }

    static boolean isCreeperTooCloseForTest(String entityType, double squaredDistance) {
        return isCreeperTooCloseForTest(entityType, squaredDistance, "");
    }

    static boolean isCreeperTooCloseForTest(String entityType, double squaredDistance, String movementModifier) {
        if (entityType == null) {
            return false;
        }
        String normalized = normalizeHostileTypeKey(entityType.replace("minecraft:", ""));
        return normalized.equals("creeper") && squaredDistance < creeperDangerSquaredDistanceThreshold(movementModifier);
    }

    private boolean isCreeperTooClose(CompanionEntity companion) {
        double creeperDangerRange = Math.sqrt(creeperDangerSquaredDistanceThreshold(companion));
        return companion.getWorld()
            .getEntitiesByClass(
                MobEntity.class,
                companion.getBoundingBox().expand(creeperDangerRange),
                hostile -> hostile.isAlive()
                    && hostile instanceof CreeperEntity
                    && companion.canSee(hostile)
                    && isInFieldOfView(companion, hostile)
            )
            .stream()
            .anyMatch(hostile -> hostile.squaredDistanceTo(companion) < creeperDangerSquaredDistanceThreshold(companion));
    }

    static boolean isCombatStateClean(int combatTicks, int disengageTicks, String targetName) {
        return combatTicks == 0 && disengageTicks == 0 && (targetName == null || targetName.isBlank());
    }

    static int computeThreatScore(String entityType, double squaredDistance) {
        if (entityType == null) {
            return 0;
        }
        String normalized = normalizeHostileTypeKey(entityType.replace("minecraft:", ""));
        int base;
        if (normalized.equals("creeper")) {
            base = 80;
        } else if (normalized.equals("skeleton") || normalized.equals("stray") || normalized.equals("blaze")
            || normalized.equals("ghast") || normalized.equals("witch") || normalized.equals("pillager")) {
            base = 60;
        } else if (normalized.equals("enderman")) {
            base = 50;
        } else {
            base = 40;
        }
        if (squaredDistance < 16.0D) {
            base += 20;
        }
        return base;
    }

    static boolean isProtectPlayerModeForTest(String requestedTarget, String rationale, dev.aicompanion.mod.behavior.CompanionDirective directive) {
        if (directive != dev.aicompanion.mod.behavior.CompanionDirective.COMBAT_SUPPORT) {
            return false;
        }
        if (requestedTarget != null && !requestedTarget.isBlank()) {
            return false;
        }
        return rationale != null && rationale.contains("protect");
    }

    static boolean isProtectPlayerCandidateForTest(double squaredDistance, boolean isHostile) {
        if (!isHostile) {
            return false;
        }
        return squaredDistance <= 12.0D;
    }

    static boolean shouldStopCombatForTest(String subaction, dev.aicompanion.mod.behavior.CompanionDirective directive) {
        return "stop_combat".equals(subaction) && directive == dev.aicompanion.mod.behavior.CompanionDirective.COMBAT_SUPPORT;
    }

    static void applyStopCombatDirectiveForTest(dev.aicompanion.mod.behavior.CompanionBehaviorSettings settings) {
        settings.setCurrentDirective(dev.aicompanion.mod.behavior.CompanionDirective.OBSERVE_WORLD);
        settings.setRequestedCombatTarget("");
        settings.setLastWorkCycleSummary("combat:stopped");
    }

    static boolean shouldHandlePendingLootAfterCombatForTest(boolean lootPending, dev.aicompanion.mod.behavior.CompanionDirective directive, int nearbyHostiles, boolean isLowHealth) {
        return lootPending
            && directive == dev.aicompanion.mod.behavior.CompanionDirective.COMBAT_SUPPORT
            && nearbyHostiles == 0
            && !isLowHealth;
    }

    static boolean shouldPickUpLootNowForTest(double squaredDistance) {
        return squaredDistance <= 4.0D;
    }

    static boolean shouldRetreatForTest(float healthPercent, int arrowCount, float maxHealth, double dangerScore, double ownerDistance, AggressionLevel aggression) {
        return shouldRetreatForTest(healthPercent, arrowCount, maxHealth, dangerScore, ownerDistance, aggression, "");
    }

    static boolean shouldRetreatForTest(
        float healthPercent,
        int arrowCount,
        float maxHealth,
        double dangerScore,
        double ownerDistance,
        AggressionLevel aggression,
        String movementModifier
    ) {
        double retreatThreshold = aggression == AggressionLevel.DEFENSIVE ? 0.40D
            : aggression == AggressionLevel.AGGRESSIVE ? 0.35D
            : 0.30D;
        retreatThreshold = Math.min(0.6D, Math.max(0.25D, retreatThreshold + modifierRetreatThresholdAdjustment(movementModifier)));
        return healthPercent <= retreatThreshold + 1.0E-6D || dangerScore >= severeCrowdPressureThreshold(movementModifier);
    }

    static String buildLootCompletionSummaryForTest(int itemCount, int itemTypes) {
        if (itemCount <= 0 || itemTypes <= 0) {
            return "Recovered nearby combat drops";
        }
        return "Recovered " + itemCount + " combat drops across " + itemTypes + " item types";
    }

    static String extractMostFrequentEnemyFromMemory(java.util.List<String> summaries) {
        if (summaries == null || summaries.isEmpty()) {
            return "";
        }
        java.util.Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        for (String summary : summaries) {
            int idx = summary.indexOf("most=");
            if (idx < 0) {
                continue;
            }
            String enemy = summary.substring(idx + 5);
            int end = enemy.indexOf(':');
            if (end > 0) {
                enemy = enemy.substring(0, end);
            }
            enemy = enemy.trim();
            if (!enemy.isBlank()) {
                counts.merge(enemy, 1, Integer::sum);
            }
        }
        return counts.entrySet().stream()
            .max(java.util.Comparator.<java.util.Map.Entry<String, Integer>>comparingInt(java.util.Map.Entry::getValue)
                .thenComparing((a, b) -> 0))
            .map(java.util.Map.Entry::getKey)
            .orElse("");
    }

    static String computeMostFrequentEnemy(java.util.List<String> log) {
        if (log == null || log.isEmpty()) {
            return "";
        }
        java.util.Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        for (String enemy : log) {
            if (enemy != null && !enemy.isBlank()) {
                counts.merge(enemy, 1, Integer::sum);
            }
        }
        return counts.entrySet().stream()
            .max(java.util.Comparator.<java.util.Map.Entry<String, Integer>>comparingInt(java.util.Map.Entry::getValue)
                .thenComparing((a, b) -> 0))
            .map(java.util.Map.Entry::getKey)
            .orElse("");
    }

    static double preferredEnemyMemoryBonusForTest(String targetType, java.util.List<String> summaries) {
        String mostFrequent = extractMostFrequentEnemyFromMemory(summaries);
        if (mostFrequent.isBlank() || !mostFrequent.equals(normalizeHostileTypeKey(targetType))) {
            return 0.0D;
        }
        return 25.0D;
    }

    static String summarizeDefeatedTypes(java.util.Map<String, Integer> types) {
        if (types == null || types.isEmpty()) {
            return "없음";
        }
        return types.entrySet().stream()
            .sorted(java.util.Comparator.<java.util.Map.Entry<String, Integer>>comparingInt(java.util.Map.Entry::getValue).reversed())
            .limit(3)
            .map(entry -> entry.getKey() + " " + entry.getValue() + "마리")
            .collect(java.util.stream.Collectors.joining(", "));
    }

    static CombatMode resolveCurrentCombatMode(float healthRatio) {
        if (healthRatio > 0.60F) {
            return CombatMode.AGGRESSIVE;
        }
        if (healthRatio > 0.30F) {
            return CombatMode.BALANCED;
        }
        return CombatMode.DEFENSIVE;
    }

    static double combatModeRangedBonusForTest(CombatMode mode, String enemyType) {
        if (mode != CombatMode.DEFENSIVE) {
            return 0.0D;
        }
        String normalized = normalizeHostileTypeKey(enemyType);
        if (normalized.equals("skeleton") || normalized.equals("stray") || normalized.equals("blaze")
            || normalized.equals("ghast") || normalized.equals("witch") || normalized.equals("pillager")) {
            return 40.0D;
        }
        return 0.0D;
    }

    static boolean didCombatModeChangeForTest(CombatMode previous, CombatMode next) {
        return previous != next;
    }

    static String combatModeTransitionCodeForTest(CombatMode previous, CombatMode next) {
        return new CombatModeTransitionEmitter().emitModeChange(previous, next).orElse("");
    }

    static String combatEngageDialogueForTest(String targetTypeKey) {
        CombatDialogueEmitter emitter = new CombatDialogueEmitter();
        return emitter.emitEngageCode(targetTypeKey);
    }

    static boolean shouldForceRetreatForCriticalDangerForTest(float healthPct, boolean creeperFusingNearby) {
        return new CriticalDangerHandler().isCriticalDanger(healthPct, creeperFusingNearby);
    }

    static String combatVictoryCodeForTest(long seed) {
        return new CombatVictoryEmitter().emitVictoryCode(new java.util.Random(seed));
    }

    static String combatDefeatCodeForTest(String reason) {
        return new CombatDefeatEmitter().emitDefeatCode(reason);
    }

    static String combatProgressCodeForTest(float targetHealthPct, long currentTick) {
        return new CombatProgressReporter().checkProgress(targetHealthPct, currentTick).orElse("");
    }

    static String masteryLevelUpCodeForTest(String actionType, MasteryTracker.MasteryLevel level) {
        return new MasteryStatusEmitter().emitMasteryLevelUp(actionType, level);
    }

    static String combatEnvironmentStatusForTest(int y) {
        return environmentStatusCode(new EnvironmentCombat().useEnvironment(new BlockPos(0, y, 0), null));
    }

    static String combatDefenseStatusForTest(float healthPercent, int enemyCount) {
        return defenseStatusCode(new DefensiveStrategy().getDefenseAction(healthPercent, enemyCount));
    }

    static String combatLureStatusForTest(String targetType, BlockPos safePos) {
        return lureStatusCode(targetType, new LureCombatStrategy().lureSingleTarget(null, safePos));
    }

    static boolean shouldUseCombatItemForTest(String itemName, float healthPercent) {
        return new CombatItemUsage().shouldUseNamedItem(itemName, healthPercent);
    }

    static String combatWeaponStatusForTest(String weaponType) {
        return combatWeaponStatusCode(weaponType);
    }

    static String combatStatsStatusForTest(String hostileType) {
        return combatStatsStatusCode(hostileType);
    }

    static String combatStyleStatusForTest(String hostileType, float winRate) {
        return combatStyleStatusCode(hostileType, winRate);
    }

    static String combatInventoryStatusForTest(List<ItemStack> prioritizedInventory) {
        return combatInventoryStatusCode(prioritizedInventory);
    }

    static String combatInventoryStatusForTest(String itemId) {
        return combatInventoryStatusCodeFromItemId(itemId);
    }

    static String combatExperienceStatusForTest(String hostileType, int experienceCount) {
        return combatExperienceStatusCode(hostileType, experienceCount);
    }

    static String postCombatStatusForTest(float healthRatio, BlockPos combatArea) {
        return postCombatStatusCode(healthRatio, combatArea);
    }

    static String mobSpecificStatusForTest(String targetType) {
        return mobSpecificStatusCode(targetType);
    }

    static boolean shouldUseZigzagEvasionForTest(String targetType, double distance) {
        return shouldUseZigzagEvasion(targetType, distance);
    }

    static boolean shouldUseHighGroundForTest(String targetType, double distance, String environment) {
        return shouldUseHighGround(targetType, distance, environment);
    }

    static boolean shouldEnterKitingModeForModeTest(CombatMode mode, String enemyType, double distance, boolean hasRangedWeapon) {
        if (mode == CombatMode.AGGRESSIVE) {
            return false;
        }
        return hasRangedWeapon && distance < 8.0D;
    }

    static boolean shouldAutoRetreatForModeTest(float health, float maxHealth, CombatMode mode) {
        float ratio = maxHealth > 0 ? health / maxHealth : 0.0F;
        double threshold = mode == CombatMode.DEFENSIVE ? 0.50D
            : mode == CombatMode.BALANCED ? 0.25D
            : 0.10D;
        return ratio <= threshold;
    }

    static boolean shouldUseFlankingApproachForTest(String combatAiState, String multiTargetPlan, double distanceToTarget) {
        return shouldUseFlankingApproach(combatAiState, multiTargetPlan, distanceToTarget);
    }

    static String combatVoiceStatusForTest(boolean creeperDetected, boolean combatStart, boolean combatVictory, String personalityName) {
        dev.aicompanion.mod.ai.personality.PersonalityType personality = dev.aicompanion.mod.ai.personality.PersonalityType.fromString(personalityName).orElse(null);
        return combatVoiceStatusForTarget(creeperDetected, combatStart, combatVictory, personality);
    }

    static boolean shouldAttemptCloseRangeReengageForModeTest(CombatMode mode, double distance, boolean hasTarget, long ticksSinceLastHit) {
        if (mode != CombatMode.AGGRESSIVE) {
            return false;
        }
        return hasTarget && distance <= 4.0D;
    }

    private static boolean shouldUseFlankingApproach(String combatAiState, String multiTargetPlan, double distanceToTarget) {
        if (distanceToTarget <= ATTACK_REACH) {
            return false;
        }
        return "multi_target".equals(combatAiState)
            || "focus_fire".equals(multiTargetPlan)
            || "funnel".equals(multiTargetPlan);
    }

    private static String combatVoiceStatusForTarget(
        boolean creeperDetected,
        boolean combatStart,
        boolean combatVictory,
        dev.aicompanion.mod.ai.personality.PersonalityType personality
    ) {
        CombatVoiceTrigger trigger = new CombatVoiceTrigger();
        if (creeperDetected) {
            return trigger.onCreeperDetected();
        }
        if (combatVictory) {
            return trigger.onCombatVictory(personality);
        }
        if (combatStart) {
            return trigger.onCombatStart(personality);
        }
        return trigger.onCombatRetreat(personality);
    }

    static boolean shouldAutoRetreatForTest(float health, float maxHealth) {
        float ratio = maxHealth > 0 ? health / maxHealth : 0.0F;
        return ratio <= 0.30F;
    }

    static String buildCombatMemorySummaryForTest(int defeated, java.util.Set<String> types, int lootCount, String failureMessage) {
        if (failureMessage != null && !failureMessage.isBlank()) {
            return failureMessage;
        }
        StringBuilder sb = new StringBuilder();
        if (defeated > 0) {
            sb.append(defeated).append("마리 처치");
            if (types != null && !types.isEmpty()) {
                sb.append(" (").append(String.join(", ", types)).append(")");
            }
        }
        if (lootCount > 0) {
            if (!sb.isEmpty()) sb.append(", ");
            sb.append("드랍 ").append(lootCount).append("개 획득");
        }
        return sb.isEmpty() ? "전투 완료" : sb.toString();
    }

    static void applyFinishedCombatDirectiveForTest(dev.aicompanion.mod.behavior.CompanionBehaviorSettings settings) {
        settings.setCurrentDirective(dev.aicompanion.mod.behavior.CompanionDirective.OBSERVE_WORLD);
        settings.setRequestedCombatTarget("");
        settings.setLastWorkCycleSummary("combat:loot-complete");
    }

    static boolean shouldEnterKitingModeForTest(String enemyType, double distance, boolean hasLineOfSight) {
        if (!hasLineOfSight || distance <= 3.0D) {
            return false;
        }
        String normalized = normalizeHostileTypeKey(enemyType);
        return normalized.equals("skeleton") || normalized.equals("stray") || normalized.equals("blaze")
            || normalized.equals("ghast") || normalized.equals("witch") || normalized.equals("pillager");
    }

    static int nextKitingDirectionTickForTest(int currentTick) {
        if (currentTick > 1) {
            return currentTick - 1;
        }
        if (currentTick == 1) {
            return -12;
        }
        if (currentTick < -1) {
            return currentTick + 1;
        }
        return currentTick;
    }

    static int adjustKitingDirectionForObstacle(int direction, boolean frontBlocked) {
        if (!frontBlocked) {
            return direction;
        }
        return direction + 1;
    }

    static boolean shouldKeepLockedTargetForTest(boolean hasTarget, boolean isAlive, int remainingLockTicks) {
        return hasTarget && isAlive && remainingLockTicks > 0;
    }

    static int closeRepositionCooldownTicksForTest(AggressionLevel aggression) {
        return switch (aggression) {
            case AGGRESSIVE -> 5;
            case BALANCED -> 10;
            case DEFENSIVE -> 20;
        };
    }

    static boolean shouldAttemptCloseRangeRepositionForAggressionTest(double distance, boolean frontBlocked, int cooldownTicks, long elapsedTicks, AggressionLevel aggression) {
        int cooldown = closeRepositionCooldownTicksForTest(aggression);
        if (elapsedTicks < cooldown) {
            return false;
        }
        if (aggression == AggressionLevel.DEFENSIVE) {
            return false;
        }
        return distance <= 6.0D && !frontBlocked;
    }

    void seedTransientCombatStateForTest() {
        this.transientCombatSeeded = true;
    }

    void clearTrackingForTest() {
        this.transientCombatSeeded = false;
    }

    boolean hasNoTransientCombatStateForTest() {
        return !this.transientCombatSeeded;
    }

    public void setCombatStance(CombatStance stance) {
        this.combatStance = stance == null ? CombatStance.DEFENSIVE : stance;
    }

    public CombatStance getCombatStance() {
        return this.combatStance;
    }

    public StanceModifier getStanceModifier(CombatStance stance) {
        return getStanceModifier(stance, "");
    }

    public StanceModifier getStanceModifier(CombatStance stance, String movementModifier) {
        CombatStance resolved = stance == null ? CombatStance.DEFENSIVE : stance;
        return switch (resolved) {
            case AGGRESSIVE -> new StanceModifier(AGGRESSIVE_ATTACK_MODIFIER, 1.0D, 4.0D);
            case DEFENSIVE -> new StanceModifier(1.0D, DEFENSIVE_DEFENSE_MODIFIER, 3.0D);
            case SUPPORT -> new StanceModifier(
                0.9D,
                1.1D,
                Math.max(4.5D, SUPPORT_HEAL_RANGE * modifierOwnerThreatRangeMultiplier(movementModifier))
            );
        };
    }

    public BlockPos emergencyTeleportToPlayer(BlockPos playerPos, double companionHealthPct) {
        if (playerPos == null || companionHealthPct > 0.2D) {
            return null;
        }
        // Teleport to 1 block above player position for safety
        return playerPos.up();
    }

    public boolean canEmergencyTeleport(long lastTeleportTick, long currentTick) {
        // 1200 tick cooldown (60 seconds)
        return currentTick - lastTeleportTick >= 1200L;
    }

    private boolean transientCombatSeeded = false;

    public enum CombatStance {
        AGGRESSIVE,
        DEFENSIVE,
        SUPPORT
    }

    public record StanceModifier(double attackModifier, double defenseModifier, double supportRange) {
    }

    // --- Public accessors for integrated combat subsystems ---

    public CombatFatigueTracker getCombatFatigueTracker() {
        return this.combatFatigueTracker;
    }

    public CombatSummaryGenerator getCombatSummaryGenerator() {
        return this.combatSummaryGenerator;
    }

    public CombatHighlightRecorder getCombatHighlightRecorder() {
        return this.combatHighlightRecorder;
    }

    public LootReportEmitter getLootReportEmitter() {
        return this.lootReportEmitter;
    }
}
