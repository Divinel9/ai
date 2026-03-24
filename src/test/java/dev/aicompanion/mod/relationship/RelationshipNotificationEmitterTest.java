package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class RelationshipNotificationEmitterTest {
    @Test
    void testNotificationEmission() {
        assertTrue(new RelationshipNotificationEmitter().emitNotification("milestone", 40.0D).contains("notify.milestone"));
    }

    @Test
    void testDuplicatePrevention() {
        RelationshipNotificationEmitter emitter = new RelationshipNotificationEmitter();
        assertTrue(emitter.isDuplicateNotification("milestone", 10L, 100L));
        assertFalse(emitter.isDuplicateNotification("milestone", 10L, 2000L));
    }
}
