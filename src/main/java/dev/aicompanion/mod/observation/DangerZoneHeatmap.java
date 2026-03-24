package dev.aicompanion.mod.observation;

import java.util.Map;

public record DangerZoneHeatmap(int criticalZones, int maxDanger, int averageDanger, String hotspot) {
    public static DangerZoneHeatmap generate(Map<String, Integer> dangerByZone) {
        Map<String, Integer> safeValues = dangerByZone == null ? Map.of() : Map.copyOf(dangerByZone);
        int critical = (int) safeValues.values().stream().filter(value -> value != null && value >= 70).count();
        return new DangerZoneHeatmap(critical, ObservationRound2Support.maxValue(safeValues), ObservationRound2Support.averageValue(safeValues), ObservationRound2Support.dominantKey(safeValues));
    }

    public String statusCode() {
        return "observation:danger_heatmap:critical_zones=" + this.criticalZones + ":max_danger=" + this.maxDanger + ":avg_danger=" + this.averageDanger + ":hotspot=" + this.hotspot;
    }

    public String summary() {
        return "critical_zones=" + this.criticalZones + ",hotspot=" + this.hotspot;
    }
}
