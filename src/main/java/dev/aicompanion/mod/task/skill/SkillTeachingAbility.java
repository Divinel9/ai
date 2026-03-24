package dev.aicompanion.mod.task.skill;

public final class SkillTeachingAbility {
    public int assistanceScore(int level) {
        return Math.max(0, Math.min(100, level * 12));
    }

    public String statusCode(int level) {
        return "task:skill:teaching_ability:level=" + Math.max(0, level) + ":score=" + assistanceScore(level);
    }
}
