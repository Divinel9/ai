package dev.aicompanion.mod.observation;

import java.util.Map;

public record SpawnableAreaDetector(int spawnableZones, int maxSpawnRisk, int averageLight, String hotspot) {
    public static SpawnableAreaDetector detect(Map<String, Integer> lightByZone) {
        Map<String, Integer> safeValues = lightByZone == null ? Map.of() : Map.copyOf(lightByZone);
        int spawnable = (int) safeValues.values().stream().filter(value -> value != null && value <= 0).count();
        int risk = Math.max(0, Math.min(100, spawnable * 15));
        return new SpawnableAreaDetector(spawnable, risk, ObservationRound2Support.averageValue(safeValues), ObservationRound2Support.dominantKey(safeValues));
    }

    public String statusCode() {
        return "observation:spawnable_area:zones=" + this.spawnableZones + ":max_risk=" + this.maxSpawnRisk + ":avg_light=" + this.averageLight + ":hotspot=" + this.hotspot;
    }

    public String summary() {
        return "zones=" + this.spawnableZones + ",max_risk=" + this.maxSpawnRisk;
    }
}
