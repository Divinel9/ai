package dev.aicompanion.mod.task.skill;

public final class SkillResourceSaving {
    public double reduction(int level) {
        return Math.min(0.4D, Math.max(0, level) * 0.03D);
    }

    public String statusCode(int level) {
        return "task:skill:resource_saving:level=" + Math.max(0, level) + ":reduction=" + String.format(java.util.Locale.ROOT, "%.2f", reduction(level));
    }
}
