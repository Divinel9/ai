package dev.aicompanion.mod.combat;

public final class CombatTacticalRetreat {
    public RetreatPlan plan(double healthRatio, boolean healingReady, double threatDistance, boolean cooldownReady) {
        boolean retreat = healthRatio < 0.35D || (!cooldownReady && threatDistance < 6.0D);
        String phase = retreat && healingReady ? "fallback_heal" : retreat ? "fallback_reset" : "hold";
        double reentryBias = healingReady && cooldownReady ? 0.8D : 0.3D;
        return new RetreatPlan(retreat, phase, reentryBias);
    }

    public record RetreatPlan(boolean retreat, String phase, double reentryBias) {
    }
}
