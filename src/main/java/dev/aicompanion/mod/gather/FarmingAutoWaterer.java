package dev.aicompanion.mod.gather;

final class FarmingAutoWaterer {
    private final FarmingAdvancedPlannerCore plannerCore = new FarmingAdvancedPlannerCore();

    String emitCode(int dryPlots, int waterSources, int radius) {
        return "farm:auto_waterer:dry=" + Math.max(0, dryPlots)
            + ":sources=" + Math.max(0, waterSources)
            + ":urgency=" + this.plannerCore.waterUrgency(dryPlots, waterSources)
            + ":radius=" + Math.max(0, radius);
    }
}
