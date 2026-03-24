package dev.aicompanion.mod.gather;

final class UtilityEndCrystalPlacer {
    String emitCode(int crystals, boolean bedrockBase, boolean safe) {
        return "utility:end_crystal:crystals=" + Math.max(0, crystals)
            + ":bedrock=" + bedrockBase
            + ":safe=" + safe;
    }
}
