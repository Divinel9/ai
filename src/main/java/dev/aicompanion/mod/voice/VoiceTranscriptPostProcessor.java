package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.dialogue.RegistryLexicon;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class VoiceTranscriptPostProcessor {
    private VoiceTranscriptPostProcessor() {
    }

    public static String deduplicateConsecutive(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String[] tokens = text.trim().split("\\s+");
        List<String> deduplicated = new ArrayList<>();
        String previousNormalized = "";
        for (String token : tokens) {
            String normalized = token.toLowerCase(Locale.ROOT);
            if (!normalized.equals(previousNormalized)) {
                deduplicated.add(token);
                previousNormalized = normalized;
            }
        }
        return String.join(" ", deduplicated).trim();
    }

    public static String removeFillers(String text, List<String> fillerPhrases) {
        if (text == null || text.isBlank()) {
            return "";
        }
        if (fillerPhrases == null || fillerPhrases.isEmpty()) {
            return text.trim();
        }
        String[] tokens = text.trim().split("\\s+");
        List<String> kept = new ArrayList<>();
        for (String token : tokens) {
            String normalized = token.toLowerCase(Locale.ROOT);
            boolean filler = fillerPhrases.stream()
                .filter(phrase -> phrase != null && !phrase.isBlank())
                .map(phrase -> phrase.toLowerCase(Locale.ROOT))
                .anyMatch(normalized::equals);
            if (!filler) {
                kept.add(token);
            }
        }
        return String.join(" ", kept).trim();
    }

    public static SpeechInput process(SpeechInput input) {
        if (input == null) {
            return new SpeechInput("", "ko", 0.0D);
        }
        String withoutFillers = removeExtendedFillers(removeFillers(input.transcript(), RegistryLexicon.getFillerPhrases()));
        String deduplicated = deduplicatePhrase(deduplicateConsecutive(withoutFillers), 1);
        return new SpeechInput(deduplicated, input.locale(), input.confidence());
    }

    public static String deduplicatePhrase(String text, int phraseLength) {
        if (text == null || text.isBlank() || phraseLength <= 0) {
            return "";
        }
        String[] tokens = text.trim().split("\\s+");
        if (tokens.length < phraseLength * 2) {
            return text.trim();
        }
        StringBuilder result = new StringBuilder();
        int index = 0;
        while (index < tokens.length) {
            int nextIndex = index + phraseLength;
            if (nextIndex <= tokens.length) {
                String first = String.join(" ", java.util.Arrays.copyOfRange(tokens, index, nextIndex));
                int scanIndex = nextIndex;
                boolean duplicated = false;
                while (scanIndex + phraseLength <= tokens.length) {
                    String next = String.join(" ", java.util.Arrays.copyOfRange(tokens, scanIndex, scanIndex + phraseLength));
                    if (!first.equals(next)) {
                        break;
                    }
                    duplicated = true;
                    scanIndex += phraseLength;
                }
                if (duplicated) {
                    result.append(first).append(' ');
                    index = scanIndex;
                    continue;
                }
            }
            result.append(tokens[index]).append(' ');
            index++;
        }
        return result.toString().trim();
    }

    public static String removeRepeatedWords(String text, int maxConsecutive) {
        if (text == null || text.isBlank() || maxConsecutive < 1) {
            return text == null ? "" : text.trim();
        }
        String[] tokens = text.trim().split("\\s+");
        List<String> result = new ArrayList<>();
        String prev = "";
        int streak = 0;
        for (String token : tokens) {
            String normalized = token.toLowerCase(Locale.ROOT);
            if (normalized.equals(prev)) {
                streak++;
                if (streak < maxConsecutive) {
                    result.add(token);
                }
            } else {
                result.add(token);
                prev = normalized;
                streak = 1;
            }
        }
        return String.join(" ", result).trim();
    }

    public static String removeExtendedFillers(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String[] tokens = text.trim().split("\\s+");
        List<String> kept = new ArrayList<>();
        for (String token : tokens) {
            if (!isExtendedFillerToken(token)) {
                kept.add(token);
            }
        }
        return String.join(" ", kept).trim();
    }

    private static boolean isExtendedFillerToken(String token) {
        String normalized = token == null ? "" : token.trim().toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) {
            return true;
        }
        for (String laughMarker : RegistryLexicon.getVoiceLaughMarkers()) {
            if (isRepeatedMarker(normalized, laughMarker)) {
                return true;
            }
        }
        for (String filler : RegistryLexicon.getExtendedFillerPhrases()) {
            if (normalized.equals(filler)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isRepeatedMarker(String text, String marker) {
        if (text == null || text.isBlank() || marker == null || marker.isBlank()) {
            return false;
        }
        return text.chars().allMatch(character -> String.valueOf((char) character).equals(marker));
    }
}
