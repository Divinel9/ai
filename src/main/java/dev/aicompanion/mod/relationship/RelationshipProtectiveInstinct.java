package dev.aicompanion.mod.relationship;

public final class RelationshipProtectiveInstinct {
    public ProtectiveState evaluate(int trust, double ownerHealthRatio, int nearbyThreats) {
        double urgency = (1.0D - Math.max(0.0D, Math.min(1.0D, ownerHealthRatio))) * 0.5D;
        urgency += Math.min(0.4D, nearbyThreats * 0.1D);
        urgency += trust >= 60 ? 0.2D : 0.0D;
        return new ProtectiveState(Math.min(1.0D, urgency), urgency >= 0.6D);
    }

    public record ProtectiveState(double urgency, boolean intercept) {
    }
}
