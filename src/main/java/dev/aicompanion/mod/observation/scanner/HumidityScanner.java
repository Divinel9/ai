package dev.aicompanion.mod.observation.scanner;

import java.util.List;

public record HumidityScanner(String band, int waterSources, int score) {
    public static HumidityScanner scan(List<String> blockIds) {
        List<String> safe = blockIds == null ? List.of() : List.copyOf(blockIds);
        int waterSources = ScannerSurfaceSupport.count(safe, "water", "kelp", "seagrass", "mud", "clay");
        String band = waterSources >= 6 ? "wet" : (waterSources >= 2 ? "damp" : "dry");
        return new HumidityScanner(band, waterSources, Math.max(0, Math.min(100, waterSources * 12)));
    }

    public String statusCode() {
        return "observation:scanner:humidity:band=" + this.band + ":water_sources=" + this.waterSources + ":score=" + this.score;
    }

    public String summary() {
        return "band=" + this.band + ",water_sources=" + this.waterSources + ",score=" + this.score;
    }
}
