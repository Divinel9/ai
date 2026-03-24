package dev.aicompanion.mod.util;
public final class TimeUtils {
    private TimeUtils() {}
    public static final long TICKS_PER_SECOND = 20L;
    public static final long TICKS_PER_MINUTE = 1200L;
    public static final long TICKS_PER_MC_DAY = 24000L;
    public static String timeOfDay(long worldTime) {
        long tod = worldTime % TICKS_PER_MC_DAY;
        if (tod < 6000) return "morning";
        if (tod < 12000) return "afternoon";
        if (tod < 13000) return "dusk";
        if (tod < 23000) return "night";
        return "dawn";
    }
    public static boolean isDaytime(long worldTime) {
        long tod = worldTime % TICKS_PER_MC_DAY;
        return tod < 12000 || tod >= 23000;
    }
    public static long secondsToTicks(int seconds) { return seconds * TICKS_PER_SECOND; }
    public static long minutesToTicks(int minutes) { return minutes * TICKS_PER_MINUTE; }
}
