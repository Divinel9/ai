package dev.aicompanion.mod.memory;

public final class MemoryTimeClassifier {
    public static final long TIME_JUST_NOW_TICKS = 1200L;
    public static final long TIME_RECENT_TICKS = 24000L;
    public static final long TIME_OLD_TICKS = 144000L;

    public String classifyByTime(MemoryEvent event, long currentTick) {
        if (event == null) {
            return "";
        }
        long age = Math.max(0L, currentTick - event.gameTime());
        if (age <= TIME_JUST_NOW_TICKS) {
            return "time.just_now";
        }
        if (age <= TIME_RECENT_TICKS) {
            return "time.recent";
        }
        if (age <= TIME_OLD_TICKS) {
            return "time.old";
        }
        return "time.very_old";
    }
}
