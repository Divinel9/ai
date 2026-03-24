package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class UtilityTaskControllerTest {
    @Test
    void mapsJukeboxRequestsToRuntimeAction() {
        assertEquals("play_jukebox", UtilityTaskController.requestedJukeboxAction("play"));
        assertEquals("play_jukebox", UtilityTaskController.requestedJukeboxAction("stop"));
    }

    @Test
    void mapsLeverRequestsToToggleRuntimeAction() {
        assertEquals("toggle_block", UtilityTaskController.requestedLeverAction(true));
        assertEquals("toggle_block", UtilityTaskController.requestedLeverAction(false));
    }

    @Test
    void mapsBedRequestsToSleepRuntimeAction() {
        assertEquals("use_bed", UtilityTaskController.requestedBedAction());
    }

    @Test
    void exposesBellAndFurnaceFuelHelpers() {
        assertEquals("ring_bell", UtilityTaskController.requestedBellAction());
        assertEquals("fuel_furnace", UtilityTaskController.requestedFurnaceFuelAction("coal"));
        assertEquals("coal", UtilityTaskController.normalizeFurnaceFuelTarget("석탄"));
        assertTrue(UtilityTaskController.verifyFurnaceFuelQueued(true, 1));
    }
}
