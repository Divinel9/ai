package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class MoodBasedResponse {
    public MoodResponse adapt(String baseMessage, PlayerMoodDetector.PlayerMood mood, SocialStyle style) {
        String message = baseMessage == null ? "" : baseMessage.trim();
        PlayerMoodDetector.PlayerMood resolvedMood = mood == null ? PlayerMoodDetector.PlayerMood.NEUTRAL : mood;
        String tone = resolveTone(resolvedMood);
        String response = applyStyle(message, tone, style);
        boolean soften = resolvedMood == PlayerMoodDetector.PlayerMood.BORED || resolvedMood == PlayerMoodDetector.PlayerMood.ABSENT;
        return new MoodResponse(response, tone, soften);
    }

    private String resolveTone(PlayerMoodDetector.PlayerMood mood) {
        return switch (mood) {
            case CURIOUS -> "informative";
            case EXCITED -> "energetic";
            case FOCUSED -> "direct";
            case BORED -> "gentle";
            case ABSENT -> "brief";
            case NEUTRAL -> "balanced";
        };
    }

    private String applyStyle(String message, String tone, SocialStyle style) {
        String suffix = switch (style == null ? SocialStyle.ADAPTIVE : style) {
            case PLAYFUL -> "|style=playful";
            case FAITHFUL -> "|style=faithful";
            case QUIET -> "|style=quiet";
            case FREEBIRD -> "|style=freebird";
            case ADAPTIVE -> "|style=adaptive";
        };
        return message + "|tone=" + tone + suffix;
    }

    public record MoodResponse(String message, String tone, boolean shouldSoften) {
    }
}
