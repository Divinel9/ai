package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Map;
import java.util.Locale;

final class TradeStrategyFarmer {
    static final int WHEAT_PER_EMERALD = 20;
    static final int POTATO_PER_EMERALD = 26;
    static final int CARROT_PER_EMERALD = 22;

    record FarmerTradePlan(String crop, int maxTrades, int cropPerEmerald) {}

    String getBestTrade(int villagerLevel, int emeralds) {
        if (villagerLevel >= 3 && emeralds >= 8) {
            return "golden_carrot";
        }
        if (villagerLevel >= 2 && emeralds >= 1) {
            return "bread";
        }
        return "wheat";
    }

    String getMostProfitableCrop(Map<String, Integer> cropStock) {
        if (cropStock == null || cropStock.isEmpty()) {
            return "wheat";
        }
        return cropStock.entrySet().stream()
            .max((left, right) -> Integer.compare(
                left.getValue() * getTradeRatio(left.getKey()),
                right.getValue() * getTradeRatio(right.getKey())
            ))
            .map(Map.Entry::getKey)
            .orElse("wheat");
    }

    int getTradeRatio(String crop) {
        String normalized = crop == null ? "" : crop.toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "beetroot" -> 15;
            case "carrot" -> CARROT_PER_EMERALD;
            case "potato" -> POTATO_PER_EMERALD;
            case "pumpkin", "melon" -> 10;
            case "golden_carrot" -> 5;
            default -> WHEAT_PER_EMERALD;
        };
    }

    FarmerTradePlan getFarmerStrategy(Map<String, Integer> cropStock) {
        String crop = getMostProfitableCrop(cropStock);
        int stock = cropStock == null ? 0 : Math.max(0, cropStock.getOrDefault(crop, 0));
        int ratio = Math.max(1, getTradeRatio(crop));
        int maxTrades = stock / ratio;
        return new FarmerTradePlan(crop, maxTrades, ratio);
    }

    String emitCode(String crop, int sold) {
        return "trade:farmer:crop=" + TradeProfessionStrategySupport.normalize(crop) + ":sold=" + Math.max(0, sold);
    }

    String emitPlanCode(FarmerTradePlan plan) {
        FarmerTradePlan safePlan = plan == null ? new FarmerTradePlan("wheat", 0, WHEAT_PER_EMERALD) : plan;
        return "trade:farmer:plan="
            + TradeProfessionStrategySupport.normalize(safePlan.crop())
            + ":max_trades="
            + Math.max(0, safePlan.maxTrades())
            + ":ratio="
            + Math.max(1, safePlan.cropPerEmerald());
    }

    String strategyStatus(List<String> offerItems, int budget) {
        String focus = budget < 8
            ? TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("bread", "wheat", "carrot", "potato"), "bread")
            : TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("golden_carrot", "pumpkin_pie", "bread"), "bread");
        return TradeProfessionStrategySupport.emit("farmer", focus, budget);
    }
}
