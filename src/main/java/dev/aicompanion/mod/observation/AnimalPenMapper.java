package dev.aicompanion.mod.observation;

import java.util.Map;

public record AnimalPenMapper(int pens, int occupiedPens, int averagePopulation, String dominantAnimal) {
    public static AnimalPenMapper map(Map<String, Integer> animalCounts) {
        Map<String, Integer> safeValues = animalCounts == null ? Map.of() : Map.copyOf(animalCounts);
        int pens = safeValues.size();
        int occupied = (int) safeValues.values().stream().filter(value -> value != null && value > 0).count();
        return new AnimalPenMapper(pens, occupied, ObservationRound2Support.averageValue(safeValues), ObservationRound2Support.dominantKey(safeValues));
    }

    public String statusCode() {
        return "observation:animal_pen:pens=" + this.pens + ":occupied=" + this.occupiedPens + ":avg_population=" + this.averagePopulation + ":dominant_animal=" + this.dominantAnimal;
    }

    public String summary() {
        return "pens=" + this.pens + ",occupied=" + this.occupiedPens;
    }
}
