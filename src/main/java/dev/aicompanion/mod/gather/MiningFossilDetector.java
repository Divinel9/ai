package dev.aicompanion.mod.gather;

public final class MiningFossilDetector {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = MiningAdvancedSupport.matches(query, "fossil", "bone") || targetY < 32;
        return "gather:mining:fossil_detector:active=" + active + ":depth=" + targetY + ":cave=" + caveOpen;
    }
}
