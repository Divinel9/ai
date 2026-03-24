package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AutoQualityTestRunnerTest {
    @Test
    void testAutoTestsRun() {
        AutoQualityTestRunner.TestReport report = new AutoQualityTestRunner().runAutoTests(null, null);

        assertEquals(2, report.executedChecks());
        assertEquals(0, report.passedChecks());
        assertTrue(report.statusCode().startsWith("quality:auto_test:status=fail"));
    }
}
