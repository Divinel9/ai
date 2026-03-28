package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Locale;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Daily schedule management for autonomous companion behavior.
 * Morning: check farms, feed animals.
 * Day: execute player tasks or autonomous goals.
 * Evening: return to base, organize inventory.
 * Night: guard, sleep, or indoor tasks.
 */
public final class AutonomousDailySchedule {
    private static final long MORNING_START = 0L;
    private static final long DAY_START = 1000L;
    private static final long EVENING_START = 11500L;
    private static final long NIGHT_START = 13000L;
    private static final long DAY_LENGTH = 24000L;
    private static final long CHECK_INTERVAL_TICKS = 100L;

    private TimeOfDay lastPeriod;
    private long lastCheckTick;
    private String currentActivity = "idle";

    public int tick(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return 0;
            long gameTime = companion.getWorld().getTime();
            if (gameTime - lastCheckTick < CHECK_INTERVAL_TICKS) return 0;
            lastCheckTick = gameTime;

            TimeOfDay period = getCurrentPeriod(gameTime);
            boolean periodChanged = lastPeriod != null && period != lastPeriod;
            lastPeriod = period;

            if (periodChanged) {
                onPeriodChange(companion, period);
                return 1;
            }
            return 0;
        } catch (Exception e) {
            return -99;
        }
    }

    public TimeOfDay getCurrentPeriod(long gameTime) {
        long dayTime = gameTime % DAY_LENGTH;
        if (dayTime >= NIGHT_START) return TimeOfDay.NIGHT;
        if (dayTime >= EVENING_START) return TimeOfDay.EVENING;
        if (dayTime >= DAY_START) return TimeOfDay.DAY;
        return TimeOfDay.MORNING;
    }

    public String getRecommendedActivity(TimeOfDay period) {
        return switch (period) {
            case MORNING -> "check_farms";
            case DAY -> "execute_tasks";
            case EVENING -> "organize_inventory";
            case NIGHT -> "guard_or_sleep";
        };
    }

    public String getCurrentActivity() {
        return currentActivity;
    }

    public TimeOfDay getLastPeriod() {
        return lastPeriod;
    }

    private void onPeriodChange(CompanionEntity companion, TimeOfDay newPeriod) {
        try {
            currentActivity = getRecommendedActivity(newPeriod);
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "schedule:period=" + newPeriod.name().toLowerCase(Locale.ROOT)
                    + ":activity=" + currentActivity);
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[AutonomousDailySchedule] Swallowed exception", ignored);
        }
    }

    public enum TimeOfDay {
        MORNING,
        DAY,
        EVENING,
        NIGHT
    }
}
