package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import dev.aicompanion.mod.combat.CombatTrapController;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.WitherSkullEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.List;

/**
 * Protects the player with shield blocking, projectile dodging,
 * smart retreat at low health, and healing item usage.
 */
public final class DefendSkill implements Skill {

    // ── distance thresholds ──
    private static final double GUARD_DISTANCE_SQ = 9.0D;   // stay within 3 blocks of owner
    private static final double THREAT_RANGE = 12.0D;
    private static final double ATTACK_RANGE_SQ = 6.25D;    // 2.5 blocks

    // ── cooldowns & timings ──
    private static final int ATTACK_COOLDOWN_TICKS = 15;
    private static final int SHIELD_BLOCK_DURATION = 30;     // ticks to hold shield up
    private static final int SHIELD_DISABLE_TICKS = 100;     // axe disables shield for 5 sec
    private static final int DODGE_COOLDOWN_TICKS = 10;
    private static final double DODGE_OFFSET = 2.5D;

    // ── retreat thresholds ──
    private static final float RETREAT_HEALTH_RATIO = 0.35F;
    private static final float HEAL_HEALTH_RATIO = 0.40F;
    private static final float POTION_HEALTH_RATIO = 0.55F;

    // ── projectile detection ──
    private static final double PROJECTILE_SCAN_RANGE = 12.0D;
    private static final double PROJECTILE_THREAT_DIST_SQ = 64.0D;

    // ── potion usage ──
    private static final int POTION_COOLDOWN_TICKS = 200;  // 10 seconds between potions

    // ── idle timeout ──
    private static final int IDLE_TIMEOUT_TICKS = 1200;

    // ── trap controller ──
    private static final int TRAP_EVAL_INTERVAL = 40;

    private int attackCooldown;
    private int idleTicks;
    private int shieldBlockTicks;
    private int shieldCooldownTicks;
    private int dodgeCooldown;
    private int potionCooldown;
    private boolean retreating;
    private final CombatTrapController trapController = new CombatTrapController();
    private int trapEvalCooldown;
    private int tickCount;

    @Override
    public String name() {
        return "defend";
    }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("defend")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(Integer.MAX_VALUE)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.TARGET_GONE)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            return SkillResult.failed(FailureCode.TARGET_GONE, "no_owner", true);
        }

        this.tickCount++;
        // ── tick cooldowns ──
        if (this.attackCooldown > 0) this.attackCooldown--;
        if (this.shieldCooldownTicks > 0) this.shieldCooldownTicks--;
        if (this.dodgeCooldown > 0) this.dodgeCooldown--;
        if (this.potionCooldown > 0) this.potionCooldown--;
        if (this.shieldBlockTicks > 0) {
            this.shieldBlockTicks--;
            if (this.shieldBlockTicks <= 0) {
                companion.clearActiveItem();
            }
        }

        float healthRatio = companion.getMaxHealth() > 0
            ? companion.getHealth() / companion.getMaxHealth()
            : 1.0F;

        // ── smart retreat when health is critical ──
        if (healthRatio <= RETREAT_HEALTH_RATIO) {
            return doRetreat(companion, owner);
        }

        // ── use healing potion when health is moderately low ──
        if (healthRatio <= POTION_HEALTH_RATIO && this.potionCooldown <= 0) {
            SkillResult potionResult = tryUsePotion(companion);
            if (potionResult != null) return potionResult;
        }

        // ── heal with golden apple if available and health is low ──
        if (healthRatio <= HEAL_HEALTH_RATIO) {
            SkillResult healResult = tryHeal(companion);
            if (healResult != null) return healResult;
        }

        // ── projectile dodge ──
        if (this.dodgeCooldown <= 0) {
            SkillResult dodgeResult = tryDodgeProjectile(companion);
            if (dodgeResult != null) return dodgeResult;
        }

        // ── find threats near owner ──
        Box threatBox = owner.getBoundingBox().expand(THREAT_RANGE);
        List<HostileEntity> threats = serverWorld.getEntitiesByClass(
            HostileEntity.class, threatBox, LivingEntity::isAlive);

        if (threats.isEmpty()) {
            this.idleTicks++;
            this.retreating = false;
            double distToOwner = companion.squaredDistanceTo(owner);
            if (distToOwner > GUARD_DISTANCE_SQ) {
                companion.getNavigation().startMovingTo(
                    owner.getX(), owner.getY(), owner.getZ(), 1.0);
            }
            if (this.idleTicks > IDLE_TIMEOUT_TICKS) {
                return SkillResult.success("area_clear");
            }
            return SkillResult.running("guarding, no threats", 0.45f + 0.05f * (this.tickCount % 10));
        }

        this.idleTicks = 0;
        this.retreating = false;

        // ── trap evaluation: suggest traps when facing groups ──
        this.trapEvalCooldown--;
        if (this.trapEvalCooldown <= 0) {
            this.trapEvalCooldown = TRAP_EVAL_INTERVAL;
            String trapResult = this.trapController.tick(companion);
            if (trapResult.startsWith("trap:suggest:")) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(trapResult);
            }
        }

        // ── prioritize threat closest to owner ──
        HostileEntity target = threats.stream()
            .min(Comparator.comparingDouble(e -> e.squaredDistanceTo(owner)))
            .orElse(null);

        if (target == null) {
            return SkillResult.running("guarding", 0.45f + 0.05f * (this.tickCount % 10));
        }

        // ── shield block: raise shield when enemy is targeting us ──
        if (target.getTarget() == companion || target.getTarget() == owner) {
            tryRaiseShield(companion);
        }

        // ── intercept ──
        double distToTarget = companion.squaredDistanceTo(target);
        if (distToTarget > ATTACK_RANGE_SQ) {
            companion.getNavigation().startMovingTo(target, 1.2);
            companion.getLookControl().lookAt(target);
            return SkillResult.running("intercepting threat", 0.45f + 0.05f * (this.tickCount % 10));
        }

        // ── attack ──
        if (this.attackCooldown <= 0) {
            companion.swingHand(Hand.MAIN_HAND);
            companion.tryAttack(serverWorld, target);
            this.attackCooldown = ATTACK_COOLDOWN_TICKS;
        }
        companion.getLookControl().lookAt(target);

        return SkillResult.running("defending against " + target.getType().getUntranslatedName(), 0.45f + 0.05f * (this.tickCount % 10));
    }

    // ═══════════════════════════════════════════════════════════
    //  Shield blocking
    // ═══════════════════════════════════════════════════════════

    private void tryRaiseShield(CompanionEntity companion) {
        if (this.shieldCooldownTicks > 0) return;    // shield on cooldown (axe-disabled)
        if (this.shieldBlockTicks > 0) return;        // already blocking
        if (!companion.getOffHandStack().isOf(Items.SHIELD)) return;

        companion.setCurrentHand(Hand.OFF_HAND);
        this.shieldBlockTicks = SHIELD_BLOCK_DURATION;

        // durability cost
        if (companion.getOffHandStack().isDamageable()) {
            companion.getOffHandStack().damage(1, companion, EquipmentSlot.OFFHAND);
        }
    }

    /**
     * Call when companion takes damage from an axe while blocking --
     * the shield should be disabled for 5 seconds.
     */
    public void onAxeHitWhileBlocking() {
        this.shieldCooldownTicks = SHIELD_DISABLE_TICKS;
        this.shieldBlockTicks = 0;
    }

    // ═══════════════════════════════════════════════════════════
    //  Projectile dodge
    // ═══════════════════════════════════════════════════════════

    private SkillResult tryDodgeProjectile(CompanionEntity companion) {
        Box scanBox = companion.getBoundingBox().expand(PROJECTILE_SCAN_RANGE);

        var projectiles = companion.getWorld().getOtherEntities(companion, scanBox,
            entity -> entity instanceof ArrowEntity
                || entity instanceof FireballEntity
                || entity instanceof WitherSkullEntity
                || entity instanceof PersistentProjectileEntity);

        Vec3d companionPos = companion.getPos();
        Vec3d bestDodge = null;
        double bestPriority = Double.NEGATIVE_INFINITY;

        for (var entity : projectiles) {
            Vec3d vel = entity.getVelocity();
            if (vel.lengthSquared() < 0.09D) continue; // too slow to be a threat

            Vec3d toCompanion = companionPos.subtract(entity.getPos());
            if (toCompanion.lengthSquared() < 1.0E-6D) continue;

            // Is this projectile heading toward us?
            double dot = toCompanion.normalize().dotProduct(vel.normalize());
            if (dot < 0.5D) continue;

            double distSq = entity.getPos().squaredDistanceTo(companionPos);
            if (distSq > PROJECTILE_THREAT_DIST_SQ) continue;

            // Perpendicular dodge direction
            Vec3d perp = new Vec3d(-vel.z, 0.0D, vel.x);
            if (perp.lengthSquared() < 0.01D) perp = new Vec3d(1.0D, 0.0D, 0.0D);
            perp = perp.normalize();

            double priority = 75.0D - Math.sqrt(distSq);
            if (entity instanceof WitherSkullEntity) priority += 20.0D;
            if (entity instanceof FireballEntity) priority += 10.0D;

            if (priority > bestPriority) {
                bestPriority = priority;
                bestDodge = companionPos.add(perp.multiply(DODGE_OFFSET));
            }
        }

        if (bestDodge != null) {
            companion.getNavigation().startMovingTo(bestDodge.x, bestDodge.y, bestDodge.z, 1.6);
            this.dodgeCooldown = DODGE_COOLDOWN_TICKS;
            return SkillResult.running("dodging_projectile", 0.45f + 0.05f * (this.tickCount % 10));
        }

        return null; // no dodge needed
    }

    // ═══════════════════════════════════════════════════════════
    //  Smart retreat toward owner
    // ═══════════════════════════════════════════════════════════

    private SkillResult doRetreat(CompanionEntity companion, ServerPlayerEntity owner) {
        this.retreating = true;

        // Calculate retreat vector toward owner
        Vec3d ownerPos = owner.getPos();
        Vec3d companionPos = companion.getPos();
        Vec3d retreatDir = ownerPos.subtract(companionPos);
        if (retreatDir.lengthSquared() < 0.001D) {
            retreatDir = new Vec3d(0.0D, 0.0D, 1.0D);
        }

        Vec3d retreatPos = ownerPos.add(retreatDir.normalize().multiply(3.0D));
        companion.getNavigation().startMovingTo(
            retreatPos.x, retreatPos.y, retreatPos.z, 1.3);

        // Raise shield while retreating
        tryRaiseShield(companion);

        // Try healing while retreating
        tryHeal(companion);

        float healthPct = Math.round(companion.getHealth() / companion.getMaxHealth() * 100);
        return SkillResult.running("retreating (hp:" + (int) healthPct + "%)", 0.45f + 0.05f * (this.tickCount % 10));
    }

    // ═══════════════════════════════════════════════════════════
    //  Healing: golden apple at low health
    // ═══════════════════════════════════════════════════════════

    private SkillResult tryHeal(CompanionEntity companion) {
        if (companion.getInventoryController() == null) return null;

        // Try golden apple first, then regular food
        for (String foodTarget : new String[]{"golden_apple", "enchanted_golden_apple"}) {
            if (companion.getInventoryController().countMatchingTarget(foodTarget) > 0) {
                var extracted = companion.getInventoryController().extractMatchingStacks(foodTarget, 1);
                if (!extracted.isEmpty()) {
                    companion.equipStack(EquipmentSlot.MAINHAND, extracted.getFirst().copy());
                    companion.setCurrentHand(Hand.MAIN_HAND);
                    return SkillResult.running("healing (" + foodTarget + ")", 0.45f + 0.05f * (this.tickCount % 10));
                }
            }
        }

        return null;
    }

    // ═══════════════════════════════════════════════════════════
    //  Potion usage in combat
    // ═══════════════════════════════════════════════════════════

    private SkillResult tryUsePotion(CompanionEntity companion) {
        if (companion.getInventoryController() == null) return null;

        // Priority: instant health potion, then strength potion, then splash healing
        String[] potionTargets = {
            "potion",       // any potion (healing/regeneration)
            "splash_potion" // splash variant
        };
        for (String potionTarget : potionTargets) {
            if (companion.getInventoryController().countMatchingTarget(potionTarget) > 0) {
                var extracted = companion.getInventoryController().extractMatchingStacks(potionTarget, 1);
                if (!extracted.isEmpty()) {
                    ItemStack potionStack = extracted.getFirst().copy();
                    companion.equipStack(EquipmentSlot.MAINHAND, potionStack);
                    companion.setCurrentHand(Hand.MAIN_HAND);
                    this.potionCooldown = POTION_COOLDOWN_TICKS;
                    return SkillResult.running("using_potion", 0.45f + 0.05f * (this.tickCount % 10));
                }
            }
        }
        return null;
    }

    @Override
    public void cancel() {
        this.attackCooldown = 0;
        this.idleTicks = 0;
        this.shieldBlockTicks = 0;
        this.shieldCooldownTicks = 0;
        this.dodgeCooldown = 0;
        this.potionCooldown = 0;
        this.retreating = false;
        this.tickCount = 0;
    }
}
