package dev.aicompanion.mod.observation.scanner;

import java.util.List;

public record BiomeScanner(int samples, int uniqueBiomes, String dominantBiome, String transition) {
    public static BiomeScanner scan(List<String> biomeIds) {
        List<String> safe = biomeIds == null ? List.of() : List.copyOf(biomeIds);
        String dominant = ScannerSurfaceSupport.dominant(safe);
        String transition = ScannerSurfaceSupport.unique(safe) > 1 ? "mixed" : "stable";
        return new BiomeScanner(safe.size(), ScannerSurfaceSupport.unique(safe), dominant, transition);
    }

    public String statusCode() {
        return "observation:scanner:biome:samples=" + this.samples + ":unique=" + this.uniqueBiomes + ":dominant=" + this.dominantBiome + ":transition=" + this.transition;
    }

    public String summary() {
        return "biome=" + this.dominantBiome + ",unique=" + this.uniqueBiomes + ",transition=" + this.transition;
    }
}
