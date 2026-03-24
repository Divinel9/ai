package dev.aicompanion.mod.gather.environment;

public final class MountainBehavior {
    public static final int MOUNTAIN_EMERALD_Y = 232;

    private MountainBehavior() {
    }

    public static String adaptToMountain(int altitude) {
        return altitude >= 200
            ? "env:mountain:caution=fall_max:focus=emerald:y=" + MOUNTAIN_EMERALD_Y
            : "env:mountain:caution=fall:focus=emerald:y=" + MOUNTAIN_EMERALD_Y;
    }
}
