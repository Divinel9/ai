package dev.aicompanion.mod.combat;

public final class CombatNetherSpecialist {
    public SpecialistPlan plan(boolean fireThreat, boolean lavaNearby, boolean ghastPressure, boolean piglinAggro) {
        String style = ghastPressure ? "projectile_cover" : piglinAggro ? "golden_pacify" : fireThreat || lavaNearby ? "fire_safe" : "advance";
        int hazard = (fireThreat ? 2 : 0) + (lavaNearby ? 2 : 0) + (ghastPressure ? 2 : 0) + (piglinAggro ? 1 : 0);
        return new SpecialistPlan(style, hazard);
    }

    public record SpecialistPlan(String style, int hazardScore) {
    }
}
