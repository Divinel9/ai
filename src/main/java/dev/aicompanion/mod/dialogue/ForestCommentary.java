package dev.aicompanion.mod.dialogue;

public final class ForestCommentary {
    public ForestLine comment(boolean denseTrees, boolean animalsNearby, boolean dusk) {
        String focus = dusk ? "shade" : denseTrees ? "pathfinding" : animalsNearby ? "wildlife" : "trail";
        String message = "dialogue:forest:focus=" + focus;
        return new ForestLine(message, focus);
    }

    public record ForestLine(String message, String focus) {
    }
}
