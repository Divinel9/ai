package dev.aicompanion.mod.gather;

public final class MiningAncientDebrisFinder {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = inNether && (MiningAdvancedSupport.matches(query, "debris", "netherite") || targetY <= 20);
        return "gather:mining:ancient_debris:active=" + active + ":target_y=" + targetY + ":lava=" + lavaRisk;
    }
}
