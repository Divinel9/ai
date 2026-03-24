package dev.aicompanion.mod.relationship;

import dev.aicompanion.mod.ai.emotion.EmotionState;

public final class RelationshipDialogueAdapter {
    private final RelationshipDialogue relationshipDialogue = new RelationshipDialogue();

    public AdaptedDialogue adapt(double trustLevel, int seed, EmotionState emotion, String nickname) {
        String base = this.relationshipDialogue.getRelationshipLine(trustLevel, seed, emotion);
        String message = this.relationshipDialogue.insertNickname("{nickname} " + base, nickname);
        String styleCode = this.relationshipDialogue.getDialogueStyleCode(trustLevel);
        return new AdaptedDialogue(message.isBlank() ? base : message, styleCode);
    }

    public record AdaptedDialogue(String message, String styleCode) {
    }
}
