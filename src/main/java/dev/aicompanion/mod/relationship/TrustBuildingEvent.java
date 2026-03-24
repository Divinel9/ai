package dev.aicompanion.mod.relationship;

public final class TrustBuildingEvent {
    public TrustShift record(String type, double baseDelta, boolean highRiskSupport, long tick) {
        double delta = Math.max(0.0D, baseDelta) + (highRiskSupport ? 2.0D : 0.5D);
        return new TrustShift(type == null ? "unknown" : type, delta, tick);
    }

    public record TrustShift(String type, double delta, long tick) {
    }
}
