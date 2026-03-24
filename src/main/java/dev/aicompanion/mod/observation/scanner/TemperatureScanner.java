package dev.aicompanion.mod.observation.scanner;

import java.util.List;

public record TemperatureScanner(String band, int heatSources, int score) {
    public static TemperatureScanner scan(List<String> blockIds) {
        List<String> safe = blockIds == null ? List.of() : List.copyOf(blockIds);
        int heatSources = ScannerSurfaceSupport.count(safe, "lava", "fire", "magma", "furnace", "smoker", "blast_furnace", "campfire");
        String band = heatSources >= 4 ? "hot" : (heatSources > 0 ? "temperate" : "cool");
        return new TemperatureScanner(band, heatSources, Math.max(0, Math.min(100, heatSources * 15)));
    }

    public String statusCode() {
        return "observation:scanner:temperature:band=" + this.band + ":heat_sources=" + this.heatSources + ":score=" + this.score;
    }

    public String summary() {
        return "band=" + this.band + ",heat_sources=" + this.heatSources + ",score=" + this.score;
    }
}
