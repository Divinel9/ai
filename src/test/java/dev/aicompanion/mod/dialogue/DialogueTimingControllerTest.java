package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class DialogueTimingControllerTest {
    @Test
    void testResponseDelay() {
        assertEquals(25, new DialogueTimingController().calculateResponseDelay(ResponseLengthAdapter.ResponseLength.LONG, false));
    }
}
