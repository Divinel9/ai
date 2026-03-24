package dev.aicompanion.mod.observation;

import java.util.List;

public record SoundSourceLocator(String dominantSource, int sourceCount, int confidence, int nearestDistance) {
    public static SoundSourceLocator locate(List<String> soundSources, int nearestDistance) {
        List<String> safeSources = soundSources == null ? List.of() : List.copyOf(soundSources);
        int confidence = Math.max(0, Math.min(100, safeSources.size() * 20));
        return new SoundSourceLocator(ObservationRound2Support.dominant(safeSources), safeSources.size(), confidence, Math.max(0, nearestDistance));
    }

    public String statusCode() {
        return "observation:sound_source:dominant=" + this.dominantSource + ":sources=" + this.sourceCount + ":confidence=" + this.confidence + ":nearest=" + this.nearestDistance;
    }

    public String summary() {
        return "dominant=" + this.dominantSource + ",confidence=" + this.confidence;
    }
}
