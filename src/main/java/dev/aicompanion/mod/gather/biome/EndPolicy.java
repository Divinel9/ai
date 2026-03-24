package dev.aicompanion.mod.gather.biome;

public final class EndPolicy {
    public static final int END_VOID_Y = 0;

    private EndPolicy() {
    }

    public static String getEndPolicy() {
        return "env:end:avoid=enderman_gaze:fall_caution=high:void_y=" + END_VOID_Y + ":collect=end_stone";
    }
}
