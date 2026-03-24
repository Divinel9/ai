package dev.aicompanion.mod.gather;

final class MushroomFarmSystem {
    record MushroomReport(boolean darkEnough, boolean hasMycelium) {}

    MushroomReport inspect(int lightLevel, boolean hasMycelium) {
        return new MushroomReport(lightLevel <= 12, hasMycelium);
    }

    String emitCode(MushroomReport report) {
        MushroomReport normalized = report == null ? new MushroomReport(false, false) : report;
        return "farm:mushroom:dark=" + normalized.darkEnough() + ":mycelium=" + normalized.hasMycelium();
    }
}
