package dev.aicompanion.mod.dialogue;

public final class NavigationAdviceGenerator {
    public AdviceLine advise(boolean lost, boolean night, boolean landmarkSeen) {
        String focus = lost ? "reorient" : landmarkSeen ? "landmark" : night ? "safe_route" : "advance";
        String message = "dialogue:navigation_advice:focus=" + focus;
        return new AdviceLine(message, focus);
    }

    public record AdviceLine(String message, String focus) {
    }
}
