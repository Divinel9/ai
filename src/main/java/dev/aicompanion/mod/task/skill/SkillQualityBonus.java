package dev.aicompanion.mod.task.skill;

public final class SkillQualityBonus {
    public double multiplier(int level) {
        return 1.0D + Math.max(0, level) * 0.03D;
    }

    public String statusCode(int level) {
        return "task:skill:quality_bonus:level=" + Math.max(0, level) + ":multiplier=" + String.format(java.util.Locale.ROOT, "%.2f", multiplier(level));
    }
}
