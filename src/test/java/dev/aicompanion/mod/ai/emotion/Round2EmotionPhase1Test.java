package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class Round2EmotionPhase1Test {
    @Test
    void dreamSystemReturnsAfraidForNightmare() {
        EmotionDreamSystem system = new EmotionDreamSystem();
        assertEquals(EmotionState.AFRAID, system.process(EmotionState.CALM, false, true, 6000L).next());
    }

    @Test
    void gratitudeAccumulatesAcrossRecords() {
        EmotionGratitude gratitude = new EmotionGratitude();
        gratitude.record("player", 1.0D, false);
        assertTrue(gratitude.record("player", 1.0D, true).total() > 2.0D);
    }

    @Test
    void anticipationMarksNearEventAsImminent() {
        EmotionAnticipation anticipation = new EmotionAnticipation();
        assertTrue(anticipation.evaluate(100L, true, false).imminent());
    }

    @Test
    void lonelinessSeeksOwnerAfterLongAbsence() {
        EmotionLoneliness loneliness = new EmotionLoneliness();
        assertTrue(loneliness.evaluate(12000L, 0, false).seekOwner());
    }

    @Test
    void compassionRequestsAssistForWeakNonHostileTarget() {
        EmotionCompassion compassion = new EmotionCompassion();
        assertTrue(compassion.evaluate(0.1D, true, true).assist());
    }
}
