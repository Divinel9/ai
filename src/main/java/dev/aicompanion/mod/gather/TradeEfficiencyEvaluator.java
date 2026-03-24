package dev.aicompanion.mod.gather;

import java.util.Locale;

final class TradeEfficiencyEvaluator {
    double evaluate(int emeraldsSpent, int emeraldsEarned, int itemsTraded, long timeTicks) {
        double roi = getROI(emeraldsSpent, emeraldsEarned);
        double tradesPerHour = getTradesPerHour(itemsTraded, timeTicks);
        return roi * 100.0D + tradesPerHour;
    }

    double getROI(int spent, int earned) {
        if (spent <= 0) {
            return earned > 0 ? 1.0D : 0.0D;
        }
        return ((double) Math.max(0, earned - spent)) / (double) spent;
    }

    double getTradesPerHour(int trades, long ticks) {
        if (ticks <= 0L) {
            return 0.0D;
        }
        double hours = (double) ticks / 72000.0D;
        return hours <= 0.0D ? 0.0D : (double) Math.max(0, trades) / hours;
    }

    String getRating(double roi) {
        if (roi >= 1.0D) {
            return "excellent";
        }
        if (roi >= 0.5D) {
            return "good";
        }
        if (roi >= 0.1D) {
            return "fair";
        }
        return "poor";
    }

    String emitCode(String villagerId, double efficiency) {
        return "trade:efficiency:villager=" + (villagerId == null || villagerId.isBlank() ? "merchant" : villagerId)
            + ":value=" + String.format(Locale.ROOT, "%.3f", Math.max(0.0D, efficiency));
    }

    double evaluate(double profit, long totalTicks) {
        if (profit <= 0.0D || totalTicks <= 0L) {
            return 0.0D;
        }
        return profit / totalTicks;
    }

    String emitVillagerCode(String villagerId, double efficiency) {
        return "trade:efficiency:villager=" + (villagerId == null || villagerId.isBlank() ? "merchant" : villagerId)
            + ":value=" + String.format(Locale.ROOT, "%.3f", Math.max(0.0D, efficiency));
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "fair" : value.toLowerCase(Locale.ROOT);
    }
}
