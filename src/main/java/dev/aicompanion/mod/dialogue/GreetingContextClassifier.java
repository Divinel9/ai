package dev.aicompanion.mod.dialogue;

public final class GreetingContextClassifier {
    static final long MORNING_START = 0L;
    static final long MORNING_END = 6000L;
    static final long EVENING_START = 12000L;
    static final long EVENING_END = 18000L;
    public static final String GREETING_MORNING = "greeting.morning";
    public static final String GREETING_EVENING = "greeting.evening";
    public static final String GREETING_LONG_ABSENCE = "greeting.long_absence";
    public static final long LONG_ABSENCE_THRESHOLD_TICKS = 24000L;
    public static final long GREETING_DEDUP_TICKS = 2400L;

    private GreetingContextClassifier() {
    }

    public static GreetingContext classify(long worldTimeTicks, boolean recentCombat, boolean longAbsence) {
        if (recentCombat) return GreetingContext.POST_COMBAT;
        if (longAbsence) return GreetingContext.LONG_ABSENCE;
        long daytime = Math.floorMod(worldTimeTicks, 24000L);
        if (daytime >= MORNING_START && daytime <= MORNING_END) return GreetingContext.MORNING;
        if (daytime >= EVENING_START && daytime <= EVENING_END) return GreetingContext.EVENING;
        return GreetingContext.GENERAL;
    }

    public static String classifyGreeting(long worldTimeTicks, double trustLevel, long lastSeenTick) {
        long daytime = Math.floorMod(worldTimeTicks, 24000L);
        if (lastSeenTick >= LONG_ABSENCE_THRESHOLD_TICKS) {
            return GREETING_LONG_ABSENCE;
        }
        if (daytime >= EVENING_START && daytime <= EVENING_END) {
            return GREETING_EVENING;
        }
        return GREETING_MORNING;
    }

    public static boolean wasRecentlyGreeted(long lastGreetingTick, long currentTick) {
        return currentTick - lastGreetingTick < GREETING_DEDUP_TICKS;
    }

    public static String statusCode(GreetingContext context) {
        GreetingContext resolved = context == null ? GreetingContext.GENERAL : context;
        return "greeting.context:" + resolved.name().toLowerCase();
    }

    public enum GreetingContext {
        MORNING, EVENING, POST_COMBAT, LONG_ABSENCE, GENERAL
    }
}
