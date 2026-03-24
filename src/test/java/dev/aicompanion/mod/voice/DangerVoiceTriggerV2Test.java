package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class DangerVoiceTriggerV2Test {
    @Test
    void testDangerAlertPriority() {
        DangerVoiceTrigger.DangerAlert alert = new DangerVoiceTrigger().triggerDangerAlert(DangerVoiceTrigger.DANGER_TYPES_CREEPER);
        assertEquals(100, alert.priority());
        assertEquals("danger.creeper", alert.dangerType());
    }
}
