package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

/**
 * 플레이어 입력 패턴에서 기분을 감지합니다.
 * 짧은 응답 = 지루/짜증, 명령 많음 = 바쁨/집중, 질문 = 호기심 등.
 * 시간 경과에 따라 분위기를 추적합니다.
 */
public final class PlayerMoodDetector {
    public static final String STATUS_MOOD = "dialogue:mood";
    public static final int MOOD_HISTORY_SIZE = 10;
    public static final int SHORT_MESSAGE_THRESHOLD = 5;
    public static final long SILENCE_IDLE_THRESHOLD_TICKS = 2400L;

    private final Deque<MoodSample> moodHistory = new ArrayDeque<>();
    private PlayerMood currentMood = PlayerMood.NEUTRAL;
    private long lastInputTick = 0L;
    private int commandCount = 0;
    private long commandWindowStart = 0L;
    private static final long COMMAND_WINDOW_TICKS = 1200L;

    public PlayerMood detectMood(String playerInput, long currentTick) {
        try {
            String normalized = playerInput == null ? "" : playerInput.trim();

            if (normalized.isEmpty()) {
                long silenceDuration = currentTick - this.lastInputTick;
                if (silenceDuration >= SILENCE_IDLE_THRESHOLD_TICKS) {
                    return updateMood(PlayerMood.ABSENT, currentTick);
                }
                return this.currentMood;
            }

            this.lastInputTick = currentTick;

            if (currentTick - this.commandWindowStart > COMMAND_WINDOW_TICKS) {
                this.commandCount = 0;
                this.commandWindowStart = currentTick;
            }
            this.commandCount++;

            if (normalized.length() <= SHORT_MESSAGE_THRESHOLD) {
                return updateMood(PlayerMood.BORED, currentTick);
            }

            if (this.commandCount >= 5) {
                return updateMood(PlayerMood.FOCUSED, currentTick);
            }

            if (isQuestion(normalized)) {
                return updateMood(PlayerMood.CURIOUS, currentTick);
            }

            if (isExclamation(normalized)) {
                return updateMood(PlayerMood.EXCITED, currentTick);
            }

            return updateMood(PlayerMood.NEUTRAL, currentTick);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("PlayerMoodDetector: detectMood failed", e);
            return PlayerMood.NEUTRAL;
        }
    }

    public PlayerMood checkIdleMood(long currentTick) {
        try {
            long silenceDuration = currentTick - this.lastInputTick;
            if (this.lastInputTick > 0 && silenceDuration >= SILENCE_IDLE_THRESHOLD_TICKS) {
                return updateMood(PlayerMood.ABSENT, currentTick);
            }
            return this.currentMood;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("PlayerMoodDetector: checkIdleMood failed", e);
            return PlayerMood.NEUTRAL;
        }
    }

    public PlayerMood getCurrentMood() {
        return this.currentMood;
    }

    public String getMoodStatusCode() {
        return STATUS_MOOD + ":" + this.currentMood.name().toLowerCase(Locale.ROOT);
    }

    public MoodProfile detectMoodProfile(String playerInput, long currentTick) {
        PlayerMood mood = detectMood(playerInput, currentTick);
        return new MoodProfile(mood, getMoodStatusCode(), getMoodTrend());
    }

    public double getMoodTrend() {
        try {
            if (this.moodHistory.isEmpty()) {
                return 0.0D;
            }
            double sum = 0.0D;
            int count = 0;
            for (MoodSample sample : this.moodHistory) {
                sum += sample.mood().valence();
                count++;
            }
            return count > 0 ? sum / count : 0.0D;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("PlayerMoodDetector: getMoodTrend failed", e);
            return 0.0D;
        }
    }

    private PlayerMood updateMood(PlayerMood newMood, long currentTick) {
        this.currentMood = newMood;
        this.moodHistory.addLast(new MoodSample(newMood, currentTick));
        while (this.moodHistory.size() > MOOD_HISTORY_SIZE) {
            this.moodHistory.removeFirst();
        }
        return this.currentMood;
    }

    private boolean isQuestion(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("?") || lower.contains("뭐") || lower.contains("어디")
            || lower.contains("왜") || lower.contains("어떻게") || lower.contains("몇")
            || lower.contains("what") || lower.contains("where") || lower.contains("how");
    }

    private boolean isExclamation(String text) {
        return text.contains("!") || text.contains("!!") || text.contains("와")
            || text.contains("대박") || text.contains("우와") || text.toUpperCase(Locale.ROOT).equals(text) && text.length() > 3;
    }

    public enum PlayerMood {
        NEUTRAL(0.0D),
        BORED(-0.3D),
        FOCUSED(0.2D),
        CURIOUS(0.4D),
        EXCITED(0.8D),
        ABSENT(-0.5D);

        private final double valence;

        PlayerMood(double valence) {
            this.valence = valence;
        }

        public double valence() {
            return this.valence;
        }
    }

    private record MoodSample(PlayerMood mood, long tick) {
    }

    public record MoodProfile(PlayerMood mood, String statusCode, double trend) {
    }
}
