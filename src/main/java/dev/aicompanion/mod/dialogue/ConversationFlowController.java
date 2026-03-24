package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.Locale;

/**
 * 대화 흐름 관리자.
 * greeting → topic → farewell 상태를 추적하고,
 * 갑작스러운 주제 변경을 방지하며, 멀티턴 대화를 처리합니다.
 */
public final class ConversationFlowController {
    public static final String STATUS_FLOW = "dialogue:flow";
    public static final long GREETING_TIMEOUT_TICKS = 200L;
    public static final long TOPIC_TIMEOUT_TICKS = 600L;
    public static final int MAX_TURNS_PER_TOPIC = 10;

    private FlowState currentState = FlowState.IDLE;
    private String currentTopic = "";
    private int turnCount = 0;
    private long lastTransitionTick = 0L;

    public FlowState processInput(String playerMessage, long currentTick) {
        try {
            String normalized = playerMessage == null ? "" : playerMessage.trim().toLowerCase(Locale.ROOT);

            if (currentTick - this.lastTransitionTick > TOPIC_TIMEOUT_TICKS && this.currentState == FlowState.TOPIC) {
                transitionTo(FlowState.IDLE, currentTick);
            }

            if (normalized.isBlank()) {
                return this.currentState;
            }

            this.turnCount++;

            return switch (this.currentState) {
                case IDLE -> {
                    if (isGreeting(normalized)) {
                        yield transitionTo(FlowState.GREETING, currentTick);
                    }
                    yield transitionTo(FlowState.TOPIC, currentTick);
                }
                case GREETING -> transitionTo(FlowState.TOPIC, currentTick);
                case TOPIC -> {
                    if (isFarewell(normalized)) {
                        yield transitionTo(FlowState.FAREWELL, currentTick);
                    }
                    if (this.turnCount > MAX_TURNS_PER_TOPIC) {
                        yield transitionTo(FlowState.WINDING_DOWN, currentTick);
                    }
                    yield this.currentState;
                }
                case WINDING_DOWN -> {
                    if (isFarewell(normalized)) {
                        yield transitionTo(FlowState.FAREWELL, currentTick);
                    }
                    yield transitionTo(FlowState.TOPIC, currentTick);
                }
                case FAREWELL -> transitionTo(FlowState.IDLE, currentTick);
            };
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("ConversationFlowController: processInput failed", e);
            return FlowState.IDLE;
        }
    }

    public boolean isTopicChangeAbrupt(String newTopic) {
        try {
            if (this.currentTopic.isBlank() || newTopic == null || newTopic.isBlank()) {
                return false;
            }
            return this.turnCount < 3 && !newTopic.equalsIgnoreCase(this.currentTopic);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("ConversationFlowController: isTopicChangeAbrupt failed", e);
            return false;
        }
    }

    public void setTopic(String topic) {
        this.currentTopic = topic == null ? "" : topic.trim();
        this.turnCount = 0;
    }

    public String suggestNaturalEnding(SocialStyle style) {
        try {
            SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
            return switch (resolved) {
                case PLAYFUL -> "자, 이제 뭐 할까?";
                case FAITHFUL -> "다른 할 일이 있으면 말해줘.";
                case QUIET -> "";
                case FREEBIRD -> "이제 나도 좀 쉴게~";
                case ADAPTIVE -> "또 얘기하자!";
            };
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("ConversationFlowController: suggestNaturalEnding failed", e);
            return STATUS_FLOW + ":ending:error";
        }
    }

    public FlowState currentState() {
        return this.currentState;
    }

    public String currentTopic() {
        return this.currentTopic;
    }

    public int turnCount() {
        return this.turnCount;
    }

    public String getStatusCode() {
        return STATUS_FLOW + ":" + this.currentState.name().toLowerCase(Locale.ROOT);
    }

    private FlowState transitionTo(FlowState newState, long currentTick) {
        this.currentState = newState;
        this.lastTransitionTick = currentTick;
        if (newState == FlowState.IDLE || newState == FlowState.GREETING) {
            this.turnCount = 0;
        }
        return this.currentState;
    }

    private boolean isGreeting(String text) {
        return text.contains("안녕") || text.contains("하이") || text.contains("헬로")
            || text.contains("hi") || text.contains("hello") || text.contains("hey");
    }

    private boolean isFarewell(String text) {
        return text.contains("잘가") || text.contains("바이") || text.contains("또 봐")
            || text.contains("bye") || text.contains("goodbye") || text.contains("나중에");
    }

    public enum FlowState {
        IDLE,
        GREETING,
        TOPIC,
        WINDING_DOWN,
        FAREWELL
    }
}
