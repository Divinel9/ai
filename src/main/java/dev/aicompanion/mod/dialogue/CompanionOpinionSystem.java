package dev.aicompanion.mod.dialogue;

public final class CompanionOpinionSystem {
    public OpinionLine opinion(String subject, boolean positiveSignal, boolean uncertain) {
        String stance = uncertain ? "mixed" : positiveSignal ? "supportive" : "skeptical";
        String message = "dialogue:opinion:subject=" + sanitize(subject) + ":stance=" + stance;
        return new OpinionLine(message, stance);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "topic" : value.trim().toLowerCase();
    }

    public record OpinionLine(String message, String stance) {
    }
}
