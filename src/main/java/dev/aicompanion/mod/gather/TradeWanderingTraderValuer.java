package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;

final class TradeWanderingTraderValuer {
    static final int WANDERING_OFFER_COUNT = 6;
    static final double RARE_ITEM_BONUS = 0.5D;
    static final double PRICE_VALUE_RATIO_MIN = 0.5D;
    static final double UNIQUE_ITEM_PRIORITY = 0.8D;

    record WanderingValueReport(int valuableOffers, String bestOffer) {}

    WanderingValueReport evaluateOffers(List<String> offers) {
        List<String> safeOffers = offers == null ? List.of() : offers.stream().limit(WANDERING_OFFER_COUNT).toList();
        int valuable = (int) safeOffers.stream().filter(this::isValuable).count();
        String best = safeOffers.stream().filter(this::isValuable).findFirst().orElse("none");
        return new WanderingValueReport(valuable, normalize(best));
    }

    String emitCode(WanderingValueReport report) {
        WanderingValueReport safeReport = report == null ? new WanderingValueReport(0, "none") : report;
        return "trade:wandering_value:valuable=" + safeReport.valuableOffers() + ":best=" + safeReport.bestOffer();
    }

    private boolean isValuable(String offer) {
        String normalized = normalize(offer);
        return normalized.contains("coral") || normalized.contains("sapling") || normalized.contains("ice") || normalized.contains("slime");
    }

    double valueScore(String offerId, int price) {
        double rarity = isValuable(offerId) ? 1.0D + RARE_ITEM_BONUS : UNIQUE_ITEM_PRIORITY;
        return rarity / Math.max(1.0D, price);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "none" : value.toLowerCase(Locale.ROOT);
    }
}
