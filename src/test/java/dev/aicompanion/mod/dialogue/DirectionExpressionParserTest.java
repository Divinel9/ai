package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.dialogue.DirectionExpressionParser.CardinalDirection;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class DirectionExpressionParserTest {

    @Test
    void parsesNorth() {
        Optional<CardinalDirection> dir = DirectionExpressionParser.parseDirection("북쪽으로 가줘");
        assertTrue(dir.isPresent());
        assertEquals(CardinalDirection.NORTH, dir.get());
    }

    @Test
    void parsesSouth() {
        Optional<CardinalDirection> dir = DirectionExpressionParser.parseDirection("남쪽으로 이동");
        assertTrue(dir.isPresent());
        assertEquals(CardinalDirection.SOUTH, dir.get());
    }

    @Test
    void parsesNortheast() {
        Optional<CardinalDirection> dir = DirectionExpressionParser.parseDirection("북동쪽으로");
        assertTrue(dir.isPresent());
        assertEquals(CardinalDirection.NORTHEAST, dir.get());
    }

    @Test
    void parsesUp() {
        Optional<CardinalDirection> dir = DirectionExpressionParser.parseDirection("위로 올라가");
        assertTrue(dir.isPresent());
        assertEquals(CardinalDirection.UP, dir.get());
    }

    @Test
    void parsesDown() {
        Optional<CardinalDirection> dir = DirectionExpressionParser.parseDirection("아래로 내려가");
        assertTrue(dir.isPresent());
        assertEquals(CardinalDirection.DOWN, dir.get());
    }

    @Test
    void nullReturnsEmpty() {
        assertFalse(DirectionExpressionParser.parseDirection(null).isPresent());
    }

    @Test
    void unrecognizedReturnsEmpty() {
        assertFalse(DirectionExpressionParser.parseDirection("나무 캐줘").isPresent());
    }

    @Test
    void testRelativeDirectionParsing() {
        assertEquals(DirectionExpressionParser.DIRECTION_LEFT, DirectionExpressionParser.parseRelativeDirection("왼쪽으로 가", 0.0D));
        assertEquals(DirectionExpressionParser.DIRECTION_BACKWARD, DirectionExpressionParser.parseRelativeDirection("대기", 200.0D));
    }
}
