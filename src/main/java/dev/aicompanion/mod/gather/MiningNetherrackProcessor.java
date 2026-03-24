package dev.aicompanion.mod.gather;

public final class MiningNetherrackProcessor {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = inNether && MiningAdvancedSupport.matches(query, "netherrack");
        return "gather:mining:netherrack_processor:active=" + active + ":bulk=" + MiningAdvancedSupport.clamp(corridorLength / 5 + 1, 1, 16) + ":lava=" + lavaRisk;
    }
}
