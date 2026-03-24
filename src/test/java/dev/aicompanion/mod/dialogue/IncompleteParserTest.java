package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class IncompleteParserTest {
    @Test void testIncomplete() {
        assertTrue(new IncompleteParser().detectIncomplete("저기... 그거..."));
    }
}
