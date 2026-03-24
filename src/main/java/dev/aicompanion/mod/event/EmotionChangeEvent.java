package dev.aicompanion.mod.event;

import dev.aicompanion.mod.ai.emotion.EmotionState;

/**
 * Fired when the companion's emotion changes.
 * Contains the previous and new emotion states along with the trigger reason.
 */
public final class EmotionChangeEvent extends CompanionEvent {
    private final EmotionState previousEmotion;
    private final EmotionState newEmotion;
    private final String triggerReason;

    public EmotionChangeEvent(String source, EmotionState previousEmotion,
                              EmotionState newEmotion, String triggerReason) {
        super(source, "emotion_change", false);
        this.previousEmotion = previousEmotion;
        this.newEmotion = newEmotion;
        this.triggerReason = triggerReason;
    }

    public EmotionState getPreviousEmotion() {
        return this.previousEmotion;
    }

    public EmotionState getNewEmotion() {
        return this.newEmotion;
    }

    public String getTriggerReason() {
        return this.triggerReason;
    }

    public boolean isEscalation() {
        return this.newEmotion.getPriority() > this.previousEmotion.getPriority();
    }

    @Override
    public String toString() {
        return "EmotionChangeEvent[" + this.previousEmotion + " -> " + this.newEmotion
                + ", reason=" + this.triggerReason + "]";
    }
}
