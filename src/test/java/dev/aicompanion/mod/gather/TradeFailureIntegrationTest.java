package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TradeFailureIntegrationTest {
    @Test
    void belowThresholdReturnsRetry() {
        assertEquals("trade:retry:0", TradeTaskController.tradeFailureStatus(0));
        assertEquals("trade:retry:1", TradeTaskController.tradeFailureStatus(1));
        assertEquals("trade:retry:2", TradeTaskController.tradeFailureStatus(2));
    }

    @Test
    void atThresholdSeeksOtherVillager() {
        assertEquals("trade:seek_other_villager", TradeTaskController.tradeFailureStatus(3));
    }

    @Test
    void aboveThresholdAlsoSeeks() {
        assertEquals("trade:seek_other_villager", TradeTaskController.tradeFailureStatus(10));
    }

    @Test
    void shouldSeekReturnsFalseBeforeThreshold() {
        assertFalse(TradeTaskController.shouldSeekOtherVillager(0));
        assertFalse(TradeTaskController.shouldSeekOtherVillager(2));
    }

    @Test
    void shouldSeekReturnsTrueAtThreshold() {
        assertTrue(TradeTaskController.shouldSeekOtherVillager(3));
        assertTrue(TradeTaskController.shouldSeekOtherVillager(5));
    }
}
