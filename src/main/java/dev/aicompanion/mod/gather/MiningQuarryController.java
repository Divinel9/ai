package dev.aicompanion.mod.gather;

public final class MiningQuarryController {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = MiningAdvancedSupport.matches(query, "stone", "sand", "gravel", "quarry");
        int benches = MiningAdvancedSupport.clamp(Math.max(1, corridorLength / 6), 1, 8);
        return "gather:mining:quarry:active=" + active + ":benches=" + benches + ":grade=" + MiningAdvancedSupport.grade(oreMatches, exposedMatches);
    }
}
