package dev.aicompanion.mod.gather;

public final class TimeOfDayPolicy {
    static final long DAY_START = 0L;
    static final long DAY_END = 12000L;
    static final long DAY_MIDPOINT = 6000L;
    static final long NIGHT_MIDPOINT = 18000L;
    static final String SCHEDULE_DAY_BUILD = "schedule.build";
    static final String SCHEDULE_DAY_MINE = "schedule.mine";
    static final String SCHEDULE_NIGHT_CRAFT = "schedule.craft";
    static final String SCHEDULE_NIGHT_ORGANIZE = "schedule.organize";
    static final String ACTIVITY_EXPLORE = "activity.explore";
    static final String ACTIVITY_GATHER = "activity.gather";
    static final String ACTIVITY_BUILD = "activity.build";
    static final String ACTIVITY_REST = "activity.rest";

    private TimeOfDayPolicy() {
    }

    public static boolean isDaytime(long worldTimeTicks) {
        long cycle = Math.floorMod(worldTimeTicks, 24000L);
        return cycle >= DAY_START && cycle < DAY_END;
    }

    public static String getPolicy(long worldTimeTicks) {
        return isDaytime(worldTimeTicks) ? "env:time_policy:outdoor" : "env:time_policy:indoor_alert";
    }

    public static String getScheduledTask(long worldTimeTicks) {
        long cycle = Math.floorMod(worldTimeTicks, 24000L);
        if (cycle >= DAY_START && cycle < DAY_MIDPOINT) {
            return SCHEDULE_DAY_BUILD;
        }
        if (cycle >= DAY_MIDPOINT && cycle < DAY_END) {
            return SCHEDULE_DAY_MINE;
        }
        if (cycle >= DAY_END && cycle < NIGHT_MIDPOINT) {
            return SCHEDULE_NIGHT_ORGANIZE;
        }
        return SCHEDULE_NIGHT_CRAFT;
    }

    public static String planSurfaceActivity(String weather, long worldTimeTicks, String biomeId) {
        String normalizedWeather = weather == null ? "" : weather.toLowerCase(java.util.Locale.ROOT);
        String normalizedBiome = biomeId == null ? "" : biomeId.toLowerCase(java.util.Locale.ROOT);
        if (normalizedWeather.contains("thunder")) {
            return ACTIVITY_REST;
        }
        if (!isDaytime(worldTimeTicks)) {
            return normalizedWeather.contains("rain") ? ACTIVITY_REST : ACTIVITY_BUILD;
        }
        if (normalizedBiome.contains("jungle") || normalizedBiome.contains("ocean")) {
            return ACTIVITY_EXPLORE;
        }
        if (normalizedBiome.contains("desert") || normalizedBiome.contains("plains")) {
            return ACTIVITY_GATHER;
        }
        return ACTIVITY_BUILD;
    }
}
