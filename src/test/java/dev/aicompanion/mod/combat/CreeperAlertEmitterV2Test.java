package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CreeperAlertEmitterV2Test {
    @Test
    void testCreeperAlert() {
        assertTrue(new CreeperAlertEmitter().emitCreeperAlert(5.0D, true).contains("combat.creeper_charged"));
    }
}
