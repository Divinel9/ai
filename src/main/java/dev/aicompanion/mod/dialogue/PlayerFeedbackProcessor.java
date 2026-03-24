package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * 플레이어 피드백 처리기.
 * "잘했어" → 효과적이었던 행동 기억.
 * "그만해" → 현재 행동 중단.
 * "다시 해" → 마지막 행동 반복.
 * 긍정/부정 피드백에서 학습.
 */
public final class PlayerFeedbackProcessor {
    public static final String STATUS_FEEDBACK = "dialogue:feedback";
    public static final String FEEDBACK_POSITIVE = "feedback:positive";
    public static final String FEEDBACK_NEGATIVE = "feedback:negative";
    public static final String FEEDBACK_STOP = "feedback:stop";
    public static final String FEEDBACK_REPEAT = "feedback:repeat";
    public static final int MAX_FEEDBACK_HISTORY = 30;

    private static final List<String> POSITIVE_MARKERS = List.of(
        "잘했어", "잘해", "좋아", "잘한다", "최고", "굿", "대단해",
        "good", "great", "nice", "well done", "good job"
    );
    private static final List<String> NEGATIVE_MARKERS = List.of(
        "못했어", "안 돼", "별로", "싫어", "나빠", "하지 마",
        "bad", "wrong", "stop that", "don't"
    );
    private static final List<String> STOP_MARKERS = List.of(
        "그만해", "멈춰", "그만", "중지", "스톱", "stop", "halt", "cease"
    );
    private static final List<String> REPEAT_MARKERS = List.of(
        "다시 해", "다시해", "또 해", "반복", "한번 더", "repeat", "again", "do it again"
    );

    private final Deque<FeedbackEntry> feedbackHistory = new ArrayDeque<>();
    private String lastAction = "";

    public FeedbackType classify(String playerMessage) {
        try {
            String normalized = playerMessage == null ? "" : playerMessage.trim().toLowerCase(Locale.ROOT);
            if (normalized.isBlank()) {
                return FeedbackType.NONE;
            }
            if (containsAny(normalized, STOP_MARKERS)) {
                return FeedbackType.STOP;
            }
            if (containsAny(normalized, REPEAT_MARKERS)) {
                return FeedbackType.REPEAT;
            }
            if (containsAny(normalized, POSITIVE_MARKERS)) {
                return FeedbackType.POSITIVE;
            }
            if (containsAny(normalized, NEGATIVE_MARKERS)) {
                return FeedbackType.NEGATIVE;
            }
            return FeedbackType.NONE;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("PlayerFeedbackProcessor: classify failed", e);
            return FeedbackType.NONE;
        }
    }

    public String processFeedback(String playerMessage, String currentAction, long currentTick) {
        try {
            FeedbackType type = classify(playerMessage);
            if (type == FeedbackType.NONE) {
                return "";
            }

            this.feedbackHistory.addLast(new FeedbackEntry(type, currentAction, currentTick));
            while (this.feedbackHistory.size() > MAX_FEEDBACK_HISTORY) {
                this.feedbackHistory.removeFirst();
            }

            if (currentAction != null && !currentAction.isBlank()) {
                this.lastAction = currentAction;
            }

            return switch (type) {
                case POSITIVE -> FEEDBACK_POSITIVE;
                case NEGATIVE -> FEEDBACK_NEGATIVE;
                case STOP -> FEEDBACK_STOP;
                case REPEAT -> FEEDBACK_REPEAT;
                case NONE -> "";
            };
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("PlayerFeedbackProcessor: processFeedback failed", e);
            return STATUS_FEEDBACK + ":error";
        }
    }

    public String getLastAction() {
        return this.lastAction;
    }

    public int positiveCount() {
        return (int) this.feedbackHistory.stream()
            .filter(entry -> entry.type() == FeedbackType.POSITIVE)
            .count();
    }

    public int negativeCount() {
        return (int) this.feedbackHistory.stream()
            .filter(entry -> entry.type() == FeedbackType.NEGATIVE)
            .count();
    }

    public double feedbackRatio() {
        try {
            int positive = positiveCount();
            int negative = negativeCount();
            int total = positive + negative;
            if (total == 0) return 0.5D;
            return (double) positive / total;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("PlayerFeedbackProcessor: feedbackRatio failed", e);
            return 0.5D;
        }
    }

    public int feedbackCount() {
        return this.feedbackHistory.size();
    }

    private boolean containsAny(String text, List<String> markers) {
        return markers.stream().anyMatch(text::contains);
    }

    public enum FeedbackType {
        POSITIVE,
        NEGATIVE,
        STOP,
        REPEAT,
        NONE
    }

    private record FeedbackEntry(FeedbackType type, String action, long tick) {
    }
}
