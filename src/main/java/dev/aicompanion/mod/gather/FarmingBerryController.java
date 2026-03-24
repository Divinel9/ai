package dev.aicompanion.mod.gather;

final class FarmingBerryController {
    String emitCode(int berries, int bushes, boolean foxRisk) {
        return "farm:berry:berries=" + Math.max(0, berries)
            + ":bushes=" + Math.max(0, bushes)
            + ":fox_risk=" + foxRisk;
    }
}
