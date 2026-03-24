package dev.aicompanion.mod.gather.biome;

public final class JunglePolicy {
    public static final float JUNGLE_SCAN_RADIUS_MODIFIER = 0.5F;

    private JunglePolicy() {
    }

    public static String getJunglePolicy() {
        return "env:jungle:scan=" + JUNGLE_SCAN_RADIUS_MODIFIER + ":focus=bamboo|cocoa:caution=ocelot";
    }
}
