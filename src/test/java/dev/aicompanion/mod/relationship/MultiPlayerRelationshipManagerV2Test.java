package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

final class MultiPlayerRelationshipManagerV2Test {
    @Test
    void testPerPlayerRelationship() {
        MultiPlayerRelationshipManager manager = new MultiPlayerRelationshipManager();
        UUID playerUuid = UUID.randomUUID();
        RelationshipState state = manager.getRelationshipForPlayer(playerUuid.toString());
        state.onPlayerPraise();
        assertTrue(manager.get(playerUuid).isPresent());
    }
}
