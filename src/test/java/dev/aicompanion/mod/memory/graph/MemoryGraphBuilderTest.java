package dev.aicompanion.mod.memory.graph;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class MemoryGraphBuilderTest {
    @Test
    void returnsCausalChainInOrder() {
        MemoryGraphBuilder builder = new MemoryGraphBuilder();
        builder.linkCause("B", "A");
        builder.linkCause("C", "B");

        assertEquals(List.of("A", "B", "C"), builder.getCausalChain("C"));
    }
}
