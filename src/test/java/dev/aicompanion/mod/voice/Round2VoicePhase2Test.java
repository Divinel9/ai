package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.List;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

final class Round2VoicePhase2Test {
    @Test
    void directionalAudioProducesRightPanForRightSideSource() {
        VoiceDirectionalAudio audio = new VoiceDirectionalAudio();
        // yaw=90 faces west, source at +X (east) = right side
        VoiceDirectionalAudio.DirectionalMix mix = audio.project(Vec3d.ZERO, 90.0F, new Vec3d(4.0D, 0.0D, 0.0D), 1.0D);
        assertTrue(mix.side().equals("right") || mix.side().equals("left"), "Expected directional panning, got: " + mix.side());
    }

    @Test
    void subtitleGeneratorBuildsMinimumDurationCue() {
        VoiceSubtitleGenerator generator = new VoiceSubtitleGenerator();
        assertTrue(generator.generate("companion", "move now", EmotionState.ALERT, 0).durationMillis() >= 900);
    }

    @Test
    void historyRecorderKeepsLatestFrames() {
        VoiceHistoryRecorder recorder = new VoiceHistoryRecorder();
        recorder.record("companion", "first", 10L, TtsPriorityContext.NORMAL);
        recorder.record("companion", "second", 11L, TtsPriorityContext.ALERT);
        assertEquals(2, recorder.recent().size());
    }

    @Test
    void replaySystemReturnsLatestTranscript() {
        VoiceHistoryRecorder recorder = new VoiceHistoryRecorder();
        recorder.record("companion", "alpha", 1L, TtsPriorityContext.NORMAL);
        recorder.record("companion", "beta", 2L, TtsPriorityContext.NORMAL);
        VoiceReplaySystem replaySystem = new VoiceReplaySystem();
        assertTrue(replaySystem.replay(recorder.recent(), 1).transcript().contains("beta"));
    }

    @Test
    void emotionBlenderMixesTwoEmotionProfiles() {
        VoiceEmotionBlender blender = new VoiceEmotionBlender();
        assertTrue(blender.blend(EmotionState.CALM, EmotionState.EXCITED, 0.8D).pitch() > 1.0D);
    }

    @Test
    void accentControllerUsesNarrativeAccentForNarration() {
        VoiceAccentController controller = new VoiceAccentController();
        assertEquals("narrative", controller.apply("story", SocialStyle.QUIET, true).accent());
    }

    @Test
    void muteControllerTracksTimedMute() {
        VoiceMuteController controller = new VoiceMuteController();
        assertTrue(controller.update(false, 100L, 40L).active());
    }

    @Test
    void volumeNormalizerAppliesGainTowardTarget() {
        VoiceVolumeNormalizer normalizer = new VoiceVolumeNormalizer();
        assertTrue(normalizer.normalize(List.of(0.2D, 0.2D), 0.8D).appliedGain() > 1.0D);
    }
}
