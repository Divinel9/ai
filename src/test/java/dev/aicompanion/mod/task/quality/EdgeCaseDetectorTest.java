package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import org.junit.jupiter.api.Test;

final class EdgeCaseDetectorTest {
    @Test
    void testBorderChunkEdgeCase() {
        JsonObject params = new JsonObject();
        params.addProperty("x", 16);
        params.addProperty("z", 31);
        CompanionTask task = new CompanionTask("MOVE_TO", "move", "test", params, 0L, "");

        List<String> edgeCases = new EdgeCaseDetector().detectEdgeCases(task, null, null);

        assertTrue(edgeCases.contains("quality:edge_case:border_chunk"));
    }
}
