package dev.aicompanion.mod.dialogue.context;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class QueryCommandSplitterTest {
    private final QueryCommandSplitter splitter = new QueryCommandSplitter();

    @Test
    void separatesQueryAndCommand() {
        QueryCommandSplitter.SplitResult result = splitter.split("다이아 어디있어? 캐줘");
        assertEquals(1, result.queries().size());
        assertEquals(1, result.commands().size());
    }

    @Test
    void queryOnlyLeavesCommandsEmpty() {
        assertTrue(splitter.split("다이아 어디있어?").commands().isEmpty());
    }

    @Test
    void commandOnlyLeavesQueriesEmpty() {
        assertTrue(splitter.split("캐줘").queries().isEmpty());
    }
}
