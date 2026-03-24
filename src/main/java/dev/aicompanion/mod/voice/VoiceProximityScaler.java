package dev.aicompanion.mod.voice;

public final class VoiceProximityScaler {
    private final SpatialAudioCalculator spatialAudioCalculator = new SpatialAudioCalculator();

    public ProximityMix scale(double distance, double baseVolume) {
        double volume = this.spatialAudioCalculator.adjustPlaybackVolume(distance, baseVolume);
        return new ProximityMix(volume, distance <= 8.0D ? "near" : distance <= 20.0D ? "mid" : "far");
    }

    public record ProximityMix(double volume, String band) {
    }
}
