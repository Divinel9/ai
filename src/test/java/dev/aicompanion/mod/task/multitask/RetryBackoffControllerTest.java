package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class RetryBackoffControllerTest {
    @Test
    void testExponentialBackoff() {
        assertEquals(RetryBackoffController.BACKOFF_BASE_TICKS * 4, new RetryBackoffController().calculateBackoff("mine", 2));
    }
}
