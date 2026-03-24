package dev.aicompanion.mod.gather;

import java.util.List;

final class TradeStrategyLeatherworker {
    String getBestTrade(int villagerLevel, int emeralds) {
        if (villagerLevel >= 3 && emeralds >= 18) {
            return "saddle";
        }
        if (villagerLevel >= 2) {
            return "item_frame";
        }
        return "leather_boots";
    }

    int getLeatherValue(int amount) {
        return Math.max(0, amount) / 4;
    }

    boolean shouldBuyArmor(String armorType, boolean hasArmor) {
        return !hasArmor && armorType != null && armorType.contains("leather");
    }

    String emitCode(String trade, int cost) {
        return "trade:leatherworker:focus=" + TradeProfessionStrategySupport.normalize(trade) + ":cost=" + Math.max(0, cost);
    }

    String strategyStatus(List<String> offerItems, int budget) {
        String focus = budget >= 18
            ? TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("saddle", "leather_horse_armor", "item_frame"), "saddle")
            : TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("leather_boots", "item_frame", "leather"), "leather_boots");
        return TradeProfessionStrategySupport.emit("leatherworker", focus, budget);
    }
}
