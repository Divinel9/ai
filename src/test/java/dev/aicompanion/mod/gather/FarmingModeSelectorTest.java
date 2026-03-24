package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingModeSelectorTest {
    @Test
    void testSelectMode() {
        FarmingModeSelector selector = new FarmingModeSelector();

        assertEquals("manual", selector.selectMode(5, true));
        assertEquals("assisted", selector.selectMode(2, false));
        assertEquals("auto", selector.selectMode(3, false));
    }
}
