package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class RelationshipDialogueAdapterTest {
    @Test
    void exposesFriendlyStyleForMidTrust() {
        RelationshipDialogueAdapter adapter = new RelationshipDialogueAdapter();
        assertEquals("style.friendly", adapter.adapt(50.0D, 1, EmotionState.CALM, "Alex").styleCode());
    }
}
