package dev.aicompanion.mod.observation.autonomy;

import java.util.Locale;
import java.util.Optional;

public final class CreeperDistanceKeeper {
    public static final int CREEPER_FAR_DISTANCE = 10;
    public static final int CREEPER_NEAR_DISTANCE = 5;

    public Optional<String> evaluate(String mobType, double distance) {
        if (mobType == null || !mobType.trim().equalsIgnoreCase("creeper")) {
            return Optional.empty();
        }
        return Optional.of("observation:creeper_alert:level=" + level(distance)
            + ":distance=" + String.format(Locale.ROOT, "%.1f", distance));
    }

    public boolean isTooClose(String mobType, double distance) {
        return mobType != null
            && mobType.trim().equalsIgnoreCase("creeper")
            && distance < CREEPER_NEAR_DISTANCE;
    }

    public String level(double distance) {
        if (distance < CREEPER_NEAR_DISTANCE) {
            return "danger";
        }
        if (distance <= CREEPER_FAR_DISTANCE) {
            return "near";
        }
        return "far";
    }
}
