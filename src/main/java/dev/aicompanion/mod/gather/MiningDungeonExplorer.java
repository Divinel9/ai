package dev.aicompanion.mod.gather;

public final class MiningDungeonExplorer {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = MiningAdvancedSupport.matches(query, "dungeon", "spawner") || exposedMatches >= 2;
        return "gather:mining:dungeon_explorer:active=" + active + ":loot_bias=" + MiningAdvancedSupport.grade(exposedMatches, stock) + ":risk=" + (lavaRisk || gravelRisk);
    }
}
