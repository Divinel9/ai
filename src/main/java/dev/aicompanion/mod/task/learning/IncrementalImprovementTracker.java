package dev.aicompanion.mod.task.learning;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class IncrementalImprovementTracker {
    public static final int IMPROVEMENT_WINDOW_TICKS = 12000;
    private final List<Improvement> improvements = new ArrayList<>();

    public void recordImprovement(String skillName, float delta, long gameTime) {
        if (skillName == null || skillName.isBlank() || delta <= 0.0f) {
            return;
        }
        this.improvements.add(new Improvement(normalize(skillName), Math.max(0.0f, delta), Math.max(0L, gameTime)));
    }

    public List<Improvement> getRecentImprovements(int tickWindow) {
        if (this.improvements.isEmpty()) {
            return List.of();
        }
        int safeWindow = Math.max(1, tickWindow);
        long latestTick = this.improvements.get(this.improvements.size() - 1).gameTime();
        long lowerBound = Math.max(0L, latestTick - safeWindow);
        return this.improvements.stream()
            .filter(improvement -> improvement.gameTime() >= lowerBound)
            .collect(Collectors.toUnmodifiableList());
    }

    private static String normalize(String skillName) {
        return skillName.trim().toLowerCase(Locale.ROOT);
    }

    public record Improvement(String skillName, float delta, long gameTime) {
        public Improvement {
            skillName = skillName == null ? "" : skillName;
            delta = Math.max(0.0f, delta);
            gameTime = Math.max(0L, gameTime);
        }
    }
}
