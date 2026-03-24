package dev.aicompanion.mod.gather;

public final class MiningGravelProcessor {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        String mode = gravelRisk ? (stock > 0 ? "screen_and_store" : "drop_excess") : "idle";
        return "gather:mining:gravel_processor:mode=" + mode + ":gravel=" + gravelRisk + ":stock=" + stock;
    }
}
