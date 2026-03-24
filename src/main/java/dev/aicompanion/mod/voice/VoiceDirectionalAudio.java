package dev.aicompanion.mod.voice;

import net.minecraft.util.math.Vec3d;

public final class VoiceDirectionalAudio {
    private final SpatialAudioCalculator spatialAudioCalculator = new SpatialAudioCalculator();

    public DirectionalMix project(Vec3d listenerPos, float listenerYaw, Vec3d sourcePos, double baseVolume) {
        if (listenerPos == null || sourcePos == null) {
            return new DirectionalMix(0.0D, baseVolume, 0.0D, "center");
        }
        double distance = sourcePos.distanceTo(listenerPos);
        double pan = this.spatialAudioCalculator.calculatePan(listenerPos, listenerYaw, sourcePos);
        double volume = this.spatialAudioCalculator.adjustPlaybackVolume(distance, baseVolume);
        String side = Math.abs(pan) < 0.05D ? "center" : pan < 0.0D ? "left" : "right";
        return new DirectionalMix(pan, volume, distance, side);
    }

    public record DirectionalMix(double pan, double volume, double distance, String side) {
    }
}
