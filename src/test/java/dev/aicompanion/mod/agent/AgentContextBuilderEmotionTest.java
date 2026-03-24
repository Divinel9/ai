package dev.aicompanion.mod.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.ai.confidence.ConfidenceTracker;
import dev.aicompanion.mod.ai.emotion.EmotionController;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class AgentContextBuilderEmotionTest {
    @Test void exportsCurrentEmotionString() {
        EmotionController controller = new EmotionController();
        controller.requestTransition(EmotionState.ALERT, "enemy", 1L);
        assertEquals("alert", AgentContextBuilder.getCurrentEmotionString(controller));
    }

    @Test void defaultsToCalmWhenControllerMissing() {
        assertEquals("calm", AgentContextBuilder.getCurrentEmotionString(null));
    }

    @Test void exportsConfidenceValueWithDefault() {
        ConfidenceTracker tracker = new ConfidenceTracker();
        tracker.recordSuccess();
        tracker.recordSuccess();
        tracker.recordSuccess();
        tracker.recordSuccess();
        tracker.recordSuccess();
        assertEquals(0.75D, AgentContextBuilder.getConfidenceValue(tracker), 1.0E-9D);
        assertEquals(0.5D, AgentContextBuilder.getConfidenceValue(null), 1.0E-9D);
    }

    @Test void testCurrentEmotion() {
        JsonObject context = AgentContextBuilder.context()
            .withCurrentEmotion(EmotionState.ALERT)
            .toJsonObject();
        assertEquals("ALERT", context.get(AgentContextBuilder.KEY_CURRENT_EMOTION).getAsString());
    }

    @Test void testEmotionHistory() {
        JsonObject context = AgentContextBuilder.context()
            .withEmotionHistory(List.of("emotion:changed:calm_to_alert", "emotion:changed:alert_to_happy"))
            .toJsonObject();
        assertEquals(2, context.getAsJsonArray(AgentContextBuilder.KEY_EMOTION_HISTORY).size());
        assertEquals("emotion:changed:calm_to_alert", context.getAsJsonArray(AgentContextBuilder.KEY_EMOTION_HISTORY).get(0).getAsString());
    }

    @Test void testEmotionStats() {
        JsonObject context = AgentContextBuilder.context()
            .withEmotionStats(Map.of(EmotionState.ALERT, 0.2F, EmotionState.CALM, 0.8F))
            .toJsonObject();
        assertEquals(0.2D, context.getAsJsonObject(AgentContextBuilder.KEY_EMOTION_STATS).get("ALERT").getAsDouble(), 1.0E-6D);
    }

    @Test void testConfidence() {
        JsonObject context = AgentContextBuilder.context()
            .withConfidence(0.8D)
            .toJsonObject();
        assertEquals(0.8D, context.get(AgentContextBuilder.KEY_CONFIDENCE).getAsDouble(), 1.0E-6D);
    }

    @Test void testMasteryData() {
        JsonObject context = AgentContextBuilder.context()
            .withMasteryData(Map.of("mining", 12))
            .toJsonObject();
        assertTrue(context.getAsJsonObject(AgentContextBuilder.KEY_MASTERY).has("mining"));
        assertEquals(12, context.getAsJsonObject(AgentContextBuilder.KEY_MASTERY).get("mining").getAsInt());
    }

    @Test void exportsNluParseAccuracy() {
        JsonObject context = AgentContextBuilder.context()
            .withNluParseAccuracy(0.82D)
            .toJsonObject();
        assertEquals(0.82D, context.get(AgentContextBuilder.KEY_NLU_PARSE_ACCURACY).getAsDouble(), 1.0E-6D);
    }
}
