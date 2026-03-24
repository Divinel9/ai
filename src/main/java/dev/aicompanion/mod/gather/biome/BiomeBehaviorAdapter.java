package dev.aicompanion.mod.gather.biome;

public final class BiomeBehaviorAdapter {
    private BiomeBehaviorAdapter() {
    }

    public static String adaptToBiome(String biomeId) {
        String normalized = biomeId == null ? "other" : biomeId.toLowerCase(java.util.Locale.ROOT);
        return switch (normalized) {
            case "desert" -> DesertPolicy.getDesertPolicy();
            case "jungle" -> JunglePolicy.getJunglePolicy();
            case "snow" -> SnowPolicy.getSnowPolicy();
            case "nether" -> NetherPolicy.getNetherPolicy();
            case "end" -> EndPolicy.getEndPolicy();
            default -> "env:biome:policy=normal:focus=general";
        };
    }
}
