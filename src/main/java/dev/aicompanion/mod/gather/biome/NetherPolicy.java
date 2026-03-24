package dev.aicompanion.mod.gather.biome;

public final class NetherPolicy {
    public static final boolean NETHER_FIRE_RESISTANCE_REQUIRED = true;

    private NetherPolicy() {
    }

    public static String getNetherPolicy() {
        return "env:nether:need_fire_resistance=" + NETHER_FIRE_RESISTANCE_REQUIRED + ":avoid=lava_lake:threat=ghast|piglin";
    }
}
