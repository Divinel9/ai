package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class SynchronizationBarrierTest {
    @Test
    void testBarrierReleasedOnCount() {
        SynchronizationBarrier barrier = new SynchronizationBarrier();
        assertFalse(barrier.awaitBarrier("build", "a", 2));
        assertTrue(barrier.awaitBarrier("build", "b", 2));
    }
}
