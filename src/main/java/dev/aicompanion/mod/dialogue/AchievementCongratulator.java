package dev.aicompanion.mod.dialogue;

public final class AchievementCongratulator {
    public CongratsLine congratulate(String advancementId, boolean difficult, boolean firstTime) {
        String focus = difficult ? "big_win" : firstTime ? "new_step" : "progress";
        String message = "dialogue:achievement:advancement=" + sanitize(advancementId) + ":focus=" + focus;
        return new CongratsLine(message, focus, difficult || firstTime);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "advancement" : value.trim().toLowerCase();
    }

    public record CongratsLine(String message, String focus, boolean notable) {
    }
}
