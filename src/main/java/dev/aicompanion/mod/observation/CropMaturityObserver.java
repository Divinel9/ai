package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.observation.resource.CropGrowthObserver.CropStatus;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record CropMaturityObserver(int totalCrops, int matureCount, int maturityPercent, String dominantCrop, boolean readyToHarvest) {
    public CropMaturityObserver {
        totalCrops = Math.max(0, totalCrops);
        matureCount = Math.max(0, matureCount);
        maturityPercent = Math.max(0, Math.min(100, maturityPercent));
        dominantCrop = ObservationAdapterSupport.normalizeToken(dominantCrop);
    }

    public static CropMaturityObserver observe(List<CropStatus> crops) {
        Map<String, Integer> byType = new LinkedHashMap<>();
        int total = 0;
        int mature = 0;
        if (crops != null) {
            for (CropStatus crop : crops) {
                if (crop == null) {
                    continue;
                }
                total++;
                if (crop.mature()) {
                    mature++;
                }
                byType.merge(ObservationAdapterSupport.normalizeToken(crop.cropType()), 1, Integer::sum);
            }
        }
        int percent = ObservationAdapterSupport.ratioPercent(mature, total);
        return new CropMaturityObserver(total, mature, percent, ObservationAdapterSupport.dominantKey(byType), percent >= 50);
    }

    public String summary() {
        return "total=" + this.totalCrops + ",mature=" + this.matureCount + ",pct=" + this.maturityPercent + ",crop=" + this.dominantCrop;
    }

    public String statusCode() {
        return "observation:crop_maturity:total=" + this.totalCrops
            + ":mature=" + this.matureCount
            + ":pct=" + this.maturityPercent
            + ":crop=" + this.dominantCrop
            + ":ready=" + this.readyToHarvest;
    }
}
