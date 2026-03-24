package dev.aicompanion.mod.ai.personality;

import java.util.EnumMap;
import java.util.Map;

public final class PersonalityGrowthTracker {
    private final Map<PersonalityType, Integer> growth = new EnumMap<>(PersonalityType.class);

    public GrowthSnapshot track(PersonalityType type, boolean success, boolean stretchTask) {
        PersonalityType resolved = type == null ? PersonalityType.CURIOUS : type;
        int delta = success ? 1 : 0;
        delta += stretchTask ? 1 : 0;
        int total = this.growth.getOrDefault(resolved, 0) + delta;
        this.growth.put(resolved, total);
        return new GrowthSnapshot(resolved, total, total >= 10);
    }

    public record GrowthSnapshot(PersonalityType type, int totalGrowth, boolean milestoneReady) {
    }
}
