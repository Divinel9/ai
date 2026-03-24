package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.relationship.EmotionalSupportSystem;

public final class DeathReactionDialogue {
    private final EmotionalSupportSystem emotionalSupportSystem = new EmotionalSupportSystem();

    public DeathLine react(Subject subject, boolean permanentLoss, int recentDeaths, SocialStyle style) {
        Subject resolvedSubject = subject == null ? Subject.PLAYER : subject;
        String base = resolvedSubject == Subject.PLAYER
            ? this.emotionalSupportSystem.onPlayerDeath()
            : "dialogue:companion:death";
        int intensity = permanentLoss ? 5 : Math.min(5, Math.max(2, recentDeaths + 1));
        String followUp = resolvedSubject == Subject.PLAYER ? "recover_items" : "memorialize";
        return new DeathLine(base + styleSuffix(style), intensity, followUp);
    }

    private String styleSuffix(SocialStyle style) {
        return switch (style == null ? SocialStyle.ADAPTIVE : style) {
            case PLAYFUL -> "|tone=soft";
            case FAITHFUL -> "|tone=steady";
            case QUIET -> "|tone=brief";
            case FREEBIRD -> "|tone=warm";
            case ADAPTIVE -> "|tone=adaptive";
        };
    }

    public enum Subject {
        PLAYER,
        COMPANION
    }

    public record DeathLine(String message, int intensity, String followUp) {
    }
}
