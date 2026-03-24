package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Map;

final class TradeStrategyFletcher {
    static final int FISHERMAN_FISH_MIN = 6;

    String getBestTrade(int villagerLevel, int emeralds) {
        if (villagerLevel >= 3 && emeralds >= 14) {
            return "bow";
        }
        if (villagerLevel >= 2 && emeralds >= 10) {
            return "crossbow";
        }
        return "arrow";
    }

    int getArrowValue(String arrowType) {
        String normalized = arrowType == null ? "" : arrowType;
        return switch (normalized) {
            case "spectral_arrow" -> 8;
            case "tipped_arrow" -> 7;
            case "arrow" -> 3;
            default -> 2;
        };
    }

    boolean shouldBuyBow(int currentBowDurability, int price) {
        return currentBowDurability < 100 && price <= 14;
    }

    String getFishermanStrategy(Map<String, Integer> inventory) {
        int fish = inventory == null ? 0 : Math.max(0, inventory.getOrDefault("cod", 0) + inventory.getOrDefault("salmon", 0));
        return "trade:fisherman:plan=fish:stock=" + fish + ":ready=" + (fish >= FISHERMAN_FISH_MIN);
    }

    String getCartographerStrategy(Map<String, Integer> inventory) {
        int paper = inventory == null ? 0 : Math.max(0, inventory.getOrDefault("paper", 0));
        int compass = inventory == null ? 0 : Math.max(0, inventory.getOrDefault("compass", 0));
        return "trade:cartographer:plan=paper:stock=" + paper + ":compass=" + compass;
    }

    String emitCode(String trade, int cost) {
        return "trade:fletcher:focus=" + TradeProfessionStrategySupport.normalize(trade) + ":cost=" + Math.max(0, cost);
    }

    String strategyStatus(List<String> offerItems, int budget) {
        String focus = budget >= 14
            ? TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("bow", "crossbow", "arrow"), "bow")
            : TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("arrow", "bow", "flint"), "arrow");
        return TradeProfessionStrategySupport.emit("fletcher", focus, budget);
    }
}
