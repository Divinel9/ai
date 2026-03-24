package dev.aicompanion.mod.dialogue;

import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;

public final class DialogueChatRouter {
    private static final KoreanTextNormalizer NORMALIZER = new KoreanTextNormalizer();
    private static final KoreanIntentHeuristics HEURISTICS = new KoreanIntentHeuristics();
    private static final QuestionParser QUESTION_PARSER = new QuestionParser();
    private static final TimeExpressionCommandParser TIME_EXPRESSION_PARSER = new TimeExpressionCommandParser();
    private static final ContextReferenceParser CONTEXT_REFERENCE_PARSER = new ContextReferenceParser();
    private static final TargetReferenceParser TARGET_REFERENCE_PARSER = new TargetReferenceParser();
    private static final ConversationRepairHandler REPAIR_HANDLER = new ConversationRepairHandler();

    private DialogueChatRouter() {
    }

    public static void register() {
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            String content = message.getContent().getString();
            if (shouldRoute(content)) {
                CompanionInteractionRuntime.handleChatMessage(sender, content);
            }
        });
    }

    public static boolean shouldRoute(String message) {
        if (message == null || message.isBlank()) return false;
        return CompanionInteractionRuntime.looksLikeCompanionAddress(message)
            || isActionableHeuristicIntent(NORMALIZER.normalize(message), message);
    }

    private static boolean isActionableHeuristicIntent(String normalized, String original) {
        return HEURISTICS.infer(normalized, original)
            .filter(intent ->
                intent.intentFamily().filter(family -> !"conversation_social".equals(family)).isPresent()
                    || intent.canonicalActions().stream().anyMatch(action -> !"CHAT".equals(action))
                    || intent.plan().stream().anyMatch(step -> !"CHAT".equals(step.action()))
            )
            .isPresent();
    }

    private static boolean isCommandLikeFollowup(String normalized) {
        if (normalized == null || normalized.isBlank()) {
            return false;
        }
        TimeExpressionCommandParser.TimeDirective directive = TIME_EXPRESSION_PARSER.parseTimeExpression(normalized);
        if (directive.pauseCurrent()
            || directive.interruptNow()
            || directive.delayTicks() > 0L
            || directive.queueAtEnd()
            || (directive.statusCode() != null && !directive.statusCode().isBlank())) {
            return true;
        }
        if (!REPAIR_HANDLER.detectRepair(normalized).isBlank()) {
            return true;
        }
        if (CONTEXT_REFERENCE_PARSER.hasRepeatReference(normalized)
            || CONTEXT_REFERENCE_PARSER.hasRetryReference(normalized)
            || CONTEXT_REFERENCE_PARSER.hasLocationReference(normalized)) {
            return true;
        }
        TargetReferenceParser.TargetReference target = TARGET_REFERENCE_PARSER.parseTarget(normalized);
        return target.selfTarget()
            || target.multiTarget()
            || (target.value() != null && !target.value().isBlank());
    }
}
