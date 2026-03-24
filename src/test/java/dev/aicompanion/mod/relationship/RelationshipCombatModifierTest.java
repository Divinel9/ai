package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class RelationshipCombatModifierTest {
    @Test
    void testProtectionPriority() {
        assertEquals(75, new RelationshipCombatModifier().getProtectionPriority(50.0D));
    }
}
