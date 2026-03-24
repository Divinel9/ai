package dev.aicompanion.mod.gather;

import java.util.List;

final class TradeEnchantmentSeeker {
    private final TradeEnchantedBookPriority tradeEnchantedBookPriority = new TradeEnchantedBookPriority();

    String emitCode(List<String> books) {
        List<String> prioritized = this.tradeEnchantedBookPriority.prioritizeEnchantedBooks(books == null ? List.of() : books);
        String first = prioritized.isEmpty() ? "book" : prioritized.getFirst();
        return "trade:enchantment_seek:" + this.tradeEnchantedBookPriority.emitCode(first, 1);
    }
}
