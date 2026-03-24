package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ExclamationFilterTest {
    @Test
    void detectsExclamationOnlyInput() {
        assertTrue(ExclamationFilter.isExclamationOnly("젠장", RegistryLexicon.getExclamationPatterns()));
    }

    @Test
    void keepsCommandAfterRemovingExclamationPrefix() {
        assertFalse(ExclamationFilter.isExclamationOnly("젠장 나무 캐줘", RegistryLexicon.getExclamationPatterns()));
        assertEquals("나무 캐줘", ExclamationFilter.stripExclamations("젠장 나무 캐줘", RegistryLexicon.getExclamationPatterns()));
    }

    @Test
    void leavesNormalCommandUntouched() {
        assertFalse(ExclamationFilter.isExclamationOnly("나무 캐줘", RegistryLexicon.getExclamationPatterns()));
    }
}
