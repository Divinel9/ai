package dev.aicompanion.mod.dialogue;

public final class BuildingCommentary {
    public BuildingLine comment(String buildType, int progressPercent, boolean missingBlocks, boolean aestheticBoost) {
        String focus = progressPercent >= 100 ? "finished" : missingBlocks ? "materials" : aestheticBoost ? "style" : "progress";
        String message = "dialogue:building:type=" + sanitize(buildType) + ":progress=" + progressPercent + ":focus=" + focus;
        return new BuildingLine(message, focus, progressPercent >= 100);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "build" : value.trim().toLowerCase();
    }

    public record BuildingLine(String message, String focus, boolean complete) {
    }
}
