package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.MathHelper;
import java.util.Comparator;

/**
 * 자연스러운 머리 추적. 가장 관심 있는 대상을 바라봄.
 * 우선순위: 적 > 플레이어 > 동물 > 없으면 정면
 */
public final class HeadTrackingController {
    private static final double TRACKING_RANGE = 12.0;
    private static final float MAX_HEAD_TURN_PER_TICK = 8.0F;
    private static final int RETARGET_INTERVAL = 20;

    private Entity trackTarget;
    private int retargetCooldown;

    public void tick(CompanionEntity companion) {
        if (this.retargetCooldown > 0) {
            this.retargetCooldown--;
        } else {
            this.trackTarget = findBestTarget(companion);
            this.retargetCooldown = RETARGET_INTERVAL;
        }

        if (this.trackTarget != null && !this.trackTarget.isRemoved() && this.trackTarget.isAlive()) {
            smoothLookAt(companion, this.trackTarget);
        } else if (this.trackTarget != null && (this.trackTarget.isRemoved() || !this.trackTarget.isAlive())) {
            // Target invalidated before retarget interval — clear immediately
            this.trackTarget = null;
        }
    }

    private Entity findBestTarget(CompanionEntity companion) {
        Entity hostile = companion.getWorld().getOtherEntities(
            companion,
            companion.getBoundingBox().expand(TRACKING_RANGE),
            e -> e instanceof HostileEntity && e.isAlive()
        ).stream().min(Comparator.comparingDouble(companion::squaredDistanceTo)).orElse(null);

        if (hostile != null) return hostile;

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null && companion.squaredDistanceTo(owner) < TRACKING_RANGE * TRACKING_RANGE) {
            return owner;
        }

        return null;
    }

    private void smoothLookAt(CompanionEntity companion, Entity target) {
        double dx = target.getX() - companion.getX();
        double dz = target.getZ() - companion.getZ();
        double dy = target.getEyeY() - companion.getEyeY();
        double horizontalDist = Math.sqrt(dx * dx + dz * dz);

        float targetYaw = (float)(MathHelper.atan2(-dx, dz) * (180.0 / Math.PI));
        float targetPitch = (float)(-(MathHelper.atan2(dy, horizontalDist) * (180.0 / Math.PI)));

        companion.headYaw = smoothAngle(companion.headYaw, targetYaw, MAX_HEAD_TURN_PER_TICK);
        companion.setPitch(smoothAngle(companion.getPitch(), targetPitch, MAX_HEAD_TURN_PER_TICK * 0.5F));
    }

    private static float smoothAngle(float current, float target, float maxStep) {
        float diff = MathHelper.wrapDegrees(target - current);
        return current + MathHelper.clamp(diff, -maxStep, maxStep);
    }
}
