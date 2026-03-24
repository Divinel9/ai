package dev.aicompanion.mod.gather;

final class FarmingObsidianFarm {
    String emitCode(int lavaSources, int waterSources, int obsidian) {
        return "farm:obsidian:lava=" + Math.max(0, lavaSources)
            + ":water=" + Math.max(0, waterSources)
            + ":obsidian=" + Math.max(0, obsidian)
            + ":stable=" + (lavaSources > 0 && waterSources > 0);
    }
}
