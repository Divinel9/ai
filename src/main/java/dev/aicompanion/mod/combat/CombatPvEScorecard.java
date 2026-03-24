package dev.aicompanion.mod.combat;

public final class CombatPvEScorecard {
    public Scorecard summarize(int kills, double damageDealt, double damageTaken, long durationTicks) {
        double efficiency = damageTaken <= 0.0D ? damageDealt : damageDealt / Math.max(1.0D, damageTaken);
        String grade = efficiency >= 4.0D && kills >= 3 ? "S" : efficiency >= 2.0D ? "A" : efficiency >= 1.0D ? "B" : "C";
        return new Scorecard(kills, efficiency, grade, durationTicks);
    }

    public record Scorecard(int kills, double efficiency, String grade, long durationTicks) {
    }
}
