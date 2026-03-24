package dev.aicompanion.mod.gather;

public final class MiningGeodeDetector {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = MiningAdvancedSupport.matches(query, "amethyst", "geode") || (caveOpen && targetY < 48);
        return "gather:mining:geode_detector:active=" + active + ":exposed=" + exposedMatches + ":depth=" + targetY;
    }
}
