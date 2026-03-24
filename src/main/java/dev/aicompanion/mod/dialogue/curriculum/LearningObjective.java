package dev.aicompanion.mod.dialogue.curriculum;

import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import java.util.List;

public record LearningObjective(
    String name,
    SkillCategory category,
    SkillLevel.Level requiredLevel,
    List<String> prerequisites,
    int estimatedAttempts
) {
    public LearningObjective {
        name = name == null ? "" : name;
        category = category == null ? SkillCategory.UTILITY : category;
        requiredLevel = requiredLevel == null ? SkillLevel.Level.NOVICE : requiredLevel;
        prerequisites = prerequisites == null ? List.of() : List.copyOf(prerequisites);
        estimatedAttempts = Math.max(1, estimatedAttempts);
    }
}
