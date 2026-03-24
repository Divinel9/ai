package dev.aicompanion.mod.gather;

public final class SheepAnimalSpecialist {
    public String emitCode(int count, int wool, boolean shearReady) {
        return "animal:sheep:count=" + count + ":wool=" + wool + ":shear_ready=" + shearReady;
    }
}
