package dev.aicompanion.mod.gather;

final class AnimalBeeKeeper {
    private final BeeAnimalSpecialist beeAnimalSpecialist = new BeeAnimalSpecialist();

    String emitCode(int bees, int hives, int honey) {
        return this.beeAnimalSpecialist.emitCode(bees, hives, honey) + ":mode=keeper";
    }
}
