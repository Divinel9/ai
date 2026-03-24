package dev.aicompanion.mod.dialogue;

public final class SituationAwareResponder {
    public SituationResponse respond(String base, String situation, boolean dangerous) {
        String resolvedSituation = situation == null || situation.isBlank() ? "general" : situation.trim().toLowerCase();
        String tag = dangerous ? "situation:danger" : "situation:" + resolvedSituation;
        return new SituationResponse(tag + "|" + (base == null ? "" : base.trim()), tag);
    }

    public record SituationResponse(String response, String tag) {
    }
}
