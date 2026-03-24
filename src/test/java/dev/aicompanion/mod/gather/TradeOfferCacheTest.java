package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeOfferCacheTest {
    @Test
    void testCacheAndGet() {
        TradeOfferCache cache = new TradeOfferCache();

        cache.cacheOffer("merchant_a", "bread", 3, 200L);

        assertEquals("trade:offer_cache:merchant=merchant_a:item=bread:price=3:tick=200", cache.emitCode(cache.getCachedOffer("merchant_a", "bread")));
    }
}
