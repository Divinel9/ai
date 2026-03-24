package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityTaskControllerPhase44Test {
    @Test
    void fuelThresholdAndSleepHelpersRemainStable() {
        assertTrue(UtilityTaskController.needsFuel(2));
        assertFalse(UtilityTaskController.needsFuel(5));
        assertEquals("furnace:fuel_low:current=2", UtilityTaskController.fuelLowStatusCode(2));
        assertTrue(UtilityTaskController.shouldSleep(13000L));
        assertFalse(UtilityTaskController.shouldSleep(6000L));
    }

    @Test
    void rememberedBedAndUsageTrackingWork() {
        UtilityTaskController controller = new UtilityTaskController(new InventoryController());
        BlockPos bed = new BlockPos(3, 64, 5);
        controller.registerBed(bed);
        controller.recordUsage("furnace", 1000L);
        controller.recordUsage("furnace", 2000L);
        controller.recordUsage("bed", 3000L);

        assertEquals(bed, controller.getRegisteredBed().orElseThrow());
        assertEquals("furnace", UtilityTaskController.mostUsedUtility(Map.of("furnace", 2, "bed", 1)));
        assertEquals(List.of("utility:usage:bed=1", "utility:usage:furnace=2"), UtilityTaskController.utilityUsageReport(new LinkedHashMap<>(Map.of("furnace", 2, "bed", 1))));
    }
}
