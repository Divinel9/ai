package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class DirectionParserTest {
    @Test void testDirections() {
        DirectionParser parser = new DirectionParser();
        assertEquals("left", parser.parseDirection("왼쪽"));
        assertEquals("forward", parser.parseDirection("앞으로"));
        assertEquals("up", parser.parseDirection("위"));
        assertEquals("far", parser.parseDirection("저기"));
    }
}
