package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class VoiceQueueOverflowHandlerTest {
    @Test
    void dropsOverflowingLowPriorityEntries() {
        VoiceQueueOverflowHandler handler = new VoiceQueueOverflowHandler();
        VoiceQueueOverflowHandler.OverflowResult result = handler.trim(List.of(
            new VoiceQueueOverflowHandler.QueuedVoice("a", TtsPriorityContext.CASUAL, 1L),
            new VoiceQueueOverflowHandler.QueuedVoice("b", TtsPriorityContext.NORMAL, 2L),
            new VoiceQueueOverflowHandler.QueuedVoice("c", TtsPriorityContext.COMBAT, 3L)
        ), 2);
        assertEquals(1, result.droppedCount());
    }
}
