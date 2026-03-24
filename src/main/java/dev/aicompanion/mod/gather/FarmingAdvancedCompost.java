package dev.aicompanion.mod.gather;

import java.util.List;

final class FarmingAdvancedCompost {
    static final double ADVANCED_COMPOST_BONUS = 1.5D;
    private static final int COMPOST_INPUTS_PER_OUTPUT = 3;

    private final FarmingCompostManager compostManager = new FarmingCompostManager();

    double processCompost(List<String> materials) {
        if (materials == null || materials.isEmpty()) {
            return 0.0D;
        }
        double score = 0.0D;
        for (String material : materials) {
            score += compostManager.evaluateCompostMaterial(material);
        }
        return (score / materials.size()) * ADVANCED_COMPOST_BONUS;
    }

    int getCompostOutput(int inputCount) {
        return Math.max(0, inputCount) / COMPOST_INPUTS_PER_OUTPUT;
    }

    String emitCode(List<String> materials, double efficiency) {
        int count = materials == null ? 0 : materials.size();
        return "farm:advanced_compost:inputs=" + count + ":efficiency=" + String.format(java.util.Locale.ROOT, "%.2f", Math.max(0.0D, efficiency));
    }
}
