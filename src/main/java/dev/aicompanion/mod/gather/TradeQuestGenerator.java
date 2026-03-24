package dev.aicompanion.mod.gather;

import java.util.Locale;

final class TradeQuestGenerator {
    static final int EMERALD_MEDIUM_THRESHOLD = 16;
    static final int EMERALD_HARD_THRESHOLD = 32;

    String generateQuest(String villagerType, int currentEmeralds) {
        String merchantType = normalize(villagerType);
        if (currentEmeralds < EMERALD_MEDIUM_THRESHOLD) {
            return "trade:quest:collect_" + merchantType + ":remaining=" + (EMERALD_MEDIUM_THRESHOLD - Math.max(0, currentEmeralds));
        }
        if (currentEmeralds < EMERALD_HARD_THRESHOLD) {
            return "trade:quest:unlock_" + merchantType + ":remaining=" + (EMERALD_HARD_THRESHOLD - Math.max(0, currentEmeralds));
        }
        return "trade:quest:optimize_" + merchantType + ":remaining=0";
    }

    String getQuestDifficulty(int emeraldCost) {
        if (emeraldCost >= EMERALD_HARD_THRESHOLD) {
            return "hard";
        }
        if (emeraldCost >= EMERALD_MEDIUM_THRESHOLD) {
            return "medium";
        }
        return "easy";
    }

    String getReward(String questType) {
        String normalized = normalize(questType);
        if (normalized.contains("unlock")) {
            return "trade:reward:profession_access";
        }
        if (normalized.contains("optimize")) {
            return "trade:reward:profit_cycle";
        }
        return "trade:reward:emerald_income";
    }

    String emitCode(String quest, String difficulty) {
        return "trade:quest:type=" + normalize(quest) + ":difficulty=" + normalize(difficulty);
    }

    String emitCode(String targetItem, int remaining) {
        return "trade:quest:target=" + normalize(targetItem) + ":remaining=" + Math.max(0, remaining);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "emerald" : value.toLowerCase(Locale.ROOT);
    }
}
