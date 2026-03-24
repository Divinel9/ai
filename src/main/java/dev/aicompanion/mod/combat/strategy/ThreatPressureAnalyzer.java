package dev.aicompanion.mod.combat.strategy;

public final class ThreatPressureAnalyzer {
    static final String POSTURE_MELEE = "pressure.melee";
    static final String POSTURE_RANGED = "pressure.ranged";
    static final String POSTURE_CASTER = "pressure.caster";
    static final String POSTURE_EXPLOSIVE = "pressure.explosive";
    static final String POSTURE_APEX = "pressure.apex";
    static final String POSTURE_AERIAL = "pressure.aerial";
    private static final double BASE_MELEE = 1.6D;
    private static final double BASE_RANGED = 2.4D;
    private static final double BASE_CASTER = 3.0D;
    private static final double BASE_EXPLOSIVE = 3.4D;
    private static final double BASE_APEX = 3.8D;
    private static final double BASE_AERIAL = 2.2D;
    private static final double SAME_TYPE_WEIGHT = 1.2D;
    private static final double SAME_FAMILY_WEIGHT = 0.8D;
    private static final double CLOSE_RANGE_BONUS = 1.2D;
    private static final double MID_RANGE_BONUS = 0.6D;
    private static final double READINESS_PRESSURE_WEIGHT = 1.6D;
    private static final double MATCHUP_PRESSURE_WEIGHT = 1.4D;
    private static final double DAMAGE_PRESSURE_WEIGHT = 1.2D;
    private static final double AVERAGE_DAMAGE_NORMALIZER = 16.0D;
    private static final double COVER_INTENSITY_THRESHOLD = 7.0D;
    private static final double LONG_RETREAT_THRESHOLD = 8.0D;
    private static final double CLOSE_RANGE_DISTANCE = 8.0D;
    private static final double MID_RANGE_DISTANCE = 14.0D;

    public ThreatPressureProfile analyze(String threatType, int sameTypeCount, int sameFamilyCount, double distance) {
        return analyze(threatType, sameTypeCount, sameFamilyCount, distance, 0.5D, 0.5D, 0.0D);
    }

    public ThreatPressureProfile analyze(
        String threatType,
        int sameTypeCount,
        int sameFamilyCount,
        double distance,
        double combatReadiness,
        double counterConfidence,
        double averageDamage
    ) {
        String posture = postureFor(threatType);
        double base = switch (posture) {
            case POSTURE_EXPLOSIVE -> BASE_EXPLOSIVE;
            case POSTURE_CASTER -> BASE_CASTER;
            case POSTURE_APEX -> BASE_APEX;
            case POSTURE_RANGED -> BASE_RANGED;
            case POSTURE_AERIAL -> BASE_AERIAL;
            default -> BASE_MELEE;
        };
        int normalizedTypeCount = Math.max(1, sameTypeCount);
        int normalizedFamilyCount = Math.max(normalizedTypeCount, sameFamilyCount);
        double intensity = base
            + Math.max(0, normalizedTypeCount - 1) * SAME_TYPE_WEIGHT
            + Math.max(0, normalizedFamilyCount - 1) * SAME_FAMILY_WEIGHT
            + proximityBonus(distance)
            + matchupPressure(combatReadiness, counterConfidence, averageDamage);
        return new ThreatPressureProfile(
            threatType == null ? "" : threatType,
            posture,
            normalizedTypeCount,
            normalizedFamilyCount,
            Math.max(0.0D, distance),
            intensity,
            clamp01(combatReadiness),
            clamp01(counterConfidence),
            Math.max(0.0D, averageDamage)
        );
    }

    private double proximityBonus(double distance) {
        if (distance <= CLOSE_RANGE_DISTANCE) {
            return CLOSE_RANGE_BONUS;
        }
        if (distance <= MID_RANGE_DISTANCE) {
            return MID_RANGE_BONUS;
        }
        return 0.0D;
    }

    private double matchupPressure(double combatReadiness, double counterConfidence, double averageDamage) {
        double readinessPenalty = (1.0D - clamp01(combatReadiness)) * READINESS_PRESSURE_WEIGHT;
        double confidencePenalty = (1.0D - clamp01(counterConfidence)) * MATCHUP_PRESSURE_WEIGHT;
        double damagePenalty = clamp01(averageDamage / AVERAGE_DAMAGE_NORMALIZER) * DAMAGE_PRESSURE_WEIGHT;
        return readinessPenalty + confidencePenalty + damagePenalty;
    }

    private String postureFor(String threatType) {
        String normalized = threatType == null ? "" : threatType;
        return switch (normalized) {
            case "creeper", "ghast" -> POSTURE_EXPLOSIVE;
            case "skeleton", "bogged", "stray", "pillager", "blaze", "guardian", "shulker" -> POSTURE_RANGED;
            case "witch", "evoker" -> POSTURE_CASTER;
            case "warden", "ravager" -> POSTURE_APEX;
            case "phantom" -> POSTURE_AERIAL;
            default -> POSTURE_MELEE;
        };
    }

    private static double clamp01(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    public record ThreatPressureProfile(
        String threatType,
        String posture,
        int sameTypeCount,
        int sameFamilyCount,
        double distance,
        double intensity,
        double combatReadiness,
        double counterConfidence,
        double averageDamage
    ) {
        public boolean needsCover() {
            return (ThreatPressureAnalyzer.POSTURE_RANGED.equals(this.posture)
                || ThreatPressureAnalyzer.POSTURE_CASTER.equals(this.posture))
                && this.intensity >= COVER_INTENSITY_THRESHOLD;
        }

        public boolean demandsLongRetreat() {
            return ThreatPressureAnalyzer.POSTURE_EXPLOSIVE.equals(this.posture)
                || ThreatPressureAnalyzer.POSTURE_APEX.equals(this.posture)
                || this.intensity >= LONG_RETREAT_THRESHOLD;
        }

        public boolean isOverwhelming() {
            return this.intensity >= LONG_RETREAT_THRESHOLD + 1.5D
                || (this.counterConfidence <= 0.3D && this.combatReadiness <= 0.4D);
        }
    }
}
