package dev.aicompanion.mod.dialogue;

public final class MountainCommentary {
    public MountainLine comment(boolean snowy, boolean steep, boolean peakVisible) {
        String focus = steep ? "climb" : snowy ? "cold" : peakVisible ? "summit" : "ridge";
        String message = "dialogue:mountain:focus=" + focus;
        return new MountainLine(message, focus);
    }

    public record MountainLine(String message, String focus) {
    }
}
