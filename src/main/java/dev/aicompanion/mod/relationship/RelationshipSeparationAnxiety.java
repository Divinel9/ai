package dev.aicompanion.mod.relationship;

public final class RelationshipSeparationAnxiety {
    public SeparationState evaluate(int trust, long apartTicks, boolean beaconAvailable) {
        double intensity = Math.min(1.0D, Math.max(0.0D, apartTicks / 12000.0D));
        intensity += trust >= 70 ? 0.2D : 0.0D;
        intensity -= beaconAvailable ? 0.2D : 0.0D;
        double clamped = Math.max(0.0D, intensity);
        return new SeparationState(clamped, clamped >= 0.5D);
    }

    public record SeparationState(double intensity, boolean shouldSearch) {
    }
}
