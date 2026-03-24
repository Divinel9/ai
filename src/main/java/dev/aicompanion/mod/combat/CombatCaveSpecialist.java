package dev.aicompanion.mod.combat;

public final class CombatCaveSpecialist {
    public CavePlan plan(boolean confinedSpace, boolean verticalDrop, boolean darkness, boolean ambushRisk) {
        String posture = darkness ? "torch_hold" : ambushRisk ? "corner_clear" : confinedSpace ? "funnel" : "push";
        boolean caution = confinedSpace || verticalDrop || darkness || ambushRisk;
        return new CavePlan(posture, caution);
    }

    public record CavePlan(String posture, boolean caution) {
    }
}
