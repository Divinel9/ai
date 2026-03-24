package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class DangerVoiceTriggerTest {
    @Test void testDangerLevels() {
        DangerVoiceTrigger trigger = new DangerVoiceTrigger();
        assertEquals(DangerVoiceTrigger.DangerLevel.LOW, trigger.getDangerLevel(0.2F));
        assertEquals(DangerVoiceTrigger.DangerLevel.MEDIUM, trigger.getDangerLevel(0.5F));
        assertEquals(DangerVoiceTrigger.DangerLevel.HIGH, trigger.getDangerLevel(0.8F));
    }
}
