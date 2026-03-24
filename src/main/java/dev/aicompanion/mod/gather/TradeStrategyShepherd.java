package dev.aicompanion.mod.gather;

import java.util.List;

final class TradeStrategyShepherd {
    String getBestTrade(int villagerLevel, int emeralds) {
        if (villagerLevel >= 2 && emeralds >= 10) {
            return "painting";
        }
        return "white_wool";
    }

    int getWoolValue(String color, int amount) {
        int perBlock = switch (color == null ? "" : color) {
            case "blue_wool", "red_wool", "black_wool" -> 2;
            default -> 1;
        };
        return Math.max(0, amount) * perBlock;
    }

    boolean shouldBuyBed(boolean hasBed, int price) {
        return !hasBed && price <= 8;
    }

    String emitCode(String trade, int cost) {
        return "trade:shepherd:focus=" + TradeProfessionStrategySupport.normalize(trade) + ":cost=" + Math.max(0, cost);
    }

    String strategyStatus(List<String> offerItems, int budget) {
        String focus = budget >= 10
            ? TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("white_wool", "shears", "painting"), "white_wool")
            : TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("white_wool", "light_gray_wool", "black_wool"), "white_wool");
        return TradeProfessionStrategySupport.emit("shepherd", focus, budget);
    }
}
