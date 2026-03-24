package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class RelationshipAutonomyAdapterTest {
    @Test
    void testAutonomyByTrust() {
        assertEquals(2, new RelationshipAutonomyAdapter().getAutonomyLevel(55.0D));
    }
}
