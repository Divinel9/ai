package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TradeFailureStrategyTest {
    @Test
    void noSwitchBelowThreshold() {
        assertFalse(TradeTaskController.shouldSeekOtherVillager(0));
        assertFalse(TradeTaskController.shouldSeekOtherVillager(2));
    }

    @Test
    void switchAtThreshold() {
        assertTrue(TradeTaskController.shouldSeekOtherVillager(3));
        assertTrue(TradeTaskController.shouldSeekOtherVillager(5));
    }

    @Test
    void retryStatusBelowThreshold() {
        assertEquals("trade:retry:0", TradeTaskController.tradeFailureStatus(0));
        assertEquals("trade:retry:2", TradeTaskController.tradeFailureStatus(2));
    }

    @Test
    void seekOtherVillagerStatusAtThreshold() {
        assertEquals("trade:seek_other_villager", TradeTaskController.tradeFailureStatus(3));
        assertEquals("trade:seek_other_villager", TradeTaskController.tradeFailureStatus(10));
    }
}
