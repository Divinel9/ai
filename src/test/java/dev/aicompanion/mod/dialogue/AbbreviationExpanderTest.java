package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AbbreviationExpanderTest {
    @Test
    void testAbbreviationExpansion() {
        AbbreviationExpander expander = new AbbreviationExpander();
        assertEquals("다이아몬드 캐", expander.expand("다이아 캐"));
        assertEquals("흑요석 캐", expander.expand("옵시 캐"));
    }
}
