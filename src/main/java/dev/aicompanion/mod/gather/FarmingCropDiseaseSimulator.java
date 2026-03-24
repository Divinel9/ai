package dev.aicompanion.mod.gather;

import java.util.Locale;

final class FarmingCropDiseaseSimulator {
    static final double DISEASE_BASE_PROBABILITY = 0.02D;

    record DiseaseRisk(String cropType, double probability, int predictedLoss) {}

    DiseaseRisk simulateDisease(String cropType, int fieldSize, double moistureLevel) {
        String normalizedCrop = normalize(cropType);
        int normalizedFieldSize = Math.max(0, fieldSize);
        double normalizedMoisture = Math.max(0.0D, moistureLevel);
        double crowdingFactor = normalizedFieldSize / 100.0D;
        double moisturePenalty = Math.max(0.0D, normalizedMoisture - 0.7D);
        double probability = Math.min(0.95D, DISEASE_BASE_PROBABILITY + crowdingFactor * 0.05D + moisturePenalty * 0.2D);
        int predictedLoss = Math.max(0, (int) Math.round(normalizedFieldSize * probability * 0.25D));
        return new DiseaseRisk(normalizedCrop, probability, predictedLoss);
    }

    String emitCode(DiseaseRisk risk) {
        DiseaseRisk normalized = risk == null ? new DiseaseRisk("crop", 0.0D, 0) : risk;
        return "farm:disease:crop=" + normalized.cropType()
            + ":probability=" + String.format(Locale.ROOT, "%.2f", normalized.probability())
            + ":loss=" + Math.max(0, normalized.predictedLoss());
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT);
    }
}
