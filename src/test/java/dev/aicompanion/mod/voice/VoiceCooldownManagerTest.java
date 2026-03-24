package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class VoiceCooldownManagerTest {
    @Test void testCategoryCooldown() {
        VoiceCooldownManager manager = new VoiceCooldownManager();
        assertEquals(20, manager.getCooldownTicks(VoiceQueueManager.VoiceCategory.COMBAT));
        assertEquals(60, manager.getCooldownTicks(VoiceQueueManager.VoiceCategory.NORMAL));
        assertEquals(200, manager.getCooldownTicks(VoiceQueueManager.VoiceCategory.MUMBLE));
    }
}
