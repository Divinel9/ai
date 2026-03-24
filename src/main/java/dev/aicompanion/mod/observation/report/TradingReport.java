package dev.aicompanion.mod.observation.report;

public record TradingReport(String partner, int offers, int valueScore, String sentiment) {
    public static TradingReport compile(String partner, int offers, int valueScore, boolean favorable) {
        return new TradingReport(
            ObservationReportSupport.normalize(partner),
            Math.max(0, offers),
            Math.max(0, Math.min(100, valueScore)),
            favorable ? "favorable" : "neutral"
        );
    }

    public String statusCode() {
        return "observation:report:trading:partner=" + this.partner + ":offers=" + this.offers + ":value=" + this.valueScore + ":sentiment=" + this.sentiment;
    }

    public String summary() {
        return "partner=" + this.partner + ",offers=" + this.offers + ",sentiment=" + this.sentiment;
    }
}
