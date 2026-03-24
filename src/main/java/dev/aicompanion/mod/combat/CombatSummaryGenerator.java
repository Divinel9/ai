package dev.aicompanion.mod.combat;

public final class CombatSummaryGenerator {
    static final String SUMMARY_CODE = "combat.summary";
    static final String SUMMARY_EXCELLENT = "combat.summary_excellent";
    static final String SUMMARY_TOUGH = "combat.summary_tough";
    static final double EXCELLENT_DAMAGE_RATIO = 3.0D;
    static final double GRADE_S_THRESHOLD = 0.9D;
    static final double GRADE_A_THRESHOLD = 0.7D;
    static final double GRADE_B_THRESHOLD = 0.5D;
    static final double GRADE_C_THRESHOLD = 0.3D;

    public String generateSummary(int killCount, double damageDealt, double damageTaken, long durationTicks) {
        double ratio = damageTaken <= 0.0D ? damageDealt : damageDealt / damageTaken;
        if (ratio >= EXCELLENT_DAMAGE_RATIO) {
            return SUMMARY_EXCELLENT + ":kills=" + killCount + ":duration=" + durationTicks;
        }
        return SUMMARY_TOUGH + ":kills=" + killCount + ":duration=" + durationTicks;
    }

    public String rateCombatPerformance(int killCount, double damageTaken, long durationTicks) {
        double score = Math.max(0.0D, Math.min(1.0D, (killCount * 0.1D) + (damageTaken <= 5.0D ? 0.5D : 0.2D) + (durationTicks <= 200L ? 0.3D : 0.1D)));
        if (score >= GRADE_S_THRESHOLD) {
            return "S";
        }
        if (score >= GRADE_A_THRESHOLD) {
            return "A";
        }
        if (score >= GRADE_B_THRESHOLD) {
            return "B";
        }
        if (score >= GRADE_C_THRESHOLD) {
            return "C";
        }
        return "D";
    }
}
