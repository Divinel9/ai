package dev.aicompanion.mod.gather;

import java.util.Map;

final class TradeCurrencyManager {
    static final int EMERALD_RESERVE_MIN = 10;
    static final int EMERALDS_PER_BLOCK = 9;

    int getNetWorth(int emeralds, Map<String, Integer> inventoryValues, TradeProfitCalculator calculator) {
        int total = Math.max(0, emeralds);
        Map<String, Integer> items = inventoryValues == null ? Map.of() : inventoryValues;
        TradeProfitCalculator safeCalculator = calculator == null ? new TradeProfitCalculator() : calculator;
        for (Map.Entry<String, Integer> entry : items.entrySet()) {
            total += (int) Math.round(safeCalculator.emeraldEquivalent(entry.getKey()) * Math.max(0, entry.getValue()));
        }
        return total;
    }

    int getBalance(int emeralds, int emeraldBlocks) {
        return Math.max(0, emeralds) + (Math.max(0, emeraldBlocks) * EMERALDS_PER_BLOCK);
    }

    boolean canAfford(int balance, int price) {
        return Math.max(0, balance) >= Math.max(0, price);
    }

    int getBudget(int balance, int reservePercent) {
        int safeBalance = Math.max(0, balance);
        int reserved = (int) Math.round((double) safeBalance * ((double) Math.max(0, reservePercent) / 100.0D));
        return Math.max(0, safeBalance - reserved);
    }

    int convertToBlocks(int emeralds) {
        return Math.max(0, emeralds) / EMERALDS_PER_BLOCK;
    }

    String emitCode(int balance, int budget) {
        return "trade:currency:balance=" + Math.max(0, balance) + ":budget=" + Math.max(0, budget);
    }

    String emitCode(int netWorth) {
        return "trade:currency:net_worth=" + Math.max(0, netWorth);
    }

    String checkReserve(int currentEmeralds) {
        boolean low = Math.max(0, currentEmeralds) < EMERALD_RESERVE_MIN;
        return "trade:reserve_check:current=" + Math.max(0, currentEmeralds)
            + ":min=" + EMERALD_RESERVE_MIN
            + ":low=" + low;
    }
}
