package dev.aicompanion.mod.gather;

final class FarmingIrrigationEfficiency {
    static final double OPTIMAL_WATER_RATIO = 0.125D;

    double calculateEfficiency(int waterSourceCount, int farmlandCount) {
        int normalizedFarmland = Math.max(1, farmlandCount);
        double ratio = Math.max(0, waterSourceCount) / (double) normalizedFarmland;
        double deviation = Math.abs(ratio - OPTIMAL_WATER_RATIO);
        return Math.max(0.0D, 1.0D - (deviation / OPTIMAL_WATER_RATIO));
    }

    String emitCode(double efficiency) {
        return "farm:irrigation_efficiency:value=" + String.format(java.util.Locale.ROOT, "%.2f", Math.max(0.0D, efficiency));
    }
}
