package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;

public final class NaturalLanguageInterpreter implements DialogueInterpreter {
    private final DialogueModelClient modelClient;
    private final KoreanTextNormalizer normalizer;
    private final KoreanIntentHeuristics heuristics;
    private final DialogueInterpreter fallbackInterpreter;

    public NaturalLanguageInterpreter(DialogueModelClient modelClient, KoreanTextNormalizer normalizer, KoreanIntentHeuristics heuristics, DialogueInterpreter fallbackInterpreter) {
        this.modelClient = modelClient;
        this.normalizer = normalizer;
        this.heuristics = heuristics;
        this.fallbackInterpreter = fallbackInterpreter;
    }

    @Override
    public DialogueIntent interpret(DialogueContext context) {
        LlmRuntimeDiagnostics diagnostics = LlmRuntimeDiagnostics.INSTANCE;

        // Step 1: Try heuristics first (instant) to avoid LLM latency for simple commands
        String normalized = this.normalizer.normalize(context.message());
        var heuristicIntent = this.heuristics.infer(normalized, context.message());
        if (heuristicIntent.isPresent() && isHighConfidenceHeuristic(heuristicIntent.get())) {
            diagnostics.recordInterpreterUsed("heuristic");
            diagnostics.recordParsedIntent(heuristicIntent.get());
            diagnostics.recordFallback("none");
            AiCompanionMod.LOGGER.debug("Dialogue path=heuristic intent={} plan={}", heuristicIntent.get().type(), heuristicIntent.get().planSummary());
            return heuristicIntent.get();
        }

        // Step 2: Heuristic not confident enough — fall back to LLM
        var modelIntent = this.modelClient.interpret(context);
        if (modelIntent.isPresent()) {
            diagnostics.recordInterpreterUsed("openai");
            diagnostics.recordParsedIntent(modelIntent.get());
            diagnostics.recordFallback("none");
            AiCompanionMod.LOGGER.info("Dialogue path=openai intent={} plan={}", modelIntent.get().type(), modelIntent.get().planSummary());
            return modelIntent.get();
        }

        // Step 3: LLM also failed — use heuristic result if available (relaxed check)
        if (heuristicIntent.isPresent() && shouldUseHeuristicFallback(normalized, heuristicIntent.get())) {
            diagnostics.recordInterpreterUsed("heuristic");
            diagnostics.recordParsedIntent(heuristicIntent.get());
            diagnostics.recordFallback("openai-unavailable-or-unparsed");
            AiCompanionMod.LOGGER.debug("Dialogue path=heuristic intent={} plan={}", heuristicIntent.get().type(), heuristicIntent.get().planSummary());
            return heuristicIntent.get();
        }

        // Step 4: Everything failed — rule-based fallback
        diagnostics.recordFallback("heuristic-miss");
        DialogueIntent fallbackIntent = this.fallbackInterpreter.interpret(context);
        diagnostics.recordInterpreterUsed("rule-based");
        diagnostics.recordParsedIntent(fallbackIntent);
        AiCompanionMod.LOGGER.info("Dialogue path=rule-based intent={} plan={}", fallbackIntent.type(), fallbackIntent.planSummary());
        return fallbackIntent;
    }

    /**
     * High-confidence heuristic check: skip LLM entirely when the heuristic
     * produced a clear, unambiguous result.
     */
    private boolean isHighConfidenceHeuristic(DialogueIntent intent) {
        return !intent.clarificationRequired()
            && intent.unsupportedReason().isEmpty()
            && intent.confidence() >= 0.7D;
    }

    private boolean shouldUseHeuristicFallback(String normalized, DialogueIntent intent) {
        if (normalized == null || normalized.isBlank()) {
            return false;
        }
        if (intent.clarificationRequired() || intent.unsupportedReason().isPresent()) {
            return true;
        }
        boolean shortCommand = normalized.length() <= 18;
        boolean explicitAction = hasExplicitAction(intent);
        if (!explicitAction) {
            return false;
        }
        if (shortCommand) {
            return true;
        }
        if (intent.type() != DialogueIntentType.FREEFORM_CONVERSATION) {
            return true;
        }
        if (intent.canonicalActions().stream().anyMatch(action -> !"CHAT".equals(action))) {
            return true;
        }
        if (intent.plan().stream().anyMatch(step -> !"CHAT".equals(step.action()))) {
            return true;
        }
        if (intent.intentFamily().filter(family -> !"conversation_social".equals(family)).isPresent()) {
            return true;
        }
        return isHeuristicConversation(intent);
    }

    private boolean hasExplicitAction(DialogueIntent intent) {
        return !intent.canonicalActions().isEmpty()
            || !intent.plan().isEmpty()
            || intent.directive().isPresent();
    }

    private boolean isHeuristicConversation(DialogueIntent intent) {
        return intent.type() == DialogueIntentType.FREEFORM_CONVERSATION
            && intent.intentFamily().filter("conversation_social"::equals).isPresent()
            && intent.confidence() >= 0.7D
            && intent.canonicalActions().stream().allMatch("CHAT"::equals)
            && intent.plan().stream().allMatch(step -> "CHAT".equals(step.action()));
    }
}