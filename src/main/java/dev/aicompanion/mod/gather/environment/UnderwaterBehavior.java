package dev.aicompanion.mod.gather.environment;

public final class UnderwaterBehavior {
    public static final int MAX_AIR_BUBBLES = 15;
    public static final int SURFACE_THRESHOLD = 5;

    private UnderwaterBehavior() {
    }

    public static String trackBreathing(int airBubbles, boolean hasRespiration) {
        int effectiveThreshold = hasRespiration ? SURFACE_THRESHOLD - 2 : SURFACE_THRESHOLD;
        return airBubbles <= effectiveThreshold ? "env:underwater:action=surface_now" : "env:underwater:action=continue";
    }
}
