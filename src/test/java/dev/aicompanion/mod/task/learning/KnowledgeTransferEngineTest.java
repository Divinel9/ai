package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class KnowledgeTransferEngineTest {
    @Test
    void testMiningToDiggingTransfer() {
        assertEquals(0.3f, new KnowledgeTransferEngine().calculateTransferBonus("mining", "digging"));
    }
}
