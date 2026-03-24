package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ProtectionDialogueEmitterV2Test {
    @Test
    void testProtectiveUrgency() {
        assertEquals("combat.protect_desperate", new ProtectionDialogueEmitter().emitProtectiveUrgency(0.2D));
    }
}
