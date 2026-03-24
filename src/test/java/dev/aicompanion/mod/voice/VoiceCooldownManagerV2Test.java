package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class VoiceCooldownManagerV2Test {
    @Test
    void testUtteranceCooldown() {
        VoiceCooldownManager manager = new VoiceCooldownManager();
        manager.setCurrentTick(100L);
        manager.startCooldown("combat.alert");
        assertTrue(manager.isCooldownActive("combat.alert"));
    }
}
