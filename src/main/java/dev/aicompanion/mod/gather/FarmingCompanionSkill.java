package dev.aicompanion.mod.gather;

final class FarmingCompanionSkill {
    static final double SKILL_BASE_MODIFIER = 1.0D;
    static final int LEVEL_NOVICE = 0;
    static final int LEVEL_BASIC = 1;
    static final int LEVEL_SKILLED = 2;
    static final int LEVEL_EXPERT = 3;
    static final int NOVICE_MAX_HARVESTS = 49;
    static final int BASIC_MAX_HARVESTS = 199;
    static final int SKILLED_MAX_HARVESTS = 499;

    double getSkillModifier(int level) {
        return SKILL_BASE_MODIFIER + Math.max(0, level) * 0.05D;
    }

    String getSkillLevel(int totalHarvests) {
        int normalizedHarvests = Math.max(0, totalHarvests);
        if (normalizedHarvests <= NOVICE_MAX_HARVESTS) {
            return "novice";
        }
        if (normalizedHarvests <= BASIC_MAX_HARVESTS) {
            return "basic";
        }
        if (normalizedHarvests <= SKILLED_MAX_HARVESTS) {
            return "skilled";
        }
        return "expert";
    }

    double getSpeedBonus(int skillLevel) {
        return switch (Math.max(LEVEL_NOVICE, Math.min(LEVEL_EXPERT, skillLevel))) {
            case LEVEL_BASIC -> 0.05D;
            case LEVEL_SKILLED -> 0.10D;
            case LEVEL_EXPERT -> 0.15D;
            default -> 0.0D;
        };
    }

    double getYieldBonus(int skillLevel) {
        return switch (Math.max(LEVEL_NOVICE, Math.min(LEVEL_EXPERT, skillLevel))) {
            case LEVEL_BASIC -> 0.03D;
            case LEVEL_SKILLED -> 0.07D;
            case LEVEL_EXPERT -> 0.12D;
            default -> 0.0D;
        };
    }

    String emitCode(int level) {
        return "farm:skill:level=" + Math.max(0, level) + ":modifier=" + String.format(java.util.Locale.ROOT, "%.2f", getSkillModifier(level));
    }

    String emitCode(String level, int harvests) {
        String safeLevel = level == null || level.isBlank() ? getSkillLevel(harvests) : level;
        return "farm:skill:band=" + safeLevel + ":harvests=" + Math.max(0, harvests);
    }
}
