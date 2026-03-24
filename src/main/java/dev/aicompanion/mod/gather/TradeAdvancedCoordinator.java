package dev.aicompanion.mod.gather;

import java.util.List;

final class TradeAdvancedCoordinator {
    private final TradeEmeraldPlanner tradeEmeraldPlanner = new TradeEmeraldPlanner();
    private final TradeEnchantedBookPriority tradeEnchantedBookPriority = new TradeEnchantedBookPriority();
    private final TradeHeroDiscountTracker tradeHeroDiscountTracker = new TradeHeroDiscountTracker();
    private final TradeGoldEconomy tradeGoldEconomy = new TradeGoldEconomy();

    String emeraldCode(int current, int projected, boolean canFarm) {
        return this.tradeEmeraldPlanner.emitCode(this.tradeEmeraldPlanner.plan(current, projected, canFarm));
    }

    int cycleBatches(int stock, int batchSize) {
        if (stock <= 0 || batchSize <= 0) {
            return 0;
        }
        return (int) Math.ceil(stock / (double) batchSize);
    }

    String heroCode(boolean active, long duration) {
        return this.tradeHeroDiscountTracker.emitCode(this.tradeHeroDiscountTracker.trackHeroDiscount(active, duration));
    }

    String bookCode(List<String> books) {
        List<String> prioritized = this.tradeEnchantedBookPriority.prioritizeEnchantedBooks(books);
        String first = prioritized.isEmpty() ? "book" : prioritized.getFirst();
        return "trade:enchanted_books:first=" + first
            + ":count=" + prioritized.size()
            + ":rank=" + Math.max(1, this.tradeEnchantedBookPriority.priorityScore(first, true));
    }

    String goldCode(int ingots, int nuggets) {
        return this.tradeGoldEconomy.emitCode(this.tradeGoldEconomy.trackGoldReserve(ingots, nuggets));
    }
}
