package dev.aicompanion.mod.gather.environment;

public final class OceanBehavior {
    public static final int OCEAN_SCAN_DEPTH = 30;

    private OceanBehavior() {
    }

    public static String adaptToOcean(boolean hasBoat, int depth) {
        return hasBoat
            ? "env:ocean:move=boat:depth=" + depth + ":scan=" + OCEAN_SCAN_DEPTH
            : "env:ocean:move=swim:depth=" + depth + ":caution=drowned";
    }
}
