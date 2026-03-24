package dev.aicompanion.mod.dialogue;

import java.util.Locale;

public final class SarcasmDetector {
    public SarcasmResult detect(String text) {
        String normalized = text == null ? "" : text.toLowerCase(Locale.ROOT).trim();
        boolean sarcastic = normalized.contains("yeah right")
            || normalized.contains("sure")
            || normalized.contains("totally")
            || normalized.contains("great job")
            || normalized.contains("와 대단하다")
            || normalized.contains("참 잘도");
        String statusCode = sarcastic ? "dialogue:sarcasm:detected" : "dialogue:sarcasm:none";
        return new SarcasmResult(sarcastic, statusCode);
    }

    public record SarcasmResult(boolean sarcastic, String statusCode) {
    }
}
