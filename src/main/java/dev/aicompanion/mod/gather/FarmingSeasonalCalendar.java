package dev.aicompanion.mod.gather;

final class FarmingSeasonalCalendar {
    private final FarmingAdvancedPlannerCore plannerCore = new FarmingAdvancedPlannerCore();

    String emitCode(long worldTime, String preferredCrop) {
        return "farm:season_calendar:season=" + this.plannerCore.season(worldTime)
            + ":crop=" + GatherStringSupport.normalize(preferredCrop, "wheat")
            + ":day=" + Math.max(0L, worldTime / 24000L);
    }
}
