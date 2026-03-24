package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

/**
 * 대화 감성 추적기.
 * 롤링 감성 점수(-1.0 ~ 1.0)를 유지하고,
 * 대화가 부정적으로 흐르는 것을 감지하며,
 * 감성이 떨어지면 톤을 자동 조절합니다.
 */
public final class DialogueSentimentTracker {
    public static final String STATUS_SENTIMENT = "dialogue:sentiment";
    public static final int MAX_SENTIMENT_SAMPLES = 20;
    public static final double SENTIMENT_MIN = -1.0D;
    public static final double SENTIMENT_MAX = 1.0D;
    public static final double NEGATIVE_THRESHOLD = -0.3D;
    public static final double POSITIVE_THRESHOLD = 0.3D;
    public static final double DECAY_RATE = 0.05D;

    private final Deque<SentimentSample> sentimentHistory = new ArrayDeque<>();
    private double currentSentiment = 0.0D;

    public void recordSentiment(String playerMessage, long gameTick) {
        try {
            double score = analyzeSentiment(playerMessage);
            this.sentimentHistory.addLast(new SentimentSample(score, gameTick));
            while (this.sentimentHistory.size() > MAX_SENTIMENT_SAMPLES) {
                this.sentimentHistory.removeFirst();
            }
            this.currentSentiment = computeRollingSentiment();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueSentimentTracker: recordSentiment failed", e);
        }
    }

    public double getCurrentSentiment() {
        return this.currentSentiment;
    }

    public boolean isConversationNegative() {
        return this.currentSentiment <= NEGATIVE_THRESHOLD;
    }

    public boolean isConversationPositive() {
        return this.currentSentiment >= POSITIVE_THRESHOLD;
    }

    public SentimentTrend getTrend() {
        try {
            if (this.sentimentHistory.size() < 3) {
                return SentimentTrend.STABLE;
            }
            double recent = 0.0D;
            double older = 0.0D;
            int count = 0;
            int half = this.sentimentHistory.size() / 2;
            for (SentimentSample sample : this.sentimentHistory) {
                if (count < half) {
                    older += sample.score();
                } else {
                    recent += sample.score();
                }
                count++;
            }
            int olderCount = half;
            int recentCount = this.sentimentHistory.size() - half;
            double olderAvg = olderCount > 0 ? older / olderCount : 0.0D;
            double recentAvg = recentCount > 0 ? recent / recentCount : 0.0D;
            double diff = recentAvg - olderAvg;

            if (diff > 0.15D) return SentimentTrend.IMPROVING;
            if (diff < -0.15D) return SentimentTrend.DECLINING;
            return SentimentTrend.STABLE;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueSentimentTracker: getTrend failed", e);
            return SentimentTrend.STABLE;
        }
    }

    public String suggestToneAdjustment() {
        try {
            if (isConversationNegative()) {
                return "tone:gentle";
            }
            if (isConversationPositive()) {
                return "tone:energetic";
            }
            return "tone:neutral";
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueSentimentTracker: suggestToneAdjustment failed", e);
            return "tone:neutral";
        }
    }

    public String getStatusCode() {
        return String.format("%s:score=%.2f:trend=%s",
            STATUS_SENTIMENT, this.currentSentiment, getTrend().name().toLowerCase(Locale.ROOT));
    }

    public int sampleCount() {
        return this.sentimentHistory.size();
    }

    public void decay() {
        try {
            if (Math.abs(this.currentSentiment) > DECAY_RATE) {
                this.currentSentiment -= Math.signum(this.currentSentiment) * DECAY_RATE;
            } else {
                this.currentSentiment = 0.0D;
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueSentimentTracker: decay failed", e);
        }
    }

    private double analyzeSentiment(String message) {
        String normalized = message == null ? "" : message.toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) return 0.0D;

        double score = 0.0D;
        if (normalized.contains("고마워") || normalized.contains("잘했어") || normalized.contains("좋아")
            || normalized.contains("최고") || normalized.contains("thank") || normalized.contains("good")
            || normalized.contains("great") || normalized.contains("love")) {
            score += 0.4D;
        }
        if (normalized.contains("!") || normalized.contains("와") || normalized.contains("대박")) {
            score += 0.2D;
        }
        if (normalized.contains("싫어") || normalized.contains("나빠") || normalized.contains("못")
            || normalized.contains("별로") || normalized.contains("hate") || normalized.contains("bad")
            || normalized.contains("terrible") || normalized.contains("awful")) {
            score -= 0.4D;
        }
        if (normalized.contains("그만") || normalized.contains("하지마") || normalized.contains("stop")) {
            score -= 0.3D;
        }

        return Math.max(SENTIMENT_MIN, Math.min(SENTIMENT_MAX, score));
    }

    private double computeRollingSentiment() {
        if (this.sentimentHistory.isEmpty()) return 0.0D;
        double sum = 0.0D;
        double weight = 0.0D;
        double w = 1.0D;
        for (SentimentSample sample : this.sentimentHistory) {
            sum += sample.score() * w;
            weight += w;
            w += 0.5D;
        }
        double result = weight > 0.0D ? sum / weight : 0.0D;
        return Math.max(SENTIMENT_MIN, Math.min(SENTIMENT_MAX, result));
    }

    public enum SentimentTrend {
        IMPROVING,
        DECLINING,
        STABLE
    }

    private record SentimentSample(double score, long gameTick) {
    }
}
