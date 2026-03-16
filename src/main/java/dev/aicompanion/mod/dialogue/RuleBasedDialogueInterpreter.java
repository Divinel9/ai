package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionDirective;
import java.util.Optional;

public final class RuleBasedDialogueInterpreter implements DialogueInterpreter {
    private final KoreanTextNormalizer normalizer = new KoreanTextNormalizer();

    @Override
    public DialogueIntent interpret(DialogueContext context) {
        String normalized = this.normalizer.normalize(context.message());

        if (containsAny(normalized, "멈춰", "기다려", "여기 있어", "stop", "wait")) {
            return new DialogueIntent(
                DialogueIntentType.WAIT,
                context.message(),
                Optional.of(CompanionDirective.WAIT),
                Optional.empty(),
                Optional.of(AutonomyLevel.CLOSE_SUPPORT),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                false,
                0.8D,
                "fallback-wait"
            );
        }

        if (containsAny(normalized, "따라와", "follow", "come")) {
            return new DialogueIntent(
                DialogueIntentType.FOLLOW,
                context.message(),
                Optional.of(CompanionDirective.FOLLOW_PLAYER),
                Optional.empty(),
                Optional.of(AutonomyLevel.CLOSE_SUPPORT),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                false,
                0.8D,
                "fallback-follow"
            );
        }

        return DialogueIntent.freeform(context.message(), 0.2D, "fallback-freeform");
    }

    private boolean containsAny(String text, String... fragments) {
        for (String fragment : fragments) {
            if (text.contains(fragment)) {
                return true;
            }
        }
        return false;
    }
}
