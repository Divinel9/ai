package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class SelfDiagnosticRunnerTest {
    @Test
    void testAllSystemsChecked() {
        SelfDiagnosticRunner.DiagnosticReport report = new SelfDiagnosticRunner().runDiagnostics(null, null);

        assertEquals("critical", report.overallStatus());
    }
}
