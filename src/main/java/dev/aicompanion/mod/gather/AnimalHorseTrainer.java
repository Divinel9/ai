package dev.aicompanion.mod.gather;

final class AnimalHorseTrainer {
    private final AnimalSkillTrainer animalSkillTrainer = new AnimalSkillTrainer();
    private final AnimalMountPreparation animalMountPreparation = new AnimalMountPreparation();

    String emitCode(String horseId, int tameProgress, int sessions) {
        this.animalSkillTrainer.trainAnimal(horseId, "ride", sessions);
        return this.animalMountPreparation.emitCode(horseId, this.animalMountPreparation.prepareMounting(horseId, tameProgress))
            + ":training=" + this.animalSkillTrainer.emitCode(horseId, "ride");
    }
}
