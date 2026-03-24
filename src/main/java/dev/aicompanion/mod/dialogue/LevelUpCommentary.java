package dev.aicompanion.mod.dialogue;

public final class LevelUpCommentary {
    public LevelLine comment(int newLevel, String skillPath, boolean recentCombat) {
        String focus = recentCombat ? "power_spike" : newLevel >= 30 ? "milestone" : "growth";
        String message = "dialogue:level_up:level=" + newLevel + ":path=" + sanitize(skillPath) + ":focus=" + focus;
        return new LevelLine(message, focus, newLevel);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "general" : value.trim().toLowerCase();
    }

    public record LevelLine(String message, String focus, int level) {
    }
}
