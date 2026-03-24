package dev.aicompanion.mod.gather;

final class FarmingMushroomController {
    String emitCode(String variant, int clusters, int darkSpots) {
        return "farm:mushroom:type=" + (variant == null || variant.isBlank() ? "red" : variant.toLowerCase(java.util.Locale.ROOT))
            + ":clusters=" + Math.max(0, clusters)
            + ":dark=" + Math.max(0, darkSpots);
    }
}
