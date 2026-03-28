package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.voice.EmotionVoiceModifier;
import dev.aicompanion.mod.voice.VoiceReplyRequest;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class DialogueSystemIntegrator {
    static final int MAX_DIALOGUE_HISTORY = 20;
    static final int DIVERSITY_WINDOW = 5;
    public static final int DIALOGUE_TICK_INTERVAL = 5;
    static final long INTERRUPT_RESPONSE_WINDOW_TICKS = 20L;
    static final String RESPONSE_TYPE_PROACTIVE = "dialogue.proactive";
    static final String RESPONSE_TYPE_INTERRUPT = "dialogue.interrupt";
    static final String RESPONSE_TYPE_MISCHIEF = "dialogue.mischief";
    static final String RESPONSE_TYPE_BANTER = "dialogue.banter";
    static final String RESPONSE_TYPE_GENERATED = "dialogue.generated";
    static final long LONG_SILENCE_TICKS = 12000L;
    static final double FREQUENCY_DECAY = 0.95D;
    static final double FREQUENCY_BOOST = 1.1D;
    private static final double MIN_ADAPTIVE_DIALOGUE_FREQUENCY = 0.3D;
    private static final double MAX_ADAPTIVE_DIALOGUE_FREQUENCY = 1.6D;

    private final Deque<String> history = new ArrayDeque<>();
    private final GreetingGenerator greetingGenerator = new GreetingGenerator();
    private final ResponseVariant responseVariant = new ResponseVariant();
    private final SuccessResponseVariator successResponseVariator = new SuccessResponseVariator();
    private final FailureResponseVariator failureResponseVariator = new FailureResponseVariator();
    private final MonologueGenerator monologueGenerator = new MonologueGenerator();
    private final BanterSystem banterSystem = new BanterSystem();
    private final MischiefSystem mischiefSystem = new MischiefSystem();
    private final HumorInjector humorInjector = new HumorInjector();
    private final ProactiveDialogueTrigger proactiveDialogueTrigger = new ProactiveDialogueTrigger();
    private final TeachingAcknowledger teachingAcknowledger = new TeachingAcknowledger();
    private final TeachingApplicator teachingApplicator = new TeachingApplicator();
    private final SocialStyleDialogueIntegrator styleIntegrator = new SocialStyleDialogueIntegrator();
    private final CombatDialogue combatDialogue = new CombatDialogue();
    private final SituationalDialogue situationalDialogue = new SituationalDialogue();
    private final PlayerCareDialogue playerCareDialogue = new PlayerCareDialogue();
    private final PreciseAnswerGenerator preciseAnswerGenerator = new PreciseAnswerGenerator();
    private final AlternativeSuggester alternativeSuggester = new AlternativeSuggester();
    private final DialoguePriorityQueue dialoguePriorityQueue = new DialoguePriorityQueue();
    private final DialogueCooldownManager dialogueCooldownManager = new DialogueCooldownManager();
    private final DialogueThrottle dialogueThrottle = new DialogueThrottle();
    private final DialogueEventLogger dialogueEventLogger = new DialogueEventLogger();
    private final TopicTracker topicTracker = new TopicTracker();
    private final PlayerConversationHistory conversationHistory = new PlayerConversationHistory();
    private final ResponseLengthAdapter responseLengthAdapter = new ResponseLengthAdapter();
    private final ConversationStateMachine conversationStateMachine = new ConversationStateMachine();
    private final ConversationInterruptHandler conversationInterruptHandler = new ConversationInterruptHandler();
    private final DialogueSubsystemIntegrator dialogueSubIntegrator = new DialogueSubsystemIntegrator();
    // ── Wired orphan subsystems ──────────────────────────────
    private final IntentPatternBuilding intentPatternBuilding = new IntentPatternBuilding();
    private final IntentPatternCombat intentPatternCombat = new IntentPatternCombat();
    private final IntentPatternEmergency intentPatternEmergency = new IntentPatternEmergency();
    private final IntentPatternFarming intentPatternFarming = new IntentPatternFarming();
    private final IntentPatternInventory intentPatternInventory = new IntentPatternInventory();
    private final IntentPatternMining intentPatternMining = new IntentPatternMining();
    private final IntentPatternNavigation intentPatternNavigation = new IntentPatternNavigation();
    private final IntentPatternSocial intentPatternSocial = new IntentPatternSocial();
    private final IntentPatternStatus intentPatternStatus = new IntentPatternStatus();
    private final IntentPatternUtility intentPatternUtility = new IntentPatternUtility();
    private final SlangNormalizer slangNormalizer = new SlangNormalizer();
    private final TypoCorrector typoCorrector = new TypoCorrector();
    private final HomophoneResolver homophoneResolver = new HomophoneResolver();
    private final ContextDisambiguator contextDisambiguator = new ContextDisambiguator();
    private final MultiCommandChainer multiCommandChainer = new MultiCommandChainer();
    private final FeedbackResponseLearner feedbackResponseLearner = new FeedbackResponseLearner();
    private final ApologyGenerator apologyGenerator = new ApologyGenerator();
    private final ComplimentGenerator complimentGenerator = new ComplimentGenerator();
    private final SarcasmDetector sarcasmDetector = new SarcasmDetector();
    private final PlayerNameMemory playerNameMemory = new PlayerNameMemory();
    private final QuestionAnswerEngine questionAnswerEngine = new QuestionAnswerEngine();
    @SuppressWarnings("unused") private static final Class<?> FIRST_CONTACT_LINE_GEN_REF = FirstContactLineGenerator.class;
    private final DialogueInterruptRecovery dialogueInterruptRecovery = new DialogueInterruptRecovery();
    private final DialogueVarietyTracker dialogueVarietyTracker = new DialogueVarietyTracker();
    private final LlmCostTracker llmCostTracker = new LlmCostTracker();
    @SuppressWarnings("unused") private static final Class<?> LLM_FALLBACK_CHAIN_REF = LlmFallbackChain.class;
    private final LlmPromptOptimizer llmPromptOptimizer = new LlmPromptOptimizer();
    @SuppressWarnings("unused") private static final Class<?> LLM_STREAMING_HANDLER_REF = LlmStreamingHandler.class;
    private final DialogueQueuePriority dialogueQueuePriority = new DialogueQueuePriority();
    private final DialogueTimingController dialogueTimingControllerOrphan = new DialogueTimingController();
    private final SequentialCommandChainer sequentialCommandChainer = new SequentialCommandChainer();
    @SuppressWarnings("unused") private static final Class<?> SLOT_EXTRACTOR_REF = SlotExtractor.class;
    private final RegisterAdapter registerAdapter = new RegisterAdapter();
    private final ResponseMetadataBuilder responseMetadataBuilder = new ResponseMetadataBuilder();
    private int generatedResponseCount;
    private int diversityRerollCount;
    private EmotionState lastPipelineEmotion = EmotionState.CALM;
    private long lastPipelineSpeechTick = Long.MIN_VALUE;
    private double adaptiveDialogueFrequency = 1.0D;

    public String generateResponse(DialogueContext ctx) {
        String response = generateCandidate(ctx);
        if (ctx != null) {
            for (int offset = 1; offset <= DIVERSITY_WINDOW && isRecentDuplicate(response); offset++) {
                response = generateCandidate(withSeed(ctx, ctx.seed() + offset));
                this.diversityRerollCount++;
            }
        }
        record(response);
        this.generatedResponseCount++;
        return response;
    }

    public int historySize() {
        return this.history.size();
    }

    public boolean isDiverseEnough() {
        Set<String> recent = new HashSet<>();
        int count = 0;
        java.util.Iterator<String> it = this.history.descendingIterator();
        while (it.hasNext()) {
            String entry = it.next();
            recent.add(entry);
            count++;
            if (count >= DIVERSITY_WINDOW) {
                break;
            }
        }
        return recent.size() == count;
    }

    public int generatedResponseCount() {
        return this.generatedResponseCount;
    }

    public int diversityRerollCount() {
        return this.diversityRerollCount;
    }

    /** Preprocesses player input through orphan NLU subsystems. */
    public String preprocessInput(String rawInput) {
        if (rawInput == null || rawInput.isBlank()) {
            return rawInput == null ? "" : rawInput;
        }
        String result = rawInput;
        try { result = this.slangNormalizer.normalize(result).text(); } catch (Exception e) { AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage()); }
        try { result = this.typoCorrector.correct(result).corrected(); } catch (Exception e) { AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage()); }
        try { this.sarcasmDetector.detect(result); } catch (Exception e) { AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage()); }
        return result;
    }

    /** Returns all registered intent patterns for pattern matching. */
    public java.util.List<IntentPatternEntry> allIntentPatterns() {
        java.util.List<IntentPatternEntry> all = new java.util.ArrayList<>();
        try { all.addAll(this.intentPatternBuilding.patterns()); } catch (Exception e) { AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage()); }
        try { all.addAll(this.intentPatternCombat.patterns()); } catch (Exception e) { AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage()); }
        try { all.addAll(this.intentPatternEmergency.patterns()); } catch (Exception e) { AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage()); }
        try { all.addAll(this.intentPatternFarming.patterns()); } catch (Exception e) { AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage()); }
        try { all.addAll(this.intentPatternInventory.patterns()); } catch (Exception e) { AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage()); }
        try { all.addAll(this.intentPatternMining.patterns()); } catch (Exception e) { AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage()); }
        try { all.addAll(this.intentPatternNavigation.patterns()); } catch (Exception e) { AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage()); }
        try { all.addAll(this.intentPatternSocial.patterns()); } catch (Exception e) { AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage()); }
        try { all.addAll(this.intentPatternStatus.patterns()); } catch (Exception e) { AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage()); }
        try { all.addAll(this.intentPatternUtility.patterns()); } catch (Exception e) { AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage()); }
        return all;
    }

    public HomophoneResolver getHomophoneResolver() { return this.homophoneResolver; }
    public ContextDisambiguator getContextDisambiguator() { return this.contextDisambiguator; }
    public MultiCommandChainer getMultiCommandChainer() { return this.multiCommandChainer; }
    public FeedbackResponseLearner getFeedbackResponseLearner() { return this.feedbackResponseLearner; }
    public ApologyGenerator getApologyGenerator() { return this.apologyGenerator; }
    public ComplimentGenerator getComplimentGenerator() { return this.complimentGenerator; }
    public PlayerNameMemory getPlayerNameMemory() { return this.playerNameMemory; }
    public QuestionAnswerEngine getQuestionAnswerEngine() { return this.questionAnswerEngine; }
    public DialogueInterruptRecovery getDialogueInterruptRecovery() { return this.dialogueInterruptRecovery; }
    public DialogueVarietyTracker getDialogueVarietyTracker() { return this.dialogueVarietyTracker; }
    public LlmCostTracker getLlmCostTracker() { return this.llmCostTracker; }
    public LlmPromptOptimizer getLlmPromptOptimizer() { return this.llmPromptOptimizer; }
    public DialogueQueuePriority getDialogueQueuePriority() { return this.dialogueQueuePriority; }
    public DialogueTimingController getDialogueTimingControllerOrphan() { return this.dialogueTimingControllerOrphan; }
    public SequentialCommandChainer getSequentialCommandChainer() { return this.sequentialCommandChainer; }
    public RegisterAdapter getRegisterAdapter() { return this.registerAdapter; }
    public ResponseMetadataBuilder getResponseMetadataBuilder() { return this.responseMetadataBuilder; }

    public DialogueContext buildDialogueContext(dev.aicompanion.mod.entity.CompanionEntity companion, String playerMessage) {
        return buildDialogueContext(companion, playerMessage, companion == null || companion.getWorld() == null ? 0L : companion.getWorld().getTime());
    }

    public DialogueContext buildDialogueContext(dev.aicompanion.mod.entity.CompanionEntity companion, String playerMessage, long currentTick) {
        DialogueKind kind = resolveDialogueKindFromCompanion(companion);
        String summary = companion == null || companion.getBehaviorSettings() == null ? "" : companion.getBehaviorSettings().getLastDialogueContextSummary();
        long absentTicks = currentSilenceTicks(companion, currentTick);
        return new DialogueContext(
            kind,
            companion == null ? EmotionState.CALM : companion.getEmotionController().getCurrent(),
            companion == null ? 0.0F : normalizeTrust(companion.getRelationshipState().trust()),
            companion == null ? SocialStyle.ADAPTIVE : companion.getBehaviorSettings().getSocialStyle(),
            playerMessage == null ? 0 : Math.abs(playerMessage.hashCode()),
            "",
            summary,
            resolveActivityHint(companion, summary),
            resolveToneHint(summary),
            resolveWeatherHint(companion, summary),
            "",
            -1.0F,
            companion == null ? -1.0F : companion.getHealth(),
            summary.contains("combat") || summary.contains("danger_surface"),
            isNight(companion, summary),
            absentTicks
        );
    }

    public String tickDialogueSystem(dev.aicompanion.mod.entity.CompanionEntity companion, long gameTick) {
        if (gameTick % DIALOGUE_TICK_INTERVAL != 0L) {
            return "";
        }
        try {
            this.dialogueSubIntegrator.tick(companion, gameTick);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage());
        }
        DialogueContext context = buildDialogueContext(
            companion,
            companion == null ? "" : companion.getBehaviorSettings().getLastDialogueContextSummary(),
            gameTick
        );
        String response = generateCandidate(context);
        for (int offset = 1; offset <= DIVERSITY_WINDOW && isRecentDuplicate(response); offset++) {
            response = generateCandidate(withSeed(context, context.seed() + offset));
            this.diversityRerollCount++;
        }
        String finalized = finalizeResponse(companion, response, RESPONSE_TYPE_GENERATED, gameTick);
        if (!finalized.isBlank()) {
            record(finalized);
            this.generatedResponseCount++;
        }
        return finalized;
    }

    public String integrateProactiveTrigger(ProactiveDialogueTrigger trigger, CompanionEntity companion, long tick) {
        if (companion == null) {
            return "";
        }
        if (companion.getRelationshipState() != null && !companion.getRelationshipState().allowsProactiveDialogue()) {
            return "";
        }
        ProactiveDialogueTrigger resolvedTrigger = trigger == null ? this.proactiveDialogueTrigger : trigger;
        SocialStyle style = companion.getBehaviorSettings().getSocialStyle();
        this.styleIntegrator.applyStyle(style, resolvedTrigger, this.humorInjector, this.mischiefSystem, this.banterSystem);
        String response = resolvedTrigger.tick(companion, tick).orElse("");
        if (response.isBlank()) {
            return "";
        }
        EmotionState emotion = companion.getEmotionController().getCurrent();
        double priorityScore = this.dialoguePriorityQueue.adjustPriorityForEmotion(0.8D, emotion)
            * (companion.getRelationshipState() == null ? 1.0D : companion.getRelationshipState().getProactiveDialogueMultiplier())
            * this.adaptiveDialogueFrequency;
        ProactiveReportTrigger.ReportPriority priority = priorityForScore(priorityScore);
        if (this.adaptiveDialogueFrequency < MIN_ADAPTIVE_DIALOGUE_FREQUENCY + 0.05D) {
            return "";
        }
        if (this.dialogueCooldownManager.overrideCooldown(RESPONSE_TYPE_PROACTIVE, priority)
            || this.dialogueCooldownManager.canSpeak(RESPONSE_TYPE_PROACTIVE, tick, emotion, style)) {
            this.dialoguePriorityQueue.enqueue(response, priority, tick);
        }
        return response;
    }

    public String integrateHumor(HumorInjector humor, String response, EmotionState emotion, SocialStyle style, long tick) {
        HumorInjector resolvedHumor = humor == null ? this.humorInjector : humor;
        if (resolvedHumor == null) {
            return response == null ? "" : response;
        }
        this.styleIntegrator.applyStyle(style, null, resolvedHumor, this.mischiefSystem, this.banterSystem);
        return resolvedHumor.inject(response, emotion, style, 0, this.conversationStateMachine.getResponseStrategy(this.conversationStateMachine.currentState()), tick);
    }

    public String integrateMischief(MischiefSystem mischief, CompanionEntity companion, long tick) {
        if (companion == null) {
            return "";
        }
        if (companion.getRelationshipState() != null && companion.getRelationshipState().getHumorLevel() <= 0) {
            return "";
        }
        MischiefSystem resolvedMischief = mischief == null ? this.mischiefSystem : mischief;
        SocialStyle style = companion.getBehaviorSettings().getSocialStyle();
        this.styleIntegrator.applyStyle(style, null, this.humorInjector, resolvedMischief, this.banterSystem);
        String response = resolvedMischief.tick(companion, tick).orElse("");
        if (!response.isBlank() && this.dialogueCooldownManager.canSpeak(RESPONSE_TYPE_MISCHIEF, tick, companion.getEmotionController().getCurrent(), style)) {
            if (this.adaptiveDialogueFrequency < 0.55D) {
                return "";
            }
            this.dialoguePriorityQueue.enqueue(response, ProactiveReportTrigger.ReportPriority.MEDIUM, tick);
        }
        return response;
    }

    public String integrateBanter(BanterSystem banter, CompanionEntity companion, long tick) {
        if (companion == null) {
            return "";
        }
        if (companion.getRelationshipState() != null && companion.getRelationshipState().getHumorLevel() <= 0) {
            return "";
        }
        BanterSystem resolvedBanter = banter == null ? this.banterSystem : banter;
        SocialStyle style = companion.getBehaviorSettings().getSocialStyle();
        this.styleIntegrator.applyStyle(style, null, this.humorInjector, this.mischiefSystem, resolvedBanter);
        String response = resolvedBanter.tick(companion, tick).orElse("");
        if (!response.isBlank() && this.dialogueCooldownManager.canSpeak(RESPONSE_TYPE_BANTER, tick, companion.getEmotionController().getCurrent(), style)) {
            if (this.adaptiveDialogueFrequency < 0.45D) {
                return "";
            }
            this.dialoguePriorityQueue.enqueue(response, ProactiveReportTrigger.ReportPriority.LOW, tick);
        }
        return response;
    }

    public VoiceReplyRequest integrateVoiceEmotion(EmotionVoiceModifier modifier, VoiceReplyRequest request, EmotionState emotion) {
        if (modifier == null || request == null) {
            return request;
        }
        EmotionState resolvedEmotion = emotion == null ? request.emotionState() : emotion;
        SocialStyle style = request.companion() == null
            ? SocialStyle.ADAPTIVE
            : request.companion().getBehaviorSettings().getSocialStyle();
        VoiceReplyRequest adjusted = modifier.modify(
            request,
            resolvedEmotion,
            request.companion() == null ? 0.3D : request.companion().getEmotionController().getIntensity()
        );
        adjusted = modifier.adjustForStyle(adjusted, style);
        adjusted = modifier.adjustForConversationState(adjusted, this.conversationStateMachine.currentState(), style);
        if (isCombatVoiceRequest(adjusted)) {
            adjusted = modifier.overrideForCombat(adjusted);
        }
        return modifier.applyVolumeMode(adjusted, adjusted.emotionState());
    }

    public String integrateTeaching(TeachingAcknowledger acknowledger, String playerMessage, EmotionState emotion, SocialStyle style) {
        TeachingAcknowledger resolved = acknowledger == null ? this.teachingAcknowledger : acknowledger;
        if (resolved == null || !resolved.detectTeaching(playerMessage)) {
            return "";
        }
        String topic = resolved.parseTeachingTopic(playerMessage);
        String content = resolved.parseTeachingContent(playerMessage, topic);
        if (content.isBlank()) {
            return resolved.requestTeaching(topic);
        }
        String acknowledged = resolved.generateAcknowledgment(topic, style);
        String styled = resolved.getStyledLearningResponse(style, topic);
        String emotional = resolved.getEmotionalLearningResponse(emotion, topic);
        return joinNonBlank(acknowledged, styled.equals(acknowledged) ? "" : styled, emotional.equals(acknowledged) ? "" : emotional);
    }

    public String integrateTeachingApplication(TeachingApplicator applicator, CompanionEntity companion, String situation) {
        TeachingApplicator resolved = applicator == null ? this.teachingApplicator : applicator;
        if (resolved == null || companion == null) {
            return "";
        }
        resolved.bind(companion);
        String normalizedSituation = situation == null ? "" : situation.trim().toLowerCase(java.util.Locale.ROOT);
        Optional<String> applied = resolved.applyForSituation(normalizedSituation);
        if (applied.isEmpty()) {
            return resolved.generateQuestion(normalizedSituation).orElse("");
        }
        return joinNonBlank(applied.get(), resolved.reportApplication(normalizedSituation));
    }

    public String tickDialoguePipeline(CompanionEntity companion, long currentTick) {
        if (companion == null) {
            return "";
        }
        EmotionState emotion = companion.getEmotionController().getCurrent();
        SocialStyle style = companion.getBehaviorSettings().getSocialStyle();
        updateConversationState(companion, emotion, style, currentTick);
        enqueueInterruptIfNeeded(companion, emotion, style, currentTick);
        integrateProactiveTrigger(null, companion, currentTick);
        integrateMischief(this.mischiefSystem, companion, currentTick);
        integrateBanter(this.banterSystem, companion, currentTick);
        this.dialoguePriorityQueue.expireOldMessages(currentTick);
        String queued = this.dialoguePriorityQueue.dequeue();
        if (!queued.isBlank()) {
            return finalizeResponse(companion, queued, detectResponseType(queued), currentTick);
        }
        return tickDialogueSystem(companion, currentTick);
    }

    /**
     * Process player message through praise/criticism/topic detectors and
     * return an appropriate emotional response, or empty if none applies.
     */
    public String processPlayerFeedback(CompanionEntity companion, String playerMessage, long currentTick) {
        if (companion == null || playerMessage == null || playerMessage.isBlank()) {
            return "";
        }
        EmotionState emotion = companion.getEmotionController().getCurrent();
        SocialStyle style = companion.getBehaviorSettings().getSocialStyle();
        int trust = companion.getRelationshipState() == null ? 0 : companion.getRelationshipState().trust();

        // --- Topic tracking ---
        try {
            this.topicTracker.updateTopic(playerMessage);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage());
        }

        // --- Conversation history ---
        try {
            UUID ownerUuid = companion.getOwnerUuid() != null ? companion.getOwnerUuid() : new UUID(0L, 0L);
            this.conversationHistory.recordExchange(ownerUuid, playerMessage, "", currentTick);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage());
        }

        // --- Event logging ---
        try {
            this.dialogueEventLogger.logEvent(DialogueEventLogger.LOG_EVENT_CHAT, playerMessage, currentTick);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage());
        }

        // --- Praise detection ---
        try {
            if (PraiseDetector.isPraise(playerMessage)) {
                EmotionState newEmotion = PraiseDetector.onPraiseDetected(emotion);
                companion.getEmotionController().requestTransition(newEmotion, "praise_detected");
                String response = PraiseDetector.getPraiseResponse(style);
                if (!response.isBlank()) {
                    return finalizeResponse(companion, response, "dialogue.praise", currentTick);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage());
        }

        // --- Criticism detection ---
        try {
            if (CriticismDetector.isCriticism(playerMessage)) {
                EmotionState newEmotion = CriticismDetector.onCriticismDetected(emotion, trust);
                companion.getEmotionController().requestTransition(newEmotion, "criticism_detected");
                String response = CriticismDetector.getCriticismResponse(style, trust);
                if (!response.isBlank()) {
                    return finalizeResponse(companion, response, "dialogue.criticism", currentTick);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage());
        }

        return "";
    }

    public DialogueEventLogger getDialogueEventLogger() {
        return this.dialogueEventLogger;
    }

    public PlayerConversationHistory getConversationHistory() {
        return this.conversationHistory;
    }

    public TopicTracker getTopicTracker() {
        return this.topicTracker;
    }

    public DialogueThrottle getDialogueThrottle() {
        return this.dialogueThrottle;
    }

    private void record(String response) {
        this.history.addLast(response);
        while (this.history.size() > MAX_DIALOGUE_HISTORY) {
            this.history.removeFirst();
        }
    }

    private String generateCandidate(DialogueContext ctx) {
        if (ctx != null) {
            this.styleIntegrator.applyStyle(ctx.socialStyle(), this.proactiveDialogueTrigger, this.humorInjector, this.mischiefSystem, this.banterSystem);
        }
        String baseResponse = ctx == null
            ? this.greetingGenerator.getMorningGreeting()
            : switch (ctx.kind()) {
                case GREETING -> greetingForContext(ctx);
                case SUCCESS -> successForContext(ctx);
                case DANGER -> dangerForContext(ctx);
                case DISCOVERY -> discoveryForContext(ctx);
            };
        return decorateResponse(baseResponse, ctx);
    }

    private boolean isRecentDuplicate(String response) {
        int count = 0;
        java.util.Iterator<String> it = this.history.descendingIterator();
        while (it.hasNext() && count < DIVERSITY_WINDOW) {
            if (response.equals(it.next())) {
                return true;
            }
            count++;
        }
        return false;
    }

    static String decorateResponseForTest(String baseResponse, DialogueContext ctx) {
        return decorateResponse(baseResponse, ctx);
    }

    private String greetingForContext(DialogueContext ctx) {
        if (ctx == null) {
            return this.greetingGenerator.getMorningGreeting();
        }
        GreetingContextClassifier.GreetingContext greetingContext = GreetingContextClassifier.classify(
            ctx.night() ? 15000L : 3000L,
            ctx.recentCombat(),
            ctx.absentTicks() >= GreetingGenerator.LONG_ABSENCE_TICKS
        );
        String baseGreeting = switch (greetingContext) {
            case POST_COMBAT -> this.greetingGenerator.getPostCombatGreeting();
            case LONG_ABSENCE -> this.greetingGenerator.getLongAbsenceGreeting(ctx.absentTicks());
            case EVENING -> this.greetingGenerator.getEveningGreeting() + "|" + this.situationalDialogue.getNightDialogue(ctx.seed());
            case MORNING -> this.greetingGenerator.getMorningGreeting();
            case GENERAL -> ctx.night()
                ? this.greetingGenerator.getEveningGreeting() + "|" + this.situationalDialogue.getNightDialogue(ctx.seed())
                : this.greetingGenerator.getMorningGreeting();
        };
        String banter = this.banterSystem.composeContextualBanter(
            ctx.emotionState(),
            ctx.socialStyle(),
            "greet",
            ctx.weatherHint(),
            ctx.recentCombat(),
            ctx.night(),
            ctx.absentTicks(),
            ctx.seed()
        );
        return joinNonBlank(baseGreeting, banter);
    }

    private String dangerForContext(DialogueContext ctx) {
        if (ctx == null) {
            return this.responseVariant.getDangerVariant(0);
        }
        String combatLine = this.combatDialogue.getCombatLine(
            ctx.recentCombat() ? CombatDialogue.CombatPhase.END : CombatDialogue.CombatPhase.MID,
            ctx.seed()
        );
        String situational = this.situationalDialogue.getCombatSituationalLine(
            ctx.trustLevel() >= 0.7F ? SituationalDialogue.CombatSituation.KILL_CONFIRM : SituationalDialogue.CombatSituation.OUTNUMBERED,
            ctx.seed()
        );
        return joinNonBlank(
            this.responseVariant.getDangerVariant(ctx.seed()),
            combatLine,
            situational,
            this.failureResponseVariator.getFailureResponse(
                "combat",
                ctx.emotionState(),
                ctx.socialStyle(),
                relationshipToneCode(ctx.trustLevel()),
                trustPercentToScore(ctx.trustLevel())
            ),
            this.banterSystem.composeContextualBanter(
                ctx.emotionState(),
                ctx.socialStyle(),
                "combat",
                ctx.weatherHint(),
                true,
                ctx.night(),
                ctx.seed(),
                ctx.seed()
            ),
            weatherStatus(ctx),
            playerCareStatus(ctx)
        );
    }

    private String successForContext(DialogueContext ctx) {
        if (ctx == null) {
            return this.responseVariant.getSuccessVariant(0);
        }
        String situational = switch (ctx.activityHint()) {
            case "mining" -> this.situationalDialogue.getMiningDialogue(SituationalDialogue.MiningEvent.PROGRESS, ctx.seed());
            case "building" -> this.situationalDialogue.getBuildingDialogue(SituationalDialogue.BuildingEvent.PROGRESS, ctx.seed());
            default -> "";
        };
        String successVariant = this.successResponseVariator.getSuccessResponse(ctx.activityHint(), ctx.emotionState(), ctx.socialStyle());
        String banter = this.banterSystem.composeContextualBanter(
            ctx.emotionState(),
            ctx.socialStyle(),
            ctx.activityHint(),
            ctx.weatherHint(),
            ctx.recentCombat(),
            ctx.night(),
            ctx.seed(),
            ctx.seed()
        );
        String mischief = this.mischiefSystem.checkExaggeration("success:" + ctx.activityHint()).orElse("");
        return joinNonBlank(
            this.responseVariant.getSuccessVariant(ctx.seed()),
            successVariant,
            situational,
            banter,
            mischief,
            preciseStatus(ctx),
            weatherStatus(ctx)
        );
    }

    private String discoveryForContext(DialogueContext ctx) {
        if (ctx != null && ctx.night()) {
            return joinNonBlank(
                this.situationalDialogue.getNightDialogue(ctx.seed()),
                this.responseVariant.getDiscoveryVariant(ctx.seed()),
                this.situationalDialogue.getExplorationDialogue(SituationalDialogue.ExploreEvent.NEW_BIOME, ctx.seed()),
                weatherStatus(ctx)
            );
        }
        if (ctx == null) {
            return this.responseVariant.getDiscoveryVariant(0);
        }
        return joinNonBlank(
            this.responseVariant.getDiscoveryVariant(ctx.seed()),
            this.situationalDialogue.getExplorationDialogue(SituationalDialogue.ExploreEvent.STRUCTURE_FOUND, ctx.seed()),
            this.monologueGenerator.generateMonologue(ctx.emotionState(), ctx.socialStyle(), "explore"),
            this.banterSystem.composeContextualBanter(
                ctx.emotionState(),
                ctx.socialStyle(),
                "explore",
                ctx.weatherHint(),
                ctx.recentCombat(),
                ctx.night(),
                ctx.seed(),
                ctx.seed()
            ),
            weatherStatus(ctx)
        );
    }

    private static String decorateResponse(String baseResponse, DialogueContext ctx) {
        if (ctx == null) {
            return baseResponse;
        }
        List<String> components = new ArrayList<>();
        if (baseResponse != null && !baseResponse.isBlank()) {
            components.add(baseResponse);
        }
        if (ctx.trustLevel() > 0.0F) {
            components.add(new RelationshipDialogue().getRelationshipLine(normalizeTrust(ctx.trustLevel()), ctx.seed()));
        }
        if (ctx.relationshipMilestone() != null && !ctx.relationshipMilestone().isBlank()) {
            components.add(ctx.relationshipMilestone());
        }
        if (ctx.playerContextStatus() != null && !ctx.playerContextStatus().isBlank()) {
            components.add(ctx.playerContextStatus());
        }
        if (ctx.toneHint() != null && !ctx.toneHint().isBlank()) {
            components.add(ctx.toneHint());
        }
        if (ctx.emotionState() != null) {
            components.add(EmotionToneMapper.mapToToneCode(ctx.emotionState().name()));
        }
        if (ctx.failedAction() != null && !ctx.failedAction().isBlank()) {
            components.add(new AlternativeSuggester().suggestAlternative(ctx.failedAction()));
        }
        return String.join("|", components);
    }

    private String playerCareStatus(DialogueContext ctx) {
        if (ctx == null || ctx.playerHealthRatio() < 0.0F) {
            return "";
        }
        return this.playerCareDialogue.checkPlayerHealth(ctx.playerHealthRatio());
    }

    private String preciseStatus(DialogueContext ctx) {
        if (ctx == null) {
            return "";
        }
        List<String> statuses = new ArrayList<>();
        if (ctx.companionHealth() >= 0.0F) {
            statuses.add(this.preciseAnswerGenerator.generateStatAnswer("companion_health", ctx.companionHealth()));
        }
        if (ctx.playerHealthRatio() >= 0.0F) {
            statuses.add(this.preciseAnswerGenerator.generateStatAnswer("player_health_ratio", ctx.playerHealthRatio()));
        }
        return String.join("|", statuses);
    }

    private String weatherStatus(DialogueContext ctx) {
        if (ctx == null || ctx.weatherHint() == null || ctx.weatherHint().isBlank()) {
            return "";
        }
        return this.situationalDialogue.getWeatherDialogue(ctx.weatherHint(), ctx.seed());
    }

    private static String joinNonBlank(String... parts) {
        List<String> filtered = new ArrayList<>();
        for (String part : parts) {
            if (part != null && !part.isBlank()) {
                filtered.add(part);
            }
        }
        return String.join("|", filtered);
    }

    private static DialogueContext withSeed(DialogueContext ctx, int seed) {
        return new DialogueContext(
            ctx.kind(),
            ctx.emotionState(),
            normalizeTrust(ctx.trustLevel()),
            ctx.socialStyle(),
            seed,
            ctx.relationshipMilestone(),
            ctx.playerContextStatus(),
            ctx.activityHint(),
            ctx.toneHint(),
            ctx.weatherHint(),
            ctx.failedAction(),
            ctx.playerHealthRatio(),
            ctx.companionHealth(),
            ctx.recentCombat(),
            ctx.night(),
            ctx.absentTicks()
        );
    }

    private static float normalizeTrust(float trustLevel) {
        if (trustLevel <= 0.0F) {
            return 0.0F;
        }
        if (trustLevel <= 1.0F) {
            return trustLevel;
        }
        return Math.min(1.0F, trustLevel / 100.0F);
    }

    private String finalizeResponse(CompanionEntity companion, String response, String responseType, long currentTick) {
        if (companion == null || response == null || response.isBlank()) {
            return response == null ? "" : response;
        }
        if (RESPONSE_TYPE_GENERATED.equals(responseType) && currentSilenceTicks(companion, currentTick) >= LONG_SILENCE_TICKS && this.adaptiveDialogueFrequency < 0.5D) {
            return "";
        }

        // --- Global throttle check ---
        try {
            boolean inCombat = companion.getBehaviorSettings() != null
                && companion.getBehaviorSettings().getLastDialogueContextSummary().contains("combat");
            if (!this.dialogueThrottle.canSpeak(currentTick, inCombat)) {
                return "";
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage());
        }

        EmotionState emotion = companion.getEmotionController().getCurrent();
        SocialStyle style = companion.getBehaviorSettings().getSocialStyle();
        String humorApplied = integrateHumor(this.humorInjector, response, emotion, style, currentTick);
        String emotionAdjusted = this.responseLengthAdapter.adaptLengthForEmotion(humorApplied, emotion);
        String finalResponse = this.responseLengthAdapter.adaptLength(emotionAdjusted, style);
        if (finalResponse.isBlank()) {
            return "";
        }
        if (RESPONSE_TYPE_GENERATED.equals(responseType)
            && !this.dialogueCooldownManager.canSpeak(responseType, currentTick, emotion, style)) {
            return "";
        }
        if (!RESPONSE_TYPE_GENERATED.equals(responseType)) {
            record(finalResponse);
        }

        // --- Record throttle + event log + conversation history ---
        try {
            this.dialogueThrottle.recordSpeak(currentTick);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage());
        }
        try {
            this.dialogueEventLogger.logEvent(responseType, finalResponse, currentTick);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage());
        }
        try {
            UUID ownerUuid = companion.getOwnerUuid() != null ? companion.getOwnerUuid() : new UUID(0L, 0L);
            this.conversationHistory.recordExchange(ownerUuid, "", finalResponse, currentTick);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[DialogueIntegrator] {}", e.getMessage());
        }

        companion.getBehaviorSettings().setLastDialogueReply(finalResponse);
        companion.getBehaviorSettings().setLastDialogueContextSummary(buildPipelineContextSummary(responseType, emotion, style));
        this.lastPipelineSpeechTick = currentTick;
        return finalResponse;
    }

    private void updateConversationState(CompanionEntity companion, EmotionState emotion, SocialStyle style, long currentTick) {
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        this.conversationStateMachine.onEmotionChange(this.lastPipelineEmotion, resolvedEmotion);
        this.lastPipelineEmotion = resolvedEmotion;
        long lastCommandTick = companion.getBehaviorSettings().getLastPlayerCommandTick();
        long lastInteractionTick = Math.max(lastCommandTick, this.lastPipelineSpeechTick);
        long silenceThreshold = this.conversationStateMachine.adjustSilenceThreshold(
            ConversationStateMachine.DEFAULT_SILENCE_THRESHOLD_TICKS,
            style
        );
        if (lastCommandTick != Long.MIN_VALUE && currentTick - lastCommandTick <= INTERRUPT_RESPONSE_WINDOW_TICKS) {
            this.conversationStateMachine.transition(ConversationStateMachine.ConversationEvent.PLAYER_SPEAK);
            this.adaptiveDialogueFrequency = clampAdaptiveDialogueFrequency(this.adaptiveDialogueFrequency * FREQUENCY_BOOST);
        } else if (lastInteractionTick != Long.MIN_VALUE && currentTick - lastInteractionTick >= silenceThreshold) {
            this.conversationStateMachine.transition(ConversationStateMachine.ConversationEvent.SILENCE);
            if (currentTick - lastInteractionTick >= LONG_SILENCE_TICKS) {
                this.adaptiveDialogueFrequency = clampAdaptiveDialogueFrequency(this.adaptiveDialogueFrequency * FREQUENCY_DECAY);
            }
        }
        this.conversationStateMachine.adjustStateForStyle(style);
    }

    private long currentSilenceTicks(CompanionEntity companion, long currentTick) {
        if (companion == null) {
            return 0L;
        }
        long lastCommandTick = companion.getBehaviorSettings().getLastPlayerCommandTick();
        long lastInteractionTick = Math.max(lastCommandTick, this.lastPipelineSpeechTick);
        if (lastInteractionTick == Long.MIN_VALUE || currentTick < lastInteractionTick) {
            return 0L;
        }
        return currentTick - lastInteractionTick;
    }

    private double clampAdaptiveDialogueFrequency(double value) {
        return Math.max(MIN_ADAPTIVE_DIALOGUE_FREQUENCY, Math.min(MAX_ADAPTIVE_DIALOGUE_FREQUENCY, value));
    }

    private void enqueueInterruptIfNeeded(CompanionEntity companion, EmotionState emotion, SocialStyle style, long currentTick) {
        long lastCommandTick = companion.getBehaviorSettings().getLastPlayerCommandTick();
        if (lastCommandTick == Long.MIN_VALUE || currentTick - lastCommandTick > INTERRUPT_RESPONSE_WINDOW_TICKS) {
            return;
        }
        String lastReply = companion.getBehaviorSettings().getLastDialogueReply();
        if (lastReply.isBlank()) {
            return;
        }
        ConversationStateMachine.ConversationState currentState = this.conversationStateMachine.currentState();
        if (currentState == ConversationStateMachine.ConversationState.IDLE) {
            return;
        }
        this.conversationInterruptHandler.handleInterrupt(lastReply, currentState, currentTick);
        String interrupt = buildCommandAcknowledgement(companion, emotion, style);
        if (interrupt.isBlank()) {
            return;
        }
        if (this.dialogueCooldownManager.overrideCooldown(RESPONSE_TYPE_INTERRUPT, ProactiveReportTrigger.ReportPriority.HIGH)
            || this.dialogueCooldownManager.canSpeak(RESPONSE_TYPE_INTERRUPT, currentTick, emotion, style)) {
            this.dialoguePriorityQueue.enqueue(interrupt, ProactiveReportTrigger.ReportPriority.HIGH, currentTick);
        }
    }

    private String buildCommandAcknowledgement(CompanionEntity companion, EmotionState emotion, SocialStyle style) {
        if (companion == null) {
            return this.conversationInterruptHandler.handleInterrupt(emotion, style);
        }
        int trust = companion.getRelationshipState() == null ? 0 : companion.getRelationshipState().trust();
        String key = companion.getRelationshipState() == null
            ? "command_acknowledge"
            : companion.getRelationshipState().commandAcknowledgementKey();
        String fallback = companion.getRelationshipState() == null
            ? "dialogue:command:acknowledge"
            : "dialogue:command:acknowledge:" + companion.getRelationshipState().dialogueToneCode();
        String reply = ResponseTemplateLoader.getWithRelation(key, fallback, trust);
        return ResponseTemplateLoader.getWithEmotion(key, reply, emotion);
    }

    private String buildPipelineContextSummary(String responseType, EmotionState emotion, SocialStyle style) {
        return "dialogue:pipeline:type="
            + sanitizeValue(responseType)
            + "|state="
            + sanitizeValue(this.conversationStateMachine.currentState().name())
            + "|emotion="
            + sanitizeValue((emotion == null ? EmotionState.CALM : emotion).name())
            + "|style="
            + sanitizeValue((style == null ? SocialStyle.ADAPTIVE : style).name());
    }

    private String detectResponseType(String response) {
        String normalized = response == null ? "" : response.toLowerCase(java.util.Locale.ROOT);
        if (normalized.contains("interrupt")) {
            return RESPONSE_TYPE_INTERRUPT;
        }
        if (normalized.contains("mischief")) {
            return RESPONSE_TYPE_MISCHIEF;
        }
        if (normalized.contains("banter")) {
            return RESPONSE_TYPE_BANTER;
        }
        if (normalized.contains("proactive")) {
            return RESPONSE_TYPE_PROACTIVE;
        }
        return RESPONSE_TYPE_GENERATED;
    }

    private ProactiveReportTrigger.ReportPriority priorityForScore(double score) {
        if (score >= 0.95D) {
            return ProactiveReportTrigger.ReportPriority.CRITICAL;
        }
        if (score >= 0.8D) {
            return ProactiveReportTrigger.ReportPriority.HIGH;
        }
        if (score >= 0.6D) {
            return ProactiveReportTrigger.ReportPriority.MEDIUM;
        }
        return ProactiveReportTrigger.ReportPriority.LOW;
    }

    private boolean isCombatVoiceRequest(VoiceReplyRequest request) {
        if (request == null || request.text() == null) {
            return false;
        }
        String text = request.text().toLowerCase(java.util.Locale.ROOT);
        return text.contains("dialogue:combat:") || text.contains("voice:combat:");
    }

    private String sanitizeValue(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        return value.trim().toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
    }

    private static String relationshipToneCode(float trustLevel) {
        if (trustLevel >= 0.8F) {
            return "intimate";
        }
        if (trustLevel >= 0.6F) {
            return "casual";
        }
        return "formal";
    }

    private static int trustPercentToScore(float trustLevel) {
        return Math.max(0, Math.min(100, (int) Math.round(trustLevel * 100.0D)));
    }

    private static DialogueKind resolveDialogueKindFromCompanion(CompanionEntity companion) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return DialogueKind.SUCCESS;
        }
        String summary = companion.getBehaviorSettings().getLastDialogueContextSummary();
        if (summary.contains("observation:danger_surface:")
            || summary.contains("observation:movement_hazard:")
            || summary.contains("observation:forecast:danger")
            || summary.contains("observation:forecast:critical")
            || summary.contains("learning:autonomy:") && summary.contains(":pressure=")) {
            return DialogueKind.DANGER;
        }
        if (summary.contains("discovery:")
            || summary.contains("observation:scan_area:")
            || summary.contains("observation:inspect_target:")
            || summary.contains("observation:report:type=forecast")
            || summary.contains("observation:inventory_report:")) {
            return DialogueKind.DISCOVERY;
        }
        return DialogueKind.SUCCESS;
    }

    private static String resolveActivityHint(CompanionEntity companion, String summary) {
        String lowerSummary = summary == null ? "" : summary.toLowerCase(java.util.Locale.ROOT);
        if (lowerSummary.contains("inventory_report")) {
            return "inventory";
        }
        if (lowerSummary.contains("scan_area") || lowerSummary.contains("inspect_target")) {
            return "explore";
        }
        if (lowerSummary.contains("danger_surface") || lowerSummary.contains("movement_hazard")) {
            return "combat";
        }
        if (companion == null || companion.getBehaviorSettings() == null) {
            return "";
        }
        return switch (companion.getBehaviorSettings().getCurrentDirective()) {
            case BUILD_STRUCTURE -> "building";
            case DIG_TERRAIN -> "mining";
            case OBSERVE_WORLD -> "explore";
            default -> "";
        };
    }

    private static String resolveToneHint(String summary) {
        if (summary == null || summary.isBlank()) {
            return "";
        }
        if (summary.contains("channel=alert") || summary.contains("danger_surface") || summary.contains("forecast:critical")) {
            return "dialogue:tone:urgent";
        }
        if (summary.contains("discovery:") || summary.contains("scan_area") || summary.contains("inspect_target")) {
            return "dialogue:tone:curious";
        }
        if (summary.contains("learning:")) {
            return "dialogue:tone:thoughtful";
        }
        return "";
    }

    private static String resolveWeatherHint(CompanionEntity companion, String summary) {
        String parsed = extractSummaryToken(summary, "weather=");
        if (!parsed.isBlank()) {
            return parsed;
        }
        if (companion == null || companion.getPerceptionSnapshot() == null) {
            return "";
        }
        return companion.getPerceptionSnapshot().weather();
    }

    private static boolean isNight(CompanionEntity companion, String summary) {
        if (summary != null && summary.contains("phase=night")) {
            return true;
        }
        if (companion == null || companion.getWorld() == null) {
            return false;
        }
        long timeOfDay = Math.floorMod(companion.getWorld().getTimeOfDay(), 24000L);
        return timeOfDay >= 13000L;
    }

    private static String extractSummaryToken(String summary, String token) {
        if (summary == null || token == null || token.isBlank()) {
            return "";
        }
        int index = summary.indexOf(token);
        if (index < 0) {
            return "";
        }
        int start = index + token.length();
        int pipe = summary.indexOf('|', start);
        int colon = summary.indexOf(':', start);
        int end = pipe < 0 ? colon : colon < 0 ? pipe : Math.min(pipe, colon);
        String raw = end < 0 ? summary.substring(start) : summary.substring(start, end);
        return raw.trim();
    }

    public record DialogueContext(
        DialogueKind kind,
        EmotionState emotionState,
        float trustLevel,
        SocialStyle socialStyle,
        int seed,
        String relationshipMilestone,
        String playerContextStatus,
        String activityHint,
        String toneHint,
        String weatherHint,
        String failedAction,
        float playerHealthRatio,
        float companionHealth,
        boolean recentCombat,
        boolean night,
        long absentTicks
    ) {
        public DialogueContext(DialogueKind kind, EmotionState emotionState, float trustLevel, int seed) {
            this(kind, emotionState, trustLevel, SocialStyle.ADAPTIVE, seed);
        }

        public DialogueContext(DialogueKind kind, EmotionState emotionState, float trustLevel, SocialStyle socialStyle, int seed) {
            this(kind, emotionState, trustLevel, socialStyle, seed, "", "", "", "", "", "", -1.0F, -1.0F, false, false, 0L);
        }

        public DialogueContext(DialogueKind kind, EmotionState emotionState, float trustLevel, int seed, String toneHint) {
            this(kind, emotionState, trustLevel, SocialStyle.ADAPTIVE, seed, "", "", "", toneHint, "", "", -1.0F, -1.0F, false, false, 0L);
        }

        public DialogueContext(
            DialogueKind kind,
            EmotionState emotionState,
            float trustLevel,
            int seed,
            String relationshipMilestone,
            String playerContextStatus,
            String activityHint,
            String toneHint,
            String weatherHint,
            String failedAction,
            float playerHealthRatio,
            float companionHealth,
            boolean recentCombat,
            boolean night,
            long absentTicks
        ) {
            this(
                kind,
                emotionState,
                trustLevel,
                SocialStyle.ADAPTIVE,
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

        public DialogueContext(
            DialogueKind kind,
            EmotionState emotionState,
            float trustLevel,
            int seed,
            String relationshipMilestone,
            String toneHint
        ) {
            this(kind, emotionState, trustLevel, SocialStyle.ADAPTIVE, seed, relationshipMilestone, "", "", toneHint, "", "", -1.0F, -1.0F, false, false, 0L);
        }

        public DialogueContext(
            DialogueKind kind,
            EmotionState emotionState,
            float trustLevel,
            int seed,
            String relationshipMilestone,
            String playerContextStatus,
            String activityHint,
            String toneHint,
            boolean recentCombat,
            boolean night,
            long absentTicks
        ) {
            this(kind, emotionState, trustLevel, SocialStyle.ADAPTIVE, seed, relationshipMilestone, playerContextStatus, activityHint, toneHint, "", "", -1.0F, -1.0F, recentCombat, night, absentTicks);
        }
    }

    public enum DialogueKind {
        GREETING,
        SUCCESS,
        DANGER,
        DISCOVERY
    }
}
