package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class TargetReferenceParserTest {
    @Test void testTargetParsing() {
        TargetReferenceParser parser = new TargetReferenceParser();
        assertTrue(parser.parseTarget("모든 적").multiTarget());
        assertTrue(parser.parseTarget("내가 할게").selfTarget());
        assertEquals("nearest_enemy", parser.parseTarget("가장 가까운 적").value());
    }

    @Test
    void testSightBasedTargetResolution() {
        TargetReferenceParser parser = new TargetReferenceParser();
        assertEquals("zombie", parser.resolveTargetFromSight("저 좀비", List.of("zombie", "skeleton"), List.of("stone")));
        assertEquals("stone", parser.resolveTargetFromSight("이 블록", List.of("zombie"), List.of("stone")));
    }
}
