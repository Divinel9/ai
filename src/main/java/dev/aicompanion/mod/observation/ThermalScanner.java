package dev.aicompanion.mod.observation;

import java.util.List;

public record ThermalScanner(String dominantHeatSource, int heatSources, int ambientHeat, int hazardLevel) {
    public static ThermalScanner scan(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int lava = ObservationRound2Support.countMatches(safeBlocks, "lava", "magma");
        int furnaces = ObservationRound2Support.countMatches(safeBlocks, "furnace", "smoker", "blast_furnace", "campfire");
        int total = lava + furnaces;
        int ambient = Math.max(0, Math.min(100, total * 10));
        int hazard = Math.max(0, Math.min(100, lava * 20 + furnaces * 8));
        String dominant = lava >= furnaces ? "lava" : "furnace";
        return new ThermalScanner(dominant, total, ambient, hazard);
    }

    public String statusCode() {
        return "observation:thermal_scan:dominant=" + this.dominantHeatSource + ":sources=" + this.heatSources + ":ambient=" + this.ambientHeat + ":hazard=" + this.hazardLevel;
    }

    public String summary() {
        return "dominant=" + this.dominantHeatSource + ",hazard=" + this.hazardLevel;
    }
}
