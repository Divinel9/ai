package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.Optional;

public final class SilenceHandler {
    public static final long SILENCE_THRESHOLD_TICKS = 1200L;
    public static final long LONG_SILENCE_THRESHOLD_TICKS = 3600L;
    public static final long BORED_SILENCE_THRESHOLD_TICKS = 600L;
    public static final String TOPIC_WEATHER = "silence.weather";
    public static final String TOPIC_SCENERY = "silence.scenery";
    public static final String TOPIC_STORY = "silence.story";
    public static final String TOPIC_QUESTION = "silence.question";
    private long styleSilenceThresholdOverride = -1L;

    public boolean shouldSpeakUnprompted(long silenceTicks, EmotionState emotion, double trustLevel) {
        long threshold = this.styleSilenceThresholdOverride > 0L
            ? this.styleSilenceThresholdOverride
            : emotion == EmotionState.BORED ? BORED_SILENCE_THRESHOLD_TICKS : SILENCE_THRESHOLD_TICKS;
        return silenceTicks >= threshold && trustLevel >= 0.3D;
    }

    public void applyDialogueBehavior(SocialStyleDialogueIntegrator.DialogueBehavior behavior) {
        this.styleSilenceThresholdOverride = behavior == null ? -1L : Math.round(behavior.silenceThreshold());
    }

    public String selectSilenceBreakTopic(EmotionState emotion, String currentBiome, boolean isNight) {
        if (emotion == EmotionState.BORED) {
            return TOPIC_QUESTION;
        }
        if (isNight) {
            return TOPIC_STORY;
        }
        if (currentBiome != null && !currentBiome.isBlank()) {
            return TOPIC_SCENERY;
        }
        return TOPIC_WEATHER;
    }

    public Optional<String> interpretSilence(long silenceDuration, EmotionState emotion, SocialStyle style) {
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        if (resolvedStyle == SocialStyle.QUIET || silenceDuration < SILENCE_THRESHOLD_TICKS) {
            return Optional.empty();
        }
        String key = resolveSilenceKey(resolvedEmotion, resolvedStyle);
        String response = ResponseTemplateLoader.getWithStyle(
            key,
            ResponseTemplateLoader.get(key, ""),
            resolvedStyle
        );
        return response.isBlank() ? Optional.empty() : Optional.of(response);
    }

    public Optional<String> suggestAfterSilence(EmotionState emotion) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        String key = switch (resolved) {
            case BORED -> "silence.bored_suggest";
            case HAPPY, EXCITED -> "silence.happy_chat";
            case AFRAID, ALERT -> "silence.suggest.safe";
            default -> "silence.suggest.general";
        };
        String fallbackKey = switch (resolved) {
            case BORED -> "silence.suggest.bored";
            case HAPPY, EXCITED -> "silence.suggest.happy";
            default -> key;
        };
        String response = ResponseTemplateLoader.get(key, ResponseTemplateLoader.get(fallbackKey, ""));
        return response.isBlank() ? Optional.empty() : Optional.of(response);
    }

    private String resolveSilenceKey(EmotionState emotion, SocialStyle style) {
        if (style == SocialStyle.PLAYFUL || style == SocialStyle.FREEBIRD) {
            return "silence.playful";
        }
        if (style == SocialStyle.FAITHFUL) {
            return "silence.faithful";
        }
        return switch (emotion) {
            case BORED -> TOPIC_QUESTION;
            case HAPPY, EXCITED -> "silence.happy_chat";
            case AFRAID, ALERT -> TOPIC_WEATHER;
            default -> TOPIC_SCENERY;
        };
    }
}
