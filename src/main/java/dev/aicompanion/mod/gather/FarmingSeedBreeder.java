package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;

final class FarmingSeedBreeder {
    static final double BREEDING_SUCCESS_RATE = 0.5D;
    private static final List<String> ROOT_CROPS = List.of("carrot", "potato", "beetroot");

    record BreedingPotential(String cropA, String cropB, double successRate, String resultType) {}

    BreedingPotential evaluateBreedingPotential(String cropA, String cropB) {
        String normalizedA = normalize(cropA);
        String normalizedB = normalize(cropB);
        if (normalizedA.equals(normalizedB)) {
            return new BreedingPotential(normalizedA, normalizedB, BREEDING_SUCCESS_RATE, normalizedA);
        }
        if (ROOT_CROPS.contains(normalizedA) && ROOT_CROPS.contains(normalizedB)) {
            return new BreedingPotential(normalizedA, normalizedB, BREEDING_SUCCESS_RATE - 0.1D, "root_mix");
        }
        if ("wheat".equals(normalizedA) || "wheat".equals(normalizedB)) {
            return new BreedingPotential(normalizedA, normalizedB, BREEDING_SUCCESS_RATE - 0.2D, "grain_mix");
        }
        return new BreedingPotential(normalizedA, normalizedB, BREEDING_SUCCESS_RATE - 0.3D, "experimental");
    }

    String emitCode(BreedingPotential potential) {
        BreedingPotential normalized = potential == null
            ? new BreedingPotential("crop_a", "crop_b", BREEDING_SUCCESS_RATE, "experimental")
            : potential;
        return "farm:seed_breeding:a=" + normalized.cropA()
            + ":b=" + normalized.cropB()
            + ":rate=" + String.format(Locale.ROOT, "%.2f", normalized.successRate())
            + ":result=" + normalized.resultType();
    }

    private String normalize(String crop) {
        return crop == null || crop.isBlank() ? "crop" : crop.toLowerCase(Locale.ROOT);
    }
}
