package dev.aicompanion.mod.gather;

public final class AltitudeBehaviorPolicy {
    static final int DEEP_THRESHOLD = 0;
    static final int HIGH_THRESHOLD = 100;
    static final int HIGH_ALTITUDE_Y = 128;
    static final int LOW_ALTITUDE_Y = 16;
    static final String FALL_CAUTION_CODE = "altitude.fall_caution";
    static final String LAVA_CAUTION_CODE = "altitude.lava_caution";
    static final String ALTITUDE_NORMAL_CODE = "altitude.normal";

    private AltitudeBehaviorPolicy() {
    }

    public static String classify(int y) {
        if (isDeep(y)) {
            return "env:altitude:deep_mining";
        }
        if (isHigh(y)) {
            return "env:altitude:fall_danger";
        }
        return "env:altitude:normal";
    }

    public static boolean isDeep(int y) {
        return y < DEEP_THRESHOLD;
    }

    public static boolean isHigh(int y) {
        return y > HIGH_THRESHOLD;
    }

    public static String getAltitudeBehavior(int currentY) {
        if (currentY >= HIGH_ALTITUDE_Y) {
            return FALL_CAUTION_CODE;
        }
        if (currentY <= LOW_ALTITUDE_Y) {
            return LAVA_CAUTION_CODE;
        }
        return ALTITUDE_NORMAL_CODE;
    }
}
