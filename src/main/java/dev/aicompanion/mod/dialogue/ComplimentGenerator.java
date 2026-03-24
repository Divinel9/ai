package dev.aicompanion.mod.dialogue;

public final class ComplimentGenerator {
    public ComplimentLine generate(String contextKey) {
        String context = contextKey == null ? "" : contextKey;
        String lineCode = switch (context) {
            case "combat" -> "dialogue:compliment:combat";
            case "mining" -> "dialogue:compliment:mining";
            case "building" -> "dialogue:compliment:building";
            default -> "dialogue:compliment:general";
        };
        return new ComplimentLine(lineCode, "dialogue:compliment:context=" + (context.isBlank() ? "general" : context));
    }

    public record ComplimentLine(String lineCode, String statusCode) {
    }
}
