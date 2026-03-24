package dev.aicompanion.mod.gather;

import java.util.List;

final class TradeRareItemDetector {
    private final TradeRareItemWatchlist tradeRareItemWatchlist = new TradeRareItemWatchlist();

    TradeRareItemDetector() {
        this.tradeRareItemWatchlist.addDefaults();
    }

    String emitCode(List<String> offers) {
        int matched = this.tradeRareItemWatchlist.checkWatchlist(offers == null ? List.of() : offers).size();
        return "trade:rare_detect:" + this.tradeRareItemWatchlist.emitCode(matched);
    }
}
