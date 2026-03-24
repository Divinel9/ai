package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingAutomationLevelTest {
    @Test
    void testCalculateAutomationLevel() {
        FarmingAutomationLevel level = new FarmingAutomationLevel();

        assertEquals(1, level.calculateAutomationLevel(false, false, false));
        assertEquals(5, level.calculateAutomationLevel(true, true, true));
        assertEquals("farm:automation:level=4", level.emitCode(4));
    }
}
