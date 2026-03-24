package dev.aicompanion.mod.observation.scanner;

import java.util.Optional;

public final class DayNightDetector {
    public static final long NIGHT_START_TICK = 13000L;
    public static final long DAY_START_TICK = 0L;
    public static final long FULL_DAY_TICKS = 24000L;
    private static final int RUN_INTERVAL = 10;
    private static final int OFFSET = 1;

    public boolean isNight(long timeOfDay) {
        long normalized = Math.floorMod(timeOfDay, FULL_DAY_TICKS);
        return normalized >= NIGHT_START_TICK;
    }

    public Optional<String> detectTransition(long previousTimeOfDay, long currentTimeOfDay) {
        boolean wasNight = isNight(previousTimeOfDay);
        boolean isNight = isNight(currentTimeOfDay);
        if (!wasNight && isNight) {
            return Optional.of("observation:time_change:to=night");
        }
        if (wasNight && !isNight) {
            return Optional.of("observation:time_change:to=day");
        }
        return Optional.empty();
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }
}
