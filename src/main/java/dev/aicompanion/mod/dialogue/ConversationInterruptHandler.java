package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class ConversationInterruptHandler {
    public static final int INTERRUPT_GRACE_TICKS = 20;
    public static final long RESUME_TIMEOUT_TICKS = 600L;
    private static final long UNSET_INTERRUPT_TICK = Long.MIN_VALUE / 4;
    private static final String INTERRUPT_GENERAL_KEY = "interrupt.general";
    private static final String INTERRUPT_PLAYFUL_KEY = "interrupt.playful";
    private static final String INTERRUPT_QUIET_KEY = "interrupt.quiet";
    private static final String INTERRUPT_FAITHFUL_KEY = "interrupt.faithful";
    private static final String INTERRUPT_FREEBIRD_KEY = "interrupt.freebird";

    private ConversationStateMachine.ConversationState previousState = ConversationStateMachine.ConversationState.IDLE;
    private long lastInterruptTick = UNSET_INTERRUPT_TICK;

    public ConversationStateMachine.ConversationState handleInterrupt(
        String newMessage,
        ConversationStateMachine.ConversationState currentState
    ) {
        return handleInterrupt(newMessage, currentState, 0L);
    }

    public ConversationStateMachine.ConversationState handleInterrupt(
        String newMessage,
        ConversationStateMachine.ConversationState currentState,
        long currentTick
    ) {
        this.previousState = currentState == null ? ConversationStateMachine.ConversationState.IDLE : currentState;
        this.lastInterruptTick = currentTick > 0L ? currentTick : 0L;
        if (newMessage == null || newMessage.isBlank()) {
            return this.previousState;
        }
        return this.previousState == ConversationStateMachine.ConversationState.IDLE
            ? ConversationStateMachine.ConversationState.GREETING
            : ConversationStateMachine.ConversationState.CLARIFYING;
    }

    public ConversationStateMachine.ConversationState resumePreviousConversation() {
        return resumePreviousConversation(0L);
    }

    public ConversationStateMachine.ConversationState resumePreviousConversation(long currentTick) {
        if (isInterruptActive(currentTick)) {
            return ConversationStateMachine.ConversationState.CLARIFYING;
        }
        return this.previousState;
    }

    public boolean isInterruptActive(long currentTick) {
        if (this.lastInterruptTick == UNSET_INTERRUPT_TICK || currentTick <= 0L) {
            return false;
        }
        return currentTick - this.lastInterruptTick <= RESUME_TIMEOUT_TICKS;
    }

    public String handleInterrupt(EmotionState emotion, SocialStyle style) {
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        String key = switch (resolvedStyle) {
            case PLAYFUL -> INTERRUPT_PLAYFUL_KEY;
            case QUIET -> INTERRUPT_QUIET_KEY;
            case FAITHFUL -> INTERRUPT_FAITHFUL_KEY;
            case FREEBIRD -> INTERRUPT_FREEBIRD_KEY;
            case ADAPTIVE -> INTERRUPT_GENERAL_KEY;
        };
        String aliasKey = switch (resolvedStyle) {
            case PLAYFUL -> "interruption.playful";
            case QUIET -> "interruption.quiet";
            default -> key;
        };
        String styled = ResponseTemplateLoader.get(aliasKey, ResponseTemplateLoader.get(key, "dialogue:interrupt:" + resolvedStyle.promptKey()));
        return ResponseTemplateLoader.getWithEmotion(key, styled, resolvedEmotion);
    }
}
