package dev.aicompanion.mod.gather;

import java.util.Map;

final class TradeAchievements {
    static final int ACHIEVEMENT_100_TRADES = 100;

    boolean checkAchievement(String achievementId, Map<String, Integer> tradeStats) {
        Map<String, Integer> safeStats = tradeStats == null ? Map.of() : tradeStats;
        String normalized = normalize(achievementId);
        if ("trader_100".equals(normalized)) {
            return safeStats.getOrDefault("trades", 0) >= ACHIEVEMENT_100_TRADES;
        }
        if ("emerald_64".equals(normalized)) {
            return safeStats.getOrDefault("emeralds", 0) >= 64;
        }
        return false;
    }

    String emitCode(String achievementId, boolean unlocked) {
        return "trade:achievement:id=" + normalize(achievementId) + ":unlocked=" + unlocked;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
