package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class TradeRareItemWatchlistTest {
    @Test
    void testAddAndCheckWatchlist() {
        TradeRareItemWatchlist watchlist = new TradeRareItemWatchlist();
        watchlist.addToWatchlist("mending");
        watchlist.addToWatchlist("elytra");

        List<String> matched = watchlist.checkWatchlist(List.of("bread", "mending", "elytra"));

        assertEquals(List.of("mending", "elytra"), matched);
        assertEquals("trade:watchlist:items=2:matched=2", watchlist.emitCode(matched.size()));
    }
}
