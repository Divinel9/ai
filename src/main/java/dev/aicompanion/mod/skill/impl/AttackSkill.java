package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.dialogue.RegistryLexicon;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.phase.Phase;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.entity.mob.GhastEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.mob.WitchEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ArrowItem;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.TridentItem;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.List;

/**
 * Multi-factor target scoring, mob-specific tactics (creeper hit-and-retreat,
 * skeleton zigzag), boss strategies (Warden, Dragon, Wither, Elder Guardian),
 * critical hits with jump timing, ranged attacks, and group awareness.
 */
public final class AttackSkill implements Skill {

    // ── distance thresholds ──
    private static final double MELEE_REACH_SQ = 9.0D;          // 3 blocks
    private static final double SCAN_RANGE = 32.0D;
    private static final double CREEPER_SAFE_DISTANCE = 5.0D;
    private static final double CREEPER_FLEE_DISTANCE = 3.0D;
    private static final double SKELETON_ZIGZAG_ANGLE_DEG = 30.0D;
    private static final double RANGED_MIN_DISTANCE_SQ = 36.0D;  // 6 blocks
    private static final double RANGED_MAX_DISTANCE = 24.0D;

    // ── boss distances ──
    private static final double WARDEN_SAFE_DISTANCE = 18.0D;
    private static final double WARDEN_SONIC_DODGE_DISTANCE = 24.0D;
    private static final double DRAGON_CRYSTAL_RANGE = 6.0D;
    private static final double DRAGON_LANDING_MELEE_RANGE = 5.0D;
    private static final double WITHER_SHIELD_RANGE = 8.0D;
    private static final double ELDER_GUARDIAN_RANGE = 10.0D;

    // ── cooldowns ──
    private static final int ATTACK_COOLDOWN_TICKS = 10;
    private static final int RANGED_CHARGE_TICKS_BOW = 20;
    private static final int RANGED_CHARGE_TICKS_CROSSBOW = 25;
    private static final int JUMP_CRIT_COOLDOWN = 25;

    // ── danger weights for target scoring ──
    private static final double DANGER_CREEPER = 12.0D;
    private static final double DANGER_WITCH = 10.0D;
    private static final double DANGER_SKELETON = 8.0D;
    private static final double DANGER_BLAZE = 8.0D;
    private static final double DANGER_GHAST = 9.0D;
    private static final double DANGER_WARDEN = 20.0D;
    private static final double DANGER_DRAGON = 18.0D;
    private static final double DANGER_WITHER = 18.0D;
    private static final double DANGER_ELDER_GUARDIAN = 15.0D;
    private static final double DANGER_DEFAULT = 5.0D;

    // ── group danger ──
    private static final int GROUP_DANGER_THRESHOLD = 3;

    // ── visibility scoring ──
    private static final double VISIBLE_TARGET_BONUS = 50.0D;

    private static final int SEARCH_TIMEOUT_TICKS = 100; // 5 seconds to find target

    private String targetType;
    private LivingEntity currentTarget;
    private int cooldownTicks;
    private int rangedChargeTicks;
    private boolean isChargingRanged;
    private int zigzagSign = 1;
    private int jumpCritCooldown;
    private int searchTicks;

    public AttackSkill(String targetType) {
        if (targetType == null || targetType.isBlank()) {
            this.targetType = "hostile";
        } else {
            String resolved = RegistryLexicon.resolveEntity(targetType);
            this.targetType = resolved.isEmpty() ? targetType.toLowerCase(java.util.Locale.ROOT) : resolved;
        }
    }

    @Override
    public String name() {
        return "attack";
    }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("attack")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(1200)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.STUCK, FailureCode.TARGET_GONE, FailureCode.NO_PATH)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        if (ctx != null && ctx.args() != null && ctx.args().has("target")) {
            String raw = ctx.args().get("target").getAsString();
            if (raw != null && !raw.isBlank()) {
                String resolved = RegistryLexicon.resolveEntity(raw);
                this.targetType = resolved.isEmpty() ? raw.toLowerCase(java.util.Locale.ROOT) : resolved;
            }
        }
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        // ── tick cooldowns ──
        if (this.cooldownTicks > 0) {
            this.cooldownTicks--;
            return SkillResult.running("cooldown", computeProgress());
        }
        if (this.jumpCritCooldown > 0) this.jumpCritCooldown--;

        // ── target dead? ──
        if (this.currentTarget != null && (!this.currentTarget.isAlive() || this.currentTarget.isRemoved())) {
            String killedName = Registries.ENTITY_TYPE.getId(this.currentTarget.getType()).getPath();
            this.currentTarget = null;
            this.isChargingRanged = false;
            this.rangedChargeTicks = 0;
            return SkillResult.success("killed " + killedName);
        }

        // ── acquire target (with search window) ──
        if (this.currentTarget == null) {
            this.currentTarget = findBestTarget(companion, serverWorld);
            if (this.currentTarget == null) {
                this.searchTicks++;
                if (this.searchTicks >= SEARCH_TIMEOUT_TICKS) {
                    return SkillResult.failed(FailureCode.TARGET_GONE, "target_not_found: " + this.targetType, true);
                }
                // Keep searching — look around while waiting
                float yaw = companion.getYaw() + 15.0f;
                companion.setYaw(yaw);
                return SkillResult.running("searching for " + this.targetType, 0.1f + 0.005f * this.searchTicks);
            }
            this.searchTicks = 0;
        }

        // ── group awareness report ──
        int nearbyHostiles = countNearbyHostiles(serverWorld, companion.getPos(), SCAN_RANGE);
        String groupInfo = nearbyHostiles >= GROUP_DANGER_THRESHOLD
            ? " (group:" + nearbyHostiles + ")"
            : "";

        double dist = companion.distanceTo(this.currentTarget);

        // ── boss strategies (highest priority) ──
        if (this.currentTarget instanceof WardenEntity warden) {
            return handleWarden(companion, serverWorld, warden, dist, groupInfo);
        }
        if (this.currentTarget instanceof EnderDragonEntity dragon) {
            return handleEnderDragon(companion, serverWorld, dragon, dist, groupInfo);
        }
        if (this.currentTarget instanceof WitherEntity wither) {
            return handleWither(companion, serverWorld, wither, dist, groupInfo);
        }
        if (this.currentTarget instanceof ElderGuardianEntity elderGuardian) {
            return handleElderGuardian(companion, serverWorld, elderGuardian, dist, groupInfo);
        }

        // ── creeper-specific: hit-and-retreat ──
        if (this.currentTarget instanceof CreeperEntity creeper) {
            return handleCreeper(companion, serverWorld, creeper, dist, groupInfo);
        }

        // ── skeleton-specific: zigzag approach ──
        if (this.currentTarget instanceof SkeletonEntity || this.currentTarget instanceof WitherSkeletonEntity) {
            return handleSkeleton(companion, serverWorld, dist, groupInfo);
        }

        // ── ranged attack if holding bow/crossbow and target is far ──
        if (dist * dist > RANGED_MIN_DISTANCE_SQ && hasRangedWeapon(companion)) {
            return handleRangedAttack(companion, serverWorld, dist, groupInfo);
        }

        // ── standard melee ──
        return handleMelee(companion, serverWorld, dist, groupInfo);
    }

    // ═══════════════════════════════════════════════════════════
    //  Target scoring (enhanced: visibility, armor, boss threat)
    // ═══════════════════════════════════════════════════════════

    private LivingEntity findBestTarget(CompanionEntity companion, ServerWorld world) {
        Box scanBox = companion.getBoundingBox().expand(SCAN_RANGE);
        List<LivingEntity> entities = world.getEntitiesByClass(
            LivingEntity.class, scanBox,
            e -> e.isAlive() && !e.isRemoved() && e != companion && matchesTarget(e)
        );
        if (entities.isEmpty()) return null;

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        return entities.stream()
            .max(Comparator.comparingDouble(e -> scoreTarget(companion, owner, e)))
            .orElse(null);
    }

    /**
     * Multi-factor target scoring:
     * + danger weight (mob-specific, including bosses)
     * + owner-targeting bonus
     * + visibility bonus (can we see the target)
     * + distance priority (closer = higher)
     * + low-health bonus (finish off wounded)
     * + armor threat bonus (heavily armored enemies score higher)
     * - creeper at close range penalty
     * - companion low-health penalty
     * - swarm pressure penalty
     */
    private double scoreTarget(CompanionEntity companion, ServerPlayerEntity owner, LivingEntity entity) {
        double score = 0.0D;

        // danger weight (mob-specific)
        score += dangerWeight(entity);

        // owner-targeting bonus
        if (owner != null && entity instanceof MobEntity mob) {
            if (mob.getTarget() == owner) {
                score += 15.0D;
            } else if (mob.getTarget() == companion) {
                score += 10.0D;
            }
        }

        // visibility bonus
        if (companion.canSee(entity)) {
            score += VISIBLE_TARGET_BONUS;
        }

        // distance priority: closer targets score higher
        double distance = companion.distanceTo(entity);
        score += Math.max(0.0D, 20.0D - distance * 3.0D);

        // low-health bonus (finish off wounded mobs)
        if (entity.getMaxHealth() > 0.0F) {
            float healthRatio = entity.getHealth() / entity.getMaxHealth();
            score += (1.0F - healthRatio) * 10.0D;
        }

        // armor threat bonus (entity wearing armor is more dangerous)
        score += armorThreatBonus(entity);

        // creeper penalty when too close
        if (entity instanceof CreeperEntity && distance < CREEPER_SAFE_DISTANCE) {
            score -= 6.0D;
        }

        // companion low-health penalty for high-danger mobs
        if (companion.getHealth() < 10.0F) {
            score -= dangerWeight(entity) * 0.5D;
        }

        // swarm pressure penalty
        if (entity instanceof HostileEntity) {
            int sameTypeNearby = countSameTypeNearby(companion, entity);
            if (sameTypeNearby >= GROUP_DANGER_THRESHOLD) {
                score -= 4.0D;
            }
        }

        return score;
    }

    private static double dangerWeight(LivingEntity entity) {
        if (entity instanceof WardenEntity) return DANGER_WARDEN;
        if (entity instanceof EnderDragonEntity) return DANGER_DRAGON;
        if (entity instanceof WitherEntity) return DANGER_WITHER;
        if (entity instanceof ElderGuardianEntity) return DANGER_ELDER_GUARDIAN;
        if (entity instanceof CreeperEntity) return DANGER_CREEPER;
        if (entity instanceof WitchEntity) return DANGER_WITCH;
        if (entity instanceof SkeletonEntity || entity instanceof WitherSkeletonEntity) return DANGER_SKELETON;
        if (entity instanceof BlazeEntity) return DANGER_BLAZE;
        if (entity instanceof GhastEntity) return DANGER_GHAST;
        if (entity instanceof HostileEntity) return DANGER_DEFAULT;
        return 1.0D;
    }

    private static double armorThreatBonus(LivingEntity entity) {
        double bonus = 0.0D;
        for (ItemStack armorPiece : entity.getArmorItems()) {
            if (!armorPiece.isEmpty()) {
                bonus += 7.5D;
            }
        }
        return bonus;
    }

    private int countSameTypeNearby(CompanionEntity companion, LivingEntity reference) {
        if (!(companion.getWorld() instanceof ServerWorld world)) return 0;
        String refType = Registries.ENTITY_TYPE.getId(reference.getType()).getPath();
        Box box = companion.getBoundingBox().expand(SCAN_RANGE);
        return (int) world.getEntitiesByClass(LivingEntity.class, box,
            e -> e.isAlive() && Registries.ENTITY_TYPE.getId(e.getType()).getPath().equals(refType))
            .size();
    }

    // ═══════════════════════════════════════════════════════════
    //  Melee with jump-timed critical hits
    // ═══════════════════════════════════════════════════════════

    private SkillResult handleMelee(CompanionEntity companion, ServerWorld world, double dist, String groupInfo) {
        if (dist * dist > MELEE_REACH_SQ) {
            // Try jump-crit: if on ground and close enough to reach after jump
            if (companion.isOnGround() && dist < 5.0D && this.jumpCritCooldown <= 0) {
                companion.jump();
                this.jumpCritCooldown = JUMP_CRIT_COOLDOWN;
            }
            companion.getNavigation().startMovingTo(this.currentTarget, 1.2);
            return SkillResult.running("approaching " + this.targetType + groupInfo, computeProgress());
        }

        companion.getLookControl().lookAt(this.currentTarget, 30.0F, 30.0F);
        companion.swingHand(Hand.MAIN_HAND);

        // Critical hit: falling + not climbing + not in water (same as player mechanics)
        boolean isCritical = !companion.isOnGround()
            && companion.getVelocity().y < 0
            && !companion.isClimbing()
            && !companion.isTouchingWater();

        if (companion.tryAttack(world, this.currentTarget)) {
            // Apply critical hit bonus damage (1.5x total = add 0.5x extra)
            if (isCritical && this.currentTarget instanceof LivingEntity living) {
                float baseDamage = (float) companion.getAttributeValue(EntityAttributes.ATTACK_DAMAGE);
                living.damage(world, companion.getDamageSources().mobAttack(companion), baseDamage * 0.5F);
            }
            // Sprint knockback
            if (companion.isSprinting() && this.currentTarget instanceof LivingEntity living) {
                Vec3d knockDir = living.getPos().subtract(companion.getPos()).normalize();
                living.addVelocity(knockDir.x * 0.5D, 0.1D, knockDir.z * 0.5D);
                living.velocityModified = true;
            }
        }

        this.cooldownTicks = ATTACK_COOLDOWN_TICKS;
        String critMsg = isCritical ? " (critical)" : "";
        return SkillResult.running("attacking " + this.targetType + critMsg + groupInfo, computeProgress());
    }

    // ═══════════════════════════════════════════════════════════
    //  Boss: Warden — sneak, kite at range, dodge sonic boom
    // ═══════════════════════════════════════════════════════════

    private SkillResult handleWarden(CompanionEntity companion, ServerWorld world, WardenEntity warden, double dist, String groupInfo) {
        // Sonic boom detection: warden charging sonic attack
        boolean sonicCharging = warden.chargingSonicBoomAnimationState.isRunning();
        boolean hasDarkness = companion.hasStatusEffect(StatusEffects.DARKNESS);
        int anger = warden.getAnger();
        boolean highAnger = anger >= 80;

        // Always sneak near the warden to reduce vibration detection
        companion.setSneaking(dist <= WARDEN_SAFE_DISTANCE || anger > 0);
        companion.setSprinting(false);

        // If sonic boom is charging, strafe dodge immediately
        if (sonicCharging) {
            Vec3d away = companion.getPos().subtract(warden.getPos());
            if (away.lengthSquared() < 0.0001D) away = new Vec3d(1.0D, 0.0D, 0.0D);
            Vec3d normalizedAway = away.normalize();
            Vec3d strafe = new Vec3d(-normalizedAway.z, 0.0D, normalizedAway.x);
            Vec3d dodgePos = companion.getPos().add(normalizedAway.multiply(4.0D)).add(strafe.multiply(3.0D));
            companion.getNavigation().startMovingTo(dodgePos.x, dodgePos.y, dodgePos.z, 1.4);
            return SkillResult.running("warden_sonic_dodge" + groupInfo, computeProgress());
        }

        // If too close or high anger, retreat to safe distance
        if (dist < WARDEN_SAFE_DISTANCE || highAnger) {
            Vec3d away = companion.getPos().subtract(warden.getPos());
            if (away.lengthSquared() < 0.0001D) away = new Vec3d(1.0D, 0.0D, 0.0D);
            Vec3d retreatPos = warden.getPos().add(away.normalize().multiply(WARDEN_SONIC_DODGE_DISTANCE));
            companion.getNavigation().startMovingTo(retreatPos.x, retreatPos.y, retreatPos.z, 1.2);
            return SkillResult.running("warden_kite" + groupInfo, computeProgress());
        }

        // Use milk bucket if carrying and affected by darkness
        if (hasDarkness && companion.getHealth() / companion.getMaxHealth() <= 0.65F) {
            if (tryUseMilkBucket(companion)) {
                return SkillResult.running("warden_cleanse_darkness" + groupInfo, computeProgress());
            }
        }

        // Prefer ranged attack from safe distance
        if (hasRangedWeapon(companion) && companion.canSee(warden)) {
            return handleRangedAttack(companion, world, dist, groupInfo);
        }

        // Cautious melee approach only when warden is not too angry
        if (dist * dist <= MELEE_REACH_SQ && !highAnger) {
            return handleMelee(companion, world, dist, groupInfo);
        }

        // Approach cautiously
        companion.getNavigation().startMovingTo(warden, 0.8);
        return SkillResult.running("warden_cautious_approach" + groupInfo, computeProgress());
    }

    // ═══════════════════════════════════════════════════════════
    //  Boss: Ender Dragon — crystal priority, landing window melee
    // ═══════════════════════════════════════════════════════════

    private SkillResult handleEnderDragon(CompanionEntity companion, ServerWorld world, EnderDragonEntity dragon, double dist, String groupInfo) {
        // Priority: destroy end crystals first
        EndCrystalEntity crystal = findNearestEndCrystal(companion, world, dragon);
        if (crystal != null) {
            double crystalDist = companion.distanceTo(crystal);
            if (crystalDist * crystalDist <= MELEE_REACH_SQ) {
                companion.getLookControl().lookAt(crystal, 30.0F, 30.0F);
                companion.swingHand(Hand.MAIN_HAND);
                companion.tryAttack(world, crystal);
                this.cooldownTicks = ATTACK_COOLDOWN_TICKS;
                return SkillResult.running("dragon_crystal_break" + groupInfo, computeProgress());
            }
            // Use ranged on crystal if available
            if (hasRangedWeapon(companion) && companion.canSee(crystal) && crystalDist <= RANGED_MAX_DISTANCE) {
                companion.getLookControl().lookAt(crystal, 30.0F, 30.0F);
                // Redirect ranged at crystal (treat as mob for targeting)
                companion.getNavigation().startMovingTo(crystal, 1.1);
                return SkillResult.running("dragon_crystal_ranged_approach" + groupInfo, computeProgress());
            }
            companion.getNavigation().startMovingTo(crystal, 1.2);
            return SkillResult.running("dragon_crystal_approach" + groupInfo, computeProgress());
        }

        // Check if dragon is in landing/sitting phase
        Phase currentPhase = dragon.getPhaseManager().getCurrent();
        boolean sittingOrHovering = currentPhase != null && currentPhase.isSittingOrHovering();

        if (sittingOrHovering && dist <= DRAGON_LANDING_MELEE_RANGE && companion.canSee(dragon)) {
            // Attack during landing window
            companion.getLookControl().lookAt(dragon, 30.0F, 30.0F);
            companion.swingHand(Hand.MAIN_HAND);
            companion.tryAttack(world, dragon);
            this.cooldownTicks = ATTACK_COOLDOWN_TICKS;
            return SkillResult.running("dragon_landing_attack" + groupInfo, computeProgress());
        }

        if (sittingOrHovering) {
            // Rush to melee during landing window
            companion.getNavigation().startMovingTo(dragon, 1.3);
            return SkillResult.running("dragon_rush_landing" + groupInfo, computeProgress());
        }

        // Dragon flying — use ranged if available
        if (hasRangedWeapon(companion) && companion.canSee(dragon) && dist <= RANGED_MAX_DISTANCE) {
            return handleRangedAttack(companion, world, dist, groupInfo);
        }

        // Wait near center for next landing
        companion.getNavigation().startMovingTo(dragon, 0.8);
        return SkillResult.running("dragon_waiting" + groupInfo, computeProgress());
    }

    // ═══════════════════════════════════════════════════════════
    //  Boss: Wither — shield up, dodge skulls, phase 2 melee
    // ═══════════════════════════════════════════════════════════

    private SkillResult handleWither(CompanionEntity companion, ServerWorld world, WitherEntity wither, double dist, String groupInfo) {
        float witherHealthRatio = wither.getMaxHealth() > 0 ? wither.getHealth() / wither.getMaxHealth() : 1.0F;
        boolean phase2 = witherHealthRatio <= 0.5F; // Wither gets armor at 50% health

        // Raise shield against skulls
        boolean hasShield = companion.getOffHandStack() != null && companion.getOffHandStack().isOf(Items.SHIELD);
        if (hasShield && dist <= WITHER_SHIELD_RANGE) {
            companion.setCurrentHand(Hand.OFF_HAND);
        }

        // Phase 2: wither has armor, must use melee (projectiles blocked)
        if (phase2) {
            if (dist * dist <= MELEE_REACH_SQ) {
                return handleMelee(companion, world, dist, " (wither_p2)" + groupInfo);
            }
            companion.getNavigation().startMovingTo(wither, phase2 ? 1.3 : 1.1);
            return SkillResult.running("wither_phase2_rush" + groupInfo, computeProgress());
        }

        // Phase 1: prefer ranged to stay safe from skulls
        if (hasRangedWeapon(companion) && companion.canSee(wither) && dist <= RANGED_MAX_DISTANCE) {
            return handleRangedAttack(companion, world, dist, " (wither_p1)" + groupInfo);
        }

        // Melee fallback
        if (dist * dist <= MELEE_REACH_SQ) {
            return handleMelee(companion, world, dist, " (wither)" + groupInfo);
        }

        companion.getNavigation().startMovingTo(wither, 1.1);
        return SkillResult.running("wither_approach" + groupInfo, computeProgress());
    }

    // ═══════════════════════════════════════════════════════════
    //  Boss: Elder Guardian — milk for fatigue, surface for air
    // ═══════════════════════════════════════════════════════════

    private SkillResult handleElderGuardian(CompanionEntity companion, ServerWorld world, ElderGuardianEntity guardian, double dist, String groupInfo) {
        // Cleanse mining fatigue with milk bucket
        if (companion.hasStatusEffect(StatusEffects.MINING_FATIGUE)) {
            if (tryUseMilkBucket(companion)) {
                return SkillResult.running("elder_guardian_cleanse_fatigue" + groupInfo, computeProgress());
            }
        }

        // Surface for air if low
        if (companion.isSubmergedInWater() && companion.getMaxAir() > 0
            && companion.getAir() <= Math.round(companion.getMaxAir() * 0.3)) {
            Vec3d surface = companion.getPos().add(0.0D, 3.0D, 0.0D);
            companion.getNavigation().startMovingTo(surface.x, surface.y, surface.z, 1.3);
            return SkillResult.running("elder_guardian_surface_air" + groupInfo, computeProgress());
        }

        // Prefer ranged to avoid laser
        if (hasRangedWeapon(companion) && companion.canSee(guardian) && dist <= RANGED_MAX_DISTANCE) {
            return handleRangedAttack(companion, world, dist, " (elder)" + groupInfo);
        }

        // Melee
        if (dist * dist <= MELEE_REACH_SQ) {
            return handleMelee(companion, world, dist, " (elder)" + groupInfo);
        }

        companion.getNavigation().startMovingTo(guardian, 1.1);
        return SkillResult.running("elder_guardian_approach" + groupInfo, computeProgress());
    }

    // ═══════════════════════════════════════════════════════════
    //  Creeper: hit-and-retreat
    // ═══════════════════════════════════════════════════════════

    private SkillResult handleCreeper(CompanionEntity companion, ServerWorld world, CreeperEntity creeper, double dist, String groupInfo) {
        // If creeper is fusing or too close, retreat immediately
        if (dist <= CREEPER_FLEE_DISTANCE || creeper.getFuseSpeed() > 0) {
            Vec3d away = companion.getPos().subtract(creeper.getPos());
            if (away.lengthSquared() < 0.001D) away = new Vec3d(1.0D, 0.0D, 0.0D);
            away = away.normalize();
            Vec3d retreatPos = companion.getPos().add(away.multiply(CREEPER_SAFE_DISTANCE));
            companion.getNavigation().startMovingTo(retreatPos.x, retreatPos.y, retreatPos.z, 1.3);
            return SkillResult.running("creeper_retreat" + groupInfo, computeProgress());
        }

        // If within safe melee window (3-5 blocks), sprint in, hit, then retreat
        if (dist < CREEPER_SAFE_DISTANCE) {
            Vec3d away = companion.getPos().subtract(creeper.getPos());
            if (away.lengthSquared() < 0.001D) away = new Vec3d(1.0D, 0.0D, 0.0D);
            Vec3d retreatPos = creeper.getPos().add(away.normalize().multiply(CREEPER_SAFE_DISTANCE));
            companion.getNavigation().startMovingTo(retreatPos.x, retreatPos.y, retreatPos.z, 1.2);
            return SkillResult.running("creeper_reposition" + groupInfo, computeProgress());
        }

        // If have ranged weapon, use it
        if (hasRangedWeapon(companion) && companion.canSee(creeper)) {
            return handleRangedAttack(companion, world, dist, groupInfo);
        }

        // Approach carefully for melee hit-and-run
        if (dist * dist > MELEE_REACH_SQ) {
            companion.getNavigation().startMovingTo(creeper, 1.15);
            companion.getLookControl().lookAt(creeper, 30.0F, 30.0F);
            return SkillResult.running("creeper_approach" + groupInfo, computeProgress());
        }

        // Quick hit then retreat
        companion.getLookControl().lookAt(creeper, 30.0F, 30.0F);
        companion.swingHand(Hand.MAIN_HAND);
        companion.tryAttack(world, creeper);
        this.cooldownTicks = ATTACK_COOLDOWN_TICKS;

        // Immediately start retreating after hit
        Vec3d away = companion.getPos().subtract(creeper.getPos());
        if (away.lengthSquared() < 0.001D) away = new Vec3d(1.0D, 0.0D, 0.0D);
        Vec3d retreatPos = companion.getPos().add(away.normalize().multiply(CREEPER_SAFE_DISTANCE));
        companion.getNavigation().startMovingTo(retreatPos.x, retreatPos.y, retreatPos.z, 1.3);

        return SkillResult.running("creeper_hit_retreat" + groupInfo, computeProgress());
    }

    // ═══════════════════════════════════════════════════════════
    //  Skeleton: zigzag approach + shield awareness
    // ═══════════════════════════════════════════════════════════

    private SkillResult handleSkeleton(CompanionEntity companion, ServerWorld world, double dist, String groupInfo) {
        // In melee range, just attack
        if (dist * dist <= MELEE_REACH_SQ) {
            return handleMelee(companion, world, dist, groupInfo);
        }

        // Shield block while approaching
        boolean hasShield = companion.getOffHandStack() != null && companion.getOffHandStack().isOf(Items.SHIELD);
        if (hasShield) {
            companion.setCurrentHand(Hand.OFF_HAND);
        }

        // Zigzag approach to avoid arrows
        Vec3d direction = this.currentTarget.getPos().subtract(companion.getPos());
        if (direction.lengthSquared() <= 0.0D) {
            direction = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        direction = direction.normalize();

        double radians = Math.toRadians(SKELETON_ZIGZAG_ANGLE_DEG * this.zigzagSign);
        Vec3d zigzag = new Vec3d(
            direction.x * Math.cos(radians) - direction.z * Math.sin(radians),
            0.0D,
            direction.x * Math.sin(radians) + direction.z * Math.cos(radians)
        );

        double moveDistance = Math.min(dist, 4.0D);
        companion.getNavigation().startMovingTo(
            companion.getX() + zigzag.x * moveDistance,
            companion.getY(),
            companion.getZ() + zigzag.z * moveDistance,
            1.15
        );

        // Alternate zigzag direction
        this.zigzagSign *= -1;

        companion.setYaw((float) MathHelper.wrapDegrees(
            Math.toDegrees(Math.atan2(-direction.x, direction.z))
        ));

        String shieldInfo = hasShield ? " (shield)" : "";
        return SkillResult.running("skeleton_zigzag" + shieldInfo + groupInfo, computeProgress());
    }

    // ═══════════════════════════════════════════════════════════
    //  Ranged attack: bow / crossbow
    // ═══════════════════════════════════════════════════════════

    private SkillResult handleRangedAttack(CompanionEntity companion, ServerWorld world, double dist, String groupInfo) {
        if (!(this.currentTarget instanceof MobEntity target)) {
            return handleMelee(companion, world, dist, groupInfo);
        }

        if (!companion.canSee(target)) {
            companion.getNavigation().startMovingTo(target, 1.2);
            this.isChargingRanged = false;
            this.rangedChargeTicks = 0;
            return SkillResult.running("approaching (no los)" + groupInfo, computeProgress());
        }

        if (dist > RANGED_MAX_DISTANCE) {
            companion.getNavigation().startMovingTo(target, 1.1);
            return SkillResult.running("closing_range" + groupInfo, computeProgress());
        }

        // Check arrow supply
        if (companion.getInventoryController() != null
            && companion.getInventoryController().countMatchingTarget("arrow") <= 0) {
            this.isChargingRanged = false;
            return handleMelee(companion, world, dist, groupInfo);
        }

        companion.getLookControl().lookAt(target, 30.0F, 30.0F);

        // Start/continue charging
        if (!this.isChargingRanged) {
            companion.setCurrentHand(Hand.MAIN_HAND);
            this.isChargingRanged = true;
            this.rangedChargeTicks = 0;
            return SkillResult.running("ranged_charge" + groupInfo, computeProgress());
        }

        this.rangedChargeTicks++;
        ItemStack weapon = companion.getMainHandStack();
        int requiredCharge = weapon.getItem() instanceof CrossbowItem
            ? RANGED_CHARGE_TICKS_CROSSBOW
            : RANGED_CHARGE_TICKS_BOW;

        if (this.rangedChargeTicks < requiredCharge) {
            return SkillResult.running("ranged_charging" + groupInfo, computeProgress());
        }

        // Fire projectile
        boolean fired = fireArrowProjectile(world, companion, target);
        this.isChargingRanged = false;
        this.rangedChargeTicks = 0;
        this.cooldownTicks = ATTACK_COOLDOWN_TICKS;

        if (fired) {
            companion.swingHand(Hand.MAIN_HAND);
            companion.clearActiveItem();
            return SkillResult.running("ranged_fired" + groupInfo, computeProgress());
        }

        return SkillResult.running("ranged_miss" + groupInfo, computeProgress());
    }

    private boolean fireArrowProjectile(ServerWorld world, CompanionEntity companion, MobEntity target) {
        if (companion.getInventoryController() == null) return false;

        List<ItemStack> arrows = companion.getInventoryController().extractMatchingStacks("arrow", 1);
        if (arrows.isEmpty() || !(Items.ARROW instanceof ArrowItem arrowItem)) {
            return false;
        }

        ItemStack arrowStack = arrows.getFirst();
        ItemStack weaponStack = companion.getMainHandStack().copy();
        PersistentProjectileEntity projectile = arrowItem.createArrow(world, arrowStack, companion, weaponStack);

        Vec3d launch = computeLaunchVector(companion, target);
        projectile.setVelocity(launch.x, launch.y, launch.z, 2.5F, 1.0F);
        projectile.setPosition(companion.getX(), companion.getEyeY() - 0.1D, companion.getZ());
        world.spawnEntity(projectile);

        // Damage the bow
        if (!companion.getMainHandStack().isEmpty()) {
            companion.getMainHandStack().damage(1, companion, EquipmentSlot.MAINHAND);
        }
        return true;
    }

    private Vec3d computeLaunchVector(CompanionEntity companion, MobEntity target) {
        Vec3d from = new Vec3d(companion.getX(), companion.getEyeY(), companion.getZ());
        Vec3d to = new Vec3d(target.getX(), target.getBodyY(0.333D), target.getZ());
        Vec3d delta = to.subtract(from);
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        if (horizontal <= 0.0001D) {
            return new Vec3d(0.0D, 0.1D, 1.0D);
        }
        return new Vec3d(delta.x, delta.y + horizontal * 0.08D, delta.z);
    }

    // ═══════════════════════════════════════════════════════════
    //  Boss helpers
    // ═══════════════════════════════════════════════════════════

    private EndCrystalEntity findNearestEndCrystal(CompanionEntity companion, ServerWorld world, EnderDragonEntity dragon) {
        Box scanBox = dragon.getBoundingBox().expand(64.0D);
        List<EndCrystalEntity> crystals = world.getEntitiesByClass(
            EndCrystalEntity.class, scanBox, e -> e.isAlive() && !e.isRemoved());
        if (crystals.isEmpty()) return null;
        return crystals.stream()
            .min(Comparator.comparingDouble(companion::distanceTo))
            .orElse(null);
    }

    private boolean tryUseMilkBucket(CompanionEntity companion) {
        if (companion.getInventoryController() == null) return false;
        if (companion.getInventoryController().countMatchingTarget("milk_bucket") <= 0) return false;
        var extracted = companion.getInventoryController().extractMatchingStacks("milk_bucket", 1);
        if (!extracted.isEmpty()) {
            companion.equipStack(EquipmentSlot.MAINHAND, extracted.getFirst().copy());
            companion.setCurrentHand(Hand.MAIN_HAND);
            return true;
        }
        return false;
    }

    // ═══════════════════════════════════════════════════════════
    //  Group awareness
    // ═══════════════════════════════════════════════════════════

    private static int countNearbyHostiles(ServerWorld world, Vec3d center, double radius) {
        if (world == null || center == null) return 0;
        Box bounds = new Box(center, center).expand(radius);
        return world.getEntitiesByClass(HostileEntity.class, bounds, LivingEntity::isAlive).size();
    }

    // ═══════════════════════════════════════════════════════════
    //  Utility
    // ═══════════════════════════════════════════════════════════

    private boolean hasRangedWeapon(CompanionEntity companion) {
        ItemStack mainHand = companion.getMainHandStack();
        if (mainHand == null || mainHand.isEmpty()) return false;
        return mainHand.getItem() instanceof BowItem
            || mainHand.getItem() instanceof CrossbowItem;
    }

    private boolean matchesTarget(LivingEntity entity) {
        String entityId = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
        if ("hostile".equals(this.targetType)) {
            return entity instanceof HostileEntity;
        }
        // 정확 매칭 우선, 없으면 prefix 매칭 (pig≠zombie_piglin, zombie=zombie_villager)
        if (entityId.equals(this.targetType)) return true;
        if (entityId.startsWith(this.targetType + "_")) return true;
        if (this.targetType.startsWith(entityId + "_")) return true;
        return false;
    }

    /** HP-based progress: high when target HP is depleted, clamped [0.01, 0.99]. */
    private float computeProgress() {
        if (this.currentTarget == null || this.currentTarget.getMaxHealth() <= 0) return 0.5f;
        float ratio = 1.0f - this.currentTarget.getHealth() / this.currentTarget.getMaxHealth();
        return Math.max(0.01f, Math.min(0.99f, ratio));
    }

    @Override
    public void cancel() {
        this.currentTarget = null;
        this.cooldownTicks = 0;
        this.isChargingRanged = false;
        this.rangedChargeTicks = 0;
        this.jumpCritCooldown = 0;
    }
}
