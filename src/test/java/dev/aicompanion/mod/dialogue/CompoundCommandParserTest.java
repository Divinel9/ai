package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class CompoundCommandParserTest {
    private final KoreanIntentHeuristics heuristics = new KoreanIntentHeuristics();

    @Test
    void parsesTwoStepSequentialCommand() {
        List<DialogueIntent> intents = CompoundCommandParser.parseSequence("나무 베고 나서 돌 캐줘", this.heuristics);

        assertEquals(2, intents.size());
        assertEquals("chop_tree", intents.get(0).subaction().orElse(""));
        assertEquals("mine_target_block", intents.get(1).subaction().orElse(""));
    }

    @Test
    void keepsSingleCommandAsSingleIntent() {
        List<DialogueIntent> intents = CompoundCommandParser.parseSequence("나무 베줘", this.heuristics);

        assertEquals(1, intents.size());
        assertEquals("chop_tree", intents.get(0).subaction().orElse(""));
    }

    @Test
    void parsesThreeStepSequentialCommand() {
        List<DialogueIntent> intents = CompoundCommandParser.parseSequence("나무 베고 나서 돌 캐고 나서 적 막아줘", this.heuristics);

        assertEquals(3, intents.size());
        assertEquals(List.of("chop_tree", "mine_target_block", "protect_player"),
            intents.stream().map(intent -> intent.subaction().orElse("")).toList());
    }

    @Test
    void testAndCommand() {
        assertEquals(List.of("나무 캐", "집 지어줘"), CompoundCommandParser.parseCompound("나무 캐하고 집 지어줘"));
    }

    @Test
    void testSequentialCommand() {
        assertEquals(List.of("캐", "가져와"), CompoundCommandParser.parseSequential("캐하고 나서 가져와"));
    }

    @Test
    void testParallelCommand() {
        assertEquals(List.of("캐", "지켜봐"), CompoundCommandParser.parseParallel("캐하면서 지켜봐"));
    }

    @Test
    void testReplacement() {
        CompoundCommandParser.ReplacementCommand replacement = CompoundCommandParser.parseReplacement("나무 대신 돌 캐줘");
        assertEquals("나무", replacement.cancelTarget());
        assertTrue(replacement.replacementTarget().contains("돌"));
    }
}
