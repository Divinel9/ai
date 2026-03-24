package dev.aicompanion.mod.gather;

import java.util.Locale;

final class EconomyReportGenerator {
    record EconomyReport(double totalProduction, double totalConsumption, double totalTrade, double netWorth) {}

    EconomyReport generate(double production, double consumption, double trade) {
        return new EconomyReport(
            Math.max(0.0D, production),
            Math.max(0.0D, consumption),
            Math.max(0.0D, trade),
            Math.max(0.0D, production + trade - consumption)
        );
    }

    String toStatusCode(EconomyReport report) {
        if (report == null) {
            return "economy:report:production=0.0:consumption=0.0:trade=0.0:net=0.0";
        }
        return "economy:report:production=" + String.format(Locale.ROOT, "%.1f", report.totalProduction())
            + ":consumption=" + String.format(Locale.ROOT, "%.1f", report.totalConsumption())
            + ":trade=" + String.format(Locale.ROOT, "%.1f", report.totalTrade())
            + ":net=" + String.format(Locale.ROOT, "%.1f", report.netWorth());
    }
}
