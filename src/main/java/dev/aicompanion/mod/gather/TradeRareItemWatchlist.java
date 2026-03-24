package dev.aicompanion.mod.gather;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class TradeRareItemWatchlist {
    static final int WATCHLIST_MAX_ITEMS = 20;
    static final List<String> DEFAULT_ITEMS = List.of("mending", "silk_touch", "efficiency", "name_tag", "saddle");

    private final Set<String> watchlist = new LinkedHashSet<>();

    void addToWatchlist(String itemType) {
        if (itemType == null || itemType.isBlank() || watchlist.size() >= WATCHLIST_MAX_ITEMS) {
            return;
        }
        watchlist.add(normalize(itemType));
    }

    void addDefaults() {
        DEFAULT_ITEMS.forEach(this::addToWatchlist);
    }

    List<String> checkWatchlist(List<String> availableOffers) {
        if (availableOffers == null) {
            return List.of();
        }
        return availableOffers.stream()
            .map(this::normalize)
            .filter(watchlist::contains)
            .toList();
    }

    boolean shouldAutoBuy(List<String> availableOffers, int balance) {
        return balance > 0 && !checkWatchlist(availableOffers).isEmpty();
    }

    String emitCode(int matchedCount) {
        return "trade:watchlist:items=" + watchlist.size() + ":matched=" + Math.max(0, matchedCount);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "item" : value.toLowerCase(Locale.ROOT);
    }
}
