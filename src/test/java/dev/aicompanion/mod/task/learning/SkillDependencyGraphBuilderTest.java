package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class SkillDependencyGraphBuilderTest {
    @Test
    void testMiningDependsOnToolUse() {
        var graph = new SkillDependencyGraphBuilder().buildGraph(List.of("mining"));

        assertEquals(List.of("tool_use"), graph.get("mining"));
    }
}
