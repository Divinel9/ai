package dev.aicompanion.mod.entity;

import static org.junit.jupiter.api.Assertions.*;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.PersonalityType;
import org.junit.jupiter.api.Test;

final class CompanionSpeedModifierTest {
    @Test void excitedIsFasterThanCalm() {
        assertTrue(CompanionSpeedModifier.emotionMultiplier(EmotionState.EXCITED) > CompanionSpeedModifier.emotionMultiplier(EmotionState.CALM));
    }

    @Test void tiredIsSlowerThanCalm() {
        assertTrue(CompanionSpeedModifier.emotionMultiplier(EmotionState.TIRED) < 1.0);
    }

    @Test void fatigueReducesSpeed() {
        double fresh = CompanionSpeedModifier.calculate(EmotionState.CALM, PersonalityType.LOYAL, false);
        double tired = CompanionSpeedModifier.calculate(EmotionState.CALM, PersonalityType.LOYAL, true);
        assertTrue(tired < fresh);
    }

    @Test void nullEmotionReturnsOne() {
        assertEquals(1.0, CompanionSpeedModifier.emotionMultiplier(null));
    }

    @Test void braveIsFasterThanCautious() {
        assertTrue(CompanionSpeedModifier.personalityMultiplier(PersonalityType.BRAVE) > CompanionSpeedModifier.personalityMultiplier(PersonalityType.CAUTIOUS));
    }
}
