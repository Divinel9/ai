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
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.entity.mob.WitchEntity;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.GhastEntity;
import net.minecraft.entity.mob.HostileEntity;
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
 * skeleton zigzag), critical hits, ranged attacks, and group awareness.
 */
public final class AttackSkill implements Skill {

    // ── distance thresholds ──
    private static final double MELEE_REACH_SQ = 9.0D;          // 3 blocks
    private static final double SCAN_RANGE = 16.0D;
    private static final double CREEPER_SAFE_DISTANCE = 5.0D;
    private static final double CREEPER_FLEE_DISTANCE = 3.0D;
    private static final double SKELETON_ZIGZAG_ANGLE_DEG = 30.0D;
    private static final double RANGED_MIN_DISTANCE_SQ = 36.0D;  // 6 blocks - prefer ranged beyond this
    private static final double RANGED_MAX_DISTANCE = 24.0D;

    // ── cooldowns ──
    private static final int ATTACK_COOLDOWN_TICKS = 10;
    private static final int RANGED_CHARGE_TICKS_BOW = 20;
    private static final int RANGED_CHARGE_TICKS_CROSSBOW = 25;

    // ── danger weights for target scoring ──
    private static final double DANGER_CREEPER = 12.0D;
    private static final double DANGER_WITCH = 10.0D;
    private static final double DANGER_SKELETON = 8.0D;
    private static final double DANGER_BLAZE = 8.0D;
    private static final double DANGER_GHAST = 9.0D;
    private static final double DANGER_DEFAULT = 5.0D;

    // ── group danger ──
    private static final int GROUP_DANGER_THRESHOLD = 3;

    private String targetType;
    private LivingEntity currentTarget;
    private int cooldownTicks;
    private int rangedChargeTicks;
    private boolean isChargingRanged;
    private int zigzagSign = 1;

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
            return SkillResult.failed("not_server_world");
        }

        // ── cooldown ──
        if (this.cooldownTicks > 0) {
            this.cooldownTicks--;
            return SkillResult.running("cooldown");
        }

        // ── target dead? ──
        if (this.currentTarget != null && (!this.currentTarget.isAlive() || this.currentTarget.isRemoved())) {
            String killedName = Registries.ENTITY_TYPE.getId(this.currentTarget.getType()).getPath();
            this.currentTarget = null;
            this.isChargingRanged = false;
            this.rangedChargeTicks = 0;
            return SkillResult.success("killed " + killedName);
        }

        // ── acquire target ──
        if (this.currentTarget == null) {
            this.currentTarget = findBestTarget(companion, serverWorld);
            if (this.currentTarget == null) {
                return SkillResult.failed("target_not_found: " + this.targetType);
            }
        }

        // ── group awareness report ──
        int nearbyHostiles = countNearbyHostiles(serverWorld, companion.getPos(), SCAN_RANGE);
        String groupInfo = nearbyHostiles >= GROUP_DANGER_THRESHOLD
            ? " (group:" + nearbyHostiles + ")"
            : "";

        double dist = companion.distanceTo(this.currentTarget);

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
    //  Target scoring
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
     * + danger weight (mob-specific)
     * + owner-targeting bonus
     * + distance priority (closer = higher)
     * + low-health bonus (finish off wounded)
     * - creeper at close range penalty
     */
    private double scoreTarget(CompanionEntity companion, ServerPlayerEntity owner, LivingEntity entity) {
        double score = 0.0D;

        // danger weight
        score += dangerWeight(entity);

        // owner-targeting bonus
        if (owner != null && entity instanceof MobEntity mob) {
            if (mob.getTarget() == owner) {
                score += 15.0D;
            } else if (mob.getTarget() == companion) {
                score += 10.0D;
            }
        }

        // distance priority: closer targets score higher
        double distance = companion.distanceTo(entity);
        score += Math.max(0.0D, 20.0D - distance * 3.0D);

        // low-health bonus (finish off wounded mobs)
        if (entity.getMaxHealth() > 0.0F) {
            float healthRatio = entity.getHealth() / entity.getMaxHealth();
            score += (1.0F - healthRatio) * 10.0D;
        }

        // creeper penalty when too close
        if (entity instanceof CreeperEntity && distance < CREEPER_SAFE_DISTANCE) {
            score -= 6.0D;
        }

        // companion low-health penalty for high-danger mobs
        if (companion.getHealth() < 10.0F) {
            score -= dangerWeight(entity) * 0.5D;
        }

        return score;
    }

    private static double dangerWeight(LivingEntity entity) {
        if (entity instanceof CreeperEntity) return DANGER_CREEPER;
        if (entity instanceof WitchEntity) return DANGER_WITCH;
        if (entity instanceof SkeletonEntity || entity instanceof WitherSkeletonEntity) return DANGER_SKELETON;
        if (entity instanceof BlazeEntity) return DANGER_BLAZE;
        if (entity instanceof GhastEntity) return DANGER_GHAST;
        if (entity instanceof HostileEntity) return DANGER_DEFAULT;
        return 1.0D;
    }

    // ═══════════════════════════════════════════════════════════
    //  Melee with critical hits
    // ═══════════════════════════════════════════════════════════

    private SkillResult handleMelee(CompanionEntity companion, ServerWorld world, double dist, String groupInfo) {
        if (dist * dist > MELEE_REACH_SQ) {
            companion.getNavigation().startMovingTo(this.currentTarget, 1.2);
            return SkillResult.running("approaching " + this.targetType + groupInfo);
        }

        companion.getLookControl().lookAt(this.currentTarget, 30.0F, 30.0F);
        companion.swingHand(Hand.MAIN_HAND);

        // Critical hit: falling + not climbing + not in water
        boolean isCritical = !companion.isOnGround()
            && companion.getVelocity().y < 0
            && !companion.isClimbing()
            && !companion.isTouchingWater();

        if (companion.tryAttack(world, this.currentTarget)) {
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
        return SkillResult.running("attacking " + this.targetType + critMsg + groupInfo);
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
            return SkillResult.running("creeper_retreat" + groupInfo);
        }

        // If within safe melee window (3-5 blocks), sprint in, hit, then retreat
        if (dist < CREEPER_SAFE_DISTANCE) {
            // Reposition to safe distance
            Vec3d away = companion.getPos().subtract(creeper.getPos());
            if (away.lengthSquared() < 0.001D) away = new Vec3d(1.0D, 0.0D, 0.0D);
            Vec3d retreatPos = creeper.getPos().add(away.normalize().multiply(CREEPER_SAFE_DISTANCE));
            companion.getNavigation().startMovingTo(retreatPos.x, retreatPos.y, retreatPos.z, 1.2);
            return SkillResult.running("creeper_reposition" + groupInfo);
        }

        // If have ranged weapon, use it
        if (hasRangedWeapon(companion) && companion.canSee(creeper)) {
            return handleRangedAttack(companion, world, dist, groupInfo);
        }

        // Approach carefully for melee hit-and-run
        if (dist * dist > MELEE_REACH_SQ) {
            companion.getNavigation().startMovingTo(creeper, 1.15);
            companion.getLookControl().lookAt(creeper, 30.0F, 30.0F);
            return SkillResult.running("creeper_approach" + groupInfo);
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

        return SkillResult.running("creeper_hit_retreat" + groupInfo);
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
        boolean hasShield = companion.getOffHandStack().isOf(Items.SHIELD);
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
        return SkillResult.running("skeleton_zigzag" + shieldInfo + groupInfo);
    }

    // ═══════════════════════════════════════════════════════════
    //  Ranged attack: bow / crossbow
    // ═══════════════════════════════════════════════════════════

    private SkillResult handleRangedAttack(CompanionEntity companion, ServerWorld world, double dist, String groupInfo) {
        if (!(this.currentTarget instanceof MobEntity target)) {
            return handleMelee(companion, world, dist, groupInfo);
        }

        if (!companion.canSee(target)) {
            // Can't see target, close distance for melee
            companion.getNavigation().startMovingTo(target, 1.2);
            this.isChargingRanged = false;
            this.rangedChargeTicks = 0;
            return SkillResult.running("approaching (no los)" + groupInfo);
        }

        if (dist > RANGED_MAX_DISTANCE) {
            companion.getNavigation().startMovingTo(target, 1.1);
            return SkillResult.running("closing_range" + groupInfo);
        }

        // Check arrow supply
        if (companion.getInventoryController() != null
            && companion.getInventoryController().countMatchingTarget("arrow") <= 0) {
            // No arrows, fall back to melee
            this.isChargingRanged = false;
            return handleMelee(companion, world, dist, groupInfo);
        }

        companion.getLookControl().lookAt(target, 30.0F, 30.0F);

        // Start/continue charging
        if (!this.isChargingRanged) {
            companion.setCurrentHand(Hand.MAIN_HAND);
            this.isChargingRanged = true;
            this.rangedChargeTicks = 0;
            return SkillResult.running("ranged_charge" + groupInfo);
        }

        this.rangedChargeTicks++;
        ItemStack weapon = companion.getMainHandStack();
        int requiredCharge = weapon.getItem() instanceof CrossbowItem
            ? RANGED_CHARGE_TICKS_CROSSBOW
            : RANGED_CHARGE_TICKS_BOW;

        if (this.rangedChargeTicks < requiredCharge) {
            return SkillResult.running("ranged_charging" + groupInfo);
        }

        // Fire projectile
        boolean fired = fireArrowProjectile(world, companion, target);
        this.isChargingRanged = false;
        this.rangedChargeTicks = 0;
        this.cooldownTicks = ATTACK_COOLDOWN_TICKS;

        if (fired) {
            companion.swingHand(Hand.MAIN_HAND);
            companion.clearActiveItem();
            return SkillResult.running("ranged_fired" + groupInfo);
        }

        return SkillResult.running("ranged_miss" + groupInfo);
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
        return mainHand.getItem() instanceof BowItem
            || mainHand.getItem() instanceof CrossbowItem;
    }

    private boolean matchesTarget(LivingEntity entity) {
        String entityId = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
        if ("hostile".equals(this.targetType)) {
            return entity instanceof HostileEntity;
        }
        return entityId.contains(this.targetType) || this.targetType.contains(entityId);
    }

    @Override
    public void cancel() {
        this.currentTarget = null;
        this.cooldownTicks = 0;
        this.isChargingRanged = false;
        this.rangedChargeTicks = 0;
    }
}
