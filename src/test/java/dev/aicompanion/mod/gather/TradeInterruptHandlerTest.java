package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeInterruptHandlerTest {
    @Test
    void testHandleInterrupt() {
        TradeInterruptHandler handler = new TradeInterruptHandler();

        assertEquals(
            "trade:interrupt:type=player_call:trade=bread_trade:action=pause:delay=60",
            handler.emitCode(handler.handleInterrupt("player_call", "bread_trade"))
        );
    }
}
