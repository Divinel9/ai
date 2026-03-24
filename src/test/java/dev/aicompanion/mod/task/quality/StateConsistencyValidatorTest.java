package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class StateConsistencyValidatorTest {
    @Test
    void testInconsistentStateDetected() {
        assertTrue(new StateConsistencyValidator().validateConsistency(null).contains("missing_companion"));
    }
}
