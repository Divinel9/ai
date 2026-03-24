package dev.aicompanion.mod.dialogue;

public final class AnimalCareAdvice {
    public AdviceLine advise(boolean breedingReady, boolean fenced, boolean foodStocked) {
        String focus = !fenced ? "secure_pen" : !foodStocked ? "feed" : breedingReady ? "breed" : "maintain";
        String message = "dialogue:animal_care:focus=" + focus;
        return new AdviceLine(message, focus);
    }

    public record AdviceLine(String message, String focus) {
    }
}
