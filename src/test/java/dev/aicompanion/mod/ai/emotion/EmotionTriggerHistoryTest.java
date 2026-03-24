package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class EmotionTriggerHistoryTest {
    @Test
    void storesRecentTriggers() {
        EmotionTriggerHistory history = new EmotionTriggerHistory();
        history.record("danger", EmotionState.ALERT, 10L);
        assertEquals(1, history.recent().size());
    }
}
