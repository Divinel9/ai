package dev.aicompanion.mod.gather.biome;

public final class DesertPolicy {
    public static final int DESERT_WATER_PRIORITY = 1;
    private static final String DESERT_BUILD_MATERIAL = "sandstone";

    private DesertPolicy() {
    }

    public static String getDesertPolicy() {
        return "env:desert:priority=water_bucket:" +
            "rank=" + DESERT_WATER_PRIORITY +
            ":avoid=cactus:build=" + DESERT_BUILD_MATERIAL;
    }
}
