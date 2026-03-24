package dev.aicompanion.mod.memory;

import java.util.Map;

public final class MemoryDailyDigest {
    public DailyDigestReport build(MemorySystem memorySystem, long currentTick) {
        if (memorySystem == null) {
            return new DailyDigestReport(0, 0, 0, "memory:daily:events=0:top=0:danger=0");
        }
        Map<String, Object> summary = memorySystem.summarizeCurrentDayExperience(currentTick);
        int eventCount = asInt(summary.get("event_count"));
        int topMemories = asListSize(summary.get("top_memories"));
        int dangerEvents = asInt(summary.get("hazard_count"));
        String statusCode = "memory:daily:events=" + eventCount
            + ":top=" + topMemories
            + ":danger=" + dangerEvents;
        return new DailyDigestReport(eventCount, topMemories, dangerEvents, statusCode);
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

    public record DailyDigestReport(int eventCount, int topMemories, int dangerEvents, String statusCode) {
        public DailyDigestReport {
            eventCount = Math.max(0, eventCount);
            topMemories = Math.max(0, topMemories);
            dangerEvents = Math.max(0, dangerEvents);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:daily:events=0:top=0:danger=0"
                : statusCode;
        }
    }
}
