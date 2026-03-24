package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class TradeEfficiencyComparator {
    static final int COMPARISON_MAX_VILLAGERS = 10;

    double score(int price, int distance, boolean available) {
        if (!available) {
            return -1.0D;
        }
        return Math.max(0.0D, 20.0D - price - (distance * 0.5D));
    }

    String compare(String traderA, double roiA, String traderB, double roiB) {
        if (roiA >= roiB) {
            return emitCode(traderA, roiA);
        }
        return emitCode(traderB, roiB);
    }

    List<String> rankTraders(Map<String, Double> traderROIs) {
        if (traderROIs == null || traderROIs.isEmpty()) {
            return List.of();
        }
        return traderROIs.entrySet().stream()
            .sorted(Map.Entry.<String, Double>comparingByValue(Comparator.reverseOrder())
                .thenComparing(Map.Entry.comparingByKey()))
            .map(Map.Entry::getKey)
            .toList();
    }

    String getBestTrader(Map<String, Double> rois) {
        return rankTraders(rois).stream().findFirst().orElse("unknown");
    }

    String emitCode(String merchantId, double score) {
        return "trade:efficiency_compare:merchant=" + normalize(merchantId) + ":score=" + String.format(Locale.ROOT, "%.2f", score);
    }

    String comparePrices(String itemType, List<String> villagerIds) {
        List<String> safeVillagers = villagerIds == null ? List.of() : villagerIds.stream().limit(COMPARISON_MAX_VILLAGERS).toList();
        String best = safeVillagers.stream()
            .min(java.util.Comparator.comparingInt(this::extractPrice))
            .orElse("none:0");
        int separator = best.lastIndexOf(':');
        String merchant = separator >= 0 ? best.substring(0, separator) : best;
        return "trade:compare:item=" + normalize(itemType)
            + ":best=" + normalize(merchant)
            + ":price=" + extractPrice(best);
    }

    private int extractPrice(String encoded) {
        if (encoded == null || !encoded.contains(":")) {
            return Integer.MAX_VALUE;
        }
        try {
            return Integer.parseInt(encoded.substring(encoded.lastIndexOf(':') + 1));
        } catch (NumberFormatException ignored) {
            return Integer.MAX_VALUE;
        }
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
