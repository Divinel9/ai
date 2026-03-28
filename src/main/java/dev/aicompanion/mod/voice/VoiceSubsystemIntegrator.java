package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.util.SubsystemInvocationSupport;
import java.util.List;
import dev.aicompanion.mod.AiCompanionMod;

public final class VoiceSubsystemIntegrator {
    private final VoiceAccentController voiceAccentController = new VoiceAccentController();
    private final VoiceBatchProcessor voiceBatchProcessor = new VoiceBatchProcessor();
    private final VoiceBreathSimulator voiceBreathSimulator = new VoiceBreathSimulator();
    private final VoiceContextualSpeed voiceContextualSpeed = new VoiceContextualSpeed();
    private final VoiceCountdownMode voiceCountdownMode = new VoiceCountdownMode();
    private final VoiceDirectionalAudio voiceDirectionalAudio = new VoiceDirectionalAudio();
    private final VoiceEmotionBlender voiceEmotionBlender = new VoiceEmotionBlender();
    private final VoiceEmotionModulator voiceEmotionModulator = new VoiceEmotionModulator();
    private final VoiceFeedbackLoop voiceFeedbackLoop = new VoiceFeedbackLoop();
    private final VoiceHistoryRecorder voiceHistoryRecorder = new VoiceHistoryRecorder();
    private final VoiceInterruptHandler voiceInterruptHandler = new VoiceInterruptHandler();
    private final VoiceLanguageDetector voiceLanguageDetector = new VoiceLanguageDetector();
    private final VoiceMuteController voiceMuteController = new VoiceMuteController();
    private final VoiceNarrationMode voiceNarrationMode = new VoiceNarrationMode();
    private final VoicePauseInserter voicePauseInserter = new VoicePauseInserter();
    private final VoicePitchVariator voicePitchVariator = new VoicePitchVariator();
    private final VoicePrioritySorter voicePrioritySorter = new VoicePrioritySorter();
    private final VoiceProximityScaler voiceProximityScaler = new VoiceProximityScaler();
    private final VoiceQueueOverflowHandler voiceQueueOverflowHandler = new VoiceQueueOverflowHandler();
    private final VoiceRepeatPreventer voiceRepeatPreventer = new VoiceRepeatPreventer();
    private final VoiceReplaySystem voiceReplaySystem = new VoiceReplaySystem();
    private final VoiceShoutMode voiceShoutMode = new VoiceShoutMode();
    private final VoiceSilenceDetector voiceSilenceDetector = new VoiceSilenceDetector();
    private final VoiceSongMode voiceSongMode = new VoiceSongMode();
    private final VoiceSpeedContextAdapter voiceSpeedContextAdapter = new VoiceSpeedContextAdapter();
    private final VoiceSubtitleGenerator voiceSubtitleGenerator = new VoiceSubtitleGenerator();
    private final VoiceTranscriptFormatter voiceTranscriptFormatter = new VoiceTranscriptFormatter();
    private final VoiceVolumeNormalizer voiceVolumeNormalizer = new VoiceVolumeNormalizer();
    private final VoiceWhisperMode voiceWhisperMode = new VoiceWhisperMode();
    private final VoiceEmphasisDetector voiceEmphasisDetector = new VoiceEmphasisDetector();
    private final List<Object> subsystems = List.of(
        this.voiceAccentController,
        this.voiceBatchProcessor,
        this.voiceBreathSimulator,
        this.voiceContextualSpeed,
        this.voiceCountdownMode,
        this.voiceDirectionalAudio,
        this.voiceEmotionBlender,
        this.voiceEmotionModulator,
        this.voiceFeedbackLoop,
        this.voiceHistoryRecorder,
        this.voiceInterruptHandler,
        this.voiceLanguageDetector,
        this.voiceMuteController,
        this.voiceNarrationMode,
        this.voicePauseInserter,
        this.voicePitchVariator,
        this.voicePrioritySorter,
        this.voiceProximityScaler,
        this.voiceQueueOverflowHandler,
        this.voiceRepeatPreventer,
        this.voiceReplaySystem,
        this.voiceShoutMode,
        this.voiceSilenceDetector,
        this.voiceSongMode,
        this.voiceSpeedContextAdapter,
        this.voiceSubtitleGenerator,
        this.voiceTranscriptFormatter,
        this.voiceVolumeNormalizer,
        this.voiceWhisperMode,
        this.voiceEmphasisDetector
    );

    public void tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        long gameTick = companion.getWorld().getTime();
        int phase = (int) Math.floorMod(gameTick, 10L);
        for (int index = phase; index < this.subsystems.size(); index += 10) {
            try {
                SubsystemInvocationSupport.invokeTick(this.subsystems.get(index), companion, gameTick);
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[VoiceSubsystemIntegrator] Swallowed exception", ignored);
            }
        }
    }
}
