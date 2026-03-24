package dev.aicompanion.mod.gather;

import java.util.List;

final class TradeStrategyCleric {
    static final double ENDER_PEARL_VALUE = 0.85D;
    static final double GLOWSTONE_VALUE = 0.7D;

    record ClericTradePlan(String focus, double value, boolean supportsBrewing) {}

    String getBestTrade(int villagerLevel, int emeralds) {
        if (villagerLevel >= 4 && emeralds >= 16) {
            return "ender_pearl";
        }
        if (villagerLevel >= 2 && emeralds >= 8) {
            return "glowstone";
        }
        return "redstone";
    }

    int getEnchantmentValue(int level) {
        return Math.max(1, level * 2);
    }

    boolean shouldBuyXpBottle(int currentXp, int price) {
        return currentXp < 20 && price <= Math.max(4, 20 - Math.max(0, currentXp));
    }

    ClericTradePlan getClericStrategy(List<String> offerItems) {
        String focus = TradeProfessionStrategySupport.chooseFocus(
            offerItems,
            List.of("ender_pearl", "glowstone", "redstone", "lapis_lazuli"),
            "redstone"
        );
        double value = switch (TradeProfessionStrategySupport.normalize(focus)) {
            case "ender_pearl" -> ENDER_PEARL_VALUE;
            case "glowstone" -> GLOWSTONE_VALUE;
            case "redstone" -> 0.62D;
            case "lapis_lazuli" -> 0.58D;
            default -> 0.3D;
        };
        boolean brewing = "glowstone".equals(focus) || "redstone".equals(focus);
        return new ClericTradePlan(focus, value, brewing);
    }

    String emitCode(String trade, int cost) {
        return "trade:cleric:focus=" + TradeProfessionStrategySupport.normalize(trade) + ":cost=" + Math.max(0, cost);
    }

    String emitPlanCode(ClericTradePlan plan) {
        ClericTradePlan safePlan = plan == null ? new ClericTradePlan("redstone", 0.0D, false) : plan;
        return "trade:cleric:plan="
            + TradeProfessionStrategySupport.normalize(safePlan.focus())
            + ":value="
            + String.format(java.util.Locale.ROOT, "%.2f", Math.max(0.0D, safePlan.value()))
            + ":brew="
            + safePlan.supportsBrewing();
    }

    String strategyStatus(List<String> offerItems, int budget) {
        String focus = budget >= 16
            ? TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("ender_pearl", "glowstone", "redstone"), "ender_pearl")
            : TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("redstone", "lapis_lazuli", "glowstone"), "redstone");
        return TradeProfessionStrategySupport.emit("cleric", focus, budget);
    }
}
