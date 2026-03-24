package dev.aicompanion.mod.observation;

import java.util.Map;

public record WaterSourceMapper(int sources, int cleanSources, int averageOutput, String dominantSource) {
    public static WaterSourceMapper map(Map<String, Integer> waterSources) {
        Map<String, Integer> safeValues = waterSources == null ? Map.of() : Map.copyOf(waterSources);
        int clean = (int) safeValues.values().stream().filter(value -> value != null && value >= 2).count();
        return new WaterSourceMapper(safeValues.size(), clean, ObservationRound2Support.averageValue(safeValues), ObservationRound2Support.dominantKey(safeValues));
    }

    public String statusCode() {
        return "observation:water_source:sources=" + this.sources + ":clean=" + this.cleanSources + ":avg_output=" + this.averageOutput + ":dominant=" + this.dominantSource;
    }

    public String summary() {
        return "sources=" + this.sources + ",clean=" + this.cleanSources;
    }
}
