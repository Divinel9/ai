package dev.aicompanion.mod.gather;

import java.util.Locale;

final class SelfSufficiencyReporter {
    record SelfSufficiencyReport(double foodScore, double toolScore, double materialScore, double overall) {}

    SelfSufficiencyReport generate(int food, int tools, int materials) {
        double foodScore = Math.min(100.0D, Math.max(0, food) * 2.0D);
        double toolScore = Math.min(100.0D, Math.max(0, tools) * 20.0D);
        double materialScore = Math.min(100.0D, Math.max(0, materials) * 2.0D);
        double overall = foodScore * 0.4D + toolScore * 0.3D + materialScore * 0.3D;
        return new SelfSufficiencyReport(foodScore, toolScore, materialScore, overall);
    }

    String toStatusCode(SelfSufficiencyReport report) {
        if (report == null) {
            return "utility:self_sufficiency:food=0.0:tools=0.0:materials=0.0:overall=0.0";
        }
        return "utility:self_sufficiency:food=" + String.format(Locale.ROOT, "%.1f", report.foodScore())
            + ":tools=" + String.format(Locale.ROOT, "%.1f", report.toolScore())
            + ":materials=" + String.format(Locale.ROOT, "%.1f", report.materialScore())
            + ":overall=" + String.format(Locale.ROOT, "%.1f", report.overall());
    }
}
