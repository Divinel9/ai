package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UtilityLoomPatternLibraryTest {
    @Test
    void testRegisterAndGetPatterns() {
        UtilityLoomPatternLibrary library = new UtilityLoomPatternLibrary();

        library.registerPattern("flower", "banner flower");
        library.registerPattern("stripe", "banner stripe");

        assertEquals(2, library.getAvailablePatterns().size());
        assertEquals("utility:loom:patterns=2:first=flower", library.emitCode());
    }
}
