package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class Round2VoicePhase1Test {
    @Test
    void proximityScalerLowersVolumeAtDistance() {
        VoiceProximityScaler scaler = new VoiceProximityScaler();
        assertTrue(scaler.scale(25.0D, 1.0D).volume() < 1.0D);
    }

    @Test
    void emphasisDetectorFindsStrongMarkers() {
        VoiceEmphasisDetector detector = new VoiceEmphasisDetector();
        assertEquals("strong", detector.detect("RUN!").level());
    }

    @Test
    void countdownModeBuildsAllLines() {
        VoiceCountdownMode mode = new VoiceCountdownMode();
        assertEquals(3, mode.create(3).lines().size());
    }

    @Test
    void pitchVariatorUsesEmotionBase() {
        VoicePitchVariator variator = new VoicePitchVariator();
        assertTrue(variator.vary(EmotionState.EXCITED, 0.0D).pitch() > 1.0D);
    }
}
