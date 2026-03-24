package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class FarmingTaskControllerIdleAutonomyTest {
    @Test
    void suggestsHarvestWhenCropIsVisible() {
        assertEquals("farm:idle:harvest_ready", FarmingTaskController.idleAutonomySuggestion(true, true, 2, true));
    }

    @Test
    void suppressesRepeatedSuggestionDuringCooldown() {
        assertTrue(FarmingTaskController.isIdleSuggestCoolingDown(60));
        assertEquals(59, FarmingTaskController.nextIdleSuggestCooldown(60, false));
        assertFalse(FarmingTaskController.isIdleSuggestCoolingDown(0));
    }

    @Test
    void returnsNoSuggestionWhenNothingNeedsAttention() {
        assertEquals("", FarmingTaskController.idleAutonomySuggestion(false, false, 0, false));
        assertEquals(0, FarmingTaskController.nextIdleSuggestCooldown(0, false));
    }
}
