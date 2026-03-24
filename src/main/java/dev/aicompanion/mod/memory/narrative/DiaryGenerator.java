package dev.aicompanion.mod.memory.narrative;

import dev.aicompanion.mod.memory.MemoryEvent;
import java.util.List;

public final class DiaryGenerator {
    public DiaryGenerator() {}

    public static String generateDailyDiary(List<MemoryEvent> events, long dayStart, long dayEnd) {
        if (events == null || events.isEmpty()) {
            return "memory:diary:events=0";
        }
        long count = events.stream().filter(event -> event.gameTime() >= dayStart && event.gameTime() <= dayEnd).count();
        long build = events.stream().filter(event -> event.summary().contains("build")).count();
        long dig = events.stream().filter(event -> event.summary().contains("dig")).count();
        long gather = events.stream().filter(event -> event.summary().contains("gather")).count();
        return "memory:diary:events=" + count + ":build=" + build + ":dig=" + dig + ":gather=" + gather;
    }

    public String generateEntry(List<MemoryEvent> dayEvents, long dayNumber) {
        MemoryEvent highlight = getHighlight(dayEvents);
        long combat = countContaining(dayEvents, "combat");
        long build = countContaining(dayEvents, "build");
        long explore = countContaining(dayEvents, "explore");
        return "memory:diary:day=" + Math.max(0L, dayNumber)
            + ":type=" + categorizeDay((int) combat, (int) build, (int) explore)
            + ":highlight=" + (highlight == null ? "none" : sanitize(highlight.summary()));
    }

    public String categorizeDay(int combatEvents, int buildEvents, int exploreEvents) {
        if (combatEvents >= buildEvents && combatEvents >= exploreEvents) {
            return "combat_day";
        }
        if (buildEvents >= exploreEvents) {
            return "build_day";
        }
        return "explore_day";
    }

    public MemoryEvent getHighlight(List<MemoryEvent> events) {
        if (events == null || events.isEmpty()) {
            return null;
        }
        return events.stream()
            .max(java.util.Comparator.comparingInt(MemoryEvent::importance).thenComparingLong(MemoryEvent::gameTime))
            .orElse(null);
    }

    private long countContaining(List<MemoryEvent> events, String token) {
        if (events == null) {
            return 0L;
        }
        return events.stream().filter(event -> event.summary().contains(token)).count();
    }

    private String sanitize(String value) {
        return value == null ? "none" : value.toLowerCase(java.util.Locale.ROOT).replace(' ', '_').replace(':', '_');
    }
}
