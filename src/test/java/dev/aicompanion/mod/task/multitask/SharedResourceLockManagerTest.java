package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class SharedResourceLockManagerTest {
    @Test
    void testLockAndUnlock() {
        SharedResourceLockManager locks = new SharedResourceLockManager();
        assertTrue(locks.tryLock("chest", "taskA"));
        assertFalse(locks.tryLock("chest", "taskB"));
        locks.unlock("chest", "taskA");
        assertTrue(locks.tryLock("chest", "taskB"));
    }
}
