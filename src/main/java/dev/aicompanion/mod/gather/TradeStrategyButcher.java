package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Map;

final class TradeStrategyButcher {
    static final int BUTCHER_MEAT_MIN = 14;

    String getBestTrade(int villagerLevel, int emeralds) {
        if (villagerLevel >= 4 && emeralds >= 12) {
            return "rabbit_stew";
        }
        if (villagerLevel >= 2) {
            return "cooked_porkchop";
        }
        return "cooked_chicken";
    }

    List<String> getSellableItems(Map<String, Integer> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return List.of();
        }
        return inventory.entrySet().stream()
            .filter(entry -> entry.getValue() != null && entry.getValue() > 0)
            .map(Map.Entry::getKey)
            .filter(item -> item.contains("chicken") || item.contains("pork") || item.contains("beef") || item.contains("mutton") || item.contains("rabbit"))
            .sorted()
            .toList();
    }

    int getProfitPerItem(String meatType) {
        String normalized = meatType == null ? "" : meatType;
        return switch (normalized) {
            case "rabbit_stew" -> 6;
            case "cooked_porkchop", "cooked_beef" -> 4;
            case "cooked_mutton", "cooked_chicken" -> 3;
            default -> 1;
        };
    }

    String getButcherStrategy(Map<String, Integer> inventory) {
        List<String> sellable = getSellableItems(inventory);
        String focus = sellable.isEmpty() ? "cooked_chicken" : sellable.getFirst();
        int stock = inventory == null ? 0 : Math.max(0, inventory.getOrDefault(focus, 0));
        return "trade:butcher:plan="
            + TradeProfessionStrategySupport.normalize(focus)
            + ":stock="
            + stock
            + ":ready="
            + (stock >= BUTCHER_MEAT_MIN);
    }

    String emitCode(String trade, int profit) {
        return "trade:butcher:focus=" + TradeProfessionStrategySupport.normalize(trade) + ":profit=" + Math.max(0, profit);
    }

    String strategyStatus(List<String> offerItems, int budget) {
        String focus = budget >= 12
            ? TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("cooked_porkchop", "rabbit_stew", "cooked_chicken"), "cooked_porkchop")
            : TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("cooked_chicken", "cooked_mutton", "dried_kelp"), "cooked_chicken");
        return TradeProfessionStrategySupport.emit("butcher", focus, budget);
    }
}
