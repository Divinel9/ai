package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ProactiveReportTriggerTest {
    @Test
    void testReportTiming() {
        ProactiveReportTrigger trigger = new ProactiveReportTrigger();
        assertTrue(trigger.shouldReport("combat_danger", 0L, 150L));
    }

    @Test
    void testReportPriority() {
        assertEquals(ProactiveReportTrigger.ReportPriority.CRITICAL, new ProactiveReportTrigger().getReportPriority("combat_danger"));
    }
}
