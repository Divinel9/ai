package dev.aicompanion.mod.gather;

import java.util.Locale;

final class FarmingHarvestCalendar {
    static final long EARLY_REVIEW_TICKS = 400L;
    static final long STABLE_LATE_WINDOW_TICKS = 1200L;
    static final long DRY_LATE_WINDOW_TICKS = 2400L;

    record HarvestWindow(long startTick, long idealTick, long endTick, String mode) {}

    HarvestWindow plan(String cropType, long plantedTick, long predictedTick, boolean irrigated, boolean accelerated) {
        long normalizedPlantedTick = Math.max(0L, plantedTick);
        long idealTick = Math.max(normalizedPlantedTick, predictedTick);
        long earlyWindow = accelerated ? EARLY_REVIEW_TICKS : EARLY_REVIEW_TICKS * 2L;
        long lateWindow = irrigated ? STABLE_LATE_WINDOW_TICKS : DRY_LATE_WINDOW_TICKS;
        String mode = accelerated ? "accelerated" : (irrigated ? "stable" : "dry");
        return new HarvestWindow(
            Math.max(normalizedPlantedTick, idealTick - earlyWindow),
            idealTick,
            idealTick + lateWindow,
            mode
        );
    }

    boolean shouldReview(HarvestWindow window, long currentTick) {
        if (window == null) {
            return false;
        }
        long normalizedCurrentTick = Math.max(0L, currentTick);
        return normalizedCurrentTick >= window.startTick() && normalizedCurrentTick <= window.endTick();
    }

    String emitCode(String cropType, HarvestWindow window) {
        HarvestWindow normalizedWindow = window == null ? new HarvestWindow(0L, 0L, 0L, "stable") : window;
        return "farm:harvest_window:crop=" + normalize(cropType)
            + ":start=" + normalizedWindow.startTick()
            + ":ideal=" + normalizedWindow.idealTick()
            + ":mode=" + normalizeMode(normalizedWindow.mode());
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT);
    }

    private String normalizeMode(String mode) {
        return mode == null || mode.isBlank() ? "stable" : mode.toLowerCase(Locale.ROOT);
    }
}
