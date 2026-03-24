package dev.aicompanion.mod.gather;

import java.util.Map;

final class FarmingCropCalendar {
    static final long CALENDAR_DAY_TICKS = 24000L;

    record TimeWindow(long startTick, long endTick) {}

    private static final Map<String, Long> GROWTH_DAYS = Map.of(
        "wheat", 3L,
        "carrot", 2L,
        "potato", 2L,
        "beetroot", 2L,
        "melon", 4L
    );

    TimeWindow getPlantingWindow(String cropType, long currentTick) {
        long windowStart = Math.max(0L, currentTick - Math.floorMod(currentTick, CALENDAR_DAY_TICKS));
        long preferredDays = GROWTH_DAYS.getOrDefault(normalize(cropType), 2L);
        return new TimeWindow(windowStart, windowStart + (preferredDays * CALENDAR_DAY_TICKS));
    }

    TimeWindow getHarvestWindow(String cropType, long plantedTick) {
        long growthDays = GROWTH_DAYS.getOrDefault(normalize(cropType), 2L);
        long start = Math.max(0L, plantedTick) + (growthDays * CALENDAR_DAY_TICKS);
        return new TimeWindow(start, start + CALENDAR_DAY_TICKS);
    }

    String emitCode(String cropType, TimeWindow plantingWindow) {
        TimeWindow normalizedWindow = plantingWindow == null ? new TimeWindow(0L, 0L) : plantingWindow;
        return "farm:calendar:crop=" + normalize(cropType)
            + ":start=" + normalizedWindow.startTick()
            + ":end=" + normalizedWindow.endTick();
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(java.util.Locale.ROOT);
    }
}
