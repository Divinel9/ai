package dev.aicompanion.mod.gather.altitude;

public final class AltitudeBehaviorAdapter {
    public static final int UNDERGROUND_Y = 0;
    public static final int HIGH_ALTITUDE_Y = 100;
    public static final int EXTREME_Y = 200;

    private AltitudeBehaviorAdapter() {
    }

    public static String adaptToAltitude(int y) {
        if (y < UNDERGROUND_Y) {
            return "env:altitude:mode=mining:lavalert=high";
        }
        if (y > EXTREME_Y) {
            return "env:altitude:mode=fall_extreme:speed=slow";
        }
        if (y > HIGH_ALTITUDE_Y) {
            return "env:altitude:mode=fall_caution:speed=slow";
        }
        return "env:altitude:mode=normal";
    }
}
