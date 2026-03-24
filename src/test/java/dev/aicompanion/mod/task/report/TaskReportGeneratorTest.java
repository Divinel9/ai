package dev.aicompanion.mod.task.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.evaluation.TaskScore;
import java.util.List;
import org.junit.jupiter.api.Test;

final class TaskReportGeneratorTest {
    private final TaskReportGenerator generator = new TaskReportGenerator();

    @Test
    void successRateIsCalculated() {
        TaskReportGenerator.TaskReport report = generator.generateReport(List.of(
            new TaskScore("a", 80, "A", true),
            new TaskScore("b", 70, "A", true),
            new TaskScore("c", 10, "F", false),
            new TaskScore("d", 90, "S", true),
            new TaskScore("e", 95, "S", true),
            new TaskScore("f", 5, "F", false),
            new TaskScore("g", 75, "A", true),
            new TaskScore("h", 85, "A", true),
            new TaskScore("i", 15, "F", false),
            new TaskScore("j", 60, "B", true)
        ));
        assertEquals(0.7D, report.successRate());
    }

    @Test
    void emptyHistoryHasZeroTotals() {
        assertEquals(0, generator.generateReport(List.of()).total());
    }

    @Test
    void statusCodeHasExpectedShape() {
        assertTrue(generator.toStatusCode(new TaskReportGenerator.TaskReport(1, 1.0D, 80.0D, "a", "b")).startsWith("task:report:total=1"));
    }
}
