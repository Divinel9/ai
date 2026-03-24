package dev.aicompanion.mod.entity;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;

final class CompanionNameGeneratorTest {
    @Test void generatedNameIsNotNull() {
        assertNotNull(CompanionNameGenerator.generate());
    }

    @Test void poolHasTwentyNames() {
        assertEquals(20, CompanionNameGenerator.poolSize());
    }

    @Test void generatedNamesHaveLowDuplication() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 40; i++) seen.add(CompanionNameGenerator.generate());
        assertTrue(seen.size() > 5);
    }

    @Test void poolIsNotEmpty() {
        assertFalse(CompanionNameGenerator.pool().isEmpty());
    }

    @Test void nameIsNonBlank() {
        assertFalse(CompanionNameGenerator.generate().isBlank());
    }
}
