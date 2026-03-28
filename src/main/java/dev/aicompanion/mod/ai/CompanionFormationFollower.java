package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Formation following.
 * Walk beside player, slightly behind, mirror player direction.
 */
public final class CompanionFormationFollower {

    public enum Formation {
        BESIDE_LEFT(-90.0F, 2.5),
        BESIDE_RIGHT(90.0F, 2.5),
        BEHIND(180.0F, 3.0),
        BEHIND_LEFT(-135.0F, 3.0),
        BEHIND_RIGHT(135.0F, 3.0);

        private final float angleOffset;
        private final double distance;

        Formation(float angleOffset, double distance) {
            this.angleOffset = angleOffset;
            this.distance = distance;
        }

        public float angleOffset() {
            return this.angleOffset;
        }

        public double distance() {
            return this.distance;
        }
    }

    private static final int UPDATE_INTERVAL = 10;

    private Formation formation = Formation.BEHIND_LEFT;
    private int updateCooldown;

    public void setFormation(Formation formation) {
        if (formation != null) this.formation = formation;
    }

    public void tick(CompanionEntity companion) {
        try {
            if (this.updateCooldown > 0) {
                this.updateCooldown--;
                return;
            }

            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return;

            Vec3d targetPos = computeFormationPosition(owner);
            double distSq = companion.getPos().squaredDistanceTo(targetPos);

            if (distSq > 1.5 * 1.5) {
                double speed = distSq > 6.0 * 6.0 ? 1.0 : 0.7;
                companion.getNavigation().startMovingTo(targetPos.x, targetPos.y, targetPos.z, speed);
            }

            this.updateCooldown = UPDATE_INTERVAL;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionFormationFollower] Swallowed exception", ignored); // safety
        }
    }

    private Vec3d computeFormationPosition(ServerPlayerEntity owner) {
        float yaw = owner.getYaw() + this.formation.angleOffset();
        float rad = yaw * ((float) Math.PI / 180.0F);
        double offsetX = -MathHelper.sin(rad) * this.formation.distance();
        double offsetZ = MathHelper.cos(rad) * this.formation.distance();
        return owner.getPos().add(offsetX, 0, offsetZ);
    }

    public Formation formation() {
        return this.formation;
    }

    public String statusCode() {
        return "formation:type=" + this.formation.name().toLowerCase(Locale.ROOT)
                + ",cooldown=" + this.updateCooldown;
    }
}
