package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class GiftAppreciatorTest {
    @Test
    void marksRareGiftAsWarmOrHigher() {
        GiftAppreciator appreciator = new GiftAppreciator();
        assertEquals("warm", appreciator.appreciate("diamond", 1, true, false).band());
    }
}
