package dev.aicompanion.mod.observation;

import java.util.List;

public record BiomeTransitionDetector(String fromBiome, String toBiome, int boundarySharpness, int sampleCount) {
    public static BiomeTransitionDetector detect(List<String> biomeSamples) {
        List<String> safeSamples = biomeSamples == null ? List.of() : List.copyOf(biomeSamples);
        String from = safeSamples.isEmpty() ? "none" : ObservationRound2Support.normalize(safeSamples.get(0));
        String to = safeSamples.size() < 2 ? from : ObservationRound2Support.normalize(safeSamples.get(safeSamples.size() - 1));
        int sharpness = from.equals(to) ? 0 : Math.max(10, ObservationRound2Support.density(ObservationRound2Support.countMatches(safeSamples, to), Math.max(1, safeSamples.size())));
        return new BiomeTransitionDetector(from, to, sharpness, safeSamples.size());
    }

    public String statusCode() {
        return "observation:biome_transition:from=" + this.fromBiome + ":to=" + this.toBiome + ":sharpness=" + this.boundarySharpness + ":samples=" + this.sampleCount;
    }

    public String summary() {
        return "from=" + this.fromBiome + ",to=" + this.toBiome + ",sharpness=" + this.boundarySharpness;
    }
}
