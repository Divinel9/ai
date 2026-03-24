package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class ConversationStateMachine {
    public static final String STRATEGY_GREETING = "strategy.greeting";
    public static final String STRATEGY_ACTIVE = "strategy.active";
    public static final String STRATEGY_CLARIFY = "strategy.clarify";
    public static final double QUIET_IDLE_SPEEDUP = 2.0D;
    public static final double PLAYFUL_ACTIVE_EXTENSION = 1.5D;
    public static final long DEFAULT_SILENCE_THRESHOLD_TICKS = 200L;

    private ConversationState currentState = ConversationState.IDLE;

    public ConversationState transition(ConversationEvent event) {
        if (event == null) {
            return this.currentState;
        }
        this.currentState = switch (this.currentState) {
            case IDLE -> event == ConversationEvent.PLAYER_SPEAK ? ConversationState.GREETING : ConversationState.IDLE;
            case GREETING -> event == ConversationEvent.PLAYER_SPEAK ? ConversationState.ACTIVE : ConversationState.IDLE;
            case ACTIVE -> {
                if (event == ConversationEvent.TOPIC_CHANGE) {
                    yield ConversationState.CLARIFYING;
                }
                if (event == ConversationEvent.FAREWELL_DETECT) {
                    yield ConversationState.FAREWELL;
                }
                yield event == ConversationEvent.SILENCE ? ConversationState.IDLE : ConversationState.ACTIVE;
            }
            case CLARIFYING -> event == ConversationEvent.PLAYER_SPEAK ? ConversationState.ACTIVE : ConversationState.CLARIFYING;
            case FAREWELL -> ConversationState.IDLE;
        };
        return this.currentState;
    }

    public String getResponseStrategy(ConversationState state) {
        ConversationState resolved = state == null ? this.currentState : state;
        return switch (resolved) {
            case GREETING -> STRATEGY_GREETING;
            case ACTIVE -> STRATEGY_ACTIVE;
            case CLARIFYING -> STRATEGY_CLARIFY;
            case IDLE, FAREWELL -> STRATEGY_ACTIVE;
        };
    }

    public ConversationState onEmotionChange(EmotionState oldEmotion, EmotionState newEmotion) {
        EmotionState previous = oldEmotion == null ? EmotionState.CALM : oldEmotion;
        EmotionState next = newEmotion == null ? EmotionState.CALM : newEmotion;
        if (previous == next) {
            return this.currentState;
        }
        if (next == EmotionState.EXCITED || next == EmotionState.HAPPY) {
            this.currentState = ConversationState.ACTIVE;
            return this.currentState;
        }
        if (next == EmotionState.AFRAID || next == EmotionState.ALERT) {
            this.currentState = ConversationState.CLARIFYING;
            return this.currentState;
        }
        if (next == EmotionState.TIRED || next == EmotionState.SAD) {
            this.currentState = ConversationState.IDLE;
            return this.currentState;
        }
        return this.currentState;
    }

    public ConversationState adjustStateForStyle(SocialStyle style) {
        SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
        if (resolved == SocialStyle.QUIET && this.currentState == ConversationState.ACTIVE) {
            this.currentState = ConversationState.IDLE;
            return this.currentState;
        }
        if (resolved == SocialStyle.PLAYFUL && this.currentState == ConversationState.GREETING) {
            this.currentState = ConversationState.ACTIVE;
            return this.currentState;
        }
        return this.currentState;
    }

    public long adjustSilenceThreshold(long baseThresholdTicks, SocialStyle style) {
        long resolvedBase = Math.max(1L, baseThresholdTicks);
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        if (resolvedStyle == SocialStyle.QUIET) {
            return Math.max(1L, Math.round(resolvedBase / QUIET_IDLE_SPEEDUP));
        }
        if (resolvedStyle == SocialStyle.PLAYFUL) {
            return Math.max(1L, Math.round(resolvedBase * PLAYFUL_ACTIVE_EXTENSION));
        }
        return resolvedBase;
    }

    public ConversationState currentState() {
        return this.currentState;
    }

    public enum ConversationState {
        IDLE,
        GREETING,
        ACTIVE,
        CLARIFYING,
        FAREWELL
    }

    public enum ConversationEvent {
        PLAYER_SPEAK,
        SILENCE,
        TOPIC_CHANGE,
        FAREWELL_DETECT
    }
}
