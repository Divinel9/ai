package dev.aicompanion.mod.dialogue;

public final class BiomeCommentary {
    public CommentaryLine comment(String biomeKey, boolean hostile, double temperature, boolean rareMobSeen) {
        String focus = hostile ? "caution" : rareMobSeen ? "discovery" : temperature < 0.2D ? "cold" : "travel";
        String message = "dialogue:biome:biome=" + sanitize(biomeKey) + ":focus=" + focus;
        return new CommentaryLine(message, focus, hostile || rareMobSeen);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.trim().toLowerCase();
    }

    public record CommentaryLine(String message, String focus, boolean notable) {
    }
}
