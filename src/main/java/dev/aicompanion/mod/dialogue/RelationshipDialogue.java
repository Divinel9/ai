package dev.aicompanion.mod.dialogue;

public final class RelationshipDialogue {
    private final dev.aicompanion.mod.relationship.RelationshipDialogue relationshipDialogue =
        new dev.aicompanion.mod.relationship.RelationshipDialogue();

    public String getRelationshipLine(double trustLevel, int seed) {
        return this.relationshipDialogue.getRelationshipLine(trustLevel, seed);
    }

    public String getRelationshipDeltaLine(double previousTrust, double currentTrust) {
        return this.relationshipDialogue.getRelationshipDeltaLine(previousTrust, currentTrust);
    }

    public java.util.Optional<String> emitAnniversary(long totalInteractions, int trustLevel) {
        return this.relationshipDialogue.emitAnniversary(totalInteractions, trustLevel);
    }

    public java.util.Optional<String> emitJukeboxMoment(String contextCode, int trustLevel, boolean night) {
        return this.relationshipDialogue.emitJukeboxMoment(contextCode, trustLevel, night);
    }

    public java.util.Optional<String> emitGiftPreferenceReaction(String itemId, double reactionScore, int trustLevel) {
        return this.relationshipDialogue.emitGiftPreferenceReaction(itemId, reactionScore, trustLevel);
    }

    public java.util.Optional<String> emitRevengeVow(int betrayalCount, int trustLevel) {
        return this.relationshipDialogue.emitRevengeVow(betrayalCount, trustLevel);
    }
}
