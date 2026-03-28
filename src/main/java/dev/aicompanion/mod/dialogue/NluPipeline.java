package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.dialogue.context.ClarificationGenerator;
import dev.aicompanion.mod.dialogue.context.ContextConfidenceScorer;
import dev.aicompanion.mod.dialogue.context.ConversationReferenceResolver;
import dev.aicompanion.mod.dialogue.context.ImplicitIntentInferrer;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import dev.aicompanion.mod.AiCompanionMod;

public final class NluPipeline {
    static final long MAX_PARSE_TIME_MS = 100L;
    static final int NLU_V2_PIPELINE_VERSION = 2;

    private final IntentResolver intentResolver = new IntentResolver();
    private final ContextConfidenceScorer confidenceScorer = new ContextConfidenceScorer();
    private final ClarificationGenerator clarificationGenerator = new ClarificationGenerator();
    private final ImplicitIntentInferrer implicitIntentInferrer = new ImplicitIntentInferrer();
    private final ConversationReferenceResolver referenceResolver = new ConversationReferenceResolver();
    private final ConversationRepairHandler repairHandler = new ConversationRepairHandler();
    private final AbbreviationExpander abbreviationExpander = new AbbreviationExpander();
    private final CommandConfirmationGenerator confirmationGenerator = new CommandConfirmationGenerator();
    private final UndoRedoDetector undoRedoDetector = new UndoRedoDetector();
    private final CommandModifierExtractor commandModifierExtractor = new CommandModifierExtractor();
    private final KoreanTextNormalizer textNormalizer = new KoreanTextNormalizer();
    private final NluContextWindowManager contextWindowManager = new NluContextWindowManager();
    private final CommandCompletionSuggester completionSuggester = new CommandCompletionSuggester();
    private final ProfanityFilter profanityFilter = new ProfanityFilter();
    private final RepeatCommandDetector repeatCommandDetector = new RepeatCommandDetector();
    private final TopicTracker topicTracker = new TopicTracker();
    private final PlayerConversationHistory conversationHistory = new PlayerConversationHistory();
    private final DialogueEventLogger eventLogger = new DialogueEventLogger();
    private final NegationParser negationParser = new NegationParser();
    private final QuantityParser quantityParser = new QuantityParser();
    private long contextTickCounter;

    public PipelineResult process(String input) {
        long startedAt = System.currentTimeMillis();
        IntentResolver.ResolvedIntent result = this.intentResolver.resolveIntent(this.textNormalizer.normalize(input));
        long elapsed = System.currentTimeMillis() - startedAt;
        return new PipelineResult(result, elapsed, elapsed <= MAX_PARSE_TIME_MS);
    }

    public PipelineV2Result processMessageV2(String playerMessage, CompanionEntity companion) {
        String normalizedInput = this.textNormalizer.normalize(playerMessage);

        // --- Pre-processing: profanity filter ---
        String profanityStatus = "";
        try {
            profanityStatus = this.profanityFilter.filterProfanity(normalizedInput);
            if (!profanityStatus.isEmpty()) {
                normalizedInput = this.profanityFilter.sanitize(normalizedInput);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[NluPipeline] Swallowed exception", e); // profanity filter failure is non-fatal
        }

        String expandedMessage = this.abbreviationExpander.expand(normalizedInput);
        String previousContext = this.contextWindowManager.getLatestMessage();
        String repairCode = this.repairHandler.detectRepair(expandedMessage);
        String normalizedMessage = repairCode.isEmpty()
            ? expandedMessage
            : this.repairHandler.reinterpretAfterRepair(expandedMessage, previousContext);
        this.contextTickCounter += 20L;
        this.contextWindowManager.updateWindow(normalizedMessage, this.contextTickCounter);

        // --- Sentence analysis ---
        boolean isQuestion = false;
        try {
            isQuestion = QuestionDetector.isQuestion(normalizedMessage);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[NluPipeline] Swallowed exception", e); // question detection failure is non-fatal
        }

        String negationCode = "";
        try {
            negationCode = NegationDetector.detectNegation(normalizedMessage);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[NluPipeline] Swallowed exception", e); // negation detection failure is non-fatal
        }

        UrgencyLevel urgencyLevel = UrgencyLevel.NORMAL;
        try {
            urgencyLevel = UrgencyLevelDetector.detect(normalizedMessage);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[NluPipeline] Swallowed exception", e); // urgency detection failure is non-fatal
        }

        SentenceType sentenceType = SentenceType.DECLARATIVE;
        try {
            sentenceType = SentenceTypeDetector.detect(normalizedMessage);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[NluPipeline] Swallowed exception", e); // sentence type detection failure is non-fatal
        }

        // --- Praise / Criticism detection ---
        String praiseCode = "";
        String criticismCode = "";
        try {
            praiseCode = PraiseDetector.classifyPraise(normalizedMessage);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[NluPipeline] Swallowed exception", e); // praise detection failure is non-fatal
        }
        try {
            criticismCode = CriticismDetector.classifyCriticism(normalizedMessage);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[NluPipeline] Swallowed exception", e); // criticism detection failure is non-fatal
        }

        // --- Repeat command tracking ---
        boolean isRepeat = false;
        try {
            this.repeatCommandDetector.record(normalizedMessage);
            isRepeat = this.repeatCommandDetector.isRepeated();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[NluPipeline] Swallowed exception", e); // repeat detection failure is non-fatal
        }

        // --- Topic tracking ---
        String currentTopic = "";
        try {
            this.topicTracker.updateTopic(normalizedMessage);
            currentTopic = this.topicTracker.getCurrentTopic();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[NluPipeline] Swallowed exception", e); // topic tracking failure is non-fatal
        }

        // --- Event logging ---
        try {
            String eventType = isQuestion ? DialogueEventLogger.LOG_EVENT_CHAT
                : sentenceType == SentenceType.IMPERATIVE ? DialogueEventLogger.LOG_EVENT_COMMAND
                : DialogueEventLogger.LOG_EVENT_CHAT;
            this.eventLogger.logEvent(eventType, normalizedMessage, this.contextTickCounter);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[NluPipeline] Swallowed exception", e); // event logging failure is non-fatal
        }

        // --- Conversation history ---
        try {
            UUID playerUuid = companion != null && companion.getOwnerUuid() != null
                ? companion.getOwnerUuid()
                : new UUID(0L, 0L);
            this.conversationHistory.recordExchange(playerUuid, playerMessage, "", this.contextTickCounter);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[NluPipeline] Swallowed exception", e); // conversation history failure is non-fatal
        }

        // --- Additional parsers: emotion, negation, quantity, time ---
        EmotionKeywordDetector.PlayerEmotion playerEmotion = EmotionKeywordDetector.PlayerEmotion.NEUTRAL;
        try {
            playerEmotion = EmotionKeywordDetector.detect(normalizedMessage);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[NluPipeline] Swallowed exception", e); // emotion keyword detection failure is non-fatal
        }
        boolean fullStop = false;
        try {
            fullStop = this.negationParser.parseFullStop(normalizedMessage);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[NluPipeline] Swallowed exception", e); // full stop detection failure is non-fatal
        }
        int parsedQuantity = 1;
        try {
            parsedQuantity = this.quantityParser.parseQuantity(normalizedMessage);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[NluPipeline] Swallowed exception", e); // quantity parsing failure is non-fatal
        }
        java.util.OptionalLong durationTicks = java.util.OptionalLong.empty();
        try {
            durationTicks = TimeExpressionParser.parseDurationTicks(normalizedMessage);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[NluPipeline] Swallowed exception", e); // time expression parsing failure is non-fatal
        }

        List<String> splitCommands = new ArrayList<>(CompoundCommandSplitter.splitCommands(normalizedMessage));
        String undoRedoCode = this.undoRedoDetector.detectUndoRedo(normalizedMessage);
        if (!undoRedoCode.isEmpty()) {
            splitCommands.add(0, undoRedoCode);
        }
        if (splitCommands.isEmpty()) {
            splitCommands.addAll(this.completionSuggester.suggestCompletion(normalizedMessage, this.contextWindowManager.getRelevantContext(normalizedMessage)));
        }
        String order = CompoundCommandSplitter.determineExecutionOrder(splitCommands);
        int urgency = UrgencyExtractor.inferUrgency(normalizedMessage);
        int effectivePriority = UrgencyExtractor.getExecutionPriority(urgency);
        String modifier = this.commandModifierExtractor.extractModifier(normalizedMessage);
        List<String> relevantContext = this.contextWindowManager.getRelevantContext(normalizedMessage);
        double confidence = this.confidenceScorer.scoreConfidence(normalizedMessage, splitCommands.isEmpty() ? "" : splitCommands.get(0), relevantContext);
        String fallback = this.confidenceScorer.getFallbackStrategy(confidence);
        EmotionState emotion = companion == null ? EmotionState.CALM : companion.getEmotionController().getCurrent();
        double trust = companion == null ? 0.0D : companion.getRelationshipState().trust();
        String implicit = this.implicitIntentInferrer.inferFromPlayerActivity(normalizedMessage, trust).orElse("");
        String clarification = confidence < CommandConfirmationGenerator.CONFIRM_THRESHOLD
            ? this.confirmationGenerator.generateConfirmation(
                splitCommands.isEmpty() ? normalizedMessage : splitCommands.get(0),
                emotion,
                companion == null ? null : companion.getBehaviorSettings().getSocialStyle()
            )
            : this.clarificationGenerator.generateClarification(normalizedMessage, splitCommands);
        String reference = this.referenceResolver.resolvePronoun(normalizedMessage, relevantContext)
            .or(() -> this.referenceResolver.inferReferent(normalizedMessage, splitCommands.isEmpty() ? "" : splitCommands.get(0), splitCommands.size() > 1 ? splitCommands.get(1) : ""))
            .orElse("");
        return new PipelineV2Result(
            NLU_V2_PIPELINE_VERSION,
            List.copyOf(splitCommands),
            order,
            effectivePriority,
            modifier,
            confidence,
            fallback,
            implicit,
            clarification,
            reference,
            isQuestion,
            negationCode,
            urgencyLevel,
            sentenceType,
            profanityStatus,
            isRepeat,
            currentTopic,
            praiseCode,
            criticismCode
        );
    }

    public String summarize(PipelineV2Result result) {
        if (result == null) {
            return "nlu:pipeline:none";
        }
        String firstCommand = result.commands().isEmpty() ? "none" : result.commands().getFirst();
        StringBuilder sb = new StringBuilder();
        sb.append("nlu:pipeline:v").append(result.version())
            .append(":command=").append(firstCommand)
            .append(":priority=").append(result.priority())
            .append(":confidence=").append(String.format(java.util.Locale.ROOT, "%.2f", result.confidence()));
        if (result.isQuestion()) {
            sb.append(":question");
        }
        if (result.negationCode() != null && !result.negationCode().isEmpty()) {
            sb.append(":negation=").append(result.negationCode());
        }
        if (result.urgencyLevel() != null && result.urgencyLevel() != UrgencyLevel.NORMAL) {
            sb.append(":urgency=").append(result.urgencyLevel().name().toLowerCase(java.util.Locale.ROOT));
        }
        if (result.isRepeat()) {
            sb.append(":repeat");
        }
        if (result.profanityStatus() != null && !result.profanityStatus().isEmpty()) {
            sb.append(":profanity");
        }
        if (result.currentTopic() != null && !result.currentTopic().isEmpty()) {
            sb.append(":topic=").append(result.currentTopic());
        }
        return sb.toString();
    }

    public PlayerConversationHistory getConversationHistory() {
        return this.conversationHistory;
    }

    public DialogueEventLogger getEventLogger() {
        return this.eventLogger;
    }

    public TopicTracker getTopicTracker() {
        return this.topicTracker;
    }

    public RepeatCommandDetector getRepeatCommandDetector() {
        return this.repeatCommandDetector;
    }

    public record PipelineResult(IntentResolver.ResolvedIntent resolvedIntent, long elapsedMs, boolean withinBudget) {
    }

    public record PipelineV2Result(
        int version,
        List<String> commands,
        String executionOrder,
        int priority,
        String modifier,
        double confidence,
        String fallbackStrategy,
        String implicitIntent,
        String clarificationCode,
        String resolvedReference,
        boolean isQuestion,
        String negationCode,
        UrgencyLevel urgencyLevel,
        SentenceType sentenceType,
        String profanityStatus,
        boolean isRepeat,
        String currentTopic,
        String praiseCode,
        String criticismCode
    ) {
    }
}
