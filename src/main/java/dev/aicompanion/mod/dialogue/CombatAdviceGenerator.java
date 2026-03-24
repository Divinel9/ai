package dev.aicompanion.mod.dialogue;

public final class CombatAdviceGenerator {
    public AdviceLine advise(boolean lowHealth, boolean rangedThreat, boolean outnumbered) {
        String focus = lowHealth ? "heal" : rangedThreat ? "shield" : outnumbered ? "kite" : "pressure";
        String message = "dialogue:combat_advice:focus=" + focus;
        return new AdviceLine(message, focus, lowHealth || outnumbered);
    }

    public record AdviceLine(String message, String focus, boolean urgent) {
    }
}
