package dev.aicompanion.mod.voice;

public final class TtsSpeedAdjuster {
    static final double COMBAT_SPEED = 1.5D;
    static final double ALERT_SPEED = 1.4D;
    static final double NORMAL_SPEED = 1.2D;
    static final double CASUAL_SPEED = 1.0D;

    private TtsSpeedAdjuster() {
    }

    public static double getSpeed(TtsPriorityContext context) {
        return switch (context == null ? TtsPriorityContext.NORMAL : context) {
            case COMBAT -> COMBAT_SPEED;
            case ALERT -> ALERT_SPEED;
            case NORMAL -> NORMAL_SPEED;
            case CASUAL -> CASUAL_SPEED;
        };
    }

    public static double adjustForLength(TtsPriorityContext context, int textLength) {
        double base = getSpeed(context);
        if (textLength > 80) {
            return base + 0.1D;
        }
        return base;
    }
}
