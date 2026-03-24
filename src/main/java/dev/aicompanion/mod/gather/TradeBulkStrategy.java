package dev.aicompanion.mod.gather;

import java.util.List;

final class TradeBulkStrategy {
    static final int BULK_MIN_AMOUNT = 16;
    static final double BULK_EFFICIENCY_BONUS = 0.1D;
    static final int INVENTORY_RESERVE_SLOTS = 5;
    static final int BULK_PURCHASE_MIN = 8;

    record BulkStep(String merchantId, String item, int count) {}

    List<BulkStep> planBulkTrade(String item, int count, String merchantId) {
        int normalizedCount = Math.max(0, count);
        if (normalizedCount < BULK_MIN_AMOUNT) {
            return List.of(new BulkStep(normalize(merchantId), normalize(item), normalizedCount));
        }
        int first = normalizedCount / 2;
        int second = normalizedCount - first;
        return List.of(
            new BulkStep(normalize(merchantId), normalize(item), first),
            new BulkStep(normalize(merchantId) + "_backup", normalize(item), second)
        );
    }

    List<BulkStep> planBulkPurchase(String itemType, int targetQuantity, int budget) {
        int normalizedTarget = Math.max(0, targetQuantity);
        if (normalizedTarget < BULK_PURCHASE_MIN || budget <= 0) {
            return List.of(new BulkStep("merchant_primary", normalize(itemType), Math.min(normalizedTarget, Math.max(0, budget))));
        }
        int first = Math.min(normalizedTarget / 2, budget / 2);
        int second = Math.min(normalizedTarget - first, Math.max(0, budget - first));
        return List.of(
            new BulkStep("merchant_primary", normalize(itemType), first),
            new BulkStep("merchant_secondary", normalize(itemType), second)
        );
    }

    String emitCode(List<BulkStep> steps) {
        int count = steps == null ? 0 : steps.size();
        int total = steps == null ? 0 : steps.stream().mapToInt(BulkStep::count).sum();
        return "trade:bulk:steps=" + count + ":count=" + total;
    }

    double bulkEfficiency(int totalCount, int trips) {
        if (totalCount <= 0 || trips <= 0) {
            return 0.0D;
        }
        return ((double) totalCount / (double) trips) * (1.0D + BULK_EFFICIENCY_BONUS);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
