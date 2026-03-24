package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class TradeStrategyLibrarianTest {
    @Test
    void testHuntLibrarian() {
        TradeStrategyLibrarian strategy = new TradeStrategyLibrarian();

        assertEquals("trade:librarian_hunt:focus=mending:attempts=8:reset=true", strategy.emitHuntCode(strategy.huntLibrarian(List.of("mending", "efficiency"))));
    }
}
