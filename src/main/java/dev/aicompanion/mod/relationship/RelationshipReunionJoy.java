package dev.aicompanion.mod.relationship;

public final class RelationshipReunionJoy {
    public ReunionState evaluate(long apartTicks, double reunionDistance, int trust) {
        double intensity = Math.min(1.0D, Math.max(0.0D, apartTicks / 12000.0D));
        intensity += trust >= 60 ? 0.2D : 0.0D;
        intensity += reunionDistance <= 4.0D ? 0.2D : 0.0D;
        return new ReunionState(Math.min(1.0D, intensity), intensity >= 0.6D);
    }

    public record ReunionState(double intensity, boolean celebrate) {
    }
}
