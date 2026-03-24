package dev.aicompanion.mod.observation;

public record PlantGrowthObserver(String plantType, int stage, int maxStage, int growthPercent, boolean mature, String condition) {
    public PlantGrowthObserver {
        plantType = ObservationAdapterSupport.normalizeToken(plantType);
        stage = Math.max(0, stage);
        maxStage = Math.max(stage, maxStage);
        growthPercent = Math.max(0, Math.min(100, growthPercent));
        condition = condition == null || condition.isBlank() ? "stable" : condition;
    }

    public static PlantGrowthObserver observe(String plantType, int stage, int maxStage, boolean hydrated, boolean lit) {
        int growthPercent = ObservationAdapterSupport.ratioPercent(stage, Math.max(1, maxStage));
        boolean mature = stage >= Math.max(1, maxStage);
        String condition = mature ? "ready" : (hydrated && lit ? "healthy" : (hydrated || lit ? "slow" : "stalled"));
        return new PlantGrowthObserver(plantType, stage, maxStage, growthPercent, mature, condition);
    }

    public String summary() {
        return "plant=" + this.plantType + ",growth=" + this.growthPercent + ",mature=" + this.mature + ",condition=" + this.condition;
    }

    public String statusCode() {
        return "observation:plant_growth:type=" + this.plantType
            + ":stage=" + this.stage
            + ":max_stage=" + this.maxStage
            + ":growth=" + this.growthPercent
            + ":mature=" + this.mature
            + ":condition=" + this.condition;
    }
}
