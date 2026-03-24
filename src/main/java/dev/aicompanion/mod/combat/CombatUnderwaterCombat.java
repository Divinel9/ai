package dev.aicompanion.mod.combat;

public final class CombatUnderwaterCombat {
    public UnderwaterPlan plan(double oxygenRatio, boolean tridentReady, boolean targetSwimming, int depth) {
        String style = tridentReady ? "trident_pressure" : targetSwimming ? "surface_poke" : "close_control";
        boolean surfaceNeeded = oxygenRatio < 0.25D || depth > 40;
        double mobility = tridentReady ? 0.8D : 0.5D;
        return new UnderwaterPlan(style, surfaceNeeded, mobility);
    }

    public record UnderwaterPlan(String style, boolean surfaceNeeded, double mobility) {
    }
}
