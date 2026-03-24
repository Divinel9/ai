package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class CommandCompletionSuggesterTest {
    @Test
    void testCompletionSuggestion() {
        CommandCompletionSuggester suggester = new CommandCompletionSuggester();
        assertEquals(List.of("나무 캐줘"), suggester.suggestCompletion("나무", List.of("나무 캐줘", "돌 캐줘")));
    }
}
