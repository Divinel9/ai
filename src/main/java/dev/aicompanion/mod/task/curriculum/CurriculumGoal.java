package dev.aicompanion.mod.task.curriculum;

import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.List;
import java.util.Locale;

public record CurriculumGoal(
    String description,
    SkillRegistry.SkillCategory category,
    int difficulty,
    List<String> requiredSkills,
    List<String> rewardSkills,
    GoalStatus status
) {
    public CurriculumGoal {
        description = description == null ? "" : description.trim();
        category = category == null ? SkillRegistry.SkillCategory.UTILITY : category;
        difficulty = Math.max(1, Math.min(10, difficulty));
        requiredSkills = requiredSkills == null ? List.of() : List.copyOf(requiredSkills.stream().filter(value -> value != null && !value.isBlank()).map(String::trim).toList());
        rewardSkills = rewardSkills == null ? List.of() : List.copyOf(rewardSkills.stream().filter(value -> value != null && !value.isBlank()).map(String::trim).toList());
        status = status == null ? GoalStatus.PENDING : status;
    }

    public enum GoalStatus {
        PENDING,
        IN_PROGRESS,
        COMPLETED,
        FAILED,
        SKIPPED
    }

    public CurriculumGoal withStatus(GoalStatus updatedStatus) {
        return new CurriculumGoal(this.description, this.category, this.difficulty, this.requiredSkills, this.rewardSkills, updatedStatus);
    }

    public String code() {
        return "curriculum:goal:category=" + this.category.name().toLowerCase(Locale.ROOT)
            + ":difficulty=" + this.difficulty
            + ":status=" + this.status.name().toLowerCase(Locale.ROOT)
            + ":target=" + sanitize(this.description);
    }

    private static String sanitize(String value) {
        return value == null ? "" : value.trim().replace(' ', '_').toLowerCase(Locale.ROOT);
    }
}
