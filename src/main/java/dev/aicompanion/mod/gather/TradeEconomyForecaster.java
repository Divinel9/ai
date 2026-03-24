package dev.aicompanion.mod.gather;

final class TradeEconomyForecaster {
    static final int FORECAST_MAX_DAYS = 30;

    int forecast(int currentBalance, double avgDailyProfit, int daysAhead) {
        int safeDays = Math.max(0, Math.min(FORECAST_MAX_DAYS, daysAhead));
        return (int) Math.round(Math.max(0, currentBalance) + (Math.max(0.0D, avgDailyProfit) * safeDays));
    }

    String emitCode(int forecastBalance, int daysAhead) {
        return "trade:forecast:days=" + Math.max(0, Math.min(FORECAST_MAX_DAYS, daysAhead)) + ":balance=" + Math.max(0, forecastBalance);
    }
}
