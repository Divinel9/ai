package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ExperienceSummarizerTest {

    @Test
    void testDailySummary() {
        ExperienceSummarizer summarizer = new ExperienceSummarizer();
        Map<String, Object> summary = summarizer.summarizeDay(List.of(
            new MemoryEvent(MemoryEventType.OBSERVATION, "mine ore", 2, 10L, BlockPos.ORIGIN),
            new MemoryEvent(MemoryEventType.OBSERVATION, "mine ore", 2, 20L, BlockPos.ORIGIN),
            new MemoryEvent(MemoryEventType.OBSERVATION, "build shelter", 2, 30L, BlockPos.ORIGIN)
        ));

        assertEquals(3, summary.get("eventCount"));
        assertTrue(((List<?>) summary.get("activities")).contains("mine=2"));
    }

    @Test
    void testWeeklySummary() {
        ExperienceSummarizer summarizer = new ExperienceSummarizer();
        Map<String, Object> week = summarizer.summarizeWeek(List.of(
            Map.of("activities", List.of("mine=2", "build=1")),
            Map.of("activities", List.of("mine=1", "gather=3"))
        ));

        assertEquals(2, week.get("days"));
        assertTrue(((List<?>) week.get("trend")).contains("mine=3"));
    }
}
