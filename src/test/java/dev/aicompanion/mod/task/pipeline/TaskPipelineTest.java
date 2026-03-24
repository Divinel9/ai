package dev.aicompanion.mod.task.pipeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class TaskPipelineTest {
    private final TaskPipeline pipeline = new TaskPipeline();

    @Test
    void pipelineProgressesSequentially() {
        assertTrue(pipeline.build(List.of("mine", "smelt", "store")));
        assertEquals("mine", pipeline.getNext().orElseThrow());
        pipeline.markComplete("mine");
        assertEquals("smelt", pipeline.getNext().orElseThrow());
    }

    @Test
    void tooLongPipelineIsRejected() {
        assertFalse(pipeline.build(List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11")));
    }

    @Test
    void completePipelineReportsDone() {
        pipeline.build(List.of("mine"));
        pipeline.markComplete("mine");
        assertTrue(pipeline.isComplete());
    }
}
