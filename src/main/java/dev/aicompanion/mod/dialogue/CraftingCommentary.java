package dev.aicompanion.mod.dialogue;

public final class CraftingCommentary {
    public CraftingLine comment(String recipeId, boolean success, boolean missingIngredient, int tier) {
        String focus = success ? "complete" : missingIngredient ? "missing" : "plan";
        String message = "dialogue:craft:recipe=" + sanitize(recipeId) + ":focus=" + focus + ":tier=" + tier;
        return new CraftingLine(message, focus, success);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.trim().toLowerCase();
    }

    public record CraftingLine(String message, String focus, boolean success) {
    }
}
