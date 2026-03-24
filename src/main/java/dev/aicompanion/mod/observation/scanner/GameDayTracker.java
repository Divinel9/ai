package dev.aicompanion.mod.observation.scanner;

import java.util.Optional;

public final class GameDayTracker {
    public static final long TICKS_PER_DAY = 24000L;
    private static final long DAWN_END = 1000L;
    private static final long MORNING_END = 6000L;
    private static final long MIDDAY_END = 9000L;
    private static final long AFTERNOON_END = 12000L;
    private static final long DUSK_END = 13000L;
    private static final long NIGHT_START = 13000L;
    private long lastDay = -1L;

    public Optional<String> update(long gameTime) {
        long currentDay = Math.max(0L, gameTime / TICKS_PER_DAY);
        if (this.lastDay < 0L) {
            this.lastDay = currentDay;
            return Optional.empty();
        }
        if (currentDay > this.lastDay) {
            this.lastDay = currentDay;
            return Optional.of("observation:new_day:day=" + currentDay);
        }
        return Optional.empty();
    }

    public long getDayNumber(long worldTick) {
        return Math.max(0L, worldTick / TICKS_PER_DAY);
    }

    public String getTimeOfDay(long worldTick) {
        long time = Math.floorMod(worldTick, TICKS_PER_DAY);
        if (time < DAWN_END) {
            return "DAWN";
        }
        if (time < MORNING_END) {
            return "MORNING";
        }
        if (time < MIDDAY_END) {
            return "MIDDAY";
        }
        if (time < AFTERNOON_END) {
            return "AFTERNOON";
        }
        if (time < DUSK_END) {
            return "DUSK";
        }
        return "NIGHT";
    }

    public boolean isDaytime(long worldTick) {
        return Math.floorMod(worldTick, TICKS_PER_DAY) < NIGHT_START;
    }

    public long getTicksUntilNight(long worldTick) {
        long time = Math.floorMod(worldTick, TICKS_PER_DAY);
        if (time >= NIGHT_START) {
            return 0L;
        }
        return NIGHT_START - time;
    }

    public int getMoonPhase(long worldTick) {
        return (int) (Math.max(0L, worldTick / TICKS_PER_DAY) % 8L);
    }
}
