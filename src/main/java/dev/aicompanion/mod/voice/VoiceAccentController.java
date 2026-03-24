package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class VoiceAccentController {
    public AccentPlan apply(String text, SocialStyle style, boolean narrationMode) {
        String resolved = text == null ? "" : text.trim();
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        String accent = narrationMode
            ? "narrative"
            : switch (resolvedStyle) {
                case PLAYFUL -> "bright";
                case FAITHFUL -> "steady";
                case QUIET -> "soft";
                case FREEBIRD -> "loose";
                case ADAPTIVE -> "neutral";
            };
        return new AccentPlan(resolved, accent, narrationMode ? 0.15D : 0.0D);
    }

    public record AccentPlan(String text, String accent, double inflectionBoost) {
    }
}
