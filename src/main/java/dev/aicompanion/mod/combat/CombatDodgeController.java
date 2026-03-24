package dev.aicompanion.mod.combat;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.entity.projectile.SpectralArrowEntity;
import net.minecraft.entity.projectile.WitherSkullEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class CombatDodgeController {
    public static final double DETECT_RANGE = 12.0D;
    public static final double SONIC_DODGE_RANGE = 16.0D;
    private static final int DODGE_COOLDOWN_TICKS = 10;
    private static final double DODGE_OFFSET = 2.5D;
    private static final double APPROACH_SPEED_THRESHOLD = 0.3D;
    private static final double THREAT_DISTANCE_SQ = 64.0D;
    private int cooldown;

    public DodgePlan analyzeThreats(
        Vec3d companionPos,
        List<ThreatSnapshot> threats,
        Vec3d sonicSourcePos,
        boolean sonicCharging
    ) {
        Vec3d safeCompanionPos = companionPos == null ? Vec3d.ZERO : companionPos;
        DodgePlan bestPlan = DodgePlan.none();
        if (threats != null) {
            for (ThreatSnapshot threat : threats) {
                DodgePlan candidate = analyzeProjectileThreat(safeCompanionPos, threat);
                if (candidate.priority() > bestPlan.priority()) {
                    bestPlan = candidate;
                }
            }
        }
        if (sonicCharging && sonicSourcePos != null) {
            double sonicDistanceSq = sonicSourcePos.squaredDistanceTo(safeCompanionPos);
            if (sonicDistanceSq <= SONIC_DODGE_RANGE * SONIC_DODGE_RANGE) {
                Vec3d away = safeCompanionPos.subtract(sonicSourcePos);
                Vec3d retreat = flattenOrFallback(away);
                Vec3d lateral = new Vec3d(-retreat.z, 0.0D, retreat.x);
                Vec3d target = safeCompanionPos.add(retreat.multiply(DODGE_OFFSET)).add(lateral.multiply(1.5D));
                double priority = 100.0D - Math.sqrt(sonicDistanceSq);
                DodgePlan sonicPlan = new DodgePlan(true, "sonic", target, "combat:dodge:sonic", priority);
                if (sonicPlan.priority() > bestPlan.priority()) {
                    bestPlan = sonicPlan;
                }
            }
        }
        return bestPlan;
    }

    public String tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) {
                this.cooldown--;
                return "dodge:cooldown";
            }
            DodgePlan plan = analyzeThreats(
                companion.getPos(),
                scanThreats(companion),
                null,
                false
            );
            return applyPlan(companion, plan, 1.6D);
        } catch (Exception e) {
            return "dodge:error";
        }
    }

    public String applyPlan(CompanionEntity companion, DodgePlan plan, double speed) {
        if (plan == null || !plan.shouldDodge()) {
            return "dodge:idle";
        }
        if (this.cooldown > 0) {
            this.cooldown--;
            return "dodge:cooldown";
        }
        Vec3d dodgeTarget = plan.dodgeTarget();
        companion.getNavigation().startMovingTo(dodgeTarget.x, dodgeTarget.y, dodgeTarget.z, speed);
        this.cooldown = DODGE_COOLDOWN_TICKS;
        return plan.summaryCode();
    }

    private List<ThreatSnapshot> scanThreats(CompanionEntity companion) {
        Box scanBox = companion.getBoundingBox().expand(DETECT_RANGE);
        return companion.getWorld().getOtherEntities(companion, scanBox,
                entity -> entity instanceof ArrowEntity
                    || entity instanceof SpectralArrowEntity
                    || entity instanceof FireballEntity
                    || entity instanceof WitherSkullEntity
                    || entity instanceof PersistentProjectileEntity)
            .stream()
            .map(entity -> new ThreatSnapshot(projectileType(entity), entity.getPos(), entity.getVelocity()))
            .toList();
    }

    private DodgePlan analyzeProjectileThreat(Vec3d companionPos, ThreatSnapshot threat) {
        if (threat == null || threat.velocity() == null || threat.velocity().lengthSquared() < APPROACH_SPEED_THRESHOLD * APPROACH_SPEED_THRESHOLD) {
            return DodgePlan.none();
        }
        Vec3d toCompanion = companionPos.subtract(threat.position());
        if (toCompanion.lengthSquared() < 1.0E-6D) {
            return DodgePlan.none();
        }
        double dot = toCompanion.normalize().dotProduct(threat.velocity().normalize());
        if (dot < 0.5D) {
            return DodgePlan.none();
        }
        double distSq = threat.position().squaredDistanceTo(companionPos);
        if (distSq > THREAT_DISTANCE_SQ) {
            return DodgePlan.none();
        }
        Vec3d dodgeDir = computeDodgeDirection(threat.velocity());
        Vec3d dodgeTarget = companionPos.add(dodgeDir.multiply(DODGE_OFFSET));
        double priority = projectilePriority(threat.type()) - Math.sqrt(distSq);
        return new DodgePlan(true, threat.type(), dodgeTarget, "combat:dodge:" + threat.type(), priority);
    }

    private static Vec3d computeDodgeDirection(Vec3d projectileVelocity) {
        Vec3d perp = new Vec3d(-projectileVelocity.z, 0.0D, projectileVelocity.x);
        if (perp.lengthSquared() < 0.01D) {
            perp = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        return perp.normalize();
    }

    private static Vec3d flattenOrFallback(Vec3d vector) {
        Vec3d flattened = new Vec3d(vector.x, 0.0D, vector.z);
        if (flattened.lengthSquared() < 1.0E-6D) {
            return new Vec3d(1.0D, 0.0D, 0.0D);
        }
        return flattened.normalize();
    }

    private static String projectileType(Object entity) {
        if (entity instanceof WitherSkullEntity) {
            return "wither_skull";
        }
        if (entity instanceof FireballEntity) {
            return "fireball";
        }
        return "arrow";
    }

    private static double projectilePriority(String type) {
        return switch (type == null ? "" : type) {
            case "wither_skull" -> 95.0D;
            case "fireball" -> 85.0D;
            default -> 75.0D;
        };
    }

    public void resetCooldown() {
        this.cooldown = 0;
    }

    public record ThreatSnapshot(String type, Vec3d position, Vec3d velocity) {
    }

    public record DodgePlan(
        boolean shouldDodge,
        String threatType,
        Vec3d dodgeTarget,
        String summaryCode,
        double priority
    ) {
        public static DodgePlan none() {
            return new DodgePlan(false, "", Vec3d.ZERO, "combat:dodge:idle", Double.NEGATIVE_INFINITY);
        }
    }
}
