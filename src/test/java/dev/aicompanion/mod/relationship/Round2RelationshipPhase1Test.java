package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class Round2RelationshipPhase1Test {
    @Test
    void trustBuildingEventAddsPositiveDelta() {
        TrustBuildingEvent event = new TrustBuildingEvent();
        assertTrue(event.record("rescue", 2.0D, true, 10L).delta() > 2.0D);
    }

    @Test
    void questSystemUnlocksTrustedQuest() {
        RelationshipQuestSystem system = new RelationshipQuestSystem();
        assertEquals("trusted", system.plan(50, 0, false).tier());
    }

    @Test
    void moodSyncFullyResonatesWhenEmotionsMatch() {
        RelationshipMoodSync sync = new RelationshipMoodSync();
        assertEquals(1.0D, sync.sync(EmotionState.HAPPY, EmotionState.HAPPY, 0.2D).resonance());
    }

    @Test
    void separationAnxietySearchesAfterLongAbsence() {
        RelationshipSeparationAnxiety anxiety = new RelationshipSeparationAnxiety();
        assertTrue(anxiety.evaluate(80, 16000L, false).shouldSearch());
    }

    @Test
    void secretKeeperRejectsWhenTrustIsTooLow() {
        RelationshipSecretKeeper keeper = new RelationshipSecretKeeper();
        assertTrue(!keeper.decide(20, 5, false).keepSecret());
    }
}
