package dev.aicompanion.mod.observation;

public record FogDensityMeasurer(int fogDensity, int horizonBlocks, int cavePenalty, String severity) {
    public static FogDensityMeasurer measure(int horizonBlocks, int cavePenalty) {
        int density = Math.max(0, Math.min(100, 100 - horizonBlocks * 4 + cavePenalty));
        String severity = density >= 70 ? "dense" : (density >= 35 ? "medium" : "light");
        return new FogDensityMeasurer(density, Math.max(0, horizonBlocks), Math.max(0, cavePenalty), severity);
    }

    public String statusCode() {
        return "observation:fog_density:density=" + this.fogDensity + ":horizon=" + this.horizonBlocks + ":cave_penalty=" + this.cavePenalty + ":severity=" + this.severity;
    }

    public String summary() {
        return "density=" + this.fogDensity + ",severity=" + this.severity;
    }
}
