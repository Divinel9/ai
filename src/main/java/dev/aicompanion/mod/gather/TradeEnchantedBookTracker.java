package dev.aicompanion.mod.gather;

import java.util.List;

final class TradeEnchantedBookTracker {
    private final TradeAdvancedCoordinator advancedCoordinator = new TradeAdvancedCoordinator();

    String emitCode(List<String> books) {
        return this.advancedCoordinator.bookCode(books);
    }
}
