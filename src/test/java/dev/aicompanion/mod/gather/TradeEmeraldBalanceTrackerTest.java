package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class TradeEmeraldBalanceTrackerTest {
    @Test
    void testTrackBalance() {
        TradeEmeraldBalanceTracker tracker = new TradeEmeraldBalanceTracker();
        tracker.trackBalance(4);
        tracker.trackBalance(12);

        assertEquals(List.of(12, 4), tracker.getBalanceHistory(2));
        assertEquals("trade:balance:entries=2:latest=12", tracker.emitCode());
    }
}
