package dev.aicompanion.mod.gather;

import java.util.Locale;

final class TradeVillageEconomySimulator {
    static final int INFLATION_CAP = 300;

    String simulate(int villagerCount, int tradeVolume, int daysPassed) {
        String health = getEconomyHealth(villagerCount, tradeVolume);
        int inflation = getPriceInflation(tradeVolume, Math.max(1, villagerCount * Math.max(1, daysPassed)));
        return emitCode(health, inflation);
    }

    int getPriceInflation(int tradeVolume, int supply) {
        if (supply <= 0) {
            return INFLATION_CAP;
        }
        double inflation = ((double) Math.max(0, tradeVolume) / (double) supply) * 100.0D;
        return Math.min(INFLATION_CAP, (int) Math.round(inflation));
    }

    String getEconomyHealth(int villagers, int trades) {
        if (villagers >= 5 && trades >= villagers * 3) {
            return "thriving";
        }
        if (villagers >= 2 && trades >= villagers) {
            return "stable";
        }
        return "declining";
    }

    String emitCode(String health, int inflation) {
        return "trade:economy:health=" + normalize(health) + ":inflation=" + Math.max(0, inflation);
    }

    String emitCode(String village, int balance, int activeOffers) {
        String phase = activeOffers >= 4 && balance >= 16 ? "growth" : activeOffers >= 2 ? "stable" : "thin";
        return "trade:economy:village=" + normalize(village) + ":phase=" + phase + ":offers=" + Math.max(0, activeOffers);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
