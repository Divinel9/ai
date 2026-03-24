package dev.aicompanion.mod.gather;

public final class MiningClayCollector {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = MiningAdvancedSupport.matches(query, "clay");
        return "gather:mining:clay_collector:active=" + active + ":water=" + waterRisk + ":yield=" + MiningAdvancedSupport.grade(oreMatches, exposedMatches);
    }
}
