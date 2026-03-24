package dev.aicompanion.mod.gather;

final class FarmingBeehiveManager {
    String emitCode(int hives, int bees, int pollinatedRows) {
        return "farm:beehive:hives=" + Math.max(0, hives)
            + ":bees=" + Math.max(0, bees)
            + ":pollinated=" + Math.max(0, pollinatedRows)
            + ":mode=" + (bees >= hives * 2 ? "boost" : "breed");
    }
}
