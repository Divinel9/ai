package dev.aicompanion.mod.gather;

import java.util.List;

final class TradeStrategyArmorer {
    static final int DIAMOND_THRESHOLD = 20;
    static final int LEVEL_MASTER = 4;
    static final double EQUIPMENT_UPGRADE_THRESHOLD = 0.5D;

    record SmithTradePlan(String focus, double upgradeScore, boolean upgradeNeeded) {}

    String getBestTrade(int villagerLevel, int emeralds) {
        if (villagerLevel >= LEVEL_MASTER && emeralds >= DIAMOND_THRESHOLD) {
            return "diamond_chestplate";
        }
        if (villagerLevel >= 2 && emeralds >= 12) {
            return "iron_chestplate";
        }
        return "shield";
    }

    int getTradeValue(String armorType) {
        String normalized = armorType == null ? "" : armorType;
        return switch (normalized) {
            case "diamond_chestplate" -> 9;
            case "diamond_helmet" -> 8;
            case "iron_chestplate" -> 6;
            case "iron_boots" -> 4;
            case "shield" -> 5;
            default -> 2;
        };
    }

    boolean shouldLevelUp(int currentLevel, int emeralds) {
        return currentLevel < LEVEL_MASTER && emeralds >= Math.max(8, currentLevel * 5);
    }

    SmithTradePlan getSmithStrategy(String currentMaterial, List<String> offerItems) {
        String focus = TradeProfessionStrategySupport.chooseFocus(
            offerItems,
            List.of("diamond_chestplate", "diamond_helmet", "iron_chestplate", "shield"),
            getBestTrade(LEVEL_MASTER, DIAMOND_THRESHOLD)
        );
        double currentTier = TradeProfessionStrategySupport.materialTier(currentMaterial);
        double offeredTier = TradeProfessionStrategySupport.materialTier(TradeProfessionStrategySupport.materialFromItem(focus));
        double upgradeScore = Math.max(0.0D, offeredTier - currentTier);
        return new SmithTradePlan(focus, upgradeScore, upgradeScore >= EQUIPMENT_UPGRADE_THRESHOLD);
    }

    String emitCode(String trade, int cost) {
        return "trade:armorer:focus=" + TradeProfessionStrategySupport.normalize(trade) + ":cost=" + Math.max(0, cost);
    }

    String emitPlanCode(SmithTradePlan plan) {
        SmithTradePlan safePlan = plan == null ? new SmithTradePlan("shield", 0.0D, false) : plan;
        return "trade:armorer:plan="
            + TradeProfessionStrategySupport.normalize(safePlan.focus())
            + ":upgrade="
            + String.format(java.util.Locale.ROOT, "%.2f", Math.max(0.0D, safePlan.upgradeScore()))
            + ":needed="
            + safePlan.upgradeNeeded();
    }

    String strategyStatus(List<String> offerItems, int budget) {
        String focus = budget >= 20
            ? TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("diamond_chestplate", "diamond_helmet", "iron_chestplate"), "diamond_chestplate")
            : TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("iron_chestplate", "iron_boots", "shield"), "iron_chestplate");
        return TradeProfessionStrategySupport.emit("armorer", focus, budget);
    }
}
