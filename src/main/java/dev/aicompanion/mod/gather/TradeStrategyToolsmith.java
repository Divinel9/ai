package dev.aicompanion.mod.gather;

import java.util.List;

final class TradeStrategyToolsmith {
    static final double EQUIPMENT_UPGRADE_THRESHOLD = 0.5D;

    record SmithTradePlan(String focus, double upgradeScore, boolean upgradeNeeded) {}

    String getBestTrade(int villagerLevel, int emeralds) {
        if (villagerLevel >= 4 && emeralds >= 18) {
            return "diamond_pickaxe";
        }
        if (villagerLevel >= 2 && emeralds >= 10) {
            return "iron_pickaxe";
        }
        return "stone_axe";
    }

    int getToolValue(String toolType, String material) {
        int materialScore = switch (material == null ? "" : material) {
            case "diamond" -> 6;
            case "iron" -> 4;
            case "stone" -> 2;
            default -> 1;
        };
        int toolScore = switch (toolType == null ? "" : toolType) {
            case "pickaxe" -> 4;
            case "axe", "hoe" -> 3;
            case "shovel" -> 2;
            default -> 1;
        };
        return materialScore + toolScore;
    }

    boolean shouldUpgradeTool(String currentMaterial, int price) {
        return !"diamond".equals(currentMaterial) && price <= 18;
    }

    SmithTradePlan getSmithStrategy(String currentMaterial, List<String> offerItems) {
        String focus = TradeProfessionStrategySupport.chooseFocus(
            offerItems,
            List.of("diamond_pickaxe", "iron_pickaxe", "diamond_hoe", "stone_axe"),
            getBestTrade(4, 18)
        );
        double currentTier = TradeProfessionStrategySupport.materialTier(currentMaterial);
        double offeredTier = TradeProfessionStrategySupport.materialTier(TradeProfessionStrategySupport.materialFromItem(focus));
        double upgradeScore = Math.max(0.0D, offeredTier - currentTier);
        return new SmithTradePlan(focus, upgradeScore, upgradeScore >= EQUIPMENT_UPGRADE_THRESHOLD);
    }

    String emitCode(String tool, int cost) {
        return "trade:toolsmith:focus=" + TradeProfessionStrategySupport.normalize(tool) + ":cost=" + Math.max(0, cost);
    }

    String emitPlanCode(SmithTradePlan plan) {
        SmithTradePlan safePlan = plan == null ? new SmithTradePlan("iron_pickaxe", 0.0D, false) : plan;
        return "trade:toolsmith:plan="
            + TradeProfessionStrategySupport.normalize(safePlan.focus())
            + ":upgrade="
            + String.format(java.util.Locale.ROOT, "%.2f", Math.max(0.0D, safePlan.upgradeScore()))
            + ":needed="
            + safePlan.upgradeNeeded();
    }

    String strategyStatus(List<String> offerItems, int budget) {
        String focus = budget >= 18
            ? TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("diamond_pickaxe", "diamond_hoe", "iron_pickaxe"), "diamond_pickaxe")
            : TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("iron_pickaxe", "iron_shovel", "stone_axe"), "iron_pickaxe");
        return TradeProfessionStrategySupport.emit("toolsmith", focus, budget);
    }
}
