package dev.aicompanion.mod.relationship;

import org.junit.jupiter.api.Test;

final class RelationshipSubsystemIntegratorTest {
    @Test
    void tickHandlesNullCompanion() {
        new RelationshipSubsystemIntegrator().tick(null);
    }
}
