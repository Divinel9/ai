package dev.aicompanion.mod.gather;

public final class MiningObsidianSpecialist {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = MiningAdvancedSupport.matches(query, "obsidian") || lavaRisk;
        return "gather:mining:obsidian_specialist:active=" + active + ":cooling=" + waterRisk + ":stock=" + stock;
    }
}
