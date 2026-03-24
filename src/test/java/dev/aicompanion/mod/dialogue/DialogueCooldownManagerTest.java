package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class DialogueCooldownManagerTest {
    @Test
    void testCooldownCheck() {
        DialogueCooldownManager manager = new DialogueCooldownManager();
        assertTrue(manager.canSpeak("greeting", 0L));
        assertFalse(manager.canSpeak("greeting", 100L));
    }

    @Test
    void testCooldownOverride() {
        DialogueCooldownManager manager = new DialogueCooldownManager();
        manager.canSpeak("status", 0L);
        assertTrue(manager.overrideCooldown("status", ProactiveReportTrigger.ReportPriority.CRITICAL));
        assertTrue(manager.canSpeak("status", 1L));
    }
}
