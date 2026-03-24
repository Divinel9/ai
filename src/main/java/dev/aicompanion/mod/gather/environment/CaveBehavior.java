package dev.aicompanion.mod.gather.environment;

public final class CaveBehavior {
    public static final int CAVE_DARK_THRESHOLD = 4;
    public static final int CAVE_SMALL_THRESHOLD = 50;

    private CaveBehavior() {
    }

    public static String adaptToCave(int lightLevel, int caveSize) {
        if (lightLevel < CAVE_DARK_THRESHOLD && caveSize < CAVE_SMALL_THRESHOLD) {
            return "env:cave:mode=cautious:torch=priority";
        }
        return lightLevel < CAVE_DARK_THRESHOLD ? "env:cave:mode=torch_first" : "env:cave:mode=normal";
    }
}
