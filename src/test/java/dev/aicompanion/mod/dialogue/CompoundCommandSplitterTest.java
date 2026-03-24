package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class CompoundCommandSplitterTest {

    @Test
    void singleCommandUnchanged() {
        List<String> result = CompoundCommandSplitter.split("나무 캐줘");
        assertEquals(1, result.size());
        assertEquals("나무 캐줘", result.get(0));
    }

    @Test
    void splitByHago() {
        List<String> result = CompoundCommandSplitter.split("나무 캐줘하고 돌 모아줘");
        assertEquals(2, result.size());
        assertEquals("나무 캐줘", result.get(0));
        assertEquals("돌 모아줘", result.get(1));
    }

    @Test
    void splitByGeurigo() {
        List<String> result = CompoundCommandSplitter.split("집 지어줘그리고 나무 심어줘");
        assertEquals(2, result.size());
    }

    @Test
    void splitByDaeume() {
        List<String> result = CompoundCommandSplitter.split("채굴해줘다음에 돌아와줘");
        assertEquals(2, result.size());
    }

    @Test
    void nullReturnsEmpty() {
        assertTrue(CompoundCommandSplitter.split(null).isEmpty());
    }

    @Test
    void blankReturnsEmpty() {
        assertTrue(CompoundCommandSplitter.split("   ").isEmpty());
    }

    @Test
    void tripleCommand() {
        List<String> result = CompoundCommandSplitter.split("A하고 B그리고 C");
        assertEquals(3, result.size());
    }

    @Test
    void limitsMaximumCompoundCommands() {
        List<String> result = CompoundCommandSplitter.splitCommands("A하고 B하고 C하고 D하고 E하고 F");
        assertEquals(CompoundCommandSplitter.MAX_COMPOUND_COMMANDS, result.size());
    }

    @Test
    void choosesParallelExecutionWhenConcurrentCueExists() {
        assertEquals(CompoundCommandSplitter.ORDER_PARALLEL, CompoundCommandSplitter.determineExecutionOrder(List.of("채굴하면서", "경계해")));
    }
}
