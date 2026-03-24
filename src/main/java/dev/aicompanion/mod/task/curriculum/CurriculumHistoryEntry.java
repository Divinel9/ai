package dev.aicompanion.mod.task.curriculum;

public record CurriculumHistoryEntry(
    CurriculumGoal goal,
    boolean success,
    long durationMs,
    long timestamp,
    String failureReason
) {
    public CurriculumHistoryEntry {
        goal = goal == null ? new CurriculumGoal("", dev.aicompanion.mod.task.skill.SkillRegistry.SkillCategory.UTILITY, 1, java.util.List.of(), java.util.List.of(), CurriculumGoal.GoalStatus.PENDING) : goal;
        durationMs = Math.max(0L, durationMs);
        timestamp = Math.max(0L, timestamp);
        failureReason = failureReason == null ? "" : failureReason.trim();
    }
}
