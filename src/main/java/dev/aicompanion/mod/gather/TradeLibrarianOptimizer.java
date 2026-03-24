package dev.aicompanion.mod.gather;

import java.util.List;

final class TradeLibrarianOptimizer {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(List<String> books, boolean heroOfVillage) {
        return "trade:librarian_optimize:" + this.advancedCoordinator.bookCode(books)
            + ":hero=" + heroOfVillage;
    }
}
