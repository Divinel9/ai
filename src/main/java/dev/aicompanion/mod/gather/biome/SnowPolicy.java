package dev.aicompanion.mod.gather.biome;

public final class SnowPolicy {
    public static final float SNOW_SPEED_MODIFIER = 0.7F;

    private SnowPolicy() {
    }

    public static String getSnowPolicy() {
        return "env:snow:speed=" + SNOW_SPEED_MODIFIER + ":gear=leather_boots:heat=furnace|torch";
    }
}
