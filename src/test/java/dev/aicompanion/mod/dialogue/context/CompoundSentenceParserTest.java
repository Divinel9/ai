package dev.aicompanion.mod.dialogue.context;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class CompoundSentenceParserTest {
    private final CompoundSentenceParser parser = new CompoundSentenceParser();

    @Test
    void splitsCompoundSentence() {
        assertEquals(List.of("다이아 캐", "집 지어줘"), parser.parse("다이아 캐고 집 지어줘"));
    }

    @Test
    void keepsSingleSentence() {
        assertEquals(List.of("나무 베줘"), parser.parse("나무 베줘"));
    }

    @Test
    void limitsToFiveCommands() {
        assertEquals(5, parser.parse("a, b, c, d, e, f").size());
    }
}
