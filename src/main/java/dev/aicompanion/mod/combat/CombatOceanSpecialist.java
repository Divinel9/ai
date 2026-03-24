package dev.aicompanion.mod.combat;

public final class CombatOceanSpecialist {
    public OceanPlan plan(int depth, boolean drownedNearby, boolean guardianBeam, boolean boatAvailable) {
        String style = guardianBeam ? "beam_break" : drownedNearby ? "trident_space" : boatAvailable ? "surface_skirmish" : "dive_control";
        boolean surfaceBias = depth > 30 || guardianBeam;
        return new OceanPlan(style, surfaceBias);
    }

    public record OceanPlan(String style, boolean surfaceBias) {
    }
}
