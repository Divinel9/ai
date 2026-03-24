package dev.aicompanion.mod.dialogue.curriculum;

import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import java.util.List;

public record LearningRecord(
    String objectiveName,
    SkillCategory category,
    boolean success,
    int attemptCount,
    long durationTicks,
    List<String> failureReasons,
    long timestamp
) {
    public LearningRecord {
        objectiveName = objectiveName == null ? "" : objectiveName;
        category = category == null ? SkillCategory.UTILITY : category;
        attemptCount = Math.max(1, attemptCount);
        durationTicks = Math.max(0L, durationTicks);
        failureReasons = failureReasons == null ? List.of() : List.copyOf(failureReasons);
        timestamp = Math.max(0L, timestamp);
    }
}
