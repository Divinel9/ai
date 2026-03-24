package dev.aicompanion.mod.gather;

import java.util.List;

final class TradeBookCycler {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(int books, int librarians, List<String> desiredBooks) {
        return "trade:book_cycle:stock=" + Math.max(0, books)
            + ":villagers=" + Math.max(0, librarians)
            + ":batches=" + this.advancedCoordinator.cycleBatches(books, 12)
            + ":" + this.advancedCoordinator.bookCode(desiredBooks);
    }
}
