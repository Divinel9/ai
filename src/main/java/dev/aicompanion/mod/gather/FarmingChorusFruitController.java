package dev.aicompanion.mod.gather;

final class FarmingChorusFruitController {
    String emitCode(int plants, int fruit, boolean anchored) {
        return "farm:chorus:plants=" + Math.max(0, plants)
            + ":fruit=" + Math.max(0, fruit)
            + ":anchored=" + anchored
            + ":mode=" + (fruit > 0 ? "harvest" : "expand");
    }
}
