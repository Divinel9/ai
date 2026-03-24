package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class EmotionInfluenceMapTest {
    @Test
    void marksAlertAsDominantWhenHostilesNearby() {
        EmotionInfluenceMap map = new EmotionInfluenceMap();
        EmotionInfluenceMap.InfluenceSnapshot snapshot = map.map(false, false, true, false);
        assertEquals(EmotionState.ALERT, snapshot.dominantEmotion());
    }
}
