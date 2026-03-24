package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;

public final class DialogueQueuePriority {
    public PriorityDecision prioritize(
        String message,
        DialogueChannel channel,
        EmotionState emotion,
        boolean interruptive
    ) {
        DialogueChannel resolvedChannel = channel == null ? DialogueChannel.AMBIENT : channel;
        int score = resolvedChannel.basePriority() + emotionBonus(emotion) + (interruptive ? 2 : 0);
        String bucket = score >= 8 ? "critical" : score >= 5 ? "high" : score >= 3 ? "normal" : "low";
        return new PriorityDecision(message == null ? "" : message, score, bucket, interruptive);
    }

    private int emotionBonus(EmotionState emotion) {
        return switch (emotion == null ? EmotionState.CALM : emotion) {
            case AFRAID, ALERT -> 2;
            case EXCITED, HAPPY -> 1;
            case CALM, TIRED, SAD, BORED -> 0;
        };
    }

    public enum DialogueChannel {
        EMERGENCY(6),
        COMBAT(5),
        RELATIONSHIP(3),
        SYSTEM(4),
        AMBIENT(2);

        private final int basePriority;

        DialogueChannel(int basePriority) {
            this.basePriority = basePriority;
        }

        public int basePriority() {
            return this.basePriority;
        }
    }

    public record PriorityDecision(String message, int score, String bucket, boolean interruptive) {
    }
}
