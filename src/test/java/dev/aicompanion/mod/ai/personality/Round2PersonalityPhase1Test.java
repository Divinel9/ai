package dev.aicompanion.mod.ai.personality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class Round2PersonalityPhase1Test {
    @Test
    void growthTrackerMarksMilestoneAfterEnoughGrowth() {
        PersonalityGrowthTracker tracker = new PersonalityGrowthTracker();
        PersonalityGrowthTracker.GrowthSnapshot snapshot = null;
        for (int i = 0; i < 10; i++) {
            snapshot = tracker.track(PersonalityType.CURIOUS, true, false);
        }
        assertTrue(snapshot != null && snapshot.milestoneReady());
    }

    @Test
    void moodCycleUsesNightProfile() {
        PersonalityMoodCycle cycle = new PersonalityMoodCycle();
        assertEquals("night", cycle.cycle(PersonalityType.BRAVE, 14000L, EmotionState.CALM).phase());
    }

    @Test
    void humorStyleMakesCuriousTypeObservational() {
        PersonalityHumorStyle humorStyle = new PersonalityHumorStyle();
        assertEquals("observational", humorStyle.style(PersonalityType.CURIOUS, SocialStyle.ADAPTIVE).style());
    }

    @Test
    void communicationStyleUsesBriefToneWhenUrgent() {
        PersonalityCommunicationStyle style = new PersonalityCommunicationStyle();
        assertEquals("brief", style.style(PersonalityType.LOYAL, SocialStyle.FAITHFUL, true).tone());
    }

    @Test
    void learningSpeedRewardsGuidanceForCuriousType() {
        PersonalityLearningSpeed speed = new PersonalityLearningSpeed();
        assertTrue(speed.rate(PersonalityType.CURIOUS, 0.8D, true).fastLearner());
    }
}
