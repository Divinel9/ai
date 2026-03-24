package dev.aicompanion.mod.observation.scanner;

import java.util.List;
import java.util.Map;

public record LightScanner(int minimumLight, int averageLight, int darkSpots) {
    public static LightScanner scan(Map<?, Integer> lightMap) {
        List<Integer> values = lightMap == null ? List.of() : lightMap.values().stream().filter(value -> value != null).toList();
        int dark = (int) values.stream().filter(value -> value < 8).count();
        return new LightScanner(ScannerSurfaceSupport.min(values), ScannerSurfaceSupport.average(values), dark);
    }

    public String statusCode() {
        return "observation:scanner:light:min=" + this.minimumLight + ":avg=" + this.averageLight + ":dark_spots=" + this.darkSpots;
    }

    public String summary() {
        return "min=" + this.minimumLight + ",avg=" + this.averageLight + ",dark=" + this.darkSpots;
    }
}
