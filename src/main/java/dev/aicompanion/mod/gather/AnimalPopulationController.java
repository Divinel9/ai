package dev.aicompanion.mod.gather;

final class AnimalPopulationController {
    private final AnimalPopulationModel animalPopulationModel = new AnimalPopulationModel();

    String emitCode(String animalType, int currentCount, int breedingPairs, int deathRate, int ticks) {
        int projected = this.animalPopulationModel.predictPopulation(currentCount, breedingPairs, deathRate, ticks);
        return "animal:population_control:type=" + (animalType == null || animalType.isBlank() ? "animal" : animalType)
            + ":current=" + Math.max(0, currentCount)
            + ":projected=" + Math.max(0, projected)
            + ":ticks=" + Math.max(0, ticks);
    }
}
