package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.task.TaskResultSummary;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class ParallelResultAggregatorTest {
    @Test
    void testThreeResultsAggregated() {
        ParallelResultAggregator.AggregatedResult result = new ParallelResultAggregator().aggregate(Map.of(
            "a", new TaskResultSummary.TaskResult("a", "completed", 10, "ok"),
            "b", new TaskResultSummary.TaskResult("b", "completed", 10, "ok"),
            "c", new TaskResultSummary.TaskResult("c", "failed", 10, "bad")
        ));
        assertEquals(3, result.totalResults());
    }
}
