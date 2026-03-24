package dev.aicompanion.mod.combat;

public final class CombatReviveAssist {
    public RevivePlan plan(double graveDistance, boolean hostileZone, boolean night, boolean mountAvailable) {
        String route = mountAvailable ? "mounted_recovery" : graveDistance > 300.0D ? "staged_recovery" : "direct_recovery";
        boolean escortNeeded = hostileZone || night;
        return new RevivePlan(route, escortNeeded, graveDistance);
    }

    public record RevivePlan(String route, boolean escortNeeded, double graveDistance) {
    }
}
