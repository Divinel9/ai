package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class RelationshipDialogueTest {
    @Test
    void testDialogueStyleByTrust() {
        assertEquals("style.intimate", new RelationshipDialogue().getDialogueStyleCode(90.0D));
    }
}
