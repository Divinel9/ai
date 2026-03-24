package dev.aicompanion.mod.observation;

import java.util.Map;

public record LightDeficiencyMapper(int darkZones, int darkestLevel, int averageLight, String darkestZone) {
    public static LightDeficiencyMapper map(Map<String, Integer> lightByZone) {
        Map<String, Integer> safeValues = lightByZone == null ? Map.of() : Map.copyOf(lightByZone);
        int dark = (int) safeValues.values().stream().filter(value -> value != null && value <= 7).count();
        int darkest = safeValues.values().stream().filter(value -> value != null).mapToInt(Integer::intValue).min().orElse(15);
        return new LightDeficiencyMapper(dark, darkest, ObservationRound2Support.averageValue(safeValues), ObservationRound2Support.dominantKey(safeValues));
    }

    public String statusCode() {
        return "observation:light_deficiency:dark_zones=" + this.darkZones + ":darkest=" + this.darkestLevel + ":avg_light=" + this.averageLight + ":darkest_zone=" + this.darkestZone;
    }

    public String summary() {
        return "dark_zones=" + this.darkZones + ",darkest=" + this.darkestLevel;
    }
}
