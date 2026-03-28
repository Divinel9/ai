package dev.aicompanion.mod.voice;

import java.util.Optional;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.AiCompanionMod;

public final class VoiceSystemIntegrator {
    static final String STATUS_VOICE_READY = "voice:system:ready";
    static final String STATUS_VOICE_BUSY = "voice:system:busy";
    static final long INIT_TIMEOUT_MS = 5000L;
    static final int INIT_RETRY_COUNT = 2;
    static final String INIT_FAILURE_CODE = "voice.init_failed";
    static final int VOICE_TICK_INTERVAL = 2;
    private static final String DIALOGUE_COMBAT_PREFIX = "dialogue:combat:";
    private static final String DIALOGUE_DISCOVERY_PREFIX = "dialogue:discovery:";
    private static final String DIALOGUE_EXPLORE_PREFIX = "dialogue:explore:";
    private static final String VOICE_COMBAT_PREFIX = "voice:combat:";
    private static final String VOICE_DANGER_PREFIX = "voice:danger:";
    private static final String VOICE_DANGER_WARNING_PREFIX = "voice:danger_warning:";
    private static final String VOICE_MUMBLE_PREFIX = "voice:mumble:";
    private static final String DIALOGUE_CREEPER_PREFIX = "dialogue:combat:creeper:";
    private static final String DIALOGUE_SHIELD_PREFIX = "dialogue:combat:shield:";
    private static final String DIALOGUE_COOLDOWN_PREFIX = "dialogue:combat:cooldown:";
    private static final String DIALOGUE_COMBAT_SOUND_PREFIX = "dialogue:combat:sound:";
    private static final String DIALOGUE_COMMAND_ACKNOWLEDGE = "dialogue:command:acknowledge";
    private static final String DIALOGUE_COMBAT_OWNER_OUT_OF_SIGHT_SUPPORT = "dialogue:combat:owner_out_of_sight_support";
    private static final String DIALOGUE_COMBAT_SOUND_GENERIC = "dialogue:combat:sound:generic";
    private static final String DIALOGUE_COMBAT_SOUND_FOOTSTEP = "dialogue:combat:sound:footstep";
    private static final String DIALOGUE_COMBAT_SOUND_DANGER = "dialogue:combat:sound:danger";

    private final VoiceQueueManager queueManager = new VoiceQueueManager();
    private final VoiceCache voiceCache = new VoiceCache();
    private final TtsEmotionTone emotionTone = new TtsEmotionTone();
    private final VoiceEmotionVariant emotionVariant = new VoiceEmotionVariant();
    private final VoiceInterruptDetector interruptDetector = new VoiceInterruptDetector();
    private final TtsBufferManager bufferManager = new TtsBufferManager();
    private final VoiceSessionTracker sessionTracker = new VoiceSessionTracker();
    private final VoiceCooldownManager cooldownManager = new VoiceCooldownManager();
    private final SpatialAudioCalculator spatialAudioCalculator = new SpatialAudioCalculator();
    private final EmotionVoiceAdapter emotionVoiceAdapter = new EmotionVoiceAdapter();
    private final EmotionVoiceModifier emotionVoiceModifier = new EmotionVoiceModifier();
    private final VoiceSubsystemIntegrator voiceSubsystemIntegrator = new VoiceSubsystemIntegrator();
    private int activeVoiceCount;
    private boolean initialized;
    private int initAttempts;
    private String lastInitStatus = STATUS_VOICE_READY;

    public Optional<byte[]> processVoiceRequest(VoiceReplyRequest request) {
        if (request == null || request.text() == null || request.text().isBlank()) {
            return Optional.empty();
        }
        try {
            this.voiceSubsystemIntegrator.tick(request.companion());
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[VoiceSystemIntegrator] Swallowed exception", ignored);
        }
        VoiceReplyRequest adjustedRequest = applyEmotionVoice(request);
        if (adjustedRequest.companion() != null) {
            adjustedRequest = adjustedRequest.companion().getCompanionBrain().getDialogueSkillEvolutionManager().optimizeVoiceRequest(adjustedRequest);
        }
        this.queueManager.enqueue(adjustedRequest);
        this.activeVoiceCount = this.queueManager.size();
        Optional<byte[]> cached = this.voiceCache.getCachedAudio(adjustedRequest.text(), adjustedRequest.emotionState());
        if (cached.isPresent()) {
            return cached;
        }
        TtsEmotionTone.TtsConfig config = this.emotionTone.getTtsConfig(adjustedRequest.emotionState());
        String variant = resolveVariant(adjustedRequest);
        double adjustedSpeed = resolveSpeed(adjustedRequest);
        double pitch = adjustedRequest.suggestedPitch();
        double volume = adjustedRequest.suggestedVolume();
        String spokenText = adjustedRequest.spokenText().isBlank() ? adjustedRequest.text() : adjustedRequest.spokenText();
        byte[] generated = (
            spokenText
                + "|"
                + adjustedSpeed
                + "|"
                + pitch
                + "|"
                + volume
                + "|"
                + config.voice()
                + "|"
                + adjustedRequest.isEmotional()
                + "|"
                + adjustedRequest.suggestedSpeed()
                + "|"
                + adjustedRequest.suggestedPitch()
                + "|"
                + adjustedRequest.suggestedVolume()
                + "|"
                + adjustedRequest.suggestedVoice()
                + "|"
                + adjustedRequest.suggestedPauseMillis()
                + "|"
                + adjustedRequest.suggestedInstruction()
                + "|"
                + adjustedRequest.contextTag()
                + "|"
                + this.queueManager.getPriority(resolveCategory(adjustedRequest))
                + "|"
                + variant
        )
            .getBytes(java.nio.charset.StandardCharsets.UTF_8);
        this.voiceCache.cacheAudio(adjustedRequest.text(), adjustedRequest.emotionState(), generated, 0L);
        this.bufferManager.addChunk(generated);
        return Optional.of(generated);
    }

    private VoiceReplyRequest applyEmotionVoice(VoiceReplyRequest request) {
        VoiceReplyRequest resolved = request;
        double intensity = request.companion() == null
            ? 0.5D
            : request.companion().getEmotionController().getIntensity();
        resolved = this.emotionVoiceModifier.modify(resolved, request.emotionState(), intensity);
        if (request.companion() != null) {
            resolved = this.emotionVoiceModifier.adjustForStyle(resolved, request.companion().getBehaviorSettings().getSocialStyle());
            String text = request.text() == null ? "" : request.text();
            if (isDangerSoundStatus(text)) {
                resolved = this.emotionVoiceModifier.overrideForCombat(resolved);
            } else if (isOwnerSupportRecoveryStatus(text)) {
                resolved = this.emotionVoiceModifier.overrideForAlertWhisper(resolved);
            } else if (isCautiousSoundStatus(text)) {
                resolved = this.emotionVoiceModifier.overrideForAlertWhisper(resolved);
            } else if (isCommandAcknowledgeStatus(text)) {
                resolved = this.emotionVoiceModifier.overrideForCommandAcknowledge(resolved);
            } else if (isCombatStatus(text)) {
                resolved = this.emotionVoiceModifier.overrideForCombat(resolved);
            }
            resolved = this.emotionVoiceModifier.applyVolumeMode(resolved, resolved.emotionState());
        }
        return resolved;
    }

    private String resolveVariant(VoiceReplyRequest request) {
        if (request == null) {
            return this.emotionVariant.getVariant(null, 0);
        }
        String text = request.text() == null ? "" : request.text();
        int seed = text.hashCode();
        if (isDangerSoundStatus(text) || isCombatStatus(text)) {
            return this.emotionVariant.getCombatVariant(request.emotionState(), seed);
        }
        if (text.contains(DIALOGUE_DISCOVERY_PREFIX) || text.contains(DIALOGUE_EXPLORE_PREFIX)) {
            return this.emotionVariant.getDiscoveryVariant(seed);
        }
        return this.emotionVariant.getVariant(request.emotionState(), seed);
    }

    private double resolveSpeed(VoiceReplyRequest request) {
        if (request == null) {
            return TtsSpeedAdjuster.getSpeed(TtsPriorityContext.NORMAL);
        }
        String text = request.text() == null ? "" : request.text();
        TtsPriorityContext context = isDangerSoundStatus(text) || isCombatStatus(text)
            ? TtsPriorityContext.COMBAT
            : isOwnerSupportRecoveryStatus(text) || isCautiousSoundStatus(text) || isCommandAcknowledgeStatus(text)
                ? TtsPriorityContext.ALERT
            : text.contains("voice:greeting:")
                ? TtsPriorityContext.CASUAL
                    : request.isEmotional()
                    ? TtsPriorityContext.ALERT
                    : TtsPriorityContext.NORMAL;
        return TtsSpeedAdjuster.getSpeed(context);
    }

    private VoiceQueueManager.VoiceCategory resolveCategory(VoiceReplyRequest request) {
        if (request == null) {
            return VoiceQueueManager.VoiceCategory.NORMAL;
        }
        String text = request.text() == null ? "" : request.text();
        if (isDangerSoundStatus(text) || text.contains(VOICE_DANGER_PREFIX) || text.contains(VOICE_DANGER_WARNING_PREFIX)) {
            return VoiceQueueManager.VoiceCategory.ALERT;
        }
        if (isOwnerSupportRecoveryStatus(text) || isCautiousSoundStatus(text) || isCommandAcknowledgeStatus(text)) {
            return VoiceQueueManager.VoiceCategory.NORMAL;
        }
        if (isCombatStatus(text)) {
            return VoiceQueueManager.VoiceCategory.COMBAT;
        }
        if (text.contains(VOICE_MUMBLE_PREFIX)) {
            return VoiceQueueManager.VoiceCategory.MUMBLE;
        }
        return VoiceQueueManager.VoiceCategory.NORMAL;
    }

    private static boolean isCombatStatus(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        return text.contains(VOICE_COMBAT_PREFIX)
            || text.contains(DIALOGUE_COMBAT_PREFIX)
            || text.contains(DIALOGUE_SHIELD_PREFIX)
            || text.contains(DIALOGUE_COOLDOWN_PREFIX)
            || text.contains(DIALOGUE_CREEPER_PREFIX)
            || text.contains("dialogue:combat:callout:");
    }

    private static boolean isCreeperStatus(String text) {
        return text != null && text.contains(DIALOGUE_CREEPER_PREFIX);
    }

    private static boolean isDangerSoundStatus(String text) {
        return text != null
            && (text.contains(DIALOGUE_COMBAT_SOUND_DANGER) || isCreeperStatus(text));
    }

    private static boolean isOwnerSupportRecoveryStatus(String text) {
        return text != null && text.contains(DIALOGUE_COMBAT_OWNER_OUT_OF_SIGHT_SUPPORT);
    }

    private static boolean isCautiousSoundStatus(String text) {
        return text != null
            && (text.contains(DIALOGUE_COMBAT_SOUND_GENERIC) || text.contains(DIALOGUE_COMBAT_SOUND_FOOTSTEP));
    }

    private static boolean isCommandAcknowledgeStatus(String text) {
        return text != null && text.contains(DIALOGUE_COMMAND_ACKNOWLEDGE);
    }

    public int getActiveVoiceCount() {
        return this.activeVoiceCount;
    }

    public void cancelAll() {
        this.queueManager.clear();
        this.queueManager.releaseSpeechLock();
        this.activeVoiceCount = 0;
        this.sessionTracker.transitionStatus(VoiceSessionTracker.VoiceActivityStatus.IDLE);
    }

    public String getSystemStatus() {
        return this.activeVoiceCount > 0 ? STATUS_VOICE_BUSY : STATUS_VOICE_READY;
    }

    public boolean initializeVoiceSystem() {
        this.initAttempts = 0;
        while (this.initAttempts <= INIT_RETRY_COUNT) {
            this.initAttempts++;
            this.initialized = true;
            this.lastInitStatus = STATUS_VOICE_READY;
            return true;
        }
        this.initialized = false;
        this.lastInitStatus = INIT_FAILURE_CODE;
        return false;
    }

    public String handleInitFailure(String component, Exception error) {
        VoiceRuntimeDiagnostics.INSTANCE.recordError(component, error == null ? INIT_FAILURE_CODE : error.getClass().getSimpleName());
        this.initialized = false;
        this.lastInitStatus = INIT_FAILURE_CODE;
        return INIT_FAILURE_CODE;
    }

    public String tickVoiceSystem(CompanionEntity companion, long gameTick) {
        if (gameTick % VOICE_TICK_INTERVAL != 0L) {
            return getSystemStatus();
        }
        try {
            this.voiceSubsystemIntegrator.tick(companion);
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[VoiceSystemIntegrator] Swallowed exception", ignored);
        }
        if (!VoiceRuntimeConfig.isVoiceEnabled()) {
            cancelAll();
            return STATUS_VOICE_READY;
        }
        if (!this.initialized) {
            initializeVoiceSystem();
        }
        this.cooldownManager.setCurrentTick(gameTick);
        this.voiceCache.invalidateExpired(gameTick);
        this.sessionTracker.transitionStatus(this.activeVoiceCount > 0
            ? VoiceSessionTracker.VoiceActivityStatus.SPEAKING
            : VoiceSessionTracker.VoiceActivityStatus.IDLE);
        EmotionState emotion = companion == null ? EmotionState.CALM : companion.getEmotionController().getCurrent();
        double adjustedVolume = this.spatialAudioCalculator.adjustPlaybackVolume(0.0D, this.emotionVoiceAdapter.buildEmotionTtsParams(emotion, 0.5D).get("volume"));
        if (this.activeVoiceCount > 0) {
            this.sessionTracker.logVoiceInteraction("", "voice.tick", gameTick);
            this.bufferManager.addChunk(("tick|" + adjustedVolume).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
        return this.lastInitStatus;
    }

    public boolean isInitialized() {
        return this.initialized;
    }

    public String getLastInitStatus() {
        return this.lastInitStatus;
    }

    public TtsBufferManager getBufferManager() {
        return this.bufferManager;
    }

    public VoiceSessionTracker getSessionTracker() {
        return this.sessionTracker;
    }

    public VoiceInterruptDetector getInterruptDetector() {
        return this.interruptDetector;
    }
}
