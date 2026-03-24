package dev.aicompanion.mod.combat;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class CombatEscortController {
    private static final double ESCORT_DISTANCE = 3.0D;
    private static final double THREAT_SCAN_RANGE = 16.0D;
    private static final double INTERCEPT_RANGE = 6.0D;
    private static final double FLANK_ANGLE_THRESHOLD = 90.0D;
    private static final int TICK_INTERVAL = 5;
    private int tickCounter;

    public EscortPlan plan(
        boolean hasOwner,
        double ownerDistance,
        boolean hasThreat,
        double nearestThreatToOwner,
        boolean flankingThreat
    ) {
        if (!hasOwner) {
            return EscortPlan.none("escort:no_owner");
        }
        if (!hasThreat) {
            return new EscortPlan(ownerDistance > ESCORT_DISTANCE * 2.0D, "escort:guard_owner");
        }
        if (flankingThreat) {
            return new EscortPlan(true, "escort:flank_cover");
        }
        if (nearestThreatToOwner < INTERCEPT_RANGE) {
            return new EscortPlan(true, "escort:intercept");
        }
        return new EscortPlan(true, "escort:position");
    }

    public String tick(CompanionEntity companion) {
        try {
            this.tickCounter++;
            if (this.tickCounter % TICK_INTERVAL != 0) {
                return "escort:skip";
            }
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) {
                return "escort:no_owner";
            }

            Vec3d ownerPos = owner.getPos();
            Vec3d companionPos = companion.getPos();
            Box scanBox = companion.getBoundingBox().expand(THREAT_SCAN_RANGE);
            List<HostileEntity> threats = companion.getWorld().getEntitiesByClass(
                HostileEntity.class, scanBox, e -> e.isAlive());

            if (threats.isEmpty()) {
                double distToOwner = companionPos.distanceTo(ownerPos);
                if (distToOwner > ESCORT_DISTANCE * 2.0D) {
                    return "escort:following";
                }
                return "escort:guarding";
            }

            HostileEntity nearestThreat = null;
            double nearestDist = Double.MAX_VALUE;
            for (HostileEntity hostile : threats) {
                double dist = hostile.squaredDistanceTo(owner);
                if (dist < nearestDist) {
                    nearestDist = dist;
                    nearestThreat = hostile;
                }
            }

            if (nearestThreat == null) {
                return "escort:no_threat";
            }

            Vec3d threatPos = nearestThreat.getPos();
            Vec3d ownerToThreat = threatPos.subtract(ownerPos).normalize();
            Vec3d interceptPos = ownerPos.add(ownerToThreat.multiply(ESCORT_DISTANCE));

            companion.getNavigation().startMovingTo(interceptPos.x, interceptPos.y, interceptPos.z, 1.3D);
            companion.lookAtEntity(nearestThreat, 30.0F, 30.0F);

            boolean flanking = detectFlankingThreats(threats, owner, companionPos);
            if (flanking) {
                return "escort:alert:flanking_threat";
            }

            double threatDist = Math.sqrt(nearestDist);
            if (threatDist < INTERCEPT_RANGE) {
                return "escort:intercepting:" + nearestThreat.getType().getUntranslatedName();
            }

            return "escort:positioning";
        } catch (Exception e) {
            return "escort:error";
        }
    }

    private boolean detectFlankingThreats(List<HostileEntity> threats, ServerPlayerEntity owner, Vec3d companionPos) {
        if (threats.size() < 2) return false;
        Vec3d ownerPos = owner.getPos();
        Vec3d guardDir = companionPos.subtract(ownerPos).normalize();

        for (HostileEntity hostile : threats) {
            Vec3d threatDir = hostile.getPos().subtract(ownerPos).normalize();
            double dot = guardDir.dotProduct(threatDir);
            if (dot < -0.3D) {
                return true;
            }
        }
        return false;
    }

    public record EscortPlan(boolean shouldReposition, String summaryCode) {
        public static EscortPlan none(String summaryCode) {
            return new EscortPlan(false, summaryCode);
        }
    }
}
