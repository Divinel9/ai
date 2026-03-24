package dev.aicompanion.mod.memory.narrative;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import java.util.ArrayList;
import java.util.List;

public final class AchievementTracker {
    private final List<Achievement> achievements = new ArrayList<>();

    public static List<String> checkAchievements(List<MemoryEvent> events, List<PointOfInterestMemory> pois, int visitedChunks) {
        List<String> achievements = new ArrayList<>();
        if (pois != null && pois.stream().anyMatch(poi -> "shelter".equals(poi.kind()))) {
            achievements.add("first_house");
        }
        long oreMentions = events == null ? 0L : events.stream().filter(event -> event.summary().contains("dig")).count();
        if (oreMentions >= 100) {
            achievements.add("100_ores");
        }
        if (visitedChunks >= 1000) {
            achievements.add("1000_blocks_explored");
        }
        return achievements;
    }

    public void recordAchievement(String type, String detail, long tick) {
        String safeType = type == null ? "" : type;
        if (safeType.isBlank()) {
            return;
        }
        this.achievements.add(new Achievement(safeType, detail == null ? "" : detail, Math.max(0L, tick)));
    }

    public List<String> getAchievements() {
        return this.achievements.stream().map(Achievement::type).toList();
    }

    public boolean hasAchievement(String type) {
        return this.achievements.stream().anyMatch(achievement -> achievement.type.equals(type));
    }

    public List<String> getRecentAchievements(long sinceTick) {
        return this.achievements.stream()
            .filter(achievement -> achievement.tick >= sinceTick)
            .map(Achievement::type)
            .toList();
    }

    public int getAchievementCount() {
        return this.achievements.size();
    }

    public String generateSummary() {
        return "memory:achievements:count=" + this.achievements.size();
    }

    private record Achievement(String type, String detail, long tick) {}
}
