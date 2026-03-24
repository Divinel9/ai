package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TradeValueHoldListTest {
    @Test
    void testAddAndCheckHoldList() {
        TradeValueHoldList holdList = new TradeValueHoldList();

        holdList.addToHoldList("diamond", 4);

        assertTrue(holdList.isOnHoldList("diamond"));
        assertEquals("trade:hold:item=diamond:min=4", holdList.emitCode("diamond"));
    }
}
