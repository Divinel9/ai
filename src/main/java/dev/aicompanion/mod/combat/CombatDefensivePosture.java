package dev.aicompanion.mod.combat;

public final class CombatDefensivePosture {
    public DefensivePlan evaluate(double healthRatio, int nearbyHostiles, boolean rangedThreat, boolean bossFight) {
        String stance = healthRatio < 0.35D ? "guarded" : bossFight || rangedThreat ? "brace" : nearbyHostiles >= 3 ? "hold" : "balanced";
        boolean shieldPreferred = rangedThreat || nearbyHostiles >= 2;
        double retreatBias = healthRatio < 0.35D ? 0.9D : nearbyHostiles >= 3 ? 0.6D : 0.2D;
        return new DefensivePlan(stance, shieldPreferred, retreatBias);
    }

    public record DefensivePlan(String stance, boolean shieldPreferred, double retreatBias) {
    }
}
