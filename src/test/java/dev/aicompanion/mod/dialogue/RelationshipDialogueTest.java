package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class RelationshipDialogueTest {
    @Test void testTrustLevelDialogue() {
        RelationshipDialogue dialogue = new RelationshipDialogue();
        assertTrue(dialogue.getRelationshipLine(0.2D, 0).contains("formal"));
        assertTrue(dialogue.getRelationshipLine(0.5D, 0).contains("friendly"));
        assertTrue(dialogue.getRelationshipLine(0.8D, 0).contains("warm"));
        assertTrue(dialogue.getRelationshipLine(0.95D, 0).contains("secret"));
    }
}
