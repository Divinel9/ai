package dev.aicompanion.mod.gather;

import java.util.Locale;

final class TradeCompetitionAnalyzer {
    static final int COMPARISON_MIN_VILLAGERS = 2;
    static final double PRICE_DIFFERENCE_THRESHOLD = 0.1D;
    static final double QUALITY_WEIGHT = 0.3D;
    static final int LEVEL_LOW = 1;
    static final int LEVEL_MEDIUM = 2;
    static final int LEVEL_HIGH = 3;

    int analyze(int nearbyPlayers, int villagerCount, int demandItems) {
        int playerPressure = nearbyPlayers <= villagerCount ? LEVEL_LOW : nearbyPlayers >= villagerCount * 2 ? LEVEL_HIGH : LEVEL_MEDIUM;
        if (demandItems >= 6) {
            return Math.min(LEVEL_HIGH, playerPressure + 1);
        }
        return playerPressure;
    }

    String getCompetitionLevel(int players, int villagers) {
        int safeVillagers = Math.max(1, villagers);
        double ratio = (double) Math.max(0, players) / (double) safeVillagers;
        if (ratio >= 2.0D) {
            return "high";
        }
        if (ratio >= 1.0D) {
            return "medium";
        }
        return "low";
    }

    String getBestTimeToTrade(int competitionLevel) {
        return switch (competitionLevel) {
            case LEVEL_HIGH -> "night";
            case LEVEL_MEDIUM -> "morning";
            default -> "midday";
        };
    }

    String emitCode(String level, int players) {
        return "trade:competition:level=" + normalize(level) + ":players=" + Math.max(0, players);
    }

    String emitCode(String itemId, int marketSpread, double reliability) {
        String intensity = marketSpread >= 6 ? "high" : marketSpread >= 3 ? "medium" : "low";
        return "trade:competition:item=" + normalize(itemId)
            + ":intensity=" + intensity
            + ":reliability=" + String.format(Locale.ROOT, "%.2f", Math.max(0.0D, reliability));
    }

    double priceGapRatio(int lowPrice, int highPrice) {
        if (lowPrice <= 0) {
            return 0.0D;
        }
        return ((double) Math.max(0, highPrice - lowPrice)) / (double) lowPrice;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "item" : value.toLowerCase(Locale.ROOT);
    }
}
