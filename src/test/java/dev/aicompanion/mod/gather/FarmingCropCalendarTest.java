package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingCropCalendarTest {
    @Test
    void testGetPlantingWindow() {
        FarmingCropCalendar calendar = new FarmingCropCalendar();

        FarmingCropCalendar.TimeWindow planting = calendar.getPlantingWindow("wheat", 25_000L);
        FarmingCropCalendar.TimeWindow harvest = calendar.getHarvestWindow("wheat", 10_000L);

        assertEquals(24_000L, planting.startTick());
        assertEquals(96_000L, planting.endTick());
        assertEquals(82_000L, harvest.startTick());
    }
}
