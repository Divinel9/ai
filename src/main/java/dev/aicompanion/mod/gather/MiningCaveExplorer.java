package dev.aicompanion.mod.gather;

public final class MiningCaveExplorer {
    public CavePlan plan(int exposedOres, boolean caveVisible, boolean dangerHigh, boolean inNether) {
        String mode = caveVisible ? "explore" : "tunnel";
        if (dangerHigh) {
            mode = "guarded_" + mode;
        }
        String biome = inNether ? "nether" : "overworld";
        int checkpoints = caveVisible ? Math.max(1, exposedOres + 1) : 1;
        String statusCode = "gather:mining:cave:mode=" + mode
            + ":biome=" + biome
            + ":checkpoints=" + checkpoints
            + ":exposed=" + Math.max(0, exposedOres);
        return new CavePlan(mode, biome, checkpoints, statusCode);
    }

    public record CavePlan(String mode, String biome, int checkpoints, String statusCode) {
        public CavePlan {
            mode = mode == null || mode.isBlank() ? "tunnel" : mode;
            biome = biome == null || biome.isBlank() ? "overworld" : biome;
            checkpoints = Math.max(1, checkpoints);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:cave:mode=tunnel:biome=overworld:checkpoints=1:exposed=0"
                : statusCode;
        }
    }
}
