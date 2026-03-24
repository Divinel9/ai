package dev.aicompanion.mod.observation.player;

import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

public final class EntityMovementAnalyzer {
    public static final int MOVEMENT_SAMPLE_TICKS = 60;

    public MovementPattern analyzeMovement(LivingEntity entity, int sampleTicks) {
        if (entity == null) {
            return new MovementPattern(MovementType.STATIONARY, 0.0D);
        }
        double speed = entity.getVelocity().horizontalLength();
        MovementType type = speed <= 0.02D ? MovementType.STATIONARY : speed >= 0.25D ? MovementType.APPROACHING : MovementType.WANDERING;
        return new MovementPattern(type, Math.min(1.0D, speed));
    }

    static MovementPattern analyzeMovement(List<Vec3d> samples) {
        if (samples == null || samples.size() < 2) {
            return new MovementPattern(MovementType.STATIONARY, 0.0D);
        }
        double totalDistance = 0.0D;
        int directionalChanges = 0;
        Vec3d previousDelta = null;
        for (int i = 1; i < samples.size(); i++) {
            Vec3d currentDelta = samples.get(i).subtract(samples.get(i - 1));
            totalDistance += currentDelta.length();
            if (previousDelta != null && currentDelta.dotProduct(previousDelta) < 0.0D) {
                directionalChanges++;
            }
            previousDelta = currentDelta;
        }
        double averageSpeed = totalDistance / Math.max(1, samples.size() - 1);
        if (averageSpeed <= 0.05D) {
            return new MovementPattern(MovementType.STATIONARY, averageSpeed);
        }
        if (directionalChanges == 0) {
            return new MovementPattern(MovementType.APPROACHING, averageSpeed);
        }
        if (directionalChanges >= 2) {
            return new MovementPattern(MovementType.WANDERING, averageSpeed);
        }
        return new MovementPattern(MovementType.PATROLLING, averageSpeed);
    }

    public enum MovementType {
        PATROLLING,
        APPROACHING,
        FLEEING,
        STATIONARY,
        WANDERING
    }

    public record MovementPattern(MovementType type, double speed) {
        public MovementPattern {
            type = type == null ? MovementType.STATIONARY : type;
            speed = Math.max(0.0D, speed);
        }
    }
}
