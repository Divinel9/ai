package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

final class FarmingTradePrice {
    record TradeRatio(int items, int emeralds) {}

    private static final Map<String, TradeRatio> PRICE_BY_CROP = Map.of(
        "wheat", new TradeRatio(20, 1),
        "carrot", new TradeRatio(22, 1),
        "potato", new TradeRatio(26, 1),
        "beetroot", new TradeRatio(15, 1)
    );

    Optional<TradeRatio> getPrice(String cropType) {
        return Optional.ofNullable(PRICE_BY_CROP.get(normalize(cropType)));
    }

    String emitCode(String cropType, TradeRatio ratio) {
        TradeRatio normalizedRatio = ratio == null ? new TradeRatio(0, 0) : ratio;
        return "farm:price:crop=" + normalize(cropType)
            + ":items=" + Math.max(0, normalizedRatio.items())
            + ":emeralds=" + Math.max(0, normalizedRatio.emeralds());
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT);
    }
}
