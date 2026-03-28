package dev.aicompanion.mod.entity;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Where the companion looks.
 * Targets: player, threat, interesting block, sky.
 * Smooth head tracking with interpolation.
 */
public final class CompanionGazeController {

    public enum GazeTarget {
        NONE, PLAYER, THREAT, BLOCK, SKY
    }

    private static final float MAX_TURN_SPEED = 6.0F;
    private static final int GAZE_HOLD_TICKS = 40;

    private GazeTarget target = GazeTarget.NONE;
    private Vec3d lookPos;
    private int holdTicks;

    public void lookAtEntity(Entity entity, GazeTarget type) {
        try {
            if (entity == null || !entity.isAlive()) return;
            this.target = type != null ? type : GazeTarget.NONE;
            this.lookPos = entity.getEyePos();
            this.holdTicks = GAZE_HOLD_TICKS;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionGazeController] Swallowed exception", ignored); // safety
        }
    }

    public void lookAtPosition(Vec3d pos, GazeTarget type) {
        try {
            if (pos == null) return;
            this.target = type != null ? type : GazeTarget.BLOCK;
            this.lookPos = pos;
            this.holdTicks = GAZE_HOLD_TICKS;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionGazeController] Swallowed exception", ignored); // safety
        }
    }

    public void lookAtSky() {
        this.target = GazeTarget.SKY;
        this.lookPos = null;
        this.holdTicks = GAZE_HOLD_TICKS;
    }

    public void tick(CompanionEntity companion) {
        try {
            if (this.holdTicks > 0) {
                this.holdTicks--;
                if (this.lookPos != null) {
                    smoothLookAt(companion, this.lookPos);
                } else if (this.target == GazeTarget.SKY) {
                    float targetPitch = -60.0F;
                    float currentPitch = companion.getPitch();
                    companion.setPitch(smoothAngle(currentPitch, targetPitch, MAX_TURN_SPEED));
                }
            }
            if (this.holdTicks <= 0) {
                this.target = GazeTarget.NONE;
                this.lookPos = null;
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[CompanionGazeController] Swallowed exception", ignored); // safety
        }
    }

    private void smoothLookAt(CompanionEntity companion, Vec3d pos) {
        double dx = pos.x - companion.getX();
        double dz = pos.z - companion.getZ();
        double dy = pos.y - companion.getEyeY();
        double hDist = Math.sqrt(dx * dx + dz * dz);

        float targetYaw = (float) (MathHelper.atan2(-dx, dz) * (180.0 / Math.PI));
        float targetPitch = (float) (-(MathHelper.atan2(dy, hDist) * (180.0 / Math.PI)));

        companion.headYaw = smoothAngle(companion.headYaw, targetYaw, MAX_TURN_SPEED);
        companion.setPitch(smoothAngle(companion.getPitch(), targetPitch, MAX_TURN_SPEED * 0.5F));
    }

    private static float smoothAngle(float current, float target, float maxStep) {
        float diff = MathHelper.wrapDegrees(target - current);
        return current + MathHelper.clamp(diff, -maxStep, maxStep);
    }

    public GazeTarget currentTarget() {
        return this.target;
    }

    public boolean isActive() {
        return this.holdTicks > 0 && this.target != GazeTarget.NONE;
    }

    public String statusCode() {
        return "gaze:target=" + this.target.name().toLowerCase(Locale.ROOT)
                + ",hold=" + this.holdTicks;
    }
}
