package dev.aicompanion.mod.memory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ExperienceSummarizer {
    public static final int SUMMARY_MAX_ITEMS = 5;
    public static final long DAY_TICKS = 24000L;
    public static final int WEEK_DAYS = 7;
    public static final int DEFAULT_SUMMARY_LENGTH = 10;

    public Map<String, Object> summarizeDay(List<MemoryEvent> dailyEvents) {
        if (dailyEvents == null || dailyEvents.isEmpty()) {
            return Map.of();
        }
        Map<String, Integer> counts = new HashMap<>();
        for (MemoryEvent event : dailyEvents) {
            counts.merge(activityKey(event), 1, Integer::sum);
        }
        List<String> highlights = counts.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .limit(SUMMARY_MAX_ITEMS)
            .map(entry -> entry.getKey() + "=" + entry.getValue())
            .toList();
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("activities", highlights);
        summary.put("eventCount", dailyEvents.size());
        summary.put("startTick", dailyEvents.stream().mapToLong(MemoryEvent::gameTime).min().orElse(0L));
        summary.put("endTick", dailyEvents.stream().mapToLong(MemoryEvent::gameTime).max().orElse(0L));
        return summary;
    }

    public Map<String, Object> summarizeWeek(List<Map<String, Object>> dailySummaries) {
        if (dailySummaries == null || dailySummaries.isEmpty()) {
            return Map.of();
        }
        Map<String, Integer> totals = new HashMap<>();
        int days = 0;
        for (Map<String, Object> day : dailySummaries.stream().limit(WEEK_DAYS).toList()) {
            days++;
            Object activities = day.get("activities");
            if (activities instanceof List<?> list) {
                for (Object item : list) {
                    if (!(item instanceof String activity) || !activity.contains("=")) {
                        continue;
                    }
                    int split = activity.lastIndexOf('=');
                    String key = activity.substring(0, split);
                    int count = Integer.parseInt(activity.substring(split + 1));
                    totals.merge(key, count, Integer::sum);
                }
            }
        }
        List<String> trend = totals.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .limit(SUMMARY_MAX_ITEMS)
            .map(entry -> entry.getKey() + "=" + entry.getValue())
            .toList();
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("days", days);
        summary.put("trend", trend);
        summary.put("topActivity", trend.isEmpty() ? "" : trend.getFirst());
        return summary;
    }

    private static String activityKey(MemoryEvent event) {
        String summary = event.summary() == null ? "" : event.summary().toLowerCase(Locale.ROOT);
        if (summary.contains("mine") || summary.contains("ore") || summary.contains("dig")) {
            return "mine";
        }
        if (summary.contains("gather") || summary.contains("pickup") || summary.contains("harvest")) {
            return "gather";
        }
        if (summary.contains("build") || summary.contains("structure") || summary.contains("shelter")) {
            return "build";
        }
        if (summary.contains("combat") || summary.contains("attack") || event.type() == MemoryEventType.HAZARD || event.type() == MemoryEventType.COMBAT) {
            return "combat";
        }
        return event.type().name().toLowerCase(Locale.ROOT);
    }

    public Map<String, Object> summarize(List<MemoryEvent> events, int maxLength) {
        if (events == null || events.isEmpty()) {
            return Map.of();
        }
        int limit = maxLength <= 0 ? DEFAULT_SUMMARY_LENGTH : maxLength;
        Map<String, Integer> counts = new LinkedHashMap<>();
        Map<String, Integer> importance = new LinkedHashMap<>();
        for (MemoryEvent event : events) {
            String key = activityKey(event);
            counts.merge(key, 1, Integer::sum);
            importance.merge(key, Math.max(0, event.importance()), Integer::sum);
        }
        List<String> summary = counts.entrySet().stream()
            .sorted(Comparator.<Map.Entry<String, Integer>>comparingInt(entry -> importance.getOrDefault(entry.getKey(), 0)).reversed()
                .thenComparing(Map.Entry.<String, Integer>comparingByValue().reversed())
                .thenComparing(Map.Entry::getKey))
            .limit(limit)
            .map(entry -> entry.getKey() + ":count=" + entry.getValue() + ":importance=" + importance.getOrDefault(entry.getKey(), 0))
            .toList();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary);
        result.put("totalEvents", events.size());
        return Map.copyOf(result);
    }
}
