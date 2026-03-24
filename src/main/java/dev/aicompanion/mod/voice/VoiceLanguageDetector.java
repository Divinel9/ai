package dev.aicompanion.mod.voice;

public final class VoiceLanguageDetector {
    public LanguageMatch detect(String transcript) {
        String text = transcript == null ? "" : transcript.trim();
        if (text.isBlank()) {
            return new LanguageMatch("und", 0.0D, false);
        }
        int korean = countRange(text, 0xAC00, 0xD7A3);
        int english = countAsciiLetters(text);
        String locale = korean > english ? "ko" : english > 0 ? "en" : "und";
        int dominant = Math.max(korean, english);
        double confidence = text.isEmpty() ? 0.0D : Math.min(1.0D, dominant / (double) text.length());
        boolean requiresTranslation = korean > 0 && english > 0;
        return new LanguageMatch(locale, confidence, requiresTranslation);
    }

    private int countRange(String text, int start, int end) {
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            int codePoint = text.charAt(i);
            if (codePoint >= start && codePoint <= end) {
                count++;
            }
        }
        return count;
    }

    private int countAsciiLetters(String text) {
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) {
                count++;
            }
        }
        return count;
    }

    public record LanguageMatch(String locale, double confidence, boolean requiresTranslation) {
    }
}
