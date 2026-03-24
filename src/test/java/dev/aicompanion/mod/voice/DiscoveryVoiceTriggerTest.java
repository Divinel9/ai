package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class DiscoveryVoiceTriggerTest {
    @Test void testRareItemFound() {
        assertEquals("voice:discovery:rare_item:item=diamond", new DiscoveryVoiceTrigger().onRareItemFound("diamond"));
    }

    @Test void testGoalCelebration() {
        assertEquals("voice:celebration:goal", new DiscoveryVoiceTrigger().onGoalAchieved());
    }
}
