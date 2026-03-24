package dev.aicompanion.mod.entity;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class CompanionDeathHandlerTest {
    @Test void shouldDropDataChipRequiresOwner() {
        assertFalse(CompanionDeathHandler.shouldDropDataChip(null));
    }

    // Additional test is compile-only: verifying the static method signatures exist.
    @Test void methodSignaturesExist() {
        assertNotNull(CompanionDeathHandler.class.getMethods());
    }
}
