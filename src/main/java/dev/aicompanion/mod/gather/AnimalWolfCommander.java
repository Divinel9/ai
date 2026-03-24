package dev.aicompanion.mod.gather;

final class AnimalWolfCommander {
    private final WolfAnimalSpecialist wolfAnimalSpecialist = new WolfAnimalSpecialist();

    String emitCode(int wolves, int escortRange) {
        return this.wolfAnimalSpecialist.emitCode(wolves, escortRange) + ":command=escort";
    }
}
