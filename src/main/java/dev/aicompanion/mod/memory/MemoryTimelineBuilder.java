package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public final class MemoryTimelineBuilder {
    private static final int MAX_TIMELINE_ENTRIES = 200;
    private static final int IMPORTANCE_HIGHLIGHT_THRESHOLD = 7;

    private final MemorySystem memorySystem;

    public MemoryTimelineBuilder(MemorySystem memorySystem) {
        this.memorySystem = memorySystem;
    }

    public List<TimelineEntry> buildTimeline(int maxEntries) {
        try {
            List<MemoryEvent> memories = memorySystem.getRecentMemories(
                Math.min(maxEntries > 0 ? maxEntries : MAX_TIMELINE_ENTRIES, MAX_TIMELINE_ENTRIES));
            List<TimelineEntry> timeline = new ArrayList<>();
            for (MemoryEvent event : memories) {
                boolean highlighted = event.importance() >= IMPORTANCE_HIGHLIGHT_THRESHOLD;
                timeline.add(new TimelineEntry(event, highlighted));
            }
            timeline.sort(Comparator.comparingLong(e -> e.event().gameTime()));
            return timeline;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryTimelineBuilder.buildTimeline failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<TimelineEntry> buildFilteredTimeline(Set<MemoryEventType> categories, int maxEntries) {
        try {
            List<TimelineEntry> full = buildTimeline(MAX_TIMELINE_ENTRIES);
            if (categories == null || categories.isEmpty()) {
                return full;
            }
            List<TimelineEntry> filtered = new ArrayList<>();
            for (TimelineEntry entry : full) {
                if (categories.contains(entry.event().type())) {
                    filtered.add(entry);
                }
            }
            int limit = Math.min(maxEntries > 0 ? maxEntries : MAX_TIMELINE_ENTRIES, filtered.size());
            return filtered.subList(0, limit);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryTimelineBuilder.buildFilteredTimeline failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<TimelineEntry> buildHighlightTimeline(int maxEntries) {
        try {
            List<TimelineEntry> full = buildTimeline(MAX_TIMELINE_ENTRIES);
            List<TimelineEntry> highlights = new ArrayList<>();
            for (TimelineEntry entry : full) {
                if (entry.highlighted()) {
                    highlights.add(entry);
                }
            }
            int limit = Math.min(maxEntries > 0 ? maxEntries : MAX_TIMELINE_ENTRIES, highlights.size());
            return highlights.subList(0, limit);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryTimelineBuilder.buildHighlightTimeline failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<TimelineEntry> buildTimeRange(long startTime, long endTime) {
        try {
            List<TimelineEntry> full = buildTimeline(MAX_TIMELINE_ENTRIES);
            List<TimelineEntry> ranged = new ArrayList<>();
            for (TimelineEntry entry : full) {
                long t = entry.event().gameTime();
                if (t >= startTime && t <= endTime) {
                    ranged.add(entry);
                }
            }
            return ranged;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryTimelineBuilder.buildTimeRange failed: {}", e.getMessage());
            return List.of();
        }
    }

    public record TimelineEntry(MemoryEvent event, boolean highlighted) {}
}
