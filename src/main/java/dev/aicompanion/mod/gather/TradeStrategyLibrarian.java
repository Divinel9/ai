package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;

final class TradeStrategyLibrarian {
    static final int LIBRARIAN_RESET_MAX_ATTEMPTS = 20;
    static final double MENDING_VALUE = 1.0D;
    static final double FORTUNE_VALUE = 0.95D;
    static final double PROTECTION_VALUE = 0.9D;

    record LibrarianHuntPlan(String focus, int attempts, boolean resetNeeded) {}
    record LibrarianTradePlan(String enchantment, double valueScore, boolean worthBuying) {}

    String getBestTrade(int villagerLevel, int emeralds) {
        if (villagerLevel >= 3 && emeralds >= 20) {
            return "enchanted_book";
        }
        if (villagerLevel >= 2 && emeralds >= 10) {
            return "name_tag";
        }
        return "bookshelf";
    }

    int getBookValue(String enchantment, int level) {
        String normalized = enchantment == null ? "" : enchantment.toLowerCase(Locale.ROOT);
        int base = switch (normalized) {
            case "mending", "efficiency", "sharpness", "protection" -> 10;
            case "unbreaking", "fortune", "silk_touch" -> 9;
            default -> 4;
        };
        return base + Math.max(0, level - 1);
    }

    boolean shouldBuyBook(String enchant, int price) {
        return getBookValue(enchant, 1) * 2 >= Math.max(1, price);
    }

    LibrarianTradePlan getLibrarianStrategy(List<String> offerItems, int price) {
        String enchantment = TradeProfessionStrategySupport.chooseFocus(
            offerItems,
            List.of("mending", "fortune", "protection", "efficiency", "unbreaking"),
            "bookshelf"
        );
        double valueScore = switch (TradeProfessionStrategySupport.normalize(enchantment)) {
            case "mending" -> MENDING_VALUE;
            case "fortune" -> FORTUNE_VALUE;
            case "protection" -> PROTECTION_VALUE;
            case "efficiency" -> 0.88D;
            case "unbreaking" -> 0.84D;
            default -> 0.3D;
        };
        return new LibrarianTradePlan(enchantment, valueScore, valueScore * 20.0D >= Math.max(1, price));
    }

    String emitCode(String enchant, int level, int cost) {
        return "trade:librarian:enchant=" + TradeProfessionStrategySupport.normalize(enchant)
            + ":level=" + Math.max(0, level)
            + ":cost=" + Math.max(0, cost);
    }

    String emitPlanCode(LibrarianTradePlan plan) {
        LibrarianTradePlan safePlan = plan == null ? new LibrarianTradePlan("bookshelf", 0.0D, false) : plan;
        return "trade:librarian:plan="
            + TradeProfessionStrategySupport.normalize(safePlan.enchantment())
            + ":value="
            + String.format(Locale.ROOT, "%.2f", Math.max(0.0D, safePlan.valueScore()))
            + ":buy="
            + safePlan.worthBuying();
    }

    String strategyStatus(List<String> offerItems, int budget) {
        String focus = budget >= 20
            ? TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("enchanted_book", "name_tag", "lantern"), "enchanted_book")
            : TradeProfessionStrategySupport.chooseFocus(offerItems, List.of("bookshelf", "lantern", "glass"), "bookshelf");
        return TradeProfessionStrategySupport.emit("librarian", focus, budget);
    }

    LibrarianHuntPlan huntLibrarian(List<String> desiredEnchantments) {
        List<String> desires = desiredEnchantments == null ? List.of() : desiredEnchantments;
        String focus = desires.isEmpty() ? "mending" : desires.getFirst().toLowerCase(Locale.ROOT);
        int attempts = Math.min(LIBRARIAN_RESET_MAX_ATTEMPTS, Math.max(1, desires.size() * 4));
        return new LibrarianHuntPlan(focus, attempts, !desires.isEmpty());
    }

    String emitHuntCode(LibrarianHuntPlan plan) {
        LibrarianHuntPlan safePlan = plan == null ? new LibrarianHuntPlan("mending", 1, false) : plan;
        return "trade:librarian_hunt:focus=" + safePlan.focus()
            + ":attempts=" + safePlan.attempts()
            + ":reset=" + safePlan.resetNeeded();
    }
}
