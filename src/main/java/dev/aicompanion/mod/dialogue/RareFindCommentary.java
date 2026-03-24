package dev.aicompanion.mod.dialogue;

public final class RareFindCommentary {
    public RareLine comment(String itemId, boolean underground, boolean dangerousArea) {
        String focus = dangerousArea ? "secure" : underground ? "preserve" : "celebrate";
        String message = "dialogue:rare_find:item=" + sanitize(itemId) + ":focus=" + focus;
        return new RareLine(message, focus, true);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "rare" : value.trim().toLowerCase();
    }

    public record RareLine(String message, String focus, boolean notable) {
    }
}
