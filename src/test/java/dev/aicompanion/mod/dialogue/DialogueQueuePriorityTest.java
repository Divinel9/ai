package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class DialogueQueuePriorityTest {
    @Test
    void marksInterruptiveEmergencyAsCritical() {
        DialogueQueuePriority priority = new DialogueQueuePriority();
        DialogueQueuePriority.PriorityDecision decision = priority.prioritize(
            "danger",
            DialogueQueuePriority.DialogueChannel.EMERGENCY,
            EmotionState.ALERT,
            true
        );
        assertEquals("critical", decision.bucket());
    }
}
