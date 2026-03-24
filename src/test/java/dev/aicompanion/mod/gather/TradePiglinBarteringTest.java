package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradePiglinBarteringTest {
    @Test
    void testEvaluateBarteringValue() {
        TradePiglinBartering bartering = new TradePiglinBartering();

        assertEquals("trade:piglin_barter:item=gold_ingot:value=6", bartering.emitCode("gold_ingot", bartering.evaluateBarteringValue("gold_ingot", 2)));
    }
}
