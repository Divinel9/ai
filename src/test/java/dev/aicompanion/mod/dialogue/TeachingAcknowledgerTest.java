package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import org.junit.jupiter.api.Test;

final class TeachingAcknowledgerTest {
    @Test
    void testTeachingDetection() {
        assertTrue(new TeachingAcknowledger().detectTeaching("이렇게 해"));
    }

    @Test
    void testTeachingStorage() {
        MemorySystem memory = new MemorySystem();
        new TeachingAcknowledger().storeTeaching("combat", "shield", memory);
        assertTrue(memory.countEventsByType(MemoryEventType.DEMONSTRATION) >= 1);
    }
}
