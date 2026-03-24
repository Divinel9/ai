package dev.aicompanion.mod.gather;

import java.util.Optional;

public final class DarknessDetector {
    static final int DARK_THRESHOLD = 3;
    static final int MOB_SPAWN_THRESHOLD = 7;
    static final int DARKNESS_THRESHOLD = 4;
    static final int TORCH_PLACE_INTERVAL = 6;
    static final String DARKNESS_ALERT_CODE = "env.darkness_alert";

    private DarknessDetector() {
    }

    public static Optional<String> checkLightLevel(int lightLevel) {
        if (lightLevel <= DARK_THRESHOLD) {
            return Optional.of("env:light:too_dark");
        }
        if (lightLevel <= MOB_SPAWN_THRESHOLD) {
            return Optional.of("env:light:mob_spawn_risk");
        }
        return Optional.empty();
    }

    public static boolean shouldPlaceTorch(int lightLevel) {
        return lightLevel <= MOB_SPAWN_THRESHOLD;
    }

    public static String handleDarkness(int lightLevel, boolean hasTorches) {
        if (lightLevel > DARKNESS_THRESHOLD) {
            return DARKNESS_ALERT_CODE + ":clear";
        }
        if (hasTorches) {
            return DARKNESS_ALERT_CODE + ":torch_interval=" + TORCH_PLACE_INTERVAL;
        }
        return DARKNESS_ALERT_CODE + ":caution";
    }
}
