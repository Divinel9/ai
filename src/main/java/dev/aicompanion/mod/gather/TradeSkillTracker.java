package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;

final class TradeSkillTracker {
    static final double SKILL_XP_PER_TRADE = 5.0D;
    static final double PROFIT_XP_BONUS = 0.1D;
    static final int SKILL_LEVEL_MAX = 50;
    static final int TRADE_XP_PER_LEVEL = 80;

    private final Map<String, Integer> experienceByAction = new HashMap<>();

    void addExperience(String action, int amount) {
        String normalizedAction = normalize(action);
        this.experienceByAction.merge(normalizedAction, Math.max(0, amount), Integer::sum);
    }

    void addTradeExperience(double profitRatio) {
        int xp = (int) Math.round(SKILL_XP_PER_TRADE + Math.max(0.0D, profitRatio) / Math.max(PROFIT_XP_BONUS, 0.01D));
        addExperience("trade", xp);
    }

    int getLevel() {
        int totalXp = this.experienceByAction.values().stream().mapToInt(Integer::intValue).sum();
        return Math.min(SKILL_LEVEL_MAX, totalXp / TRADE_XP_PER_LEVEL);
    }

    String emitCode() {
        int totalXp = this.experienceByAction.values().stream().mapToInt(Integer::intValue).sum();
        return "trade:skill:xp=" + totalXp + ":level=" + getLevel();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "trade" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
