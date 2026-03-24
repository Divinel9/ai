package dev.aicompanion.mod.observation;

import java.util.List;

public record BuildingFootprintMapper(int structures, int averageFootprint, int enclosedAreas, String dominantShape) {
    public static BuildingFootprintMapper map(List<Integer> footprints, int enclosedAreas, String dominantShape) {
        List<Integer> safeFootprints = footprints == null ? List.of() : List.copyOf(footprints);
        return new BuildingFootprintMapper(safeFootprints.size(), ObservationRound2Support.average(safeFootprints), Math.max(0, enclosedAreas), ObservationRound2Support.normalize(dominantShape));
    }

    public String statusCode() {
        return "observation:building_footprint:structures=" + this.structures + ":avg_footprint=" + this.averageFootprint + ":enclosed=" + this.enclosedAreas + ":shape=" + this.dominantShape;
    }

    public String summary() {
        return "structures=" + this.structures + ",avg_footprint=" + this.averageFootprint;
    }
}
