package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class StatusCodeValidatorTest {
    @Test
    void testValidCodeAccepted() {
        assertTrue(new StatusCodeValidator().isValidFormat("quality:report:overall=84"));
    }
}
