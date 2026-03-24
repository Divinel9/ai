package dev.aicompanion.mod.gather;

public final class MiningGemDetector {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = MiningAdvancedSupport.matches(query, "diamond", "emerald", "amethyst", "gem");
        return "gather:mining:gem_detector:active=" + active + ":matches=" + oreMatches + ":grade=" + MiningAdvancedSupport.grade(oreMatches, exposedMatches);
    }
}
