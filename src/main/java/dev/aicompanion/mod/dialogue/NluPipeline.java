package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.dialogue.context.ClarificationGenerator;
import dev.aicompanion.mod.dialogue.context.ContextConfidenceScorer;
import dev.aicompanion.mod.dialogue.context.ConversationReferenceResolver;
import dev.aicompanion.mod.dialogue.context.ImplicitIntentInferrer;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;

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
    private long contextTickCounter;

    public PipelineResult process(String input) {
        long startedAt = System.currentTimeMillis();
        IntentResolver.ResolvedIntent result = this.intentResolver.resolveIntent(this.textNormalizer.normalize(input));
        long elapsed = System.currentTimeMillis() - startedAt;
        return new PipelineResult(result, elapsed, elapsed <= MAX_PARSE_TIME_MS);
    }

    public PipelineV2Result processMessageV2(String playerMessage, CompanionEntity companion) {
        String normalizedInput = this.textNormalizer.normalize(playerMessage);
        String expandedMessage = this.abbreviationExpander.expand(normalizedInput);
        String previousContext = this.contextWindowManager.getLatestMessage();
        String repairCode = this.repairHandler.detectRepair(expandedMessage);
        String normalizedMessage = repairCode.isEmpty()
            ? expandedMessage
            : this.repairHandler.reinterpretAfterRepair(expandedMessage, previousContext);
        this.contextTickCounter += 20L;
        this.contextWindowManager.updateWindow(normalizedMessage, this.contextTickCounter);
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
            UrgencyExtractor.getExecutionPriority(urgency),
            modifier,
            confidence,
            fallback,
            implicit,
            clarification,
            reference
        );
    }

    public String summarize(PipelineV2Result result) {
        if (result == null) {
            return "nlu:pipeline:none";
        }
        String firstCommand = result.commands().isEmpty() ? "none" : result.commands().getFirst();
        return "nlu:pipeline:v" + result.version()
            + ":command=" + firstCommand
            + ":priority=" + result.priority()
            + ":confidence=" + String.format(java.util.Locale.ROOT, "%.2f", result.confidence());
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
        String resolvedReference
    ) {
    }
}
