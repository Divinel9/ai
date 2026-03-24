package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class TradeMerchantRelationshipTest {
    @Test
    void testRecordReputation() {
        TradeMerchantRelationship relationship = new TradeMerchantRelationship();

        assertEquals(20, relationship.recordReputation("merchant_a", 20));
        assertEquals("trade:reputation:merchant=merchant_a:value=20", relationship.emitReputationCode("merchant_a"));
    }

    @Test
    void testBuildRelationshipMap() {
        TradeMerchantRelationship relationship = new TradeMerchantRelationship();
        relationship.recordReputation("merchant_a", 85);
        relationship.recordReputation("merchant_b", 40);

        assertEquals(Map.of("merchant_a", "trusted", "merchant_b", "known"), relationship.buildRelationshipMap(List.of("merchant_a", "merchant_b")));
    }
}
