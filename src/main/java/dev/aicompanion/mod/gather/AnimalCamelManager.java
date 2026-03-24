package dev.aicompanion.mod.gather;

final class AnimalCamelManager {
    String emitCode(int camels, int passengers, boolean caravan) {
        return "animal:camel:camels=" + Math.max(0, camels)
            + ":passengers=" + Math.max(0, passengers)
            + ":caravan=" + caravan;
    }
}
