package dev.aicompanion.mod.gather;

final class FarmingTorchPlacer {
    String emitCode(int darkSpots, int fieldArea) {
        int torches = Math.max(0, darkSpots) == 0 ? 0 : Math.max(1, (int) Math.ceil(Math.max(1, fieldArea) / 49.0D));
        return "farm:torch_placer:dark_spots=" + Math.max(0, darkSpots)
            + ":torches=" + torches
            + ":field=" + Math.max(0, fieldArea);
    }
}
