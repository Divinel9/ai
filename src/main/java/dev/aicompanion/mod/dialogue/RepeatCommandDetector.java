package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

public final class RepeatCommandDetector {
    public static final int ANNOYANCE_THRESHOLD_2 = 2;
    public static final int ANNOYANCE_THRESHOLD_3 = 3;
    public static final int ANNOYANCE_THRESHOLD_5 = 5;
    private static final int HISTORY_SIZE = 3;
    public static final double REPEAT_QUESTION_SIMILARITY = 0.8D;
    public static final String REPEAT_RESPONSE_FIRST = "repeat_command.confirm";
    public static final String REPEAT_RESPONSE_BRIEF = "repeat_command.mild_annoy";
    public static final String REPEAT_RESPONSE_ANNOYED = "repeat_command.strong_annoy";
    public static final long DUPLICATE_WINDOW_TICKS = 100L;
    public static final double DUPLICATE_SIMILARITY_THRESHOLD = 0.9D;
    private final Deque<String> recentCommands = new ArrayDeque<>();

    public void record(String command) {
        if (command == null || command.isBlank()) return;
        String normalized = command.trim().toLowerCase(Locale.ROOT);
        this.recentCommands.addLast(normalized);
        while (this.recentCommands.size() > HISTORY_SIZE) {
            this.recentCommands.removeFirst();
        }
    }

    public boolean isRepeated() {
        if (this.recentCommands.size() < HISTORY_SIZE) return false;
        String first = this.recentCommands.peekFirst();
        return this.recentCommands.stream().allMatch(cmd -> cmd.equals(first));
    }

    public void clear() {
        this.recentCommands.clear();
    }

    public int size() {
        return this.recentCommands.size();
    }

    public boolean isRepeatQuestion(String currentMessage, java.util.List<String> recentMessages) {
        if (currentMessage == null || recentMessages == null || recentMessages.isEmpty()) {
            return false;
        }
        String normalized = currentMessage.trim().toLowerCase(Locale.ROOT);
        return recentMessages.stream().anyMatch(message -> similarity(normalized, message == null ? "" : message.toLowerCase(Locale.ROOT)) >= REPEAT_QUESTION_SIMILARITY);
    }

    public String getRepeatResponseCode(int repeatCount) {
        if (repeatCount >= 3) {
            return legacyRepeatKey(REPEAT_RESPONSE_ANNOYED);
        }
        if (repeatCount >= 2) {
            return legacyRepeatKey(REPEAT_RESPONSE_BRIEF);
        }
        return legacyRepeatKey(REPEAT_RESPONSE_FIRST);
    }

    public boolean isDuplicateExecution(String command, long lastExecutionTick, long currentTick) {
        if (command == null || command.isBlank()) {
            return false;
        }
        return currentTick - lastExecutionTick <= DUPLICATE_WINDOW_TICKS;
    }

    public String getAnnoyanceResponse(int repeatCount, SocialStyle style) {
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        String key = repeatCount >= ANNOYANCE_THRESHOLD_5
            ? REPEAT_RESPONSE_ANNOYED
            : repeatCount >= ANNOYANCE_THRESHOLD_3
                ? REPEAT_RESPONSE_BRIEF
                : REPEAT_RESPONSE_FIRST;
        if (resolvedStyle == SocialStyle.QUIET && REPEAT_RESPONSE_ANNOYED.equals(key)) {
            key = REPEAT_RESPONSE_BRIEF;
        }
        return ResponseTemplateLoader.getWithStyle(key, legacyRepeatKey(key), resolvedStyle);
    }

    public EmotionState getEmotionFromRepeat(int repeatCount) {
        if (repeatCount >= ANNOYANCE_THRESHOLD_5) {
            return EmotionState.ALERT;
        }
        if (repeatCount >= ANNOYANCE_THRESHOLD_3) {
            return EmotionState.BORED;
        }
        return EmotionState.CALM;
    }

    private double similarity(String left, String right) {
        if (left.equals(right)) {
            return 1.0D;
        }
        if (left.isBlank() || right.isBlank()) {
            return 0.0D;
        }
        int common = 0;
        int length = Math.min(left.length(), right.length());
        for (int i = 0; i < length; i++) {
            if (left.charAt(i) == right.charAt(i)) {
                common++;
            }
        }
        return common / (double) Math.max(left.length(), right.length());
    }

    private String legacyRepeatKey(String key) {
        return switch (key) {
            case REPEAT_RESPONSE_FIRST -> "repeat.explain";
            case REPEAT_RESPONSE_BRIEF -> "repeat.brief";
            case REPEAT_RESPONSE_ANNOYED -> "repeat.annoyed";
            default -> key;
        };
    }
}
