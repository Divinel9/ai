package dev.aicompanion.mod.gather;

final class AnimalFoxInteraction {
    private final FoxAnimalSpecialist foxAnimalSpecialist = new FoxAnimalSpecialist();

    String emitCode(int foxes, int collected) {
        return this.foxAnimalSpecialist.emitCode(foxes, collected) + ":interaction=trusted";
    }
}
