package dev.aicompanion.mod.memory;

import java.util.Map;

public final class MemoryWeeklyReport {
    public WeeklyReport build(MemorySystem memorySystem, long currentTick) {
        if (memorySystem == null) {
            return new WeeklyReport(0, 0, 0, "memory:weekly:days=0:top=0:danger=0");
        }
        Map<String, Object> summary = memorySystem.summarizeRecentWeekExperience(currentTick);
        int dayCount = asListSize(summary.get("days"));
        int topMemories = asListSize(summary.get("top_memories"));
        int dangerEvents = asInt(summary.get("hazard_count"));
        String statusCode = "memory:weekly:days=" + dayCount
            + ":top=" + topMemories
            + ":danger=" + dangerEvents;
        return new WeeklyReport(dayCount, topMemories, dangerEvents, statusCode);
    }

    private int asInt(Object value) {
        if (value instanceof Number number) {
            return Math.max(0, number.intValue());
        }
        return 0;
    }

    private int asListSize(Object value) {
        if (value instanceof java.util.List<?> list) {
            return list.size();
        }
        return 0;
    }

    public record WeeklyReport(int dayCount, int topMemories, int dangerEvents, String statusCode) {
        public WeeklyReport {
            dayCount = Math.max(0, dayCount);
            topMemories = Math.max(0, topMemories);
            dangerEvents = Math.max(0, dangerEvents);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:weekly:days=0:top=0:danger=0"
                : statusCode;
        }
    }
}
