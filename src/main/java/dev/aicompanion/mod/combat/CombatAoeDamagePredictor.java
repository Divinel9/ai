package dev.aicompanion.mod.combat;

public final class CombatAoeDamagePredictor {
    public AoePrediction predict(double blastRadius, long fuseTicks, double distance, boolean hardCover) {
        double exposure = hardCover ? 0.25D : 1.0D;
        double damage = Math.max(0.0D, (blastRadius - distance) * 4.0D * exposure);
        boolean lethalRisk = damage >= 12.0D || fuseTicks <= 10L;
        return new AoePrediction(damage, lethalRisk, hardCover ? "cover" : "evade");
    }

    public record AoePrediction(double estimatedDamage, boolean lethalRisk, String action) {
    }
}
