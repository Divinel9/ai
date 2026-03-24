package dev.aicompanion.mod.dialogue;

public final class ApologyGenerator {
    public ApologyLine generate(String reasonKey, boolean severe) {
        String reason = reasonKey == null || reasonKey.isBlank() ? "general" : reasonKey;
        String lineCode = severe
            ? "dialogue:apology:serious:" + reason
            : "dialogue:apology:light:" + reason;
        return new ApologyLine(lineCode, "dialogue:apology:reason=" + reason + ":severe=" + severe);
    }

    public record ApologyLine(String lineCode, String statusCode) {
    }
}
