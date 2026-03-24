package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class VoiceSessionTrackerTest {
    @Test
    void testVoiceActivityStatus() {
        assertEquals(VoiceSessionTracker.VoiceActivityStatus.IDLE, new VoiceSessionTracker().getVoiceActivityStatus());
    }

    @Test
    void testStatusTransition() {
        VoiceSessionTracker tracker = new VoiceSessionTracker();
        assertTrue(tracker.transitionStatus(VoiceSessionTracker.VoiceActivityStatus.LISTENING));
        assertTrue(tracker.transitionStatus(VoiceSessionTracker.VoiceActivityStatus.PROCESSING));
    }

    @Test
    void testVoiceInteractionLog() {
        VoiceSessionTracker tracker = new VoiceSessionTracker();
        tracker.logVoiceInteraction("player", "companion", 10L);
        assertEquals(1, tracker.getVoiceLogs().size());
    }
}
