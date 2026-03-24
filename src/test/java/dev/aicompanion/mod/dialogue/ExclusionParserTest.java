package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ExclusionParserTest {
    @Test void testExclusion() {
        assertEquals("돌", new ExclusionParser().parseExclusion("돌 말고 캐줘").orElseThrow());
    }
}
