package dev.aicompanion.mod.dialogue;

public final class RelationshipAwareResponder {
    public RelationshipResponse respond(String base, int trust, boolean milestone) {
        String stage = trust >= 80 ? "close" : trust >= 45 ? "friendly" : "formal";
        if (milestone) {
            stage = stage + ":milestone";
        }
        return new RelationshipResponse("relationship:" + stage + "|" + (base == null ? "" : base.trim()), stage);
    }

    public record RelationshipResponse(String response, String stage) {
    }
}
