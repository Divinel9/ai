package dev.aicompanion.mod.dialogue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.util.StatusCodeBuilder;
import dev.aicompanion.mod.ai.personality.PersonalityDialogueStyle;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.behavior.RuntimeTaskResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.relationship.LastInteractionTracker;
import dev.aicompanion.mod.relationship.MultiPlayerRelationshipManager;
import dev.aicompanion.mod.relationship.NicknameGenerator;
import dev.aicompanion.mod.relationship.GiftMemory;
import dev.aicompanion.mod.relationship.PlayerActivityTracker;
import dev.aicompanion.mod.relationship.PlayerDislikeTracker;
import dev.aicompanion.mod.relationship.PlayerNameRegistry;
import dev.aicompanion.mod.relationship.PlayerPreferenceTracker;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

public final class AsyncDialogueOrchestrator {
    private static final ExecutorService LLM_EXECUTOR = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "ai-companion-llm");
        thread.setDaemon(true);
        return thread;
    });

    private static final String ACK_IN_FLIGHT = ResponseTemplateLoader.getFirst("ack.in_flight", "아직 처리 중이야. 조금만 기다려줘.");
    private static final String ACK_STANDBY = ResponseTemplateLoader.getFirst("ack.standby", "알겠어. 잠깐 대기할게.");
    private static final String ACK_APPLY = ResponseTemplateLoader.getFirst("ack.apply", "알겠어. 바로 반영할게.");
    private static final String ACK_CHECK = ResponseTemplateLoader.getFirst("ack.check", "알겠어. 바로 볼게.");
    private static final String ACK_FOLLOW = ResponseTemplateLoader.getFirst("ack.follow", "알겠어. 바로 갈게.");
    private static final String ACK_WAIT = ResponseTemplateLoader.getFirst("ack.wait", "알겠어. 여기서 기다릴게.");
    private static final String ACK_COMBAT = ResponseTemplateLoader.getFirst("ack.combat", "알겠어. 바로 처리할게.");
    private static final String ACK_GATHER = ResponseTemplateLoader.getFirst("ack.gather", "알겠어. 바로 모아볼게.");
    private static final String ACK_BUILD = ResponseTemplateLoader.getFirst("ack.build", "알겠어. 바로 시작할게.");
    private static final String ACK_DIG = ResponseTemplateLoader.getFirst("ack.dig", "알겠어. 바로 파볼게.");
    private static final String ACK_RECOVER = ResponseTemplateLoader.getFirst("ack.recover", "알겠어. 바로 안전한 쪽으로 빠질게.");
    private static final String ACK_INVENTORY = ResponseTemplateLoader.getFirst("ack.inventory", "알겠어. 바로 정리해볼게.");
    private static final String ACK_STATUS = ResponseTemplateLoader.getFirst("ack.status", "알겠어. 바로 확인할게.");
    private static final String CHAT_LLM_THINKING = ResponseTemplateLoader.getFirst("chat.llm_thinking", "잠깐만. 정리해서 말해볼게.");
    private static final String CHAT_LLM_UNAVAILABLE = ResponseTemplateLoader.getFirst("chat.llm_unavailable", "지금은 길게 생각하는 대화는 바로 답하기 어려워.");
    private static final String QUALITY_ACK_REPLY = ResponseTemplateLoader.getFirst("ack.new_command", "알겠어.");
    private static final String QUALITY_UNKNOWN_REPLY = ResponseTemplateLoader.getFirst("error.unknown", "음... 잘 모르겠어.");
    private static final String STATUS_TASK_UNDO = "nlu:task:undo";
    private static final String STATUS_TASK_REDO = "nlu:task:redo";
    private static final String STATUS_MODIFIER_PREFIX = "nlu:";
    private static final String STATUS_REPAIR_DETECTED = "nlu:repair:detected";
    private static final String STATUS_SUBSTITUTION_PREFIX = "nlu:substitute:";
    private static final String STATUS_TARGET_DEICTIC_ENTITY = "nlu:target:deictic_entity";
    private static final String STATUS_TARGET_DEICTIC_BLOCK = "nlu:target:deictic_block";
    private static final String STATUS_TARGET_DEICTIC_GENERIC = "nlu:target:deictic";
    private static final String STATUS_CONTEXT_LOCATION_RECENT = "nlu:context:location=recent";
    private static final String PARAM_LOCATION = "location";
    private static final String PARAM_TARGET = "target";
    private static final String ACTION_LEAD_WAY = "LEAD_WAY";
    private static final double CONTEXT_LOCATION_INTENT_CONFIDENCE = 0.84D;
    private static final java.util.List<String> CONTEXT_LOCATION_NAVIGATION_MARKERS = java.util.List.of(
        "거기로 가",
        "거기로 이동",
        "그 위치로 가",
        "그 위치로 이동",
        "그곳으로 가",
        "그곳으로 다시 가",
        "아까 그 위치로 가"
    );
    private static final long REPEATED_UTTERANCE_WINDOW_TICKS = 5L;
    private static final long REPEAT_REQUEST_WINDOW_MS = 30_000L;

    private final DialogueModelClient modelClient;
    private final DialogueInterpreter heuristicAndRuleFallback;
    private final DialogueIntentExecutor intentExecutor;
    private final DialogueSystemIntegrator dialogueSystemIntegrator = new DialogueSystemIntegrator();
    private final PersonalityDialogueStyle personalityDialogueStyle = new PersonalityDialogueStyle();
    private final KoreanTextNormalizer normalizer = new KoreanTextNormalizer();
    private final PlayerConversationHistory conversationHistory = new PlayerConversationHistory();
    private final ConcurrentDialogueRouter concurrentDialogueRouter = new ConcurrentDialogueRouter();
    private final MultiPlayerRelationshipManager multiPlayerRelationshipManager = new MultiPlayerRelationshipManager();
    private final PlayerNameRegistry playerNameRegistry = new PlayerNameRegistry();
    private final LastInteractionTracker lastInteractionTracker = new LastInteractionTracker();
    private final PlayerPreferenceTracker playerPreferenceTracker = new PlayerPreferenceTracker();
    private final PlayerActivityTracker playerActivityTracker = new PlayerActivityTracker();
    private final PlayerDislikeTracker playerDislikeTracker = new PlayerDislikeTracker();
    private final GiftMemory giftMemory = new GiftMemory();
    private final ConcurrentMap<UUID, CompletableFuture<Optional<DialogueIntent>>> inFlightByPlayer = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, Long> inFlightStartByPlayer = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, Long> latestAcceptedEpochByPlayer = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, String> recentNormalizedMessageByPlayer = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, Long> recentMessageTickByPlayer = new ConcurrentHashMap<>();
    private final RepeatRequestDetector repeatRequestDetector = new RepeatRequestDetector();
    private final RepeatCommandAnnoyanceTracker repeatCommandAnnoyanceTracker = new RepeatCommandAnnoyanceTracker();
    private final AnnoyanceEscalator annoyanceEscalator = new AnnoyanceEscalator();
    private final IncompleteSentenceHandler incompleteSentenceHandler = new IncompleteSentenceHandler();
    private final ExclusionParser exclusionParser = new ExclusionParser();
    private final ConversationRepairHandler conversationRepairHandler = new ConversationRepairHandler();
    private final IncompleteParser incompleteParser = new IncompleteParser();
    private final TargetReferenceParser targetReferenceParser = new TargetReferenceParser();
    private final IdiomsParser idiomsParser = new IdiomsParser();
    private final NluPipeline nluPipeline = new NluPipeline();
    private final ProfanityFilter profanityFilter = new ProfanityFilter();
    private final ExclamationParser exclamationParser = new ExclamationParser();
    private final RepetitionTracker repetitionTracker = new RepetitionTracker();
    private final NluFeedbackTracker nluFeedbackTracker = new NluFeedbackTracker();
    private final DirectionParser directionParser = new DirectionParser();
    private final UndoRedoDetector undoRedoDetector = new UndoRedoDetector();
    private final CommandModifierExtractor commandModifierExtractor = new CommandModifierExtractor();
    private final TimeExpressionCommandParser timeExpressionParser = new TimeExpressionCommandParser();
    private final ConditionalCommandParser conditionalCommandParser = new ConditionalCommandParser();
    private final ContextReferenceParser contextReferenceParser = new ContextReferenceParser();
    private final IntentResolver intentResolver = new IntentResolver();
    private final ContextResolver contextResolver = new ContextResolver();
    private final AtomicLong requestEpoch = new AtomicLong();

    public AsyncDialogueOrchestrator() {
        this.modelClient = LlmClientFactory.create();
        this.heuristicAndRuleFallback = new NaturalLanguageInterpreter(
            new NoOpDialogueModelClient(),
            this.normalizer,
            new KoreanIntentHeuristics(),
            new RuleBasedDialogueInterpreter()
        );
        this.intentExecutor = new DialogueIntentExecutor(new DialogueStateUpdater(), new DynamicResponseGenerationAdapter());
    }

    public boolean tryHandle(CompanionEntity companion, ServerPlayerEntity player, String message, String source) {
        UUID playerId = player.getUuid();
        long currentTick = companion == null ? 0L : companion.getWorld().getTime();
        this.concurrentDialogueRouter.cleanupExpired(currentTick);
        this.concurrentDialogueRouter.getOrCreateSession(playerId, currentTick);
        this.multiPlayerRelationshipManager.getOrCreate(playerId);
        this.playerNameRegistry.register(playerId, player.getName().getString());
        this.lastInteractionTracker.recordInteraction(playerId, currentTick);
        Optional<DialogueIntent> previewIntent = Optional.empty();
        CompletableFuture<Optional<DialogueIntent>> inFlight = this.inFlightByPlayer.get(playerId);
        // 30초 이상 걸린 LLM 요청만 강제 취소 (이전: 즉시 취소 → 너무 공격적)
        if (inFlight != null && !inFlight.isDone()) {
            long inFlightAge = System.currentTimeMillis() - this.inFlightStartByPlayer.getOrDefault(playerId, System.currentTimeMillis());
            if (inFlightAge > 30_000L) {
                cleanupStaleInFlight(playerId);
                inFlight = this.inFlightByPlayer.get(playerId);
            }
            // 30초 안 됐으면 이전 요청 유지 — 취소하지 않음
        }
        if (shouldRejectWhileInFlight(inFlight)) {
            previewIntent = previewIntent(companion, player, message);
            if (shouldBypassInFlightRejection(previewIntent)) {
                this.inFlightByPlayer.remove(playerId, inFlight);
                acceptEpoch(playerId);
                LlmRuntimeDiagnostics.INSTANCE.recordFallback("openai-inflight-urgent-preview");
                LlmRuntimeDiagnostics.INSTANCE.recordInterpreterUsed("heuristic-preview");
                maybeSendImmediateAcknowledgement(companion, player, previewIntent, System.currentTimeMillis(), source);
                this.intentExecutor.execute(companion, player, message, previewIntent.orElseThrow());
                recordConversationTurn(companion, playerId, message, previewIntent.orElseThrow());
                return true;
            }
            LlmRuntimeDiagnostics.INSTANCE.recordInFlightRejected();
            LlmRuntimeDiagnostics.INSTANCE.recordImmediateAcknowledgement(System.currentTimeMillis());
            sendQuickAcknowledgement(companion, player, ACK_IN_FLIGHT, true);
            return true;
        }

        if (previewIntent.isEmpty()) {
            previewIntent = previewIntent(companion, player, message);
        }
        if (previewIntent.filter(AsyncDialogueOrchestrator::shouldExecuteWithoutLlm).isPresent()) {
            DialogueIntent resolved = previewIntent.orElseThrow();
            this.intentExecutor.execute(companion, player, message, resolved);
            recordConversationTurn(companion, playerId, message, resolved);
            return true;
        }

        Optional<PreparedDialogueRequest> prepared = this.modelClient.prepare(buildRichDialogueContext(companion, player, message));
        if (prepared.isEmpty()) {
            DialogueIntent fallback = llmFallbackIntent(message, CHAT_LLM_UNAVAILABLE);
            this.intentExecutor.execute(companion, player, message, fallback);
            recordConversationTurn(companion, playerId, message, fallback);
            return true;
        }
        long dispatchStartedAt = System.currentTimeMillis();
        CompletableFuture<Optional<DialogueIntent>> future = this.modelClient.interpretAsync(prepared.get(), LLM_EXECUTOR);
        CompletableFuture<Optional<DialogueIntent>> existing = this.inFlightByPlayer.putIfAbsent(playerId, future);
        if (shouldRejectWhileInFlight(existing)) {
            future.cancel(true);
            this.inFlightByPlayer.remove(playerId, future);
            if (shouldBypassInFlightRejection(previewIntent)) {
                this.inFlightByPlayer.remove(playerId, existing);
                acceptEpoch(playerId);
                LlmRuntimeDiagnostics.INSTANCE.recordFallback("openai-race-urgent-preview");
                LlmRuntimeDiagnostics.INSTANCE.recordInterpreterUsed("heuristic-preview");
                maybeSendImmediateAcknowledgement(companion, player, previewIntent, dispatchStartedAt, source);
                this.intentExecutor.execute(companion, player, message, previewIntent.orElseThrow());
                recordConversationTurn(companion, playerId, message, previewIntent.orElseThrow());
                return true;
            }
            LlmRuntimeDiagnostics.INSTANCE.recordInFlightRejected();
            LlmRuntimeDiagnostics.INSTANCE.recordImmediateAcknowledgement(dispatchStartedAt);
            sendQuickAcknowledgement(companion, player, ACK_IN_FLIGHT, true);
            return true;
        }

        long acceptedEpoch = acceptEpoch(playerId);
        Optional<DialogueIntent> acceptedPreviewIntent = previewIntent;
        LlmRuntimeDiagnostics.INSTANCE.recordAsyncDispatch(dispatchStartedAt);
        sendQuickAcknowledgement(companion, player, CHAT_LLM_THINKING, true);
        maybeSendImmediateAcknowledgement(companion, player, acceptedPreviewIntent, dispatchStartedAt, source);
        this.inFlightStartByPlayer.put(playerId, System.currentTimeMillis());
        future.orTimeout(30, java.util.concurrent.TimeUnit.SECONDS).whenComplete((intent, throwable) -> {
            this.inFlightStartByPlayer.remove(playerId);
            this.inFlightByPlayer.remove(playerId, future);
            player.getServer().execute(() -> complete(companion, player, playerId, acceptedEpoch, message, acceptedPreviewIntent, intent == null ? Optional.empty() : intent, throwable, dispatchStartedAt));
        });
        return true;
    }

    private long acceptEpoch(UUID playerId) {
        long acceptedEpoch = this.requestEpoch.incrementAndGet();
        this.latestAcceptedEpochByPlayer.put(playerId, acceptedEpoch);
        return acceptedEpoch;
    }

    static boolean shouldRejectWhileInFlight(CompletableFuture<?> existing) {
        if (existing == null || existing.isDone()) {
            return false;
        }
        // 10초 타임아웃 — LLM 응답 안 오면 강제 취소
        // (API 키 없거나 네트워크 문제일 때 무한 대기 방지)
        return true;
    }

    private void cleanupStaleInFlight(UUID playerId) {
        CompletableFuture<?> existing = this.inFlightByPlayer.get(playerId);
        if (existing != null && !existing.isDone()) {
            existing.cancel(true);
            this.inFlightByPlayer.remove(playerId, existing);
        }
    }

    static boolean shouldBypassInFlightRejection(Optional<DialogueIntent> previewIntent) {
        if (previewIntent.filter(AsyncDialogueOrchestrator::isUrgentRecoveryIntent).isPresent()) {
            return true;
        }
        // Allow common interrupt commands through even while LLM is in-flight
        return previewIntent.map(intent -> {
            String msg = intent.originalMessage();
            if (msg == null || msg.isBlank()) return false;
            String lower = msg.toLowerCase(java.util.Locale.ROOT);
            return RegistryLexicon.matchesCancelTask(lower)
                || RegistryLexicon.matchesStopCombat(lower)
                || RegistryLexicon.matchesWait(lower)
                || RegistryLexicon.matchesFollow(lower);
        }).orElse(false);
    }

    static boolean isUrgentRecoveryIntent(DialogueIntent intent) {
        if (intent == null || intent.clarificationRequired() || intent.unsupportedReason().isPresent()) {
            return false;
        }
        if (!isActionableIntent(intent) || intent.confidence() < 0.78D) {
            return false;
        }
        return intent.intentFamily().filter("fluids_fire_hazards"::equals).isPresent()
            || intent.canonicalActions().contains("RECOVER_TO_SAFETY")
            || intent.plan().stream().anyMatch(step -> "RECOVER_TO_SAFETY".equals(step.action()));
    }

    static boolean isSupersededAcceptedEpoch(long acceptedEpoch, long latestAcceptedEpoch) {
        return acceptedEpoch < latestAcceptedEpoch;
    }

    private Optional<DialogueIntent> previewIntent(CompanionEntity companion, ServerPlayerEntity player, String message) {
        try {
            UUID playerId = player == null ? null : player.getUuid();
            String sourceMessage = message == null ? "" : message;
            String rewrittenMessage = rewriteMessageWithContext(companion, playerId, message);
            String sourceNormalized = this.normalizer.normalize(sourceMessage);
            String normalized = this.normalizer.normalize(rewrittenMessage);
            long currentTick = companion == null ? 0L : companion.getWorld().getTime();
            String previousNormalized = playerId == null ? "" : this.recentNormalizedMessageByPlayer.getOrDefault(playerId, "");
            long previousTick = playerId == null ? Long.MIN_VALUE : this.recentMessageTickByPlayer.getOrDefault(playerId, Long.MIN_VALUE);
            String profanityStatus = this.profanityFilter.filterProfanity(normalized);
            if (!profanityStatus.isBlank()) {
                this.nluFeedbackTracker.recordParseFeedback(normalized, false);
                rememberPreviewUtterance(playerId, normalized, currentTick);
                return Optional.of(qualityReplyIntent(rewrittenMessage, profanityStatus, "heuristic-profanity-chat"));
            }
            long nowMs = System.currentTimeMillis();
            if (IncompleteSentenceHandler.isIncomplete(normalized)) {
                this.nluFeedbackTracker.recordParseFeedback(normalized, false);
                rememberPreviewUtterance(playerId, normalized, currentTick);
                Optional<DialogueIntent> recovered = this.incompleteSentenceHandler.recoverFromContext(playerId, nowMs);
                return recovered.isPresent()
                    ? recovered
                    : Optional.of(qualityReplyIntent(
                        rewrittenMessage,
                        joinQualityStatuses(QUALITY_UNKNOWN_REPLY, incompleteMarkerStatus(normalized), pipelineStatus(normalized)),
                        "heuristic-incomplete-chat"
                    ));
            }
            if (isShortAcknowledgementForTest(normalized)) {
                this.nluFeedbackTracker.recordParseFeedback(normalized, true);
                rememberPreviewUtterance(playerId, normalized, currentTick);
                return Optional.of(qualityReplyIntent(rewrittenMessage, QUALITY_ACK_REPLY, "heuristic-short-chat"));
            }
            Optional<DialogueIntent> contextualLocationIntent = contextualLocationIntent(companion, sourceMessage, sourceNormalized);
            if (contextualLocationIntent.isPresent()) {
                this.nluFeedbackTracker.recordParseFeedback(normalized, true);
                rememberPreviewUtterance(playerId, normalized, currentTick);
                return contextualLocationIntent;
            }
            DialogueIntent interpreted = this.heuristicAndRuleFallback.interpret(buildRichDialogueContext(companion, player, rewrittenMessage));
            rememberPreviewUtterance(playerId, normalized, currentTick);
            String repetitionStatus = this.repetitionTracker.trackRepetition(normalized);
            if (playerId != null && interpreted.subaction().isPresent()) {
                this.repeatCommandAnnoyanceTracker.recordCommand(playerId, interpreted.subaction().orElse(""));
                this.repeatRequestDetector.record(playerId, interpreted.subaction().orElse(""), nowMs);
            }
            this.incompleteSentenceHandler.recordSuccess(playerId, interpreted, nowMs);
            recordPreferenceAndActivity(playerId, interpreted);
            recordDislikeSignal(playerId, normalized, interpreted);
            if (shouldUseUnknownUtteranceFallbackForTest(normalized, interpreted)) {
                this.nluFeedbackTracker.recordParseFeedback(normalized, false);
                return Optional.of(qualityReplyIntent(rewrittenMessage, QUALITY_UNKNOWN_REPLY, "heuristic-unknown-chat"));
            }
            String exclamationStatus = this.exclamationParser.parseExclamation(normalized);
            String directionStatus = directionStatus(normalized);
            String undoRedoStatus = undoRedoStatus(normalized);
            String modifierStatus = modifierStatus(normalized);
            String timeStatus = timeStatus(normalized);
            String repairStatus = repairStatus(normalized);
            String substitutionStatus = substitutionStatus(normalized);
            String exclusionStatus = exclusionStatus(normalized);
            String targetStatus = targetStatus(normalized);
            String idiomStatus = idiomStatus(normalized);
            String pipelineStatus = pipelineStatus(normalized);
            String conditionalStatus = conditionalStatus(normalized);
            String contextStatus = contextReferenceStatus(companion, normalized);
            String resolvedIntentStatus = resolvedIntentStatus(normalized);
            if (interpreted.intentFamily().filter("conversation_social"::equals).isPresent()
                && interpreted.subaction().filter("chat"::equals).isPresent()
                && (!exclamationStatus.isBlank()
                    || !repetitionStatus.isBlank()
                    || !directionStatus.isBlank()
                    || !undoRedoStatus.isBlank()
                    || !modifierStatus.isBlank()
                    || !timeStatus.isBlank()
                    || !repairStatus.isBlank()
                    || !substitutionStatus.isBlank()
                    || !exclusionStatus.isBlank()
                    || !targetStatus.isBlank()
                    || !idiomStatus.isBlank()
                    || !conditionalStatus.isBlank()
                    || !contextStatus.isBlank()
                    || !resolvedIntentStatus.isBlank()
                    || !pipelineStatus.isBlank())) {
                this.nluFeedbackTracker.recordParseFeedback(normalized, true);
                return Optional.of(qualityReplyIntent(
                    rewrittenMessage,
                    joinQualityStatuses(
                        exclamationStatus,
                        repetitionStatus,
                        directionStatus,
                        undoRedoStatus,
                        modifierStatus,
                        timeStatus,
                        repairStatus,
                        substitutionStatus,
                        exclusionStatus,
                        targetStatus,
                        idiomStatus,
                        conditionalStatus,
                        contextStatus,
                        resolvedIntentStatus,
                        incompleteMarkerStatus(normalized),
                        pipelineStatus,
                        lowAccuracyStatus()
                    ),
                    "heuristic-chat-emotion-share"
                ));
            }
            this.nluFeedbackTracker.recordParseFeedback(normalized, true);
            return Optional.of(interpreted);
        } catch (RuntimeException exception) {
            AiCompanionMod.LOGGER.debug("Failed to build immediate dialogue preview", exception);
            return Optional.empty();
        }
    }

    private void maybeSendImmediateAcknowledgement(
        CompanionEntity companion,
        ServerPlayerEntity player,
        Optional<DialogueIntent> previewIntent,
        long dispatchStartedAt,
        String source
    ) {
        String acknowledgement = previewIntent
            .filter(intent -> shouldSendImmediateAcknowledgement(intent, source))
            .map(AsyncDialogueOrchestrator::immediateAcknowledgement)
            .orElse("");
        if (acknowledgement.isBlank()) {
            return;
        }

        LlmRuntimeDiagnostics.INSTANCE.recordImmediateAcknowledgement(dispatchStartedAt);
        sendQuickAcknowledgement(companion, player, acknowledgement, true);
    }

    private void sendQuickAcknowledgement(CompanionEntity companion, ServerPlayerEntity player, String acknowledgement, boolean lowLatencyPreferred) {
        if (acknowledgement == null || acknowledgement.isBlank()) {
            return;
        }
        boolean subtitleRepliesEnabled = companion.getBehaviorSettings().isSubtitleRepliesEnabled();
        boolean voiceRepliesEnabled = companion.getBehaviorSettings().isVoiceRepliesEnabled();
        if (shouldSendSubtitleImmediateAcknowledgement(subtitleRepliesEnabled, acknowledgement)) {
            if (StatusCodeBuilder.isStatusCode(acknowledgement)) {
                AiCompanionMod.LOGGER.debug("Suppressed status code from player chat: {}", acknowledgement);
                return;
            }
            player.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + acknowledgement), false);
            return;
        }
        if (shouldSendVoiceImmediateAcknowledgement(voiceRepliesEnabled, subtitleRepliesEnabled, acknowledgement)) {
            AiCompanionMod.VOICE_SYSTEM.queueReply(companion, player, acknowledgement, lowLatencyPreferred);
        }
    }

    static boolean shouldSendImmediateAcknowledgement(DialogueIntent intent, String source) {
        if (!shouldSendImmediateAcknowledgement(intent)) {
            return false;
        }
        return shouldAllowImmediateAcknowledgementForSource(source);
    }

    static boolean shouldAllowImmediateAcknowledgementForSource(String source) {
        if (source == null) {
            return true;
        }
        return !source.equalsIgnoreCase("system") && !source.equalsIgnoreCase("chat");
    }

    static boolean shouldSendSubtitleImmediateAcknowledgement(boolean subtitleRepliesEnabled, String acknowledgement) {
        return subtitleRepliesEnabled
            && acknowledgement != null
            && !acknowledgement.isBlank();
    }

    static boolean shouldSendVoiceImmediateAcknowledgement(boolean voiceRepliesEnabled, boolean subtitleRepliesEnabled, String acknowledgement) {
        return voiceRepliesEnabled
            && !subtitleRepliesEnabled
            && acknowledgement != null
            && !acknowledgement.isBlank();
    }

    static boolean shouldExecuteWithoutLlm(DialogueIntent intent) {
        if (intent == null || intent.clarificationRequired() || intent.unsupportedReason().isPresent()) {
            return false;
        }
        if (intent.generatedReply().isPresent()) {
            return true;
        }
        if (isReadOnlyReport(intent)) {
            return true;
        }
        return shouldSendImmediateAcknowledgement(intent);
    }

    private static DialogueIntent llmFallbackIntent(String originalMessage, String reply) {
        // LLM 실패 시 퍼지 키워드 매칭으로 의도 추론 시도
        Optional<DialogueIntent> fuzzy = fuzzyKeywordMatch(originalMessage);
        if (fuzzy.isPresent()) {
            return fuzzy.get();
        }
        return qualityReplyIntent(originalMessage, reply == null ? "" : reply, "llm-unavailable-fallback");
    }

    /**
     * LLM 실패 시 퍼지 키워드 매칭. 개별 단어 존재 여부로 의도 추론.
     * "집 좀 지어줘" → "집" + "지어/만들/건축" → BUILD
     */
    static Optional<DialogueIntent> fuzzyKeywordMatch(String message) {
        if (message == null || message.isBlank()) return Optional.empty();
        String text = message.toLowerCase(java.util.Locale.ROOT);

        // BUILD: "집/건물/성/탑/창고" + "지어/만들/건축/세워/쌓아"
        if (containsAnyWord(text, "집", "건물", "성", "탑", "창고", "농가", "도서관", "마구간")
            && containsAnyWord(text, "지어", "만들", "건축", "세워", "쌓아", "올려", "짓")) {
            return Optional.of(DialogueIntent.freeform(message, 0.75D, "fuzzy-build")
                .withPlan(List.of(new DialoguePlanStep(1, "BUILD_STRUCTURE",
                    buildSlots("structure_type", extractBuildTarget(text)), "build")))
                .withGeneratedReply(ResponseTemplateLoader.getFirst("ack.build", "알겠어, 만들어볼게.")));
        }
        // GATHER: "캐/모아/줍/파/구해" + 자원명
        if (containsAnyWord(text, "캐", "모아", "줍", "파줘", "파줘", "구해", "가져")
            && containsAnyWord(text, "나무", "돌", "철", "다이아", "석탄", "모래", "흙", "자갈")) {
            String target = extractGatherTarget(text);
            return Optional.of(DialogueIntent.freeform(message, 0.7D, "fuzzy-gather")
                .withPlan(List.of(new DialoguePlanStep(1, "GATHER_RESOURCE",
                    buildSlots("resource_target", target), "gather")))
                .withGeneratedReply(ResponseTemplateLoader.getFirst("ack.gather", "알겠어, 모아볼게.")));
        }
        // COMBAT: "잡아/처리/공격/때려/죽여" + 몹명
        if (containsAnyWord(text, "잡아", "처리", "공격", "때려", "죽여", "없애", "쳐")) {
            return Optional.of(DialogueIntent.freeform(message, 0.7D, "fuzzy-combat")
                .withPlan(List.of(new DialoguePlanStep(1, "COMBAT_SUPPORT",
                    buildSlots("entity_target", "hostile"), "combat")))
                .withGeneratedReply(ResponseTemplateLoader.getFirst("ack.combat", "알겠어, 처리할게.")));
        }
        // FOLLOW: "따라와/와/이리/같이"
        if (containsAnyWord(text, "따라와", "따라", "같이 가", "이리 와", "이리와", "옆에 와")) {
            return Optional.of(DialogueIntent.freeform(message, 0.7D, "fuzzy-follow")
                .withPlan(List.of(new DialoguePlanStep(1, "FOLLOW_PLAYER",
                    new com.google.gson.JsonObject(), "follow")))
                .withGeneratedReply(ResponseTemplateLoader.getFirst("ack.follow", "알겠어, 갈게.")));
        }
        // FARM: "심어/수확/농사/밭"
        if (containsAnyWord(text, "심어", "수확", "농사", "밭", "경작", "키워")) {
            return Optional.of(DialogueIntent.freeform(message, 0.7D, "fuzzy-farm")
                .withPlan(List.of(new DialoguePlanStep(1, "HARVEST_RIPE_CROPS",
                    new com.google.gson.JsonObject(), "farm")))
                .withGeneratedReply(ResponseTemplateLoader.getFirst("ack.apply", "알겠어, 해볼게.")));
        }
        return Optional.empty();
    }

    private static boolean containsAnyWord(String text, String... words) {
        for (String word : words) {
            if (text.contains(word)) return true;
        }
        return false;
    }

    private static String extractBuildTarget(String text) {
        if (text.contains("성")) return "castle";
        if (text.contains("탑")) return "tower";
        if (text.contains("창고")) return "storage";
        if (text.contains("농가")) return "farmhouse";
        return "small_house";
    }

    private static String extractGatherTarget(String text) {
        if (text.contains("나무")) return "wood";
        if (text.contains("돌")) return "stone";
        if (text.contains("철")) return "iron";
        if (text.contains("다이아")) return "diamond";
        if (text.contains("석탄")) return "coal";
        return "wood";
    }

    private static com.google.gson.JsonObject buildSlots(String key, String value) {
        com.google.gson.JsonObject slots = new com.google.gson.JsonObject();
        slots.addProperty(key, value);
        return slots;
    }

    static boolean isShortAcknowledgementForTest(String normalized) {
        String text = normalized == null ? "" : normalized.trim().toLowerCase();
        return text.equals("응")
            || text.equals("ㅇㅇ")
            || text.equals("넵")
            || text.equals("예")
            || text.equals("그래");
    }

    static boolean shouldUseUnknownUtteranceFallbackForTest(String normalized, DialogueIntent interpreted) {
        String text = normalized == null ? "" : normalized.trim();
        if (text.isBlank() || text.length() > 6 || interpreted == null) {
            return false;
        }
        if (CompanionInteractionRuntime.looksLikeGreeting(text) || RegistryLexicon.matchesFarewell(text)) {
            return false;
        }
        return interpreted.intentFamily().filter("conversation_social"::equals).isPresent()
            && interpreted.subaction().filter("chat"::equals).isPresent()
            && interpreted.confidence() < 0.5D;
    }

    static boolean shouldTreatAsRepeatedUtteranceForTest(String previousNormalized, String normalized, long ticksSincePrevious) {
        if (previousNormalized == null || normalized == null || previousNormalized.isBlank() || normalized.isBlank()) {
            return false;
        }
        return previousNormalized.equals(normalized)
            && ticksSincePrevious >= 0L
            && ticksSincePrevious <= REPEATED_UTTERANCE_WINDOW_TICKS;
    }

    private void complete(
        CompanionEntity companion,
        ServerPlayerEntity player,
        UUID playerId,
        long acceptedEpoch,
        String message,
        Optional<DialogueIntent> previewIntent,
        Optional<DialogueIntent> intent,
        Throwable throwable,
        long dispatchStartedAt
    ) {
        long latestAcceptedEpoch = this.latestAcceptedEpochByPlayer.getOrDefault(playerId, acceptedEpoch);
        if (isSupersededAcceptedEpoch(acceptedEpoch, latestAcceptedEpoch)) {
            AiCompanionMod.LOGGER.info(
                "Ignoring stale async dialogue result after a newer accepted survival action. player={}, acceptedEpoch={}, latestAcceptedEpoch={}",
                player.getName().getString(),
                acceptedEpoch,
                latestAcceptedEpoch
            );
            return;
        }
        if (player.isRemoved() || companion.isRemoved() || !companion.isAlive()) {
            return;
        }
        if (CompanionLocator.findOwnedCompanion(player) != companion) {
            return;
        }
        LlmRuntimeDiagnostics.INSTANCE.recordAsyncCompletion(dispatchStartedAt);

        if (throwable != null) {
            AiCompanionMod.LOGGER.warn("Async dialogue completion failed, falling back silently", throwable);
            LlmRuntimeDiagnostics.INSTANCE.recordFallback("openai-async-throwable");
            DialogueIntent fallbackIntent = previewIntent
                .filter(AsyncDialogueOrchestrator::isActionableIntent)
                .orElseGet(() -> llmFallbackIntent(message, ResponseTemplateLoader.get("error.timeout", QUALITY_UNKNOWN_REPLY)));
            recordPreferenceAndActivity(playerId, fallbackIntent);
            fallbackIntent = applyDialogueQualityFallback(companion, player, playerId, fallbackIntent);
            this.intentExecutor.execute(companion, player, message, fallbackIntent);
            recordConversationTurn(companion, playerId, message, fallbackIntent);
            return;
        }

        DialogueIntent resolved;
        if (intent.isPresent()) {
            DialogueIntent openAiIntent = intent.get();
            AiCompanionMod.LOGGER.info(
                "OpenAI parsed intent: type={}, confidence={}, replyPresent={}, plan={}, rationale={}, modelLatencyMs={}, endToEndLatencyMs= {}",
                openAiIntent.type(),
                openAiIntent.confidence(),
                openAiIntent.generatedReply().isPresent(),
                openAiIntent.planSummary(),
                openAiIntent.rationale(),
                LlmRuntimeDiagnostics.INSTANCE.lastModelLatencyMillis(),
                LlmRuntimeDiagnostics.INSTANCE.lastEndToEndLatencyMillis()
            );
            if (previewIntent.filter(preview -> shouldPreferPreviewIntent(preview, openAiIntent)).isPresent()) {
                DialogueIntent preview = previewIntent.get();
                AiCompanionMod.LOGGER.info(
                    "OpenAI result was weaker than the actionable heuristic preview; preserving preview. previewPlan={}, openAiPlan={}, message={}",
                    preview.planSummary(),
                    openAiIntent.planSummary(),
                    message
                );
                LlmRuntimeDiagnostics.INSTANCE.recordFallback("openai-weaker-than-heuristic-preview");
                LlmRuntimeDiagnostics.INSTANCE.recordInterpreterUsed("heuristic-preview");
                resolved = preview;
            } else if (shouldFallbackFromOpenAiResult(openAiIntent, message)) {
                AiCompanionMod.LOGGER.info("OpenAI result was too weak for actionable input; falling back to heuristic/rule path. message={}", message);
                LlmRuntimeDiagnostics.INSTANCE.recordFallback("openai-weak-conversation-result");
                resolved = this.heuristicAndRuleFallback.interpret(buildRichDialogueContext(companion, player, rewriteMessageWithContext(companion, playerId, message)));
            } else {
                LlmRuntimeDiagnostics.INSTANCE.recordInterpreterUsed("openai");
                resolved = openAiIntent;
            }
        } else {
            resolved = this.heuristicAndRuleFallback.interpret(buildRichDialogueContext(companion, player, rewriteMessageWithContext(companion, playerId, message)));
        }

        recordPreferenceAndActivity(playerId, resolved);
        resolved = applyDialogueQualityFallback(companion, player, playerId, resolved);
        this.intentExecutor.execute(companion, player, message, resolved);
        recordConversationTurn(companion, playerId, message, resolved);
    }

    private DialogueIntent applyDialogueQualityFallback(
        CompanionEntity companion,
        ServerPlayerEntity player,
        UUID playerId,
        DialogueIntent intent
    ) {
        if (intent == null || intent.generatedReply().isPresent()) {
            return intent;
        }
        DialogueSystemIntegrator.DialogueContext context = buildDialogueQualityContext(companion, player, playerId, intent, System.currentTimeMillis());
        String generated = this.dialogueSystemIntegrator.generateResponse(
            context
        );
        return intent.withGeneratedReply(generated);
    }

    private boolean shouldFallbackFromOpenAiResult(DialogueIntent intent, String originalMessage) {
        if (intent.type() != DialogueIntentType.FREEFORM_CONVERSATION) {
            return false;
        }
        if (intent.generatedReply().isPresent()) {
            return false;
        }
        boolean onlyChatPlan = intent.plan().isEmpty()
            || intent.plan().stream().allMatch(step -> "CHAT".equals(step.action()));
        if (!onlyChatPlan) {
            return false;
        }
        String normalized = this.normalizer.normalize(originalMessage);
        boolean compactActionLike = normalized.length() <= 16;
        return compactActionLike && intent.confidence() < 0.45D;
    }


    static boolean shouldPreferPreviewIntent(DialogueIntent previewIntent, DialogueIntent resolvedIntent) {
        if (previewIntent == null || resolvedIntent == null) {
            return false;
        }
        if (previewIntent.clarificationRequired() || previewIntent.unsupportedReason().isPresent()) {
            return false;
        }
        if (!isActionableIntent(previewIntent) || isReadOnlyReport(previewIntent)) {
            return false;
        }
        if (resolvedIntent.clarificationRequired() || resolvedIntent.unsupportedReason().isPresent()) {
            return true;
        }
        if (!isActionableIntent(resolvedIntent) || isReadOnlyReport(resolvedIntent)) {
            return true;
        }

        String previewAction = primaryAction(previewIntent);
        String resolvedAction = primaryAction(resolvedIntent);
        if (previewAction.isBlank()) {
            return false;
        }
        if (isStrongWorldAction(previewAction) && isGenericMovementAction(resolvedAction) && !previewAction.equals(resolvedAction)) {
            return true;
        }
        if (hasMeaningfulTargeting(previewIntent) && !hasMeaningfulTargeting(resolvedIntent) && !previewAction.equals(resolvedAction)) {
            return true;
        }
        return previewIntent.intentFamily().filter("protection_combat"::equals).isPresent()
            && !resolvedIntent.intentFamily().filter("protection_combat"::equals).isPresent();
    }

    private static String primaryAction(DialogueIntent intent) {
        return intent.canonicalActions().stream()
            .filter(action -> action != null && !action.isBlank() && !"CHAT".equals(action))
            .findFirst()
            .or(() -> intent.plan().stream().map(DialoguePlanStep::action).filter(action -> action != null && !action.isBlank() && !"CHAT".equals(action)).findFirst())
            .or(() -> intent.directive().map(Enum::name))
            .orElse("");
    }

    private static boolean isStrongWorldAction(String action) {
        return !action.isBlank()
            && !"CHAT".equals(action)
            && !"FOLLOW_PLAYER".equals(action)
            && !"WAIT".equals(action)
            && !action.startsWith("REPORT_")
            && !action.startsWith("PAUSE_")
            && !action.startsWith("RESUME_")
            && !"ENTER_STANDBY_MODE".equals(action)
            && !"SET_VOICE_POLICY".equals(action)
            && !"SET_SUBTITLE_POLICY".equals(action);
    }

    private static boolean isGenericMovementAction(String action) {
        return action.isBlank() || "FOLLOW_PLAYER".equals(action) || "WAIT".equals(action) || "CHAT".equals(action);
    }

    private static boolean hasMeaningfulTargeting(DialogueIntent intent) {
        if (intent.gatherTarget().isPresent() || intent.buildTarget().isPresent() || intent.terrainTarget().isPresent()) {
            return true;
        }
        return intent.slots().has("entity_target")
            || intent.slots().has("entity_filter")
            || intent.slots().has("item_target")
            || intent.slots().has("block_target")
            || intent.slots().has("crop_target")
            || intent.slots().has("recipe_target")
            || intent.slots().has("container_target")
            || intent.slots().has("distance_blocks")
            || intent.slots().has("radius_blocks")
            || intent.slots().has("anchor_scope");
    }

    static boolean shouldSendImmediateAcknowledgement(DialogueIntent intent) {
        if (intent == null || intent.clarificationRequired() || intent.unsupportedReason().isPresent()) {
            return false;
        }
        if (isReadOnlyReport(intent)) {
            return false;
        }
        if (intent.confidence() < 0.72D) {
            return false;
        }
        return isActionableIntent(intent);
    }

    static String immediateAcknowledgement(DialogueIntent intent) {
        if (!shouldSendImmediateAcknowledgement(intent)) {
            return "";
        }
        String family = intent.intentFamily().orElse("");
        if ("system_voice_task_control".equals(family)) {
            return switch (intent.subaction().orElse("")) {
                case "despawn_or_standby" -> ACK_STANDBY;
                case "cancel_task", "pause_resume", "voice_policy" -> ACK_APPLY;
                default -> ACK_CHECK;
            };
        }
        if ("movement_follow".equals(family)) {
            return ACK_FOLLOW;
        }
        if ("movement_wait".equals(family)) {
            return ACK_WAIT;
        }
        if ("protection_combat".equals(family) || intent.canonicalActions().contains("COMBAT_SUPPORT")) {
            return ACK_COMBAT;
        }
        if ("fluids_fire_hazards".equals(family) || intent.canonicalActions().contains("RECOVER_TO_SAFETY")) {
            return ACK_RECOVER;
        }
        if ("resource_collection".equals(family) || intent.canonicalActions().contains("GATHER_RESOURCE")) {
            return ACK_GATHER;
        }
        if ("construction_build".equals(family) || intent.canonicalActions().contains("BUILD_STRUCTURE")) {
            return ACK_BUILD;
        }
        if ("terrain_modification".equals(family) || intent.canonicalActions().contains("DIG_TERRAIN")) {
            return ACK_DIG;
        }
        if ("inventory_management".equals(family)) {
            return ACK_INVENTORY;
        }
        return switch (intent.type()) {
            case FOLLOW -> ACK_FOLLOW;
            case WAIT -> ACK_WAIT;
            case COMBAT -> ACK_COMBAT;
            case GATHER -> ACK_GATHER;
            case BUILD -> ACK_BUILD;
            case DIG -> ACK_DIG;
            case INVENTORY -> ACK_INVENTORY;
            case STATUS, OBSERVE_LEARN -> ACK_STATUS;
            case BEHAVIOR_TUNING, TALKATIVENESS_CHANGE, ASK_BEFORE_BUILDING, TEACH_MODE, TALK, FREEFORM_CONVERSATION, RECOVER, RENAME -> ACK_APPLY;
        };
    }

    private static boolean isActionableIntent(DialogueIntent intent) {
        if (intent.type() != DialogueIntentType.FREEFORM_CONVERSATION) {
            return true;
        }
        if (!intent.canonicalActions().isEmpty() && intent.canonicalActions().stream().anyMatch(action -> !"CHAT".equals(action))) {
            return true;
        }
        if (intent.plan().stream().anyMatch(step -> !"CHAT".equals(step.action()))) {
            return true;
        }
        return intent.intentFamily()
            .filter(family -> !"conversation_social".equals(family) && !"observation_reporting".equals(family))
            .isPresent();
    }

    private static boolean isReadOnlyReport(DialogueIntent intent) {
        if (intent.intentFamily().filter("observation_reporting"::equals).isPresent()
            && intent.subaction().filter(subaction -> subaction.equals("status_report") || subaction.equals("inventory_report")).isPresent()) {
            return true;
        }
        return intent.intentFamily().filter("system_voice_task_control"::equals).isPresent()
            && intent.subaction().filter(subaction -> subaction.equals("show_task_queue") || subaction.equals("diagnostics")).isPresent();
    }

    private void rememberPreviewUtterance(UUID playerId, String normalized, long currentTick) {
        if (playerId == null) {
            return;
        }
        this.recentNormalizedMessageByPlayer.put(playerId, normalized == null ? "" : normalized);
        this.recentMessageTickByPlayer.put(playerId, currentTick);
    }

    private Optional<DialogueIntent> contextualLocationIntent(CompanionEntity companion, String originalMessage, String normalizedMessage) {
        if (companion == null
            || !this.contextReferenceParser.hasLocationReference(normalizedMessage)
            || !isLocationNavigationRequest(normalizedMessage)) {
            return Optional.empty();
        }
        BlockPos rememberedLocation = ContextResolver.resolveLatestPointOfInterestPosition(companion.getMemorySystem().snapshotPointsOfInterest());
        if (rememberedLocation == null) {
            return Optional.empty();
        }
        return Optional.of(locationLeadIntent(originalMessage, rememberedLocation));
    }

    private DialogueIntent locationLeadIntent(String originalMessage, BlockPos location) {
        JsonObject slots = new JsonObject();
        String formatted = formatContextPosition(location);
        slots.addProperty(PARAM_LOCATION, formatted);
        slots.addProperty(PARAM_TARGET, formatted);
        return new DialogueIntent(
            DialogueIntentType.FOLLOW,
            originalMessage == null ? "" : originalMessage,
            Optional.of(CompanionDirective.EXPLORE_AREA),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            false,
            CONTEXT_LOCATION_INTENT_CONFIDENCE,
            "heuristic-context-location"
        ).withPlan(List.of(new DialoguePlanStep(1, ACTION_LEAD_WAY, slots, "The executor resumes navigation toward the remembered location.")))
            .withOmniMetadata("follow_positioning", "lead_way", slots, false, null, List.of(ACTION_LEAD_WAY));
    }

    private boolean isLocationNavigationRequest(String normalizedMessage) {
        if (normalizedMessage == null || normalizedMessage.isBlank()) {
            return false;
        }
        return RegistryLexicon.matchesDirectionalExplore(normalizedMessage)
            || RegistryLexicon.matchesLead(normalizedMessage)
            || RegistryLexicon.matchesGoTo(normalizedMessage)
            || CONTEXT_LOCATION_NAVIGATION_MARKERS.stream().anyMatch(normalizedMessage::contains);
    }

    private static String qualityReplyStatusMessage(String originalMessage) {
        return originalMessage == null ? "" : originalMessage;
    }

    private static DialogueIntent qualityReplyIntent(String originalMessage, String reply, String rationale) {
        return DialogueIntent.freeform(qualityReplyStatusMessage(originalMessage), 0.9D, rationale)
            .withOmniMetadata("conversation_social", "chat", new JsonObject(), false, null, java.util.List.of("CHAT"))
            .withGeneratedReply(reply);
    }

    private String annoyanceStatusCode(int repeatCount) {
        return this.annoyanceEscalator.getAnnoyanceLevel(repeatCount);
    }

    private DialogueSystemIntegrator.DialogueContext buildDialogueQualityContext(
        CompanionEntity companion,
        ServerPlayerEntity player,
        UUID playerId,
        DialogueIntent intent,
        long seedSource
    ) {
        java.util.List<String> runtimeContext = companion == null
            ? java.util.List.of()
            : this.contextResolver.recentDialogueRuntimeContext(companion, java.util.List.of(), 8);
        DialogueSystemIntegrator.DialogueKind kind = resolveDialogueKind(intent);
        kind = refineDialogueKind(kind, runtimeContext);
        EmotionState emotion = resolveDialogueEmotion(intent);
        float trustLevel = estimateDialogueTrust(companion, playerId);
        String relationshipMilestone = companion == null ? "" : companion.getRelationshipState().lastMilestoneCode();
        String playerContextStatus = buildPlayerContextStatus(playerId);
        String activityHint = resolveDialogueActivityHint(playerId, intent, runtimeContext);
        String toneHint = resolveDialogueToneHint(companion, emotion, runtimeContext);
        String weatherHint = resolveDialogueWeatherHint(companion, runtimeContext);
        String failedAction = resolveFailedAction(companion);
        float playerHealthRatio = resolvePlayerHealthRatio(player);
        float companionHealth = companion == null ? -1.0F : companion.getHealth();
        boolean recentCombat = resolveRecentCombat(companion, runtimeContext);
        boolean night = resolveNight(companion, runtimeContext);
        long absentTicks = estimateAbsenceTicks(companion, playerId);
        int seed = (int) (seedSource % Integer.MAX_VALUE);
        if (!this.dialogueSystemIntegrator.isDiverseEnough()) {
            seed += PlayerConversationHistory.MAX_HISTORY_TURNS;
        }
        return new DialogueSystemIntegrator.DialogueContext(
            kind,
            emotion,
            trustLevel,
            companion == null ? dev.aicompanion.mod.ai.personality.SocialStyle.ADAPTIVE : companion.getBehaviorSettings().getSocialStyle(),
            seed,
            relationshipMilestone,
            playerContextStatus,
            activityHint,
            toneHint,
            weatherHint,
            failedAction,
            playerHealthRatio,
            companionHealth,
            recentCombat,
            night,
            absentTicks
        );
    }

    private DialogueContext buildRichDialogueContext(CompanionEntity companion, ServerPlayerEntity player, String message) {
        DialogueContext context = new DialogueContext(companion, player, message);
        if (companion == null || player == null) {
            return context;
        }
        MemoryDialogueAdapter memoryAdapter = new MemoryDialogueAdapter(companion);
        java.util.List<String> memoryCodes = new java.util.ArrayList<>();
        long currentTick = companion.getWorld().getTime();
        if (memoryAdapter.canMentionMemory(currentTick)) {
            memoryAdapter.selectBestMemory(memoryAdapter.queryRelevantMemories(message, MemoryDialogueAdapter.DEFAULT_MAX_RESULTS))
                .map(memoryAdapter::generateMemoryReference)
                .ifPresent(memoryCodes::add);
        }
        memoryAdapter.recallNearbyPoi(companion.getBlockPos()).ifPresent(memoryCodes::add);
        memoryAdapter.applyTeachingInDialogue(message).ifPresent(memoryCodes::add);
        if (NicknameGenerator.shouldUseNickname(companion.getRelationshipState())) {
            memoryCodes.add("dialogue:relationship:nickname");
        }
        memoryCodes.addAll(buildRelationshipRuntimeContext(companion, player));
        java.util.List<String> runtimeContext = this.contextResolver.recentDialogueRuntimeContext(companion, memoryCodes, 10);
        if (!runtimeContext.isEmpty()) {
            companion.getBehaviorSettings().setLastDialogueContextSummary(String.join(" | ", runtimeContext));
        }
        return context
            .withMemories(memoryCodes)
            .withRuntimeContext(runtimeContext)
            .withEmotion(companion.getEmotionController().getCurrent(), companion.getEmotionController().getIntensity())
            .withSocialStyle(companion.getBehaviorSettings().getSocialStyle())
            .withRelationship(
                companion.getRelationshipState().trust(),
                NicknameGenerator.shouldUseNickname(companion.getRelationshipState())
                    ? NicknameGenerator.generateNickname(player.getName().getString())
                    : ""
            );
    }

    private String resolveDialogueWeatherHint(CompanionEntity companion, java.util.List<String> runtimeContext) {
        String runtimeWeather = runtimeWeatherHint(runtimeContext);
        if (!runtimeWeather.isBlank()) {
            return runtimeWeather;
        }
        if (companion == null || companion.getPerceptionSnapshot() == null) {
            return "";
        }
        return companion.getPerceptionSnapshot().weather();
    }

    private String resolveFailedAction(CompanionEntity companion) {
        if (companion == null) {
            return "";
        }
        return companion.getBehaviorSettings().getLatestVerifiedRuntimeResult()
            .filter(result -> !result.success())
            .map(RuntimeTaskResult::actionFamily)
            .orElse("");
    }

    private float resolvePlayerHealthRatio(ServerPlayerEntity player) {
        if (player == null || player.getMaxHealth() <= 0.0F) {
            return -1.0F;
        }
        return player.getHealth() / player.getMaxHealth();
    }

    private float estimateDialogueTrust(CompanionEntity companion, UUID playerId) {
        if (companion != null) {
            return Math.min(1.0F, companion.getRelationshipState().trust() / 100.0F);
        }
        if (playerId != null) {
            Optional<dev.aicompanion.mod.relationship.RelationshipState> state = this.multiPlayerRelationshipManager.get(playerId);
            if (state.isPresent()) {
                return Math.min(1.0F, state.orElseThrow().trust() / 100.0F);
            }
        }
        if (playerId == null) {
            return 0.5F;
        }
        int historySize = this.conversationHistory.getHistory(playerId).size();
        return Math.min(1.0F, 0.35F + (historySize * 0.1F));
    }

    private long estimateAbsenceTicks(CompanionEntity companion, UUID playerId) {
        if (companion == null || playerId == null || companion.getWorld() == null) {
            return 0L;
        }
        return this.lastInteractionTracker.getTicksSinceLastInteraction(playerId, companion.getWorld().getTime());
    }

    private String buildPlayerContextStatus(UUID playerId) {
        if (playerId == null) {
            return "";
        }
        java.util.List<String> parts = new java.util.ArrayList<>();
        this.playerActivityTracker.getDominantActivity(playerId)
            .ifPresent(activity -> parts.add("dialogue:player_context:activity=" + activity));
        this.playerPreferenceTracker.getTopPreferences(playerId, 1).stream()
            .findFirst()
            .ifPresent(entry -> parts.add("dialogue:player_context:preference=" + entry.getKey()));
        this.playerNameRegistry.getName(playerId)
            .map(NicknameGenerator::generateNickname)
            .filter(nickname -> !nickname.isBlank())
            .ifPresent(nickname -> parts.add("dialogue:player_context:nickname=" + nickname));
        this.giftMemory.getGifts(playerId).stream()
            .reduce((left, right) -> right)
            .ifPresent(gift -> parts.add("dialogue:player_context:gifted=" + gift.canonicalItemId()));
        this.playerPreferenceTracker.getTopPreferences(playerId, 3).stream()
            .skip(1)
            .forEach(entry -> parts.add("dialogue:player_context:preference_alt=" + entry.getKey()));
        if (!this.playerDislikeTracker.getDislikes(playerId).isEmpty()) {
            parts.add("dialogue:player_context:dislikes_known");
        }
        return String.join("|", parts);
    }

    private String resolveDialogueActivityHint(UUID playerId, DialogueIntent intent, java.util.List<String> runtimeContext) {
        String runtimeActivity = runtimeActivityHint(runtimeContext);
        if (!runtimeActivity.isBlank()) {
            return runtimeActivity;
        }
        if (intent != null) {
            return switch (intent.type()) {
                case DIG -> "mining";
                case BUILD -> "building";
                case GATHER -> "gather";
                default -> this.playerActivityTracker.getDominantActivity(playerId).orElse("");
            };
        }
        return this.playerActivityTracker.getDominantActivity(playerId).orElse("");
    }

    private String resolveDialogueToneHint(CompanionEntity companion, EmotionState emotion, java.util.List<String> runtimeContext) {
        java.util.List<String> parts = new java.util.ArrayList<>();
        String runtimeTone = runtimeToneHint(runtimeContext);
        if (!runtimeTone.isBlank()) {
            parts.add(runtimeTone);
        }
        if (companion != null) {
            parts.add(this.personalityDialogueStyle.getDialogueTone(companion.getPersonalityType()));
            parts.add(this.personalityDialogueStyle.getCompositeStyle(
                companion.getPersonalityType(),
                emotion,
                companion.getBehaviorSettings().getSocialStyle()
            ));
            parts.add(this.personalityDialogueStyle.getLlmPersonalityDescription(
                companion.getPersonalityType(),
                companion.getBehaviorSettings().getSocialStyle()
            ));
        }
        return String.join("|", parts.stream().filter(part -> part != null && !part.isBlank()).toList());
    }

    private static DialogueSystemIntegrator.DialogueKind refineDialogueKind(
        DialogueSystemIntegrator.DialogueKind baseKind,
        java.util.List<String> runtimeContext
    ) {
        if (baseKind == DialogueSystemIntegrator.DialogueKind.DANGER) {
            return baseKind;
        }
        if (hasDangerRuntimeSignal(runtimeContext)) {
            return DialogueSystemIntegrator.DialogueKind.DANGER;
        }
        if (baseKind == DialogueSystemIntegrator.DialogueKind.GREETING && hasDiscoveryRuntimeSignal(runtimeContext)) {
            return DialogueSystemIntegrator.DialogueKind.DISCOVERY;
        }
        return baseKind;
    }

    private static boolean hasDangerRuntimeSignal(java.util.List<String> runtimeContext) {
        return runtimeContext.stream().anyMatch(code ->
            code.startsWith("observation:danger_surface:")
                || code.startsWith("observation:movement_hazard:")
                || code.startsWith("observation:forecast:danger")
                || code.startsWith("observation:report:type=danger_surface")
                || code.startsWith("observation:report:type=movement_hazard")
                || code.contains("tone=urgent")
        );
    }

    private static boolean hasDiscoveryRuntimeSignal(java.util.List<String> runtimeContext) {
        return runtimeContext.stream().anyMatch(code ->
            code.startsWith("observation:scan_area:")
                || code.startsWith("observation:inspect_target:")
                || code.startsWith("discovery:")
                || code.startsWith("discovery_report:")
                || code.startsWith("observation:report:type=scan_area")
                || code.startsWith("observation:report:type=inspect_target")
        );
    }

    private static String runtimeActivityHint(java.util.List<String> runtimeContext) {
        for (String code : runtimeContext) {
            if (code == null || code.isBlank()) {
                continue;
            }
            if (code.startsWith("autonomy:state:")) {
                String action = extractStatusToken(code, "action");
                String mapped = activityHintForAction(action);
                if (!mapped.isBlank()) {
                    return mapped;
                }
            }
            if (code.startsWith("routine:state:")) {
                String activity = extractStatusToken(code, "activity");
                String mapped = activityHintForRoutine(activity);
                if (!mapped.isBlank()) {
                    return mapped;
                }
            }
            if (code.startsWith("goal:active:")) {
                String category = extractStatusToken(code, "category");
                String mapped = activityHintForGoalCategory(category);
                if (!mapped.isBlank()) {
                    return mapped;
                }
            }
            if (code.startsWith("observation:scan_area:") || code.startsWith("observation:inspect_target:")) {
                return "explore";
            }
            if (code.startsWith("discovery:followup:")) {
                String followup = segmentAt(code, 2);
                if (!followup.isBlank()) {
                    return followup;
                }
                return "explore";
            }
            if (code.startsWith("learning:recovery=") || code.startsWith("learning:recovery:")) {
                return "recover";
            }
            if (code.startsWith("learning:explore_direction=") || code.startsWith("learning:explore_direction:")) {
                return "explore";
            }
        }
        return "";
    }

    private static String activityHintForAction(String action) {
        if (action == null || action.isBlank()) {
            return "";
        }
        return switch (action) {
            case "observe_world", "inspect_target", "scan_area", "explore_area" -> "explore";
            case "recover_to_safety" -> "recover";
            case "patrol_area", "guard_area" -> "patrol";
            case "smelt_items", "cook_food" -> "cook";
            case "store_items_in_container", "sort_inventory" -> "organize";
            case "build_structure" -> "building";
            case "dig_terrain" -> "mining";
            case "gather_resource" -> "gather";
            default -> "";
        };
    }

    private static String runtimeToneHint(java.util.List<String> runtimeContext) {
        if (hasDangerRuntimeSignal(runtimeContext)) {
            return "dialogue:tone:urgent";
        }
        if (hasDiscoveryRuntimeSignal(runtimeContext)) {
            return "dialogue:tone:curious";
        }
        if (runtimeContext.stream().anyMatch(code -> code.startsWith("autonomy:state:") || code.startsWith("autonomy:event:"))) {
            return "dialogue:tone:steady";
        }
        if (runtimeContext.stream().anyMatch(code -> code.startsWith("goal:active:") || code.startsWith("goal:progress:"))) {
            return "dialogue:tone:focused";
        }
        if (runtimeContext.stream().anyMatch(code -> code.startsWith("routine:"))) {
            return "dialogue:tone:grounded";
        }
        if (runtimeContext.stream().anyMatch(code -> code.startsWith("learning:"))) {
            return "dialogue:tone:reflective";
        }
        return "";
    }

    private static String activityHintForRoutine(String activity) {
        if (activity == null || activity.isBlank()) {
            return "";
        }
        return switch (activity) {
            case "explore", "exploration" -> "explore";
            case "return_home", "shelter", "sleep", "heal" -> "recover";
            case "guard", "patrol", "night_watch" -> "patrol";
            case "organize", "storage", "sort_inventory" -> "organize";
            case "crafting", "cook", "food_stockpile", "fuel_stockpile" -> "cook";
            case "mining", "mine", "ore" -> "mining";
            case "farm_harvest", "farm_plant", "farming" -> "gather";
            case "build", "building" -> "building";
            default -> "";
        };
    }

    private static String activityHintForGoalCategory(String category) {
        if (category == null || category.isBlank()) {
            return "";
        }
        return switch (category) {
            case "exploration" -> "explore";
            case "survival", "combat" -> "recover";
            case "building" -> "building";
            case "farming", "economy", "equipment" -> "gather";
            default -> "";
        };
    }

    private static String runtimeWeatherHint(java.util.List<String> runtimeContext) {
        for (String code : runtimeContext) {
            String weather = extractStatusToken(code, "weather");
            if (!weather.isBlank()) {
                return weather;
            }
        }
        return "";
    }

    private static boolean resolveRecentCombat(CompanionEntity companion, java.util.List<String> runtimeContext) {
        if (runtimeContext.stream().anyMatch(code ->
            code.startsWith("observation:danger_surface:")
                || code.startsWith("observation:report:type=danger_surface")
                || code.startsWith("observation:forecast:danger")
                || code.startsWith("observation:scan_area:filter=hostile")
                || code.startsWith("observation:inspect_target:type=entity")
        )) {
            return true;
        }
        return companion != null
            && companion.getBehaviorSettings().getLastWorkCycleSummary().startsWith("combat:");
    }

    private static boolean resolveNight(CompanionEntity companion, java.util.List<String> runtimeContext) {
        if (runtimeContext.stream().anyMatch(code ->
            code.contains(":phase=night")
                || code.contains(":reason=night")
                || code.contains(":is_night=true")
        )) {
            return true;
        }
        return companion != null
            && companion.getPerceptionSnapshot() != null
            && companion.getPerceptionSnapshot().isNight();
    }

    private static String extractStatusToken(String code, String key) {
        if (code == null || code.isBlank() || key == null || key.isBlank()) {
            return "";
        }
        String[] segments = code.split(":");
        String prefix = key + "=";
        for (String segment : segments) {
            if (segment.startsWith(prefix) && segment.length() > prefix.length()) {
                return segment.substring(prefix.length()).trim();
            }
        }
        return "";
    }

    private static String segmentAt(String code, int index) {
        if (code == null || code.isBlank() || index < 0) {
            return "";
        }
        String[] segments = code.split(":");
        if (index >= segments.length) {
            return "";
        }
        return segments[index] == null ? "" : segments[index].trim();
    }

    private static DialogueSystemIntegrator.DialogueKind resolveDialogueKind(DialogueIntent intent) {
        if (intent == null) {
            return DialogueSystemIntegrator.DialogueKind.GREETING;
        }
        if (intent.type() == DialogueIntentType.COMBAT
            || intent.intentFamily().filter("protection_combat"::equals).isPresent()) {
            return DialogueSystemIntegrator.DialogueKind.DANGER;
        }
        if (intent.intentFamily().filter("observation_reporting"::equals).isPresent()) {
            return DialogueSystemIntegrator.DialogueKind.DISCOVERY;
        }
        if (intent.canonicalActions().contains("RECOVER_TO_SAFETY")) {
            return DialogueSystemIntegrator.DialogueKind.SUCCESS;
        }
        return switch (intent.type()) {
            case GATHER, BUILD, DIG -> DialogueSystemIntegrator.DialogueKind.SUCCESS;
            default -> DialogueSystemIntegrator.DialogueKind.GREETING;
        };
    }

    private static EmotionState resolveDialogueEmotion(DialogueIntent intent) {
        if (intent == null) {
            return EmotionState.CALM;
        }
        if (intent.type() == DialogueIntentType.COMBAT
            || intent.intentFamily().filter("protection_combat"::equals).isPresent()) {
            return EmotionState.ALERT;
        }
        if (intent.canonicalActions().contains("RECOVER_TO_SAFETY")) {
            return EmotionState.AFRAID;
        }
        if (intent.intentFamily().filter("observation_reporting"::equals).isPresent()) {
            return EmotionState.EXCITED;
        }
        return EmotionState.CALM;
    }

    PlayerConversationHistory conversationHistoryForTest() {
        return this.conversationHistory;
    }

    ConcurrentDialogueRouter concurrentDialogueRouterForTest() {
        return this.concurrentDialogueRouter;
    }

    PlayerNameRegistry playerNameRegistryForTest() {
        return this.playerNameRegistry;
    }

    LastInteractionTracker lastInteractionTrackerForTest() {
        return this.lastInteractionTracker;
    }

    PlayerPreferenceTracker playerPreferenceTrackerForTest() {
        return this.playerPreferenceTracker;
    }

    PlayerActivityTracker playerActivityTrackerForTest() {
        return this.playerActivityTracker;
    }

    PlayerDislikeTracker playerDislikeTrackerForTest() {
        return this.playerDislikeTracker;
    }

    GiftMemory giftMemoryForTest() {
        return this.giftMemory;
    }

    MultiPlayerRelationshipManager multiPlayerRelationshipManagerForTest() {
        return this.multiPlayerRelationshipManager;
    }

    IncompleteSentenceHandler incompleteSentenceHandlerForTest() {
        return this.incompleteSentenceHandler;
    }

    DialogueSystemIntegrator.DialogueContext buildDialogueQualityContextForTest(CompanionEntity companion, UUID playerId, DialogueIntent intent, long seedSource) {
        return buildDialogueQualityContext(companion, null, playerId, intent, seedSource);
    }

    String annoyanceStatusCodeForTest(int repeatCount) {
        return annoyanceStatusCode(repeatCount);
    }

    Optional<DialogueIntent> previewIntentForTest(String message) {
        return previewIntent(null, null, message);
    }

    double parseAccuracyForTest() {
        return this.nluFeedbackTracker.getParseAccuracy();
    }

    String exclamationStatusForTest(String message) {
        return this.exclamationParser.parseExclamation(message);
    }

    String lowAccuracyStatusForTest() {
        return lowAccuracyStatus();
    }

    String directionStatusForTest(String message) {
        return directionStatus(message);
    }

    String undoRedoStatusForTest(String message) {
        return undoRedoStatus(message);
    }

    String modifierStatusForTest(String message) {
        return modifierStatus(message);
    }

    String timeStatusForTest(String message) {
        return timeStatus(message);
    }

    String exclusionStatusForTest(String message) {
        return exclusionStatus(message);
    }

    String targetStatusForTest(String message) {
        return targetStatus(message);
    }

    String idiomStatusForTest(String message) {
        return idiomStatus(message);
    }

    String conditionalStatusForTest(String message) {
        return conditionalStatus(message);
    }

    String contextReferenceStatusForTest(String message, String lastAction, String lastFailedAction) {
        return contextReferenceStatus(message, lastAction, lastFailedAction);
    }

    String resolvedIntentStatusForTest(String message) {
        return resolvedIntentStatus(message);
    }

    String pipelineStatusForTest(String message) {
        return pipelineStatus(message);
    }

    String incompleteMarkerStatusForTest(String message) {
        return incompleteMarkerStatus(message);
    }

    String rewriteMessageWithContextForTest(UUID playerId, String message) {
        return rewriteMessageWithContext(null, playerId, message);
    }

    static DialogueSystemIntegrator.DialogueKind resolveDialogueKindForTest(DialogueIntent intent) {
        return resolveDialogueKind(intent);
    }

    private void recordConversationTurn(CompanionEntity companion, UUID playerId, String playerMessage, DialogueIntent intent) {
        if (companion == null || playerId == null || intent == null) {
            return;
        }
        this.conversationHistory.addTurn(
            playerId,
            new PlayerConversationHistory.ConversationTurn(
                playerMessage == null ? "" : playerMessage,
                intent.generatedReply().orElse(""),
                companion.getWorld().getTime()
            )
        );
    }

    private String rewriteMessageWithContext(CompanionEntity companion, UUID playerId, String message) {
        String safeMessage = message == null ? "" : message;
        String withHistoryReference = safeMessage;
        if (playerId != null) {
            withHistoryReference = ConversationContextResolver.resolveReference(safeMessage, this.conversationHistory.getHistory(playerId))
                .map(reference -> safeMessage + " " + reference)
                .orElse(safeMessage);
        }
        String withRuntimeLocation = applyRuntimeLocationReference(companion, withHistoryReference);
        if (playerId == null) {
            return withRuntimeLocation;
        }
        java.util.List<String> mentionedNames = PlayerMentionDetector.extractMentionedNames(withRuntimeLocation, this.playerNameRegistry);
        String playerContext = buildPlayerContextHint(playerId);
        if (mentionedNames.isEmpty()) {
            return playerContext.isBlank() ? withRuntimeLocation : withRuntimeLocation + " " + playerContext;
        }
        String mentioned = "mentions=" + String.join(",", mentionedNames);
        return playerContext.isBlank()
            ? withRuntimeLocation + " " + mentioned
            : withRuntimeLocation + " " + mentioned + " " + playerContext;
    }

    private String applyRuntimeLocationReference(CompanionEntity companion, String message) {
        if (companion == null || message == null || message.isBlank()) {
            return message == null ? "" : message;
        }
        if (!this.contextReferenceParser.hasLocationReference(message)) {
            return message;
        }
        BlockPos latestPoi = ContextResolver.resolveLatestPointOfInterestPosition(companion.getMemorySystem().snapshotPointsOfInterest());
        if (latestPoi == null) {
            return message;
        }
        return ContextReferenceResolver.resolveReference(message, "", formatContextPosition(latestPoi));
    }

    private static String formatContextPosition(BlockPos position) {
        if (position == null) {
            return "";
        }
        return "x=" + position.getX() + ",y=" + position.getY() + ",z=" + position.getZ();
    }

    private String buildPlayerContextHint(UUID playerId) {
        if (playerId == null) {
            return "";
        }
        java.util.List<String> parts = new java.util.ArrayList<>();
        this.playerActivityTracker.getDominantActivity(playerId)
            .ifPresent(activity -> parts.add("activity=" + activity));
        this.playerPreferenceTracker.getTopPreferences(playerId, 1).stream()
            .findFirst()
            .ifPresent(entry -> parts.add("preference=" + entry.getKey()));
        this.playerNameRegistry.getName(playerId)
            .map(NicknameGenerator::generateNickname)
            .filter(nickname -> !nickname.isBlank())
            .ifPresent(nickname -> parts.add("nickname=" + nickname));
        if (!this.playerDislikeTracker.getDislikes(playerId).isEmpty()) {
            parts.add("dislikes_known=true");
        }
        this.giftMemory.getGifts(playerId).stream()
            .reduce((left, right) -> right)
            .ifPresent(gift -> parts.add("gifted=" + gift.canonicalItemId()));
        return parts.isEmpty() ? "" : "player_context=" + String.join(",", parts);
    }

    private java.util.List<String> buildRelationshipRuntimeContext(CompanionEntity companion, ServerPlayerEntity player) {
        if (companion == null || player == null) {
            return java.util.List.of();
        }
        java.util.List<String> parts = new java.util.ArrayList<>();
        parts.add("dialogue:relationship:stats=" + companion.getRelationshipStatsTracker().generateStatsSummary().replace('|', ','));
        parts.add("dialogue:personality:growth=" + companion.getPersonalityEvolution().growthStatus(companion.getPersonalityType()).replace(':', '_'));
        parts.add("dialogue:companion:name=" + companion.getDisplayName().getString());
        double distance = companion.distanceTo(player);
        parts.add("dialogue:proximity:distance=" + String.format(java.util.Locale.ROOT, "%.1f", distance));
        if (distance >= 12.0D) {
            parts.add("dialogue:proximity:far");
        } else if (distance <= 4.0D) {
            parts.add("dialogue:proximity:near");
        }
        if (isPlayerMovingAway(companion, player)) {
            parts.add("dialogue:proximity:moving_away");
        }
        if (isPlayerBackTurned(companion, player)) {
            parts.add("dialogue:proximity:back_turned");
        }
        companion.getRelationshipState().giftPreferences().entrySet().stream()
            .max(java.util.Map.Entry.comparingByValue())
            .ifPresent(entry -> parts.add("dialogue:relationship:gift_preference=" + entry.getKey()));
        if (companion.getRelationshipState().totalInteractions() >= 25L) {
            parts.add("dialogue:relationship:anniversary=" + Math.max(1L, companion.getRelationshipState().totalInteractions() / 25L));
        }
        String workSummary = companion.getBehaviorSettings().getLastWorkCycleSummary();
        if (workSummary != null && workSummary.contains("jukebox")) {
            parts.add("dialogue:relationship:jukebox");
        }
        companion.getMemorySystem().findRecentEvents(MemoryEventType.HAZARD, 5).stream()
            .filter(event -> event.summary() != null && event.summary().startsWith("companion:death:cause="))
            .findFirst()
            .ifPresent(event -> parts.add("dialogue:memory:death=" + event.summary().replace('|', '/')));
        return java.util.List.copyOf(parts);
    }

    private static boolean isPlayerMovingAway(CompanionEntity companion, ServerPlayerEntity player) {
        if (companion == null || player == null) {
            return false;
        }
        net.minecraft.util.math.Vec3d velocity = player.getVelocity();
        net.minecraft.util.math.Vec3d toPlayer = player.getPos().subtract(companion.getPos());
        return velocity.dotProduct(toPlayer) > 0.01D;
    }

    private static boolean isPlayerBackTurned(CompanionEntity companion, ServerPlayerEntity player) {
        if (companion == null || player == null) {
            return false;
        }
        net.minecraft.util.math.Vec3d toCompanion = companion.getPos().subtract(player.getPos()).normalize();
        return player.getRotationVector().dotProduct(toCompanion) < -0.2D;
    }

    private void recordPreferenceAndActivity(UUID playerId, DialogueIntent intent) {
        if (playerId == null || intent == null) {
            return;
        }
        intent.gatherTarget().ifPresent(target -> this.playerPreferenceTracker.recordRequest(playerId, target));
        intent.slots().entrySet().forEach(entry -> {
            if ("item_target".equals(entry.getKey()) && !entry.getValue().getAsString().isBlank()) {
                this.playerPreferenceTracker.recordRequest(playerId, entry.getValue().getAsString());
            }
        });
        String activity = switch (intent.type()) {
            case COMBAT -> "combat";
            case GATHER -> "gather";
            case BUILD -> "building";
            case DIG -> "mining";
            case FOLLOW, WAIT -> "movement";
            default -> "conversation";
        };
        this.playerActivityTracker.recordActivity(playerId, activity);
    }

    private void recordDislikeSignal(UUID playerId, String normalizedMessage, DialogueIntent intent) {
        if (playerId == null || normalizedMessage == null || normalizedMessage.isBlank() || intent == null) {
            return;
        }
        if (!CriticismDetector.isCriticism(normalizedMessage)) {
            return;
        }
        this.playerDislikeTracker.recordDislike(playerId, intent.subaction().orElse(intent.intentFamily().orElse("conversation")));
    }

    private String lowAccuracyStatus() {
        return this.nluFeedbackTracker.getParseAccuracy() < 0.75D
            ? this.nluFeedbackTracker.getFailureStatusCode()
            : "";
    }

    private String directionStatus(String normalizedMessage) {
        String direction = this.directionParser.parseDirection(normalizedMessage);
        return direction.isBlank() ? "" : "nlu:direction:" + direction;
    }

    private String undoRedoStatus(String normalizedMessage) {
        String undoRedo = this.undoRedoDetector.detectUndoRedo(normalizedMessage);
        if (UndoRedoDetector.UNDO_INTENT_CODE.equals(undoRedo)) {
            return STATUS_TASK_UNDO;
        }
        if (UndoRedoDetector.REDO_INTENT_CODE.equals(undoRedo)) {
            return STATUS_TASK_REDO;
        }
        return "";
    }

    private String modifierStatus(String normalizedMessage) {
        String modifier = this.commandModifierExtractor.extractModifier(normalizedMessage);
        return modifier.isBlank() ? "" : STATUS_MODIFIER_PREFIX + modifier.replace('.', ':');
    }

    private String repairStatus(String normalizedMessage) {
        return this.conversationRepairHandler.detectRepair(normalizedMessage).isBlank()
            ? ""
            : STATUS_REPAIR_DETECTED;
    }

    private String substitutionStatus(String normalizedMessage) {
        CompoundCommandParser.ReplacementCommand replacement = CompoundCommandParser.parseReplacement(normalizedMessage);
        if (replacement.cancelTarget().isBlank() || replacement.replacementTarget().isBlank()) {
            return "";
        }
        return STATUS_SUBSTITUTION_PREFIX
            + sanitizeStatusValue(replacement.cancelTarget())
            + "="
            + sanitizeStatusValue(replacement.replacementTarget());
    }

    private String exclusionStatus(String normalizedMessage) {
        return this.exclusionParser.parseExclusion(normalizedMessage)
            .filter(value -> !value.isBlank())
            .map(value -> "nlu:exclude:" + sanitizeStatusValue(value))
            .orElse("");
    }

    private String targetStatus(String normalizedMessage) {
        TargetReferenceParser.TargetReference target = this.targetReferenceParser.parseTarget(normalizedMessage);
        if (target.multiTarget()) {
            return "nlu:target:all";
        }
        if (target.selfTarget()) {
            return "nlu:target:self";
        }
        if ("nearest_enemy".equals(target.value())) {
            return "nlu:target:nearest";
        }
        String value = target.value();
        if ("deictic_entity".equals(value)) {
            return STATUS_TARGET_DEICTIC_ENTITY;
        }
        if ("deictic_block".equals(value)) {
            return STATUS_TARGET_DEICTIC_BLOCK;
        }
        return value == null || value.isBlank() ? "" : STATUS_TARGET_DEICTIC_GENERIC;
    }

    private String idiomStatus(String normalizedMessage) {
        String quantityStatus = "";
        int quantity = this.idiomsParser.parseIdiom(normalizedMessage);
        if (quantity > 0) {
            quantityStatus = "nlu:quantity:" + quantity;
        }
        String completionStatus = this.idiomsParser.meansUntilComplete(normalizedMessage)
            ? "nlu:quantity:until_complete"
            : "";
        return joinQualityStatuses(quantityStatus, completionStatus);
    }

    private String timeStatus(String normalizedMessage) {
        TimeExpressionCommandParser.TimeDirective directive = this.timeExpressionParser.parseTimeExpression(normalizedMessage);
        if (directive.statusCode() != null && !directive.statusCode().isBlank()) {
            return directive.statusCode();
        }
        if (directive.delayTicks() > 0L) {
            return "nlu:task:delay=" + directive.delayTicks();
        }
        if (directive.queueAtEnd()) {
            return "nlu:task:queue_later";
        }
        if (directive.interruptNow()) {
            return "nlu:task:interrupt_now";
        }
        return "";
    }

    private String conditionalStatus(String normalizedMessage) {
        return this.conditionalCommandParser.parseTimeCondition(normalizedMessage)
            .map(command -> "nlu:conditional:time=" + sanitizeStatusValue(command.condition()) + ":action=" + sanitizeStatusValue(command.action()))
            .or(() -> this.conditionalCommandParser.parseCondition(normalizedMessage)
                .map(command -> "nlu:conditional:event=" + sanitizeStatusValue(command.condition()) + ":action=" + sanitizeStatusValue(command.action())))
            .orElse("");
    }

    private String contextReferenceStatus(CompanionEntity companion, String normalizedMessage) {
        String lastAction = "";
        String lastFailedAction = "";
        if (companion != null) {
            lastAction = companion.getBehaviorSettings().getLatestVerifiedRuntimeResult()
                .map(result -> result.actionId() == null ? "" : result.actionId())
                .orElse("");
            lastFailedAction = companion.getBehaviorSettings().getLatestVerifiedRuntimeResult()
                .filter(result -> !result.success())
                .map(result -> result.actionId() == null ? "" : result.actionId())
                .orElse("");
        }
        return contextReferenceStatus(normalizedMessage, lastAction, lastFailedAction);
    }

    private String contextReferenceStatus(String normalizedMessage, String lastAction, String lastFailedAction) {
        String repeat = this.contextReferenceParser.resolveReference(normalizedMessage, lastAction)
            .map(value -> "nlu:context:repeat=" + sanitizeStatusValue(value))
            .orElse("");
        String retry = this.contextReferenceParser.resolveRetry(normalizedMessage, lastFailedAction)
            .map(value -> "nlu:context:retry=" + sanitizeStatusValue(value))
            .orElse("");
        String location = this.contextReferenceParser.hasLocationReference(normalizedMessage)
            ? STATUS_CONTEXT_LOCATION_RECENT
            : "";
        return joinQualityStatuses(repeat, retry, location);
    }

    private String resolvedIntentStatus(String normalizedMessage) {
        IntentResolver.ResolvedIntent resolved = this.intentResolver.resolveIntent(normalizedMessage);
        String priority = resolved.priority() == null ? "" : "nlu:intent:priority=" + resolved.priority().name().toLowerCase(java.util.Locale.ROOT);
        String speed = resolved.speedMultiplier() > 0.0F && resolved.speedMultiplier() != 1.0F
            ? "nlu:intent:speed=" + resolved.speedMultiplier()
            : "";
        String implied = resolved.impliedSuggestion() ? "nlu:intent:implied_food" : "";
        String joke = resolved.joke() ? "nlu:intent:joke" : "";
        String confidence = resolved.confidenceDelta() == 0.0D ? "" : "nlu:intent:confidence_delta=" + Math.round(resolved.confidenceDelta() * 100.0D);
        return joinQualityStatuses(priority, speed, implied, joke, confidence);
    }

    private String pipelineStatus(String normalizedMessage) {
        NluPipeline.PipelineResult result = this.nluPipeline.process(normalizedMessage);
        return result.withinBudget() ? "" : "nlu:pipeline:slow";
    }

    private String incompleteMarkerStatus(String normalizedMessage) {
        return this.incompleteParser.detectIncomplete(normalizedMessage)
            ? "nlu:incomplete:marker"
            : "";
    }

    private static String sanitizeStatusValue(String value) {
        return value == null
            ? ""
            : value.trim().toLowerCase().replace(' ', '_');
    }

    private static String joinQualityStatuses(String... parts) {
        return String.join("|", java.util.Arrays.stream(parts)
            .filter(part -> part != null && !part.isBlank())
            .toList());
    }

    static boolean shouldForceShortCombatResponse(dev.aicompanion.mod.behavior.CompanionDirective currentDirective, DialogueIntent intent) {
        if (currentDirective == dev.aicompanion.mod.behavior.CompanionDirective.COMBAT_SUPPORT) {
            return true;
        }
        if (intent == null) {
            return false;
        }
        return intent.type() == DialogueIntentType.COMBAT
            || (intent.directive().isPresent() && intent.directive().get() == dev.aicompanion.mod.behavior.CompanionDirective.COMBAT_SUPPORT);
    }

    static DialogueIntent applyCombatResponseLengthHint(Object unused, DialogueIntent intent) {
        if (intent == null) {
            return intent;
        }
        com.google.gson.JsonObject slots = intent.slots().deepCopy();
        slots.addProperty("response_length", "short");
        return intent.withSlots(slots);
    }

    static boolean shouldExecuteImmediatelyFromPreview(DialogueIntent intent) {
        if (intent == null) {
            return false;
        }
        if (intent.type() == DialogueIntentType.COMBAT) {
            return true;
        }
        String omniCategory = intent.omniCategory().orElse("");
        return omniCategory.contains("observation") || omniCategory.contains("system_voice");
    }
}
