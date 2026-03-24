package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityTaskControllerPhase40Test {
    @Test
    void sleepFuelAndSmeltHelpersHold() {
        assertTrue(UtilityTaskController.isSleepSafe(0));
        assertFalse(UtilityTaskController.isSleepSafe(3));
        assertEquals("utility:sleep_unsafe:3", UtilityTaskController.sleepUnsafeStatusCode(3));
        assertTrue(UtilityTaskController.canSleepSafely(true, true, 0));
        assertFalse(UtilityTaskController.canSleepSafely(true, true, 2));
        assertTrue(UtilityTaskController.verifySleepSuccess(1000L));
        assertFalse(UtilityTaskController.verifySleepSuccess(13000L));
        assertEquals("utility:sleep_success", UtilityTaskController.sleepResultStatusCode(true));
        assertEquals("charcoal", UtilityTaskController.selectBestFuel(Map.of("charcoal", 5, "oak_planks", 10), UtilityTaskController.FUEL_PRIORITY));
        assertTrue(UtilityTaskController.needsFuelRefill(true, true));
        assertEquals("utility:furnace_fuel:coal:8", UtilityTaskController.furnaceFuelStatusCode("coal", 8));
        assertTrue(UtilityTaskController.hasSmeltOutput(true));
        assertEquals("utility:smelt_complete:iron_ingot:4", UtilityTaskController.smeltCompleteStatusCode("iron_ingot", 4));
    }

    @Test
    void leverDiscPoiAndFallbackHelpersStayStable() {
        BlockPos pos = new BlockPos(100, 64, 200);
        UtilityTaskController controller = new UtilityTaskController(new InventoryController());
        controller.recordLeverState(pos, true);

        assertTrue(UtilityTaskController.getLeverState(Map.of(pos, true), pos));
        assertEquals("utility:lever:100,64,200:on", UtilityTaskController.leverStateStatusCode(pos, true));
        assertTrue(UtilityTaskController.isMusicDisc("music_disc_cat"));
        assertEquals(List.of("music_disc_13", "music_disc_cat"), UtilityTaskController.findMusicDiscs(Map.of("music_disc_cat", 1, "diamond", 5, "music_disc_13", 1)));
        assertEquals("music_disc_13", UtilityTaskController.selectDisc(List.of("music_disc_cat", "music_disc_13", "music_disc_blocks"), "music_disc_cat"));
        assertEquals("shelter", UtilityTaskController.utilityBlockPoiKind("bed"));
        assertEquals("workstation", UtilityTaskController.utilityBlockPoiKind("furnace"));
        assertTrue(UtilityTaskController.shouldRegisterPoi("bed"));
        assertEquals("shelter", UtilityTaskController.fallbackPoiKind("sleep"));
        assertEquals("workstation", UtilityTaskController.fallbackPoiKind("fuel_furnace"));
        assertEquals("utility:no_fallback:bed", UtilityTaskController.noFallbackStatusCode("bed"));
    }

    @Test
    void returnOriginAndUtilityChainHelpersWork() {
        UtilityTaskController controller = new UtilityTaskController(new InventoryController());
        controller.saveOriginPosition(new BlockPos(0, 64, 0));
        controller.enqueueUtilityAction("fuel_furnace");
        controller.enqueueUtilityAction("sleep");

        assertEquals(new BlockPos(0, 64, 0), controller.getOriginPosition());
        assertTrue(UtilityTaskController.shouldReturnToOrigin(new BlockPos(0, 64, 0), new BlockPos(50, 64, 50), 5));
        assertFalse(UtilityTaskController.shouldReturnToOrigin(new BlockPos(0, 64, 0), new BlockPos(2, 64, 1), 5));
        assertEquals("utility:returning_to_origin", UtilityTaskController.returnToOriginStatusCode());
        assertEquals("fuel_furnace", controller.dequeueNextAction());
        assertEquals("sleep", controller.dequeueNextAction());
        assertTrue(UtilityTaskController.hasQueuedActions(2));
        assertEquals("utility:chain:fuel_furnace:sleep", UtilityTaskController.utilityChainStatusCode("fuel_furnace", "sleep"));
    }
}
