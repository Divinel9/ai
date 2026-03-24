package dev.aicompanion.mod.observation;

import java.util.Map;

public record MobDensityHeatmap(int denseZones, int maxDensity, int averageDensity, String hotspot) {
    public static MobDensityHeatmap generate(Map<String, Integer> densityByZone) {
        Map<String, Integer> safeValues = densityByZone == null ? Map.of() : Map.copyOf(densityByZone);
        int dense = (int) safeValues.values().stream().filter(value -> value != null && value >= 5).count();
        return new MobDensityHeatmap(dense, ObservationRound2Support.maxValue(safeValues), ObservationRound2Support.averageValue(safeValues), ObservationRound2Support.dominantKey(safeValues));
    }

    public String statusCode() {
        return "observation:mob_heatmap:dense_zones=" + this.denseZones + ":max_density=" + this.maxDensity + ":avg_density=" + this.averageDensity + ":hotspot=" + this.hotspot;
    }

    public String summary() {
        return "dense_zones=" + this.denseZones + ",hotspot=" + this.hotspot;
    }
}
