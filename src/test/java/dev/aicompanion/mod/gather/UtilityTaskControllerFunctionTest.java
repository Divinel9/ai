package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class UtilityTaskControllerFunctionTest {
    @Test
    void reportsMissingDiscForJukebox() {
        assertEquals("jukebox_disc_missing", UtilityTaskController.utilityOutcomeKind("play_jukebox", false, "Wanted to play a nearby jukebox, but no carried music disc was available"));
    }

    @Test
    void verifiesLeverToggleAndStateChangeKind() {
        assertTrue(UtilityTaskController.verifyToggleApplied(true, false, true));
        assertEquals("toggle_verified", UtilityTaskController.utilityOutcomeKind("toggle_block", true, "Toggled nearby utility block at 0,64,0"));
    }

    @Test
    void validatesBedSleepByTimeOfDay() {
        assertFalse(UtilityTaskController.canSleepAtTime(6000L));
        assertTrue(UtilityTaskController.canSleepAtTime(13000L));
        assertEquals("utility:bed:daytime", UtilityTaskController.sleepStatusMessage(false, true));
        assertEquals("bed_daytime", UtilityTaskController.utilityOutcomeKind("use_bed", false, "Wanted to sleep in a bed, but it was still daytime"));
        assertEquals("bed_rest_started", UtilityTaskController.utilityOutcomeKind("use_bed", true, "Reached nearby bed at 0,64,0 and started resting"));
    }
}
