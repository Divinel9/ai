package dev.aicompanion.mod.dialogue;

public final class DebateSimulator {
    public DebateTurn respond(String claimTopic, boolean agree, int rebuttalStrength) {
        String posture = agree ? "agree" : rebuttalStrength >= 7 ? "strong_counter" : "soft_counter";
        String message = "dialogue:debate:topic=" + sanitize(claimTopic) + ":posture=" + posture;
        return new DebateTurn(message, posture, rebuttalStrength);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "idea" : value.trim().toLowerCase();
    }

    public record DebateTurn(String message, String posture, int rebuttalStrength) {
    }
}
