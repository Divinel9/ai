package dev.aicompanion.mod.memory.narrative;

import dev.aicompanion.mod.memory.MemoryEvent;
import java.util.Comparator;
import java.util.List;

public final class AdventureSummarizer {
    public AdventureSummarizer() {}

    public static String summarizeAdventure(List<MemoryEvent> events, int lastNDays, long currentTick) {
        if (events == null || events.isEmpty() || lastNDays <= 0) {
            return "memory:adventure:empty";
        }
        long cutoff = currentTick - (lastNDays * 24000L);
        List<MemoryEvent> recent = events.stream().filter(event -> event.gameTime() >= cutoff).toList();
        String top = recent.stream().max(Comparator.comparingInt(MemoryEvent::importance)).map(MemoryEvent::summary).orElse("none");
        return "memory:adventure:days=" + lastNDays + ":events=" + recent.size() + ":top=" + sanitize(top);
    }

    public String summarize(List<MemoryEvent> events, long startTick, long endTick) {
        if (events == null || events.isEmpty()) {
            return "memory:adventure:events=0";
        }
        List<MemoryEvent> window = events.stream()
            .filter(event -> event.gameTime() >= startTick && event.gameTime() <= endTick)
            .toList();
        return "memory:adventure:events=" + window.size()
            + ":milestones=" + getMilestones(window).size()
            + ":type=" + getAdventureType(count(window, "combat"), count(window, "explore"), count(window, "build"));
    }

    public String getAdventureType(int combatRatio, int exploreRatio, int buildRatio) {
        if (combatRatio >= exploreRatio && combatRatio >= buildRatio) {
            return "combat";
        }
        if (exploreRatio >= buildRatio) {
            return "explore";
        }
        return "build";
    }

    public List<String> getMilestones(List<MemoryEvent> events) {
        if (events == null || events.isEmpty()) {
            return List.of();
        }
        return events.stream()
            .filter(event -> event.importance() >= 3 || event.summary().contains("discover") || event.summary().contains("complete"))
            .map(MemoryEvent::summary)
            .limit(5)
            .toList();
    }

    public double getCompletionRate(int goalsSet, int goalsCompleted) {
        return Math.max(0, goalsCompleted) / (double) Math.max(1, goalsSet);
    }

    private int count(List<MemoryEvent> events, String token) {
        return (int) events.stream().filter(event -> event.summary().contains(token)).count();
    }

    private static String sanitize(String value) {
        return value.toLowerCase(java.util.Locale.ROOT).replace(' ', '_').replace(':', '_');
    }
}
