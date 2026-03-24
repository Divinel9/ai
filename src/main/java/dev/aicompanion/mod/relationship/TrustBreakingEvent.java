package dev.aicompanion.mod.relationship;

public final class TrustBreakingEvent {
    public TrustLoss record(String type, double basePenalty, boolean severe, long tick) {
        double delta = -Math.abs(basePenalty) - (severe ? 3.0D : 0.5D);
        return new TrustLoss(type == null ? "unknown" : type, delta, tick);
    }

    public record TrustLoss(String type, double delta, long tick) {
    }
}
