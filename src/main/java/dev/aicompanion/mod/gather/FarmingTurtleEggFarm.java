package dev.aicompanion.mod.gather;

final class FarmingTurtleEggFarm {
    String emitCode(int nests, int eggs, boolean guarded) {
        return "farm:turtle_egg:nests=" + Math.max(0, nests)
            + ":eggs=" + Math.max(0, eggs)
            + ":guarded=" + guarded;
    }
}
