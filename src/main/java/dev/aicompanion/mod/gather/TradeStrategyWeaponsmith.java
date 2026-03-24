package dev.aicompanion.mod.gather;

import java.util.List;

final class TradeStrategyWeaponsmith {
    static final double EQUIPMENT_UPGRADE_THRESHOLD = 0.5D;

    record SmithTradePlan(String focus, double upgradeScore, boolean upgradeNeeded) {}

    String getBestTrade(int villagerLevel, int emeralds) {
        if (villagerLevel >= 4 && emeralds >= 18) {
            return "diamond_sword";
        }
        if (villagerLevel >= 2 && emeralds >= 10) {
            return "iron_sword";
        }
        return "stone_sword";
    }

    int getWeaponValue(String weaponType, String material) {
        int materialScore = switch (material == null ? "" : material) {
            case "diamond" -> 6;
            case "iron" -> 4;
            case "stone" -> 2;
            default -> 1;
        };
        int weaponScore = switch (weaponType == null ? "" : weaponType) {
            case "sword" -> 4;
            case "axe" -> 3;
            default -> 1;
        };
        return materialScore + weaponScore;
    }

    boolean shouldBuyWeapon(String currentWeapon, String offered, int price) {
        return !TradeProfessionStrategySupport.normalize(currentWeapon).equals(TradeProfessionStrategySupport.normalize(offered))
            && price <= 18;
    }

    SmithTradePlan getSmithStrategy(String currentMaterial, List<String> offerItems) {
        String focus = TradeProfessionStrategySupport.chooseFocus(
            offerItems,
            List.of("diamond_sword", "diamond_axe", "iron_sword", "stone_sword"),
            getBestTrade(4, 18)
        );
        double currentTier = TradeProfessionStrategySupport.materialTier(currentMaterial);
        double offeredTier = TradeProfessionStrategySupport.materialTier(TradeProfessionStrategySupport.materialFromItem(focus));
        double upgradeScore = Math.max(0.0D, offeredTier - currentTier);
        return new SmithTradePlan(focus, upgradeScore, upgradeScore >= EQUIPMENT_UPGRADE_THRESHOLD);
    }

    String emitCode(String weapon, int cost) {
        return "trade:weaponsmith:focus=" + TradeProfessionStrategySupport.normalize(weapon) + ":cost=" + Math.max(0, cost);
    }

    String emitPlanCode(SmithTradePlan plan) {
        SmithTradePlan safePlan = plan == null ? new SmithTradePlan("iron_sword", 0.0D, false) : plan;
        return "trade:weaponsmith:plan="
            + TradeProfessionStrategySupport.normalize(safePlan.focus())
            + ":upgrade="
            + String.format(java.util.Locale.ROOT, "%.2f", Math.max(0.0D, safePlan.upgradeScore()))
            + ":needed="
            + safePlan.upgradeNeeded();
    }

    String strategyStatus(List<String> offerItems, int budget) {
        String focus = budget >= 18
            ? TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("diamond_sword", "diamond_axe", "iron_sword"), "diamond_sword")
            : TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("iron_sword", "iron_axe", "stone_sword"), "iron_sword");
        return TradeProfessionStrategySupport.emit("weaponsmith", focus, budget);
    }
}
