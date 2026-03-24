package dev.aicompanion.mod.ai.personality;

public final class PersonalityStressResponse {
    public StressPlan respond(PersonalityType type, double stress, boolean hostileNearby) {
        PersonalityType resolved = type == null ? PersonalityType.CAUTIOUS : type;
        double clamped = Math.max(0.0D, Math.min(1.0D, stress));
        String action = switch (resolved) {
            case BRAVE -> hostileNearby && clamped >= 0.5D ? "press_forward" : "steady";
            case CAUTIOUS -> clamped >= 0.4D ? "retreat" : "guard";
            case CURIOUS -> clamped >= 0.7D ? "reframe" : "inspect";
            case LOYAL -> hostileNearby ? "protect_owner" : "support";
        };
        return new StressPlan(resolved, clamped, action);
    }

    public record StressPlan(PersonalityType type, double stress, String action) {
    }
}
