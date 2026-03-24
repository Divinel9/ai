package dev.aicompanion.mod.observation;

public final class FarmingEfficiencyObserver {
    private int totalPlots;
    private int wateredPlots;
    private int matureCrops;
    private int harvestedCrops;
    private int replantedCrops;
    private boolean usesRotation;

    public String observe(int plots, int watered, int mature, int harvested, int replanted, boolean rotation) {
        try {
            this.totalPlots = Math.max(0, plots);
            this.wateredPlots = Math.max(0, watered);
            this.matureCrops = Math.max(0, mature);
            this.harvestedCrops += Math.max(0, harvested);
            this.replantedCrops += Math.max(0, replanted);
            this.usesRotation = rotation;
            return statusCode("observed");
        } catch (Exception e) {
            return statusCode("error");
        }
    }

    public int getWaterCoveragePercent() {
        return ObservationAdapterSupport.ratioPercent(this.wateredPlots, this.totalPlots);
    }

    public int getHarvestEfficiencyPercent() {
        if (this.matureCrops == 0) {
            return 0;
        }
        return ObservationAdapterSupport.ratioPercent(this.harvestedCrops, this.matureCrops);
    }

    public int getReplantRatePercent() {
        if (this.harvestedCrops == 0) {
            return 0;
        }
        return ObservationAdapterSupport.ratioPercent(this.replantedCrops, this.harvestedCrops);
    }

    public String getEfficiencyRating() {
        int water = getWaterCoveragePercent();
        int replant = getReplantRatePercent();
        if (water >= 80 && replant >= 80 && this.usesRotation) {
            return "excellent";
        }
        if (water >= 60 && replant >= 50) {
            return "good";
        }
        if (water >= 30) {
            return "fair";
        }
        return "poor";
    }

    public String statusCode(String state) {
        return "observation:farming_efficiency:state=" + state
            + ":rating=" + getEfficiencyRating()
            + ":water_pct=" + getWaterCoveragePercent()
            + ":replant_pct=" + getReplantRatePercent()
            + ":rotation=" + this.usesRotation;
    }
}
