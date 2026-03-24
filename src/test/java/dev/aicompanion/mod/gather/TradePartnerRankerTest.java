package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class TradePartnerRankerTest {
    @Test
    void testRankPartners() {
        TradePartnerRanker ranker = new TradePartnerRanker();

        assertEquals(
            "trade:partner_rank:top=merchant_b:count=3:rank=1",
            ranker.emitCode(ranker.rankPartners(List.of("merchant_a", "merchant_b", "merchant_c"), Map.of("merchant_a", 20, "merchant_b", 80, "merchant_c", 40)))
        );
    }
}
