package dev.aicompanion.mod.gather;

final class FarmingIrrigationExpander {
    private final FarmingAdvancedPlannerCore plannerCore = new FarmingAdvancedPlannerCore();

    String emitCode(int hydratedPlots, int dryPlots, int currentSources) {
        return "farm:irrigation_expand:hydrated=" + Math.max(0, hydratedPlots)
            + ":dry=" + Math.max(0, dryPlots)
            + ":sources=" + Math.max(0, currentSources)
            + ":urgency=" + this.plannerCore.waterUrgency(dryPlots, currentSources);
    }
}
