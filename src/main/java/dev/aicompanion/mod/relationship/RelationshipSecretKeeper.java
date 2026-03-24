package dev.aicompanion.mod.relationship;

public final class RelationshipSecretKeeper {
    public SecretDecision decide(int trust, int secrecyLevel, boolean underPressure) {
        boolean keep = trust >= (secrecyLevel * 10) && !underPressure;
        String reason = keep ? "trusted" : underPressure ? "pressure" : "insufficient_trust";
        return new SecretDecision(keep, reason);
    }

    public record SecretDecision(boolean keepSecret, String reason) {
    }
}
