package dev.aicompanion.mod.dialogue;

public final class RecipeHintGenerator {
    public HintLine hint(String targetItem, boolean missingCore, boolean hasWorkbench) {
        String focus = missingCore ? "core_missing" : hasWorkbench ? "assemble" : "crafting_table";
        String message = "dialogue:recipe_hint:item=" + sanitize(targetItem) + ":focus=" + focus;
        return new HintLine(message, focus);
    }

    private String sanitize(String value) {
        return value == null || value.isBlank() ? "item" : value.trim().toLowerCase();
    }

    public record HintLine(String message, String focus) {
    }
}
