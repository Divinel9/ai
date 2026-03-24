package dev.aicompanion.mod.observation;

import java.util.List;

public record VegetationDensityScanner(String dominantPlant, int density, int treeCount, int cropCount) {
    public static VegetationDensityScanner scan(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int trees = ObservationRound2Support.countMatches(safeBlocks, "_log", "_leaves", "sapling");
        int crops = ObservationRound2Support.countMatches(safeBlocks, "wheat", "carrot", "potato", "beetroot", "melon", "pumpkin");
        int plants = ObservationRound2Support.countMatches(safeBlocks, "grass", "flower", "fern", "bush", "vine", "crop");
        return new VegetationDensityScanner(ObservationRound2Support.dominant(safeBlocks), ObservationRound2Support.density(plants, Math.max(1, safeBlocks.size())), trees, crops);
    }

    public String statusCode() {
        return "observation:vegetation_density:dominant=" + this.dominantPlant + ":density=" + this.density + ":trees=" + this.treeCount + ":crops=" + this.cropCount;
    }

    public String summary() {
        return "density=" + this.density + ",trees=" + this.treeCount + ",crops=" + this.cropCount;
    }
}
