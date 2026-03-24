package dev.aicompanion.mod.dialogue;

public final class RedstoneExplanation {
    public Explanation explain(String topic, boolean compactNeeded) {
        String focus = compactNeeded ? "short" : "detailed";
        String message = "dialogue:redstone:topic=" + sanitize(topic) + ":focus=" + focus;
        return new Explanation(message, focus);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "circuit" : value.trim().toLowerCase();
    }

    public record Explanation(String message, String focus) {
    }
}
