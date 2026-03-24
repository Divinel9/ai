package dev.aicompanion.mod.dialogue.verify;

import dev.aicompanion.mod.dialogue.RegistryLexicon;

public final class DialogueVerificationCriteria {
    public static final long WARNING_EFFECTIVENESS_TICKS = 100L;

    public VerificationCriteria forIntentFamily(String intentFamily) {
        String normalized = intentFamily == null ? "" : intentFamily.toLowerCase(java.util.Locale.ROOT);
        if (normalized.contains("humor") || normalized.contains("chat")) {
            return humorCriteria();
        }
        if (normalized.contains("danger") || normalized.contains("warning") || normalized.contains("alert")) {
            return dangerWarningCriteria();
        }
        return VerificationCriteria.builder()
            .require("dialogue:reply:response_present", context -> !context.playerReply().isBlank() || context.dialogueContinued())
            .build();
    }

    public VerificationCriteria humorCriteria() {
        return VerificationCriteria.builder()
            .require("dialogue:humor:reaction", context ->
                RegistryLexicon.matchesJokeLaugh(context.playerReply()) || context.dialogueContinued() || context.topicShifted())
            .build();
    }

    public VerificationCriteria dangerWarningCriteria() {
        return VerificationCriteria.builder()
            .require("dialogue:warning:movement", context ->
                context.playerMovedAfterWarning() || context.responseDelayTicks() <= WARNING_EFFECTIVENESS_TICKS)
            .build();
    }
}
