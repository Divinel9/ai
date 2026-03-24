package dev.aicompanion.mod.observation;

import java.util.Map;

public record ResourceDensityHeatmap(int richZones, int maxDensity, int averageDensity, String hotspot) {
    public static ResourceDensityHeatmap generate(Map<String, Integer> densityByZone) {
        Map<String, Integer> safeValues = densityByZone == null ? Map.of() : Map.copyOf(densityByZone);
        int rich = (int) safeValues.values().stream().filter(value -> value != null && value >= 4).count();
        return new ResourceDensityHeatmap(rich, ObservationRound2Support.maxValue(safeValues), ObservationRound2Support.averageValue(safeValues), ObservationRound2Support.dominantKey(safeValues));
    }

    public String statusCode() {
        return "observation:resource_heatmap:rich_zones=" + this.richZones + ":max_density=" + this.maxDensity + ":avg_density=" + this.averageDensity + ":hotspot=" + this.hotspot;
    }

    public String summary() {
        return "rich_zones=" + this.richZones + ",hotspot=" + this.hotspot;
    }
}
