package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class UtilityTaskControllerProgressTest {
    @Test
    void verifiesToggleFromObservedBlockStateChange() {
        assertTrue(UtilityTaskController.verifyToggleApplied(true, true, false));
        assertTrue(UtilityTaskController.verifyToggleApplied(true, false, true));
        assertFalse(UtilityTaskController.verifyToggleApplied(true, false, false));
        assertFalse(UtilityTaskController.verifyToggleApplied(false, true, false));
    }

    @Test
    void verifiesJukeboxAndBellInteractionGuards() {
        assertTrue(UtilityTaskController.verifyJukeboxInteraction(true, true));
        assertFalse(UtilityTaskController.verifyJukeboxInteraction(false, true));
        assertFalse(UtilityTaskController.verifyJukeboxInteraction(true, false));
        assertTrue(UtilityTaskController.verifyBellInteraction(true));
        assertFalse(UtilityTaskController.verifyBellInteraction(false));
    }

    @Test
    void derivesUtilitySpecificOutcomeKinds() {
        assertEquals("toggle_verified", UtilityTaskController.utilityOutcomeKind("toggle_block", true, "Toggled nearby utility block at 1,64,1"));
        assertEquals("toggle_target_not_found", UtilityTaskController.utilityOutcomeKind("toggle_block", false, "Wanted to use a nearby utility block, but no matching toggleable block was found"));
        assertEquals("toggle_unverified", UtilityTaskController.utilityOutcomeKind("toggle_block", false, "Reached a nearby utility block, but the toggled state did not verify"));
        assertEquals("bell_rung", UtilityTaskController.utilityOutcomeKind("ring_bell", true, "Rang nearby bell at 1,64,1"));
        assertEquals("bell_state_invalid", UtilityTaskController.utilityOutcomeKind("ring_bell", false, "Reached a nearby bell target, but the bell state was no longer valid"));
        assertEquals("jukebox_started", UtilityTaskController.utilityOutcomeKind("play_jukebox", true, "Started nearby jukebox playback at 1,64,1"));
        assertEquals("jukebox_disc_missing", UtilityTaskController.utilityOutcomeKind("play_jukebox", false, "Wanted to play a nearby jukebox, but no carried music disc was available"));
    }
}
