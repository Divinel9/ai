package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.memory.PlayerFeedbackSignal;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

public final class NluFeedbackTracker {
    static final String STATUS_PARSE_FAILED = "nlu:parse:failed";
    static final int FEEDBACK_WINDOW = 100;
    static final int MAX_FEEDBACK_RECORDS = 200;
    private static final String REPORT_PREFIX = "nlu.accuracy";

    private final Deque<Boolean> feedback = new ArrayDeque<>();
    private final Deque<FeedbackRecord> records = new ArrayDeque<>();
    private final Map<SocialStyle, Integer> positiveStyleFeedback = new LinkedHashMap<>();
    private final Map<SocialStyle, Integer> negativeStyleFeedback = new LinkedHashMap<>();

    public void recordParseFeedback(String input, boolean correct) {
        if (this.feedback.size() >= FEEDBACK_WINDOW) {
            this.feedback.removeFirst();
        }
        this.feedback.addLast(correct);
    }

    public double getParseAccuracy() {
        if (this.feedback.isEmpty()) {
            return 1.0D;
        }
        long correct = this.feedback.stream().filter(Boolean::booleanValue).count();
        return correct / (double) this.feedback.size();
    }

    public String getFailureStatusCode() {
        return STATUS_PARSE_FAILED;
    }

    public void recordFeedback(String originalMessage, String interpretedIntent, boolean correct) {
        recordParseFeedback(originalMessage, correct);
        if (this.records.size() >= MAX_FEEDBACK_RECORDS) {
            this.records.removeFirst();
        }
        this.records.addLast(new FeedbackRecord(originalMessage == null ? "" : originalMessage, interpretedIntent == null ? "" : interpretedIntent, correct));
    }

    public String generateAccuracyReport() {
        long correctCount = this.records.stream().filter(FeedbackRecord::correct).count();
        Map<String, IntentStats> byIntent = new LinkedHashMap<>();
        for (FeedbackRecord record : this.records) {
            IntentStats current = byIntent.getOrDefault(record.interpretedIntent(), new IntentStats(0, 0));
            int nextTotal = current.total() + 1;
            int nextCorrect = current.correct() + (record.correct() ? 1 : 0);
            byIntent.put(record.interpretedIntent(), new IntentStats(nextTotal, nextCorrect));
        }
        String intents = byIntent.entrySet().stream()
            .map(entry -> entry.getKey().replace(':', '_') + "@" + formatAccuracy(entry.getValue()))
            .collect(Collectors.joining(","));
        return REPORT_PREFIX + ":total=" + this.records.size() + ":correct=" + correctCount + ":intents=" + intents;
    }

    public void recordStyleFeedback(SocialStyle style, boolean positive) {
        SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
        Map<SocialStyle, Integer> target = positive ? this.positiveStyleFeedback : this.negativeStyleFeedback;
        target.put(resolved, target.getOrDefault(resolved, 0) + 1);
    }

    public int styleFeedbackBalance(SocialStyle style) {
        SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
        return this.positiveStyleFeedback.getOrDefault(resolved, 0) - this.negativeStyleFeedback.getOrDefault(resolved, 0);
    }

    public void applyStyleFeedback(PlayerStyleMirror mirror, SocialStyle style) {
        if (mirror == null) {
            return;
        }
        int balance = styleFeedbackBalance(style);
        if (balance == 0) {
            return;
        }
        mirror.onPlayerFeedback(balance > 0 ? PlayerFeedbackSignal.AFFIRMED : PlayerFeedbackSignal.REINSTRUCTED);
    }

    public String generateStyleFeedbackReport() {
        return SocialStyle.values().length == 0
            ? REPORT_PREFIX + ":style=none"
            : REPORT_PREFIX + ":style="
                + java.util.Arrays.stream(SocialStyle.values())
                    .map(style -> style.name().toLowerCase(java.util.Locale.ROOT)
                        + "@+"
                        + this.positiveStyleFeedback.getOrDefault(style, 0)
                        + "/-"
                        + this.negativeStyleFeedback.getOrDefault(style, 0))
                    .collect(Collectors.joining(","));
    }

    private String formatAccuracy(IntentStats stats) {
        if (stats.total() == 0) {
            return "0.00";
        }
        return String.format(java.util.Locale.ROOT, "%.2f", stats.correct() / (double) stats.total());
    }

    private record FeedbackRecord(String originalMessage, String interpretedIntent, boolean correct) {
    }

    private record IntentStats(int total, int correct) {
    }
}
