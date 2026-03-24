package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.List;
import net.minecraft.village.TradeOffer;

final class TradeBatchOptimizer {
    static final int BULK_DISCOUNT_THRESHOLD = 16;

    record BulkTradePlan(String itemType, int quantity, int unitPrice, int totalPrice, int discount) {}

    List<TradeOffer> optimizeBatch(List<TradeOffer> offers, int budget) {
        if (offers == null || offers.isEmpty() || budget <= 0) {
            return List.of();
        }
        return offers.stream()
            .filter(offer -> offer.getOriginalFirstBuyItem().getCount() <= budget)
            .sorted(Comparator.comparingInt((TradeOffer offer) -> offer.getOriginalFirstBuyItem().getCount())
                .thenComparingInt(offer -> -offer.getSellItem().getCount()))
            .toList();
    }

    BulkTradePlan calculateBulkTrade(String itemType, int quantity, int pricePerUnit) {
        int normalizedQuantity = Math.max(0, quantity);
        int normalizedUnitPrice = Math.max(0, pricePerUnit);
        int discount = normalizedQuantity >= BULK_DISCOUNT_THRESHOLD ? normalizedQuantity / BULK_DISCOUNT_THRESHOLD : 0;
        int totalPrice = Math.max(0, normalizedQuantity * normalizedUnitPrice - discount);
        return new BulkTradePlan(
            itemType == null || itemType.isBlank() ? "item" : itemType.toLowerCase(java.util.Locale.ROOT),
            normalizedQuantity,
            normalizedUnitPrice,
            totalPrice,
            discount
        );
    }

    String emitCode(int count, int budget) {
        return "trade:batch:offers=" + Math.max(0, count) + ":budget=" + Math.max(0, budget);
    }

    String emitBulkCode(BulkTradePlan plan) {
        BulkTradePlan safePlan = plan == null ? new BulkTradePlan("item", 0, 0, 0, 0) : plan;
        return "trade:bulk_calc:item=" + safePlan.itemType()
            + ":quantity=" + safePlan.quantity()
            + ":total=" + safePlan.totalPrice()
            + ":discount=" + safePlan.discount();
    }
}
