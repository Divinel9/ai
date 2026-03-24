package dev.aicompanion.mod.dialogue;

public final class OceanCommentary {
    public OceanLine comment(boolean storm, boolean treasureMap, boolean boatTravel) {
        String focus = storm ? "rough_seas" : treasureMap ? "treasure" : boatTravel ? "voyage" : "shore";
        String message = "dialogue:ocean:focus=" + focus;
        return new OceanLine(message, focus);
    }

    public record OceanLine(String message, String focus) {
    }
}
