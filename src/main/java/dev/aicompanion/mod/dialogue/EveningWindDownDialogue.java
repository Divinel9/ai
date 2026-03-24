package dev.aicompanion.mod.dialogue;

public final class EveningWindDownDialogue {
    public WindDownLine plan(boolean shelterReady, boolean inventorySorted, boolean tired) {
        String focus = !shelterReady ? "secure_base" : !inventorySorted ? "sort" : tired ? "rest" : "reflect";
        String message = "dialogue:evening_wind_down:focus=" + focus;
        return new WindDownLine(message, focus, tired);
    }

    public record WindDownLine(String message, String focus, boolean restSoon) {
    }
}
