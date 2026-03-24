package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class RelationshipEmotionModifierTest {
    @Test
    void testEmotionGainAdjustment() {
        assertTrue(new RelationshipEmotionModifier().adjustGainByEmotion(10.0D, EmotionState.HAPPY) > 10.0D);
    }
}
