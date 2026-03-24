package dev.aicompanion.mod.gather;

import java.util.Locale;

final class TradeSpecialOfferDetector {
    static final int SPECIAL_DISCOUNT_THRESHOLD = 20;

    boolean isSpecial(String itemId) {
        return TradeTaskController.isRareTradeOffer(itemId, TradeTaskController.RARE_TRADE_PREFIXES);
    }

    boolean isSpecialOffer(int normalPrice, int currentPrice) {
        return getDiscount(normalPrice, currentPrice) >= SPECIAL_DISCOUNT_THRESHOLD;
    }

    int getDiscount(int normal, int current) {
        if (normal <= 0) {
            return 0;
        }
        double discount = ((double) Math.max(0, normal - current) / (double) normal) * 100.0D;
        return (int) Math.max(0L, Math.round(discount));
    }

    boolean shouldBuyNow(int discount, int emeralds, boolean needsItem) {
        return needsItem && emeralds > 0 && discount >= SPECIAL_DISCOUNT_THRESHOLD;
    }

    String emitCode(String item, int discount) {
        return "trade:special:item=" + normalize(item) + ":price=" + Math.max(0, discount);
    }

    String emitPriceCode(String itemId, int price) {
        return "trade:special:item=" + normalize(itemId) + ":price=" + Math.max(0, price);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
