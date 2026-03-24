package dev.aicompanion.mod.gather;

final class FarmingSweetBerryFarm {
    String emitCode(int bushes, int berries, boolean foxRisk) {
        return "farm:sweet_berry:bushes=" + Math.max(0, bushes)
            + ":berries=" + Math.max(0, berries)
            + ":fox_risk=" + foxRisk;
    }
}
