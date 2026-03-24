package dev.aicompanion.mod.voice;

import net.minecraft.util.math.Vec3d;

public final class SpatialAudioCalculator {
    static final double MAX_VOICE_DISTANCE = 32.0D;
    static final double FALLOFF_START_DISTANCE = 8.0D;
    static final double MIN_VOLUME = 0.05D;
    static final double PAN_RANGE = 1.0D;
    static final double VOLUME_NEAR_MULTIPLIER = 1.0D;
    static final double VOLUME_FAR_MULTIPLIER = 0.3D;

    public double calculateVolume(double distance) {
        if (distance <= 0.0D) {
            return VOLUME_NEAR_MULTIPLIER;
        }
        if (distance <= FALLOFF_START_DISTANCE) {
            return VOLUME_NEAR_MULTIPLIER;
        }
        if (distance >= MAX_VOICE_DISTANCE) {
            return MIN_VOLUME;
        }
        double progress = (distance - FALLOFF_START_DISTANCE) / (MAX_VOICE_DISTANCE - FALLOFF_START_DISTANCE);
        return Math.max(MIN_VOLUME, VOLUME_NEAR_MULTIPLIER - (progress * (VOLUME_NEAR_MULTIPLIER - MIN_VOLUME)));
    }

    public double calculatePan(Vec3d listenerPos, float listenerYaw, Vec3d sourcePos) {
        if (listenerPos == null || sourcePos == null) {
            return 0.0D;
        }
        Vec3d delta = sourcePos.subtract(listenerPos);
        if (delta.lengthSquared() <= 0.0D) {
            return 0.0D;
        }
        double yawRadians = Math.toRadians(listenerYaw);
        double rightX = -Math.sin(yawRadians);
        double rightZ = Math.cos(yawRadians);
        double rightProjection = (delta.x * rightX) + (delta.z * rightZ);
        double horizontalDistance = Math.max(1.0D, Math.sqrt((delta.x * delta.x) + (delta.z * delta.z)));
        return Math.max(-PAN_RANGE, Math.min(PAN_RANGE, rightProjection / horizontalDistance));
    }

    public double adjustPlaybackVolume(double distance, double baseVolume) {
        double attenuation = calculateVolume(distance);
        double distanceMultiplier = distance <= FALLOFF_START_DISTANCE ? VOLUME_NEAR_MULTIPLIER : VOLUME_FAR_MULTIPLIER + ((attenuation - MIN_VOLUME) * 0.7D);
        return Math.max(MIN_VOLUME, Math.min(1.5D, baseVolume * distanceMultiplier));
    }
}
