package dev.aicompanion.mod.task.skill;

public final class SkillEfficiencyBonus {
    public double multiplier(int level) {
        return 1.0D + Math.max(0, level) * 0.05D;
    }

    public String statusCode(int level) {
        return "task:skill:efficiency_bonus:level=" + Math.max(0, level) + ":multiplier=" + String.format(java.util.Locale.ROOT, "%.2f", multiplier(level));
    }
}
