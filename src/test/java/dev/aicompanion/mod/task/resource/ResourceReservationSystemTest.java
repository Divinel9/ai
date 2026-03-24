package dev.aicompanion.mod.task.resource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ResourceReservationSystemTest {
    @Test
    void testReserveAndRelease() {
        ResourceReservationSystem system = new ResourceReservationSystem();
        assertTrue(system.reserve("task-a", "torch", 8));
        assertFalse(system.reserve("task-b", "torch", 4));
        system.release("task-a");
        assertTrue(system.reserve("task-b", "torch", 4));
    }
}
