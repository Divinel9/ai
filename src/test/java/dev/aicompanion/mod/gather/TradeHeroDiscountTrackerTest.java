package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeHeroDiscountTrackerTest {
    @Test
    void testTrackHeroDiscount() {
        TradeHeroDiscountTracker tracker = new TradeHeroDiscountTracker();

        assertEquals(
            "trade:hero_discount:active=true:remaining=48000",
            tracker.emitCode(tracker.trackHeroDiscount(true, 60000L))
        );
    }
}
