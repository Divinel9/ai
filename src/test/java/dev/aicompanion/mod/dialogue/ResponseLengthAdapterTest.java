package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.dialogue.context.EmotionExpressionDetector;
import org.junit.jupiter.api.Test;

final class ResponseLengthAdapterTest {
    @Test
    void testLengthAdaptation() {
        assertEquals(
            ResponseLengthAdapter.ResponseLength.LONG,
            new ResponseLengthAdapter().getTargetLength(
                ConversationStateMachine.ConversationState.GREETING,
                EmotionExpressionDetector.PlayerTone.POSITIVE,
                90.0D
            )
        );
    }

    @Test
    void testCombatShortResponse() {
        assertEquals(ResponseLengthAdapter.ResponseLength.SHORT, new ResponseLengthAdapter().forceShortInCombat(true));
    }
}
