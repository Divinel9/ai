package dev.aicompanion.mod.gather;

final class FarmingWeatherImpactAnalyzer {
    private final FarmingAdvancedPlannerCore plannerCore = new FarmingAdvancedPlannerCore();

    String emitCode(String weatherType, String cropType) {
        return this.plannerCore.weatherImpactCode(weatherType, cropType);
    }
}
