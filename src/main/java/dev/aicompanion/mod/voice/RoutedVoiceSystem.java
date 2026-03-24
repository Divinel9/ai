package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.dialogue.CompanionInteractionRuntime;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.server.network.ServerPlayerEntity;

public final class RoutedVoiceSystem implements VoiceSystem {
    private static final int IDEAL_TTS_LENGTH = NormalVoiceLimiter.NORMAL_MAX_CHARS;
    private static final int HARD_TTS_LIMIT = 96;
    private static final int LOW_LATENCY_IDEAL_TTS_LENGTH = EmotionVoiceAdapter.ALERT_MAX_CHARS;
    private static final int LOW_LATENCY_HARD_TTS_LIMIT = 56;
    private static final long DUPLICATE_REPLY_COOLDOWN_MS = 1600L;
    private static final String DIALOGUE_CREEPER_PREFIX = "dialogue:combat:creeper:";
    private static final String DIALOGUE_SHIELD_PREFIX = "dialogue:combat:shield:";
    private static final String DIALOGUE_COOLDOWN_PREFIX = "dialogue:combat:cooldown:";
    private static final String DIALOGUE_COMBAT_RETREAT = "dialogue:combat:retreat";
    private static final String DIALOGUE_COMBAT_OWNER_OUT_OF_SIGHT_SUPPORT = "dialogue:combat:owner_out_of_sight_support";
    private static final String DIALOGUE_COMBAT_LOW_HEALTH = "dialogue:combat:callout:low_health";
    private static final String DIALOGUE_COMBAT_HALF_HEALTH = "dialogue:combat:callout:half_health";
    private static final String DIALOGUE_COMBAT_SOUND_GENERIC = "dialogue:combat:sound:generic";
    private static final String DIALOGUE_COMBAT_SOUND_FOOTSTEP = "dialogue:combat:sound:footstep";
    private static final String DIALOGUE_COMBAT_SOUND_DANGER = "dialogue:combat:sound:danger";
    private static final String DIALOGUE_COMMAND_ACKNOWLEDGE = "dialogue:command:acknowledge";
    private static final String DIALOGUE_FOLLOW_RECOVERY_REROUTE = "dialogue:follow_recovery:reroute";
    private static final String DIALOGUE_FOLLOW_RECOVERY_BREAK_OBSTACLE = "dialogue:follow_recovery:break_obstacle";
    private static final TextToSpeechProvider NO_OP_TTS = request -> new StreamingSpeechHandle() {
        @Override
        public boolean isStreaming() {
            return false;
        }

        @Override
        public void cancel() {
        }
    };
    private static final VoicePlaybackAdapter NO_OP_PLAYBACK = (companion, handle) -> {
    };

    private final SpeechToTextProvider speechToText;
    private final TextToSpeechProvider textToSpeech;
    private final VoicePlaybackAdapter playbackAdapter;
    private final VoiceSystemIntegrator integrator = new VoiceSystemIntegrator();
    private final VoiceQueueManager voiceQueueManager = new VoiceQueueManager();
    private final VoiceCooldownManager voiceCooldownManager = new VoiceCooldownManager();
    private final VoiceCooldownPolicy voiceCooldownPolicy = new VoiceCooldownPolicy();
    private final DangerWarningVoice dangerWarningVoice = new DangerWarningVoice();
    private final DiscoveryVoice discoveryVoice = new DiscoveryVoice();
    private final CombatVoiceTrigger combatVoiceTrigger = new CombatVoiceTrigger();
    private final DiscoveryVoiceTrigger discoveryVoiceTrigger = new DiscoveryVoiceTrigger();
    private final DangerVoiceTrigger dangerVoiceTrigger = new DangerVoiceTrigger();
    private final IdleMumbleController idleMumbleController = new IdleMumbleController();
    private final SpeakingAnimation speakingAnimation = new SpeakingAnimation();
    private final VoiceSessionTracker voiceSessionTracker = new VoiceSessionTracker();
    // --- Wired orphan voice subsystems ---
    private final HeadNodController headNodController = new HeadNodController();
    private final MicSensitivityAdjuster micSensitivityAdjuster = new MicSensitivityAdjuster();
    private final SttConfidenceConfig sttConfidenceConfig = new SttConfidenceConfig();
    private final SttRetryHandler sttRetryHandler = new SttRetryHandler();
    private final VoiceInputSession voiceInputSession = new VoiceInputSession();
    private final VoiceReplyCache voiceReplyCache = new VoiceReplyCache(32, 60_000L);
    /** No-op voice system type reference for fallback scenarios. */
    static final Class<NoOpVoiceSystem> NO_OP_VOICE_SYSTEM_TYPE = NoOpVoiceSystem.class;
    /** SttRetryPolicy static utility reference. */
    static final Class<SttRetryPolicy> STT_RETRY_POLICY_TYPE = SttRetryPolicy.class;
    private final ConcurrentMap<UUID, RecentVoiceReply> recentRepliesByPlayer = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, ConcurrentMap<VoiceQueueManager.VoiceCategory, Long>> lastReplyAtMillisByPlayer = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, MicrophoneSensitivityGate> microphoneGatesByPlayer = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, Integer> currentPrioritiesByPlayer = new ConcurrentHashMap<>();

    public RoutedVoiceSystem() {
        this(rawAudioPcm -> Optional.empty(), NO_OP_TTS, NO_OP_PLAYBACK);
    }

    public RoutedVoiceSystem(SpeechToTextProvider speechToText, TextToSpeechProvider textToSpeech, VoicePlaybackAdapter playbackAdapter) {
        this.speechToText = speechToText;
        this.textToSpeech = textToSpeech;
        this.playbackAdapter = playbackAdapter;
    }

    public RoutedVoiceSystem(SpeechToTextProvider speechToText, TextToSpeechProvider textToSpeech, VoicePlaybackAdapter playbackAdapter, VoiceRuntimeConfig config) {
        this(speechToText, textToSpeech, playbackAdapter);
    }

    @Override
    public SpeechToTextProvider speechToText() {
        return this.speechToText;
    }

    @Override
    public TextToSpeechProvider textToSpeech() {
        return this.textToSpeech;
    }

    @Override
    public VoicePlaybackAdapter playbackAdapter() {
        return this.playbackAdapter;
    }

    @Override
    public Optional<SpeechInput> acceptPlayerAudio(ServerPlayerEntity player, byte[] rawAudioPcm) {
        VoiceRuntimeConfig config = VoiceRuntimeConfig.load();
        if (shouldSkipRawAudio(player, rawAudioPcm, config)) {
            return Optional.empty();
        }
        Optional<SpeechInput> transcript = this.speechToText.transcribe(rawAudioPcm)
            .flatMap(value -> VoiceTranscriptSanitizer.sanitize(value, config));
        transcript.ifPresent(value -> acceptTranscript(player, value));
        return transcript;
    }

    @Override
    public boolean acceptTranscript(ServerPlayerEntity player, SpeechInput input) {
        Optional<SpeechInput> sanitized = VoiceTranscriptSanitizer.sanitize(input, VoiceRuntimeConfig.load());
        if (sanitized.isEmpty()) {
            return false;
        }

        SpeechInput speechInput = sanitized.get();
        this.voiceSessionTracker.recordUtterance(player.getUuid(), System.currentTimeMillis());
        AiCompanionMod.LOGGER.info(
            "Voice transcript accepted: player={}, locale={}, confidence= {}",
            player.getName().getString(),
            speechInput.locale(),
            speechInput.confidence()
        );
        return CompanionInteractionRuntime.handleVoiceTranscript(player, speechInput.transcript());
    }

    @Override
    public void queueReply(CompanionEntity companion, ServerPlayerEntity player, String text, boolean lowLatencyPreferred) {
        queueReply(companion, player, text, lowLatencyPreferred, VoiceEmotionTone.CALM, EmotionState.CALM);
    }

    @Override
    public void queueReply(
        CompanionEntity companion,
        ServerPlayerEntity player,
        String text,
        boolean lowLatencyPreferred,
        VoiceEmotionTone emotionTone,
        EmotionState emotionState
    ) {
        if (text == null || text.isBlank()) {
            return;
        }

        this.voiceSessionTracker.recordUtterance(player.getUuid(), System.currentTimeMillis());
        VoiceQueueManager.VoiceCategory category = resolveVoiceCategory(text, emotionTone, emotionState, lowLatencyPreferred);
        TtsPriorityContext priorityContext = mapVoiceCategoryToPriorityContext(category);
        String replyKey = limitVoiceText(shortenForSpeech(text, lowLatencyPreferred), priorityContext);
        String playbackText = buildPlaybackText(companion, player, replyKey, emotionState);
        long now = System.currentTimeMillis();
        RecentVoiceReply previous = this.recentRepliesByPlayer.get(player.getUuid());
        if (shouldSuppressDuplicateReply(previous, replyKey, now)) {
            return;
        }
        int priority = this.voiceQueueManager.getPriority(category);
        Long previousReplyAt = lastReplyAt(player.getUuid(), category);
        if (shouldThrottleVoice(previousReplyAt, now, this.voiceCooldownManager.getCooldownTicks(category))
            || this.voiceCooldownPolicy.isOnCooldown(player.getUuid(), priorityContext, now)) {
            return;
        }
        UUID playerUuid = player.getUuid();
        StreamingSpeechHandle current = this.currentPlaybacks.get(playerUuid);
        if (current != null && current.isStreaming()) {
            VoiceQueuePolicy policy = VoiceQueuePolicy.resolveWhilePlaying(
                this.currentPrioritiesByPlayer.getOrDefault(playerUuid, VoiceQueueManager.PRIORITY_NORMAL),
                priority
            );
            if (!policy.replacesCurrent()) {
                return;
            }
            current.cancel();
        } else {
            clearPlaybackState(playerUuid);
        }
        this.recentRepliesByPlayer.put(playerUuid, new RecentVoiceReply(replyKey, now));
        recordReplyAt(playerUuid, category, now);
        this.voiceCooldownPolicy.recordReply(playerUuid, priorityContext, now);
        this.integrator.processVoiceRequest(new VoiceReplyRequest(companion, player, playbackText, "ko-KR", lowLatencyPreferred, emotionTone, emotionState));
        StreamingSpeechHandle handle = this.textToSpeech.synthesizeStreaming(
            new VoiceReplyRequest(companion, player, playbackText, "ko-KR", lowLatencyPreferred, emotionTone, emotionState)
        );
        this.currentPlaybacks.put(playerUuid, handle);
        this.currentPrioritiesByPlayer.put(playerUuid, priority);
        this.playbackAdapter.play(companion, handle);
    }

    static String shortenForSpeechForTest(String text) {
        return shortenForSpeech(text, false);
    }

    static String shortenForSpeechForTest(String text, boolean lowLatencyPreferred) {
        return shortenForSpeech(text, lowLatencyPreferred);
    }

    static boolean shouldSuppressDuplicateReplyForTest(String previousText, long previousAt, String nextText, long now) {
        RecentVoiceReply previous = previousText == null ? null : new RecentVoiceReply(previousText, previousAt);
        return shouldSuppressDuplicateReply(previous, nextText, now);
    }

    static VoiceQueueManager.VoiceCategory resolveVoiceCategoryForTest(
        String text,
        VoiceEmotionTone emotionTone,
        EmotionState emotionState,
        boolean lowLatencyPreferred
    ) {
        return resolveVoiceCategory(text, emotionTone, emotionState, lowLatencyPreferred);
    }

    static VoiceQueueManager.VoiceCategory resolveVoiceCategoryForTest(
        VoiceEmotionTone emotionTone,
        EmotionState emotionState,
        boolean lowLatencyPreferred
    ) {
        return resolveVoiceCategory("", emotionTone, emotionState, lowLatencyPreferred);
    }

    static boolean shouldThrottleVoiceForTest(long previousAt, long now, int cooldownTicks) {
        return shouldThrottleVoice(previousAt, now, cooldownTicks);
    }

    private static boolean shouldSuppressDuplicateReply(RecentVoiceReply previous, String nextText, long now) {
        if (previous == null || nextText == null || nextText.isBlank()) {
            return false;
        }
        return previous.text().equals(nextText)
            && now >= previous.recordedAtMillis()
            && now - previous.recordedAtMillis() <= DUPLICATE_REPLY_COOLDOWN_MS;
    }

    private static VoiceQueueManager.VoiceCategory resolveVoiceCategory(
        String text,
        VoiceEmotionTone emotionTone,
        EmotionState emotionState,
        boolean lowLatencyPreferred
    ) {
        if (isDangerSoundStatus(text) || emotionState == EmotionState.AFRAID || emotionTone == VoiceEmotionTone.URGENT) {
            return VoiceQueueManager.VoiceCategory.COMBAT;
        }
        if (isOwnerSupportRecoveryStatus(text)) {
            return VoiceQueueManager.VoiceCategory.ALERT;
        }
        if (isCautiousSoundStatus(text)) {
            return VoiceQueueManager.VoiceCategory.ALERT;
        }
        if (isCommandAcknowledgeStatus(text) && lowLatencyPreferred) {
            return VoiceQueueManager.VoiceCategory.ALERT;
        }
        if (emotionState == EmotionState.ALERT || lowLatencyPreferred) {
            return VoiceQueueManager.VoiceCategory.COMBAT;
        }
        if (emotionTone == VoiceEmotionTone.WORRIED || emotionTone == VoiceEmotionTone.EXCITED) {
            return VoiceQueueManager.VoiceCategory.ALERT;
        }
        if (emotionState == EmotionState.BORED || emotionState == EmotionState.TIRED || emotionTone == VoiceEmotionTone.TIRED) {
            return VoiceQueueManager.VoiceCategory.MUMBLE;
        }
        return VoiceQueueManager.VoiceCategory.NORMAL;
    }

    private static boolean isDangerSoundStatus(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        return text.contains(DIALOGUE_COMBAT_SOUND_DANGER)
            || text.contains(DIALOGUE_CREEPER_PREFIX)
            || text.contains(DIALOGUE_COMBAT_RETREAT)
            || text.contains(DIALOGUE_COMBAT_LOW_HEALTH);
    }

    private static boolean isOwnerSupportRecoveryStatus(String text) {
        return text != null && text.contains(DIALOGUE_COMBAT_OWNER_OUT_OF_SIGHT_SUPPORT);
    }

    private static boolean isCautiousSoundStatus(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        return text.contains(DIALOGUE_COMBAT_SOUND_GENERIC)
            || text.contains(DIALOGUE_COMBAT_SOUND_FOOTSTEP)
            || text.contains(DIALOGUE_COMBAT_HALF_HEALTH);
    }

    private static boolean isCommandAcknowledgeStatus(String text) {
        return text != null && text.contains(DIALOGUE_COMMAND_ACKNOWLEDGE);
    }

    private static boolean shouldThrottleVoice(Long previousAt, long now, int cooldownTicks) {
        if (previousAt == null || now < previousAt) {
            return false;
        }
        long cooldownMillis = Math.max(0L, cooldownTicks) * 50L;
        return now - previousAt < cooldownMillis;
    }

    private boolean shouldSkipRawAudio(ServerPlayerEntity player, byte[] rawAudioPcm, VoiceRuntimeConfig config) {
        if (player == null || rawAudioPcm == null || rawAudioPcm.length == 0) {
            return true;
        }
        double rmsDb = VoiceNoiseFilter.computeRmsDb(rawAudioPcm);
        if (VoiceNoiseFilter.isSilent(rawAudioPcm, config)) {
            updateMicrophoneGate(player.getUuid(), config, rmsDb);
            return true;
        }
        MicrophoneSensitivityGate gate = microphoneGate(player.getUuid(), config);
        if (Double.isFinite(rmsDb) && !gate.isSignificantInput(rmsDb)) {
            gate.updateBackgroundLevel(rmsDb);
            return true;
        }
        return false;
    }

    private MicrophoneSensitivityGate microphoneGate(UUID playerUuid, VoiceRuntimeConfig config) {
        return this.microphoneGatesByPlayer.computeIfAbsent(
            playerUuid,
            ignored -> new MicrophoneSensitivityGate(config == null ? MicrophoneSensitivityGate.AUTO_CALIBRATION_MARGIN_DB : config.micSensitivityDb())
        );
    }

    private void updateMicrophoneGate(UUID playerUuid, VoiceRuntimeConfig config, double rmsDb) {
        if (playerUuid == null) {
            return;
        }
        MicrophoneSensitivityGate gate = microphoneGate(playerUuid, config);
        if (Double.isFinite(rmsDb)) {
            gate.updateBackgroundLevel(rmsDb);
        }
    }

    private Long lastReplyAt(UUID playerUuid, VoiceQueueManager.VoiceCategory category) {
        if (playerUuid == null) {
            return null;
        }
        ConcurrentMap<VoiceQueueManager.VoiceCategory, Long> replies = this.lastReplyAtMillisByPlayer.get(playerUuid);
        if (replies == null) {
            return null;
        }
        return replies.get(category == null ? VoiceQueueManager.VoiceCategory.NORMAL : category);
    }

    private void recordReplyAt(UUID playerUuid, VoiceQueueManager.VoiceCategory category, long now) {
        if (playerUuid == null) {
            return;
        }
        this.lastReplyAtMillisByPlayer
            .computeIfAbsent(playerUuid, ignored -> new ConcurrentHashMap<>())
            .put(category == null ? VoiceQueueManager.VoiceCategory.NORMAL : category, now);
    }

    private void clearPlaybackState(UUID playerUuid) {
        if (playerUuid == null) {
            return;
        }
        this.currentPlaybacks.remove(playerUuid);
        this.currentPrioritiesByPlayer.remove(playerUuid);
    }

    private static String shortenForSpeech(String text, boolean lowLatencyPreferred) {
        int idealLength = lowLatencyPreferred ? LOW_LATENCY_IDEAL_TTS_LENGTH : IDEAL_TTS_LENGTH;
        int hardLimit = lowLatencyPreferred ? LOW_LATENCY_HARD_TTS_LIMIT : HARD_TTS_LIMIT;
        String normalized = text == null ? "" : text.trim().replaceAll("\\s+", " ");
        if (normalized.length() <= idealLength) {
            return normalized;
        }

        int sentenceEnd = findSentenceBoundary(normalized, 0, hardLimit);
        if (sentenceEnd > 0 && sentenceEnd <= hardLimit) {
            return normalized.substring(0, sentenceEnd).trim();
        }

        int clauseEnd = findClauseBoundary(normalized, idealLength, hardLimit);
        if (clauseEnd > 0) {
            return normalized.substring(0, clauseEnd).trim();
        }

        int whitespace = findWhitespaceBoundary(normalized, idealLength, hardLimit);
        if (whitespace > 0) {
            return normalized.substring(0, whitespace).trim();
        }

        return normalized.substring(0, Math.min(normalized.length(), hardLimit)).trim();
    }

    private static int findSentenceBoundary(String text, int start, int limit) {
        int upperBound = Math.min(text.length(), limit);
        for (int i = Math.max(0, start); i < upperBound; i++) {
            char current = text.charAt(i);
            if (current == '.' || current == '!' || current == '?' || current == '\u3002' || current == '\uff01' || current == '\uff1f') {
                return i + 1;
            }
        }
        return -1;
    }

    private static int findClauseBoundary(String text, int start, int limit) {
        int upperBound = Math.min(text.length(), limit);
        for (int i = Math.max(0, start); i < upperBound; i++) {
            char current = text.charAt(i);
            if (current == ',' || current == ';' || current == ':' || current == '\uff0c' || current == '\u3001') {
                return i + 1;
            }
        }
        return -1;
    }

    private static int findWhitespaceBoundary(String text, int start, int limit) {
        int upperBound = Math.min(text.length(), limit);
        for (int i = upperBound - 1; i >= Math.max(0, start); i--) {
            if (Character.isWhitespace(text.charAt(i))) {
                return i;
            }
        }
        return -1;
    }

    private final ConcurrentMap<UUID, StreamingSpeechHandle> currentPlaybacks = new ConcurrentHashMap<>();

    void testInjectCurrentPlayback(UUID playerUuid, StreamingSpeechHandle handle) {
        this.currentPlaybacks.put(playerUuid, handle);
    }

    boolean queueReplyForTest(UUID playerUuid, String text, boolean lowLatencyPreferred, TtsPriorityContext context, VoiceQueuePolicy policy) {
        if (text == null || text.isBlank()) {
            return false;
        }
        this.voiceSessionTracker.recordUtterance(playerUuid, System.currentTimeMillis());
        StreamingSpeechHandle current = this.currentPlaybacks.get(playerUuid);
        if (current != null && current.isStreaming()) {
            switch (policy) {
                case DISCARD -> {
                    return false;
                }
                case OVERRIDE -> {
                    current.cancel();
                }
                case QUEUE -> {
                    return false;
                }
            }
        }
        String playbackText = decorateVoiceContext(0L, EmotionState.CALM, 0, 0L, shortenForSpeechWithContext(text, lowLatencyPreferred, context), null, playerUuid);
        this.integrator.processVoiceRequest(new VoiceReplyRequest(null, null, playbackText, "ko-KR", lowLatencyPreferred));
        StreamingSpeechHandle handle = this.textToSpeech.synthesizeStreaming(
            new VoiceReplyRequest(null, null, playbackText, "ko-KR", lowLatencyPreferred)
        );
        this.currentPlaybacks.put(playerUuid, handle);
        return true;
    }

    boolean isCurrentlyPlaying(UUID playerUuid) {
        StreamingSpeechHandle handle = this.currentPlaybacks.get(playerUuid);
        return handle != null && handle.isStreaming();
    }

    String getVoiceSystemStatusForTest() {
        return this.integrator.getSystemStatus();
    }

    static String shortenForSpeechWithContextForTest(String text, boolean lowLatencyPreferred, TtsPriorityContext context) {
        return shortenForSpeechWithContext(text, lowLatencyPreferred, context);
    }

    static String applyGreetingVoiceContextForTest(long timeOfDay, EmotionState emotionState, int familiarity, long absentTicks, String text) {
        return applyGreetingVoiceContext(timeOfDay, emotionState, familiarity, absentTicks, text);
    }

    String decorateVoiceContextForTest(long timeOfDay, EmotionState emotionState, int familiarity, long absentTicks, String text, UUID playerUuid) {
        return decorateVoiceContext(timeOfDay, emotionState, familiarity, absentTicks, text, null, playerUuid);
    }

    int voiceSessionTurnsForTest(UUID playerUuid) {
        return this.voiceSessionTracker.getUtteranceCount(playerUuid);
    }

    static String limitVoiceTextForTest(String text, TtsPriorityContext context) {
        return limitVoiceText(text, context);
    }

    private static String shortenForSpeechWithContext(String text, boolean lowLatencyPreferred, TtsPriorityContext context) {
        if (context == null) {
            return shortenForSpeech(text, lowLatencyPreferred);
        }
        int hardLimit = context.hardLimit();
        String normalized = text == null ? "" : text.trim().replaceAll("\\s+", " ");
        if (normalized.length() <= hardLimit) {
            return normalized;
        }
        int sentenceEnd = findSentenceBoundary(normalized, 0, hardLimit);
        if (sentenceEnd > 0 && sentenceEnd <= hardLimit) {
            return normalized.substring(0, sentenceEnd).trim();
        }
        return normalized.substring(0, Math.min(normalized.length(), hardLimit)).trim();
    }

    private String applyGreetingVoiceContext(
        CompanionEntity companion,
        ServerPlayerEntity player,
        String playbackText,
        EmotionState emotionState
    ) {
        if (companion == null || player == null || playbackText == null || playbackText.isBlank()) {
            return playbackText;
        }
        long timeOfDay = companion.getWorld() == null ? 0L : companion.getWorld().getTimeOfDay();
        int familiarity = companion.getRelationshipState() == null ? 0 : companion.getRelationshipState().familiarity();
        long absentTicks = Math.max(0L, companion.getWorld().getTime() - player.age);
        return decorateVoiceContext(timeOfDay, emotionState, familiarity, absentTicks, playbackText, companion, player.getUuid());
    }

    private String buildPlaybackText(
        CompanionEntity companion,
        ServerPlayerEntity player,
        String playbackText,
        EmotionState emotionState
    ) {
        if (playbackText == null || playbackText.isBlank()) {
            return "";
        }
        return applyGreetingVoiceContext(companion, player, playbackText, emotionState);
    }

    private static String applyGreetingVoiceContext(
        long timeOfDay,
        EmotionState emotionState,
        int familiarity,
        long absentTicks,
        String playbackText
    ) {
        if (playbackText == null || playbackText.isBlank() || !playbackText.contains("dialogue:greet:")) {
            return playbackText;
        }
        String greeting = VoiceGreetingSelector.selectGreeting(timeOfDay, emotionState, familiarity, absentTicks);
        return VoiceResponseVariation.vary(greeting, timeOfDay + absentTicks) + "|" + playbackText;
    }

    private String decorateVoiceContext(
        long timeOfDay,
        EmotionState emotionState,
        int familiarity,
        long absentTicks,
        String playbackText,
        CompanionEntity companion,
        UUID playerUuid
    ) {
        if (playbackText == null || playbackText.isBlank()) {
            return playbackText;
        }
        String greeting = applyGreetingVoiceContext(timeOfDay, emotionState, familiarity, absentTicks, playbackText);
        String danger = this.dangerWarningVoice.shouldWarn(emotionState)
            ? this.dangerWarningVoice.onAfraid("emotion")
            : "";
        String combat = combatVoiceStatus(companion, playbackText);
        String discovery = discoveryVoiceStatus(playbackText);
        String dangerLevel = dangerLevelStatus(playbackText, emotionState);
        long currentTick = companion != null && companion.getWorld() != null ? companion.getWorld().getTime() : timeOfDay;
        String mumble = this.idleMumbleController.tick(emotionState, currentTick)
            .map(ignored -> VoiceIdleMumble.randomMumble(emotionState))
            .orElse("");
        String sentiment = switch (VoiceFeedbackDetector.detectSentiment(playbackText)) {
            case POSITIVE -> "voice:feedback:positive";
            case NEGATIVE -> "voice:feedback:negative";
            case NEUTRAL -> "";
        };
        float nodAngle = Math.round(this.speakingAnimation.nodHead(currentTick));
        this.headNodController.tick(nodAngle != 0.0F, currentTick);
        String nod = "voice:animation:nod=" + nodAngle;
        String session = playerUuid == null ? "" : "voice:session:turns=" + this.voiceSessionTracker.getUtteranceCount(playerUuid);
        String sessionActive = playerUuid == null ? "" : "voice:session:active=" + this.voiceSessionTracker.isSessionActive(playerUuid, System.currentTimeMillis());
        String lastUtterance = playerUuid == null ? "" : "voice:session:last_ms=" + Math.max(0L, this.voiceSessionTracker.getLastUtteranceMs(playerUuid));
        return String.join("|", java.util.Arrays.stream(new String[]{danger, combat, discovery, dangerLevel, mumble, sentiment, nod, session, sessionActive, lastUtterance, greeting})
            .filter(part -> part != null && !part.isBlank())
            .toList());
    }

    private String combatVoiceStatus(CompanionEntity companion, String playbackText) {
        if (playbackText == null || playbackText.isBlank()) {
            return "";
        }
        dev.aicompanion.mod.ai.personality.PersonalityType personality = companion == null
            ? null
            : companion.getPersonalityType();
        if (isCreeperCombatPlayback(playbackText) || playbackText.contains("dialogue:alert:creeper")) {
            return String.join(
                "|",
                this.combatVoiceTrigger.onCreeperDetected(),
                VoiceCombatCallout.retreatCallout(),
                this.combatVoiceTrigger.onCombatRetreat(personality)
            );
        }
        if (isShieldCombatPlayback(playbackText)) {
            return String.join(
                "|",
                "voice:combat:defense:shield",
                this.combatVoiceTrigger.onCombatStart(personality)
            );
        }
        if (isCooldownCombatPlayback(playbackText)) {
            return String.join(
                "|",
                "voice:combat:tempo:recover",
                this.combatVoiceTrigger.onCombatStart(personality)
            );
        }
        if (playbackText.contains("dialogue:combat:start")
            || playbackText.contains("dialogue:combat:callout:engage")
            || playbackText.contains("dialogue:combat:engage")) {
            return String.join(
                "|",
                VoiceCombatCallout.engageCallout(),
                this.combatVoiceTrigger.onCombatStart(),
                this.combatVoiceTrigger.onCombatStart(personality)
            );
        }
        if (playbackText.contains("dialogue:combat:callout:victory")
            || playbackText.contains("dialogue:combat:kill_confirm")
            || playbackText.contains("dialogue:combat:victory")) {
            return String.join(
                "|",
                VoiceCombatCallout.victoryCallout(),
                this.combatVoiceTrigger.onCombatVictory(),
                this.combatVoiceTrigger.onCombatVictory(personality)
            );
        }
        if (playbackText.contains("dialogue:combat:retreat")
            || playbackText.contains(DIALOGUE_COMBAT_OWNER_OUT_OF_SIGHT_SUPPORT)
            || playbackText.contains("dialogue:combat:callout:low_health")
            || playbackText.contains("dialogue:combat:callout:half_health")
            || playbackText.contains(DIALOGUE_FOLLOW_RECOVERY_REROUTE)
            || playbackText.contains(DIALOGUE_FOLLOW_RECOVERY_BREAK_OBSTACLE)) {
            String lowHealth = playbackText.contains("dialogue:combat:callout:low_health") ? VoiceCombatCallout.lowHealthCallout() : "";
            return String.join(
                "|",
                lowHealth,
                VoiceCombatCallout.retreatCallout(),
                this.combatVoiceTrigger.onCombatRetreat(),
                this.combatVoiceTrigger.onCombatRetreat(personality)
            );
        }
        return "";
    }

    private String discoveryVoiceStatus(String playbackText) {
        if (playbackText == null || playbackText.isBlank()) {
            return "";
        }
        if (playbackText.contains("dialogue:task_complete:celebration")) {
            return VoiceResponseVariation.vary(this.discoveryVoiceTrigger.onGoalAchieved(), playbackText.hashCode());
        }
        if (playbackText.contains("dialogue:discover:item_drop")
            || playbackText.contains("dialogue:rare_discovery:")
            || playbackText.contains("dialogue:discover:structure=")
            || playbackText.contains("dialogue:discover:villager_trade")) {
            String target = playbackText.contains("dialogue:discover:structure=") ? "structure" : "loot";
            return String.join(
                "|",
                this.discoveryVoiceTrigger.onRareItemFound(target),
                VoiceResponseVariation.vary(this.discoveryVoice.onDiscovery("rare_item", target), playbackText.hashCode(), 5)
            );
        }
        return "";
    }

    private String dangerLevelStatus(String playbackText, EmotionState emotionState) {
        float proxyScore = 0.0F;
        if (playbackText != null && !playbackText.isBlank()) {
            if (isCreeperCombatPlayback(playbackText)
                || playbackText.contains("dialogue:alert:creeper")
                || playbackText.contains("dialogue:alert:boss")
                || playbackText.contains("dialogue:combat:start")
                || playbackText.contains(DIALOGUE_COMBAT_LOW_HEALTH)) {
                proxyScore = 0.85F;
            } else if (isShieldCombatPlayback(playbackText)
                || isCooldownCombatPlayback(playbackText)
                || playbackText.contains("dialogue:alert:lava")
                || playbackText.contains("dialogue:alert:hostile_group")
                || playbackText.contains("dialogue:alert:drowning")
                || playbackText.contains(DIALOGUE_COMBAT_HALF_HEALTH)) {
                proxyScore = 0.55F;
            } else if (playbackText.contains("dialogue:weather:thunder_start")
                || playbackText.contains("dialogue:observe:dark")
                || playbackText.contains("dialogue:action:seek_shelter:rain")) {
                proxyScore = 0.25F;
            }
        }
        if (proxyScore <= 0.0F && emotionState == EmotionState.ALERT) {
            proxyScore = 0.55F;
        } else if (proxyScore <= 0.0F && emotionState == EmotionState.AFRAID) {
            proxyScore = 0.85F;
        }
        if (proxyScore <= 0.0F) {
            return "";
        }
        return "voice:danger:level=" + this.dangerVoiceTrigger.getDangerLevel(proxyScore).name().toLowerCase(java.util.Locale.ROOT);
    }

    private static TtsPriorityContext mapVoiceCategoryToPriorityContext(VoiceQueueManager.VoiceCategory category) {
        return switch (category == null ? VoiceQueueManager.VoiceCategory.NORMAL : category) {
            case COMBAT -> TtsPriorityContext.COMBAT;
            case ALERT -> TtsPriorityContext.ALERT;
            case MUMBLE -> TtsPriorityContext.CASUAL;
            case NORMAL -> TtsPriorityContext.NORMAL;
        };
    }

    private static boolean isCreeperCombatPlayback(String playbackText) {
        return playbackText != null && playbackText.contains(DIALOGUE_CREEPER_PREFIX);
    }

    private static boolean isShieldCombatPlayback(String playbackText) {
        return playbackText != null && playbackText.contains(DIALOGUE_SHIELD_PREFIX);
    }

    private static boolean isCooldownCombatPlayback(String playbackText) {
        return playbackText != null && playbackText.contains(DIALOGUE_COOLDOWN_PREFIX);
    }

    private static String limitVoiceText(String text, TtsPriorityContext context) {
        VoiceLengthLimiter limiter = new VoiceLengthLimiter();
        String limited = CombatVoiceLimiter.isInCombatContext(context)
            ? CombatVoiceLimiter.limitForCombat(text)
            : NormalVoiceLimiter.limitForNormal(text);
        int maxChars = limiter.getMaxChars(CombatVoiceLimiter.isInCombatContext(context));
        return limited.length() <= maxChars ? limited : limited.substring(0, maxChars);
    }

    private record RecentVoiceReply(String text, long recordedAtMillis) {
    }
}
