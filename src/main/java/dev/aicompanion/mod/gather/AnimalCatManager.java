package dev.aicompanion.mod.gather;

final class AnimalCatManager {
    private final CatAnimalSpecialist catAnimalSpecialist = new CatAnimalSpecialist();

    String emitCode(int cats, int creeperBuffer) {
        return this.catAnimalSpecialist.emitCode(cats, creeperBuffer) + ":guard=base";
    }
}
