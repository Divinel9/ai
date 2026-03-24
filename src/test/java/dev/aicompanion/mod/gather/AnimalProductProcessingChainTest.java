package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalProductProcessingChainTest {
    @Test
    void testPlanProcessingChain() {
        AnimalProductProcessingChain chain = new AnimalProductProcessingChain();

        assertEquals("animal:processing:type=wool:steps=3:final=craft_carpet", chain.emitCode("wool", chain.planProcessingChain("wool")));
    }
}
