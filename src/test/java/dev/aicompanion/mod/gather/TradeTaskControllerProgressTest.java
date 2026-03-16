package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TradeTaskControllerProgressTest {
    @Test
    void verifiesMerchantOffersVisibleFromRuntimeOfferCount() {
        assertTrue(TradeTaskController.verifyMerchantOffersVisible(1));
        assertTrue(TradeTaskController.verifyMerchantOffersVisible(3));
        assertFalse(TradeTaskController.verifyMerchantOffersVisible(0));
        assertFalse(TradeTaskController.verifyMerchantOffersVisible(-1));
    }

    @Test
    void derivesTradeSpecificOutcomeKinds() {
        assertEquals("offers_visible", TradeTaskController.tradeOutcomeKind(true, "Observed nearby merchant offers from farmer"));
        assertEquals("merchant_not_found", TradeTaskController.tradeOutcomeKind(false, "Wanted to check villager trades, but no matching nearby merchant was found"));
        assertEquals("offers_not_visible", TradeTaskController.tradeOutcomeKind(false, "Reached a nearby merchant, but there were no visible trade offers"));
        assertEquals("trade_failed", TradeTaskController.tradeOutcomeKind(false, "Unexpected trade stop"));
    }
}
