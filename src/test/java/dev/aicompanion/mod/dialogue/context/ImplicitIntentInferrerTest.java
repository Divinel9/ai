package dev.aicompanion.mod.dialogue.context;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class ImplicitIntentInferrerTest {
    private final ImplicitIntentInferrer inferrer = new ImplicitIntentInferrer();

    @Test
    void hungryInfersFoodIntent() {
        assertEquals("gather:food", inferrer.infer("나 배고파", Map.of()).orElseThrow());
    }

    @Test
    void explicitCommandSkipsInference() {
        assertTrue(inferrer.infer("음식 가져와", Map.of()).isEmpty());
    }

    @Test
    void confidenceIsPositiveForKnownImplicitCue() {
        assertTrue(inferrer.getConfidence("배고파") > 0.0D);
    }

    @Test
    void testImplicitMiningAssist() {
        assertEquals(ImplicitIntentInferrer.IMPLICIT_MINING_ASSIST, inferrer.inferFromPlayerActivity("채굴 시작", 80.0D).orElseThrow());
    }

    @Test
    void testConfirmationDecision() {
        assertTrue(inferrer.shouldConfirmImplicit(0.4D, 40.0D));
    }
}
