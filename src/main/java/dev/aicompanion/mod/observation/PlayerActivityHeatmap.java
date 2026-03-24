package dev.aicompanion.mod.observation;

import java.util.Map;

public record PlayerActivityHeatmap(int activeZones, int maxActivity, int averageActivity, String hotspot) {
    public static PlayerActivityHeatmap generate(Map<String, Integer> activityByZone) {
        Map<String, Integer> safeValues = activityByZone == null ? Map.of() : Map.copyOf(activityByZone);
        int active = (int) safeValues.values().stream().filter(value -> value != null && value >= 3).count();
        return new PlayerActivityHeatmap(active, ObservationRound2Support.maxValue(safeValues), ObservationRound2Support.averageValue(safeValues), ObservationRound2Support.dominantKey(safeValues));
    }

    public String statusCode() {
        return "observation:player_heatmap:active_zones=" + this.activeZones + ":max_activity=" + this.maxActivity + ":avg_activity=" + this.averageActivity + ":hotspot=" + this.hotspot;
    }

    public String summary() {
        return "active_zones=" + this.activeZones + ",hotspot=" + this.hotspot;
    }
}
