package dev.aicompanion.mod.gather;

public final class MiningBedrockMapper {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean mapped = targetY <= 8;
        return "gather:mining:bedrock_mapper:mapped=" + mapped + ":target_y=" + targetY + ":nether=" + inNether;
    }
}
