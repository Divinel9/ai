package dev.aicompanion.mod.combat;

public final class CombatEndSpecialist {
    public SpecialistPlan plan(boolean voidRisk, boolean endermanAggro, boolean crystalsAlive, boolean dragonPresent) {
        String style = crystalsAlive ? "crystal_clear" : dragonPresent ? "pillar_cover" : endermanAggro ? "eye_avoid" : "stabilize";
        int hazard = (voidRisk ? 3 : 0) + (endermanAggro ? 1 : 0) + (crystalsAlive ? 2 : 0);
        return new SpecialistPlan(style, hazard);
    }

    public record SpecialistPlan(String style, int hazardScore) {
    }
}
