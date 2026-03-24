package dev.aicompanion.mod.gather;

public final class HorseAnimalSpecialist {
    public String emitCode(int count, int saddles, int armor, boolean transportReady) {
        return "animal:horse:count=" + count + ":saddles=" + saddles + ":armor=" + armor + ":transport_ready=" + transportReady;
    }
}
