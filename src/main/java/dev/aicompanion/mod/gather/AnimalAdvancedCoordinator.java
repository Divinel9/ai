package dev.aicompanion.mod.gather;

final class AnimalAdvancedCoordinator {
    private final AnimalSkillTrainer animalSkillTrainer = new AnimalSkillTrainer();
    private final AnimalMountPreparation animalMountPreparation = new AnimalMountPreparation();
    private final AnimalProductHarvester animalProductHarvester = new AnimalProductHarvester();
    private final AnimalPopulationModel animalPopulationModel = new AnimalPopulationModel();
    private final AnimalNamingSystem animalNamingSystem = new AnimalNamingSystem();

    String mountCode(String animalId, String skillType, int tameProgress, int sessions) {
        this.animalSkillTrainer.trainAnimal(animalId, skillType, sessions);
        return this.animalMountPreparation.emitCode(animalId, this.animalMountPreparation.prepareMounting(animalId, tameProgress))
            + ":training=" + this.animalSkillTrainer.emitCode(animalId, skillType);
    }

    String nameCode(String animalId, String name) {
        this.animalNamingSystem.assignName(animalId, name);
        return this.animalNamingSystem.emitCode(animalId) + ":name=" + GatherStringSupport.normalize(name, "animal");
    }

    String collectorCode(String productType, int count) {
        return this.animalProductHarvester.emitHarvestCode(productType, count);
    }

    String breedingCode(String animalType, int currentCount, int breedingPairs, int deathRate, int ticks) {
        int predicted = this.animalPopulationModel.predictPopulation(currentCount, breedingPairs, deathRate, ticks);
        return this.animalPopulationModel.emitCode(animalType, predicted, ticks);
    }
}
