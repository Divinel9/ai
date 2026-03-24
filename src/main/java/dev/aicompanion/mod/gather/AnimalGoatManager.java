package dev.aicompanion.mod.gather;

final class AnimalGoatManager {
    String emitCode(int goats, int horns, boolean milkReady) {
        return "animal:goat:goats=" + Math.max(0, goats)
            + ":horns=" + Math.max(0, horns)
            + ":milk_ready=" + milkReady;
    }
}
