package dev.aicompanion.mod.gather;

public final class MiningWaterDrainer {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        String action = waterRisk ? (stock > 0 ? "bucket_and_channel" : "block_off") : "clear";
        return "gather:mining:water_drainer:water=" + waterRisk + ":action=" + action + ":utility=" + Math.max(0, stock);
    }
}
