package dev.aicompanion.mod.gather;

final class TradeStrategySelector {
    static final int LOW_BUDGET_THRESHOLD = 10;
    static final int STRATEGY_MAP_SIZE = 11;
    static final boolean GENERIC_STRATEGY_ENABLED = true;
    static final long PROFESSION_CHECK_INTERVAL = 100L;

    String selectStrategy(MarketAnalyzer.Trend trend, double competition, int budget) {
        if (isLowBudget(budget)) {
            return "minimal";
        }
        if (trend == MarketAnalyzer.Trend.FALLING) {
            return "conservative";
        }
        if (trend == MarketAnalyzer.Trend.RISING && competition < 0.7D) {
            return "aggressive";
        }
        return "balanced";
    }

    String selectByProfession(String profession, int budget) {
        String normalized = profession == null ? "" : profession.toLowerCase(java.util.Locale.ROOT);
        return switch (normalized) {
            case "farmer" -> budget < 8 ? "bulk_sell" : "food_value";
            case "librarian" -> budget < 20 ? "cheap_roll" : "enchant_hunt";
            case "armorer", "toolsmith", "weaponsmith" -> budget < 18 ? "gear_upgrade" : "diamond_focus";
            case "fletcher" -> budget < 10 ? "arrow_supply" : "ranged_upgrade";
            case "cleric" -> budget < 16 ? "utility_buy" : "ender_focus";
            case "butcher", "shepherd", "leatherworker" -> "farm_pipeline";
            default -> GENERIC_STRATEGY_ENABLED ? "balanced" : "hold";
        };
    }

    boolean isLowBudget(int budget) {
        return budget < LOW_BUDGET_THRESHOLD;
    }

    String strategyStatusCode(String strategy) {
        return "trade:strategy:" + (strategy == null || strategy.isBlank() ? "balanced" : strategy);
    }
}
