package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class DialogueInterruptRecovery {
    private static final long RECAP_THRESHOLD_TICKS = 200L;
    private static final long TOPIC_SHIFT_THRESHOLD_TICKS = 1200L;

    public RecoveryPlan recover(
        String previousTopic,
        String interruptionCause,
        long silenceTicks,
        boolean playerMovedAway,
        SocialStyle style
    ) {
        String topic = sanitize(previousTopic, "general");
        String cause = sanitize(interruptionCause, "unknown");
        boolean needsRecap = silenceTicks >= RECAP_THRESHOLD_TICKS || playerMovedAway;
        String resumeTopic = silenceTicks >= TOPIC_SHIFT_THRESHOLD_TICKS ? "status" : topic;
        String prompt = buildPrompt(topic, cause, needsRecap, style);
        int priority = playerMovedAway ? 1 : needsRecap ? 2 : 3;
        return new RecoveryPlan(prompt, resumeTopic, needsRecap, priority);
    }

    private String buildPrompt(String topic, String cause, boolean needsRecap, SocialStyle style) {
        String prefix = switch (style == null ? SocialStyle.ADAPTIVE : style) {
            case PLAYFUL -> "Quick rewind:";
            case FAITHFUL -> "Resuming:";
            case QUIET -> "Back to:";
            case FREEBIRD -> "Picking it back up:";
            case ADAPTIVE -> "Continuing:";
        };
        if (needsRecap) {
            return prefix + " " + topic + " after " + cause + ".";
        }
        return prefix + " " + topic + ".";
    }

    private String sanitize(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value.trim().replace('\n', ' ');
    }

    public record RecoveryPlan(String prompt, String resumeTopic, boolean needsRecap, int priority) {
    }
}
