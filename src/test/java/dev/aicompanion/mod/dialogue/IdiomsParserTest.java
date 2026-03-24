package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class IdiomsParserTest {
    @Test void testIdioms() {
        IdiomsParser parser = new IdiomsParser();
        assertEquals(64, parser.parseIdiom("한 무더기"));
        assertEquals(128, parser.parseIdiom("엄청 많이"));
        assertEquals(1, parser.parseIdiom("살짝만"));
        assertTrue(parser.meansUntilComplete("끝까지"));
    }
}
