package dev.aicompanion.mod.dialogue;

public final class UndergroundCommentary {
    public CaveLine comment(int depth, boolean caveOpen, boolean hostileNoise) {
        String focus = hostileNoise ? "listen" : caveOpen ? "explore" : depth < -32 ? "deep_dark" : "mine";
        String message = "dialogue:underground:depth=" + depth + ":focus=" + focus;
        return new CaveLine(message, focus);
    }

    public record CaveLine(String message, String focus) {
    }
}
