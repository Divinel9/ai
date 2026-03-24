package dev.aicompanion.mod.gather.environment;

public final class DeepDarkBehavior {
    public static final int SCULK_SHRIEKER_RADIUS = 8;
    public static final int WARDEN_FLEE_DISTANCE = 24;

    private DeepDarkBehavior() {
    }

    public static String adaptToDeepDark(boolean hasSilkTouch) {
        return "env:deep_dark:action=quiet_move:shriekers=" + SCULK_SHRIEKER_RADIUS + ":flee=" + WARDEN_FLEE_DISTANCE + ":silk=" + hasSilkTouch;
    }
}
