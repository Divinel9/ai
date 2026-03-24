package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalProductionHistoryTest {
    @Test
    void testRecordProduction() {
        AnimalProductionHistory history = new AnimalProductionHistory();
        history.recordProduction("sheep:1", "wool", 3, 200L);

        assertEquals("animal:production_history:id=sheep:1:entries=1:latest=wool,3", history.emitCode("sheep:1"));
    }
}
