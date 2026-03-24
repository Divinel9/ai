package dev.aicompanion.mod.gather;

final class AnimalParrotCompanion {
    private final ParrotAnimalSpecialist parrotAnimalSpecialist = new ParrotAnimalSpecialist();

    String emitCode(int parrots, int alertRange) {
        return this.parrotAnimalSpecialist.emitCode(parrots, alertRange) + ":role=companion";
    }
}
