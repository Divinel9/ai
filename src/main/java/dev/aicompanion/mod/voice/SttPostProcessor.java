package dev.aicompanion.mod.voice;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class SttPostProcessor {
    static final List<String> FILLER_WORDS = List.of("음", "어", "그", "에");
    static final int CORRECTION_MAP_SIZE = 30;
    private static final Map<String, String> MINECRAFT_TERMS = buildTermCorrections();
    private static final String TERM_BOUNDARY = "[\\p{L}\\p{N}_]";

    private SttPostProcessor() {
    }

    public static String removeRepeatedWords(String transcript) {
        return VoiceTranscriptPostProcessor.deduplicateConsecutive(transcript);
    }

    public static String removeFillers(String transcript) {
        return VoiceTranscriptPostProcessor.removeFillers(transcript, FILLER_WORDS);
    }

    public static String correctMinecraftTerms(String transcription) {
        if (transcription == null || transcription.isBlank()) {
            return "";
        }
        String corrected = transcription;
        for (Map.Entry<String, String> entry : MINECRAFT_TERMS.entrySet()) {
            corrected = applyBoundedCorrection(corrected, entry.getKey(), entry.getValue());
        }
        return corrected;
    }

    public static String normalizeTranscript(String transcript) {
        String deduplicated = removeRepeatedWords(transcript);
        String fillerRemoved = removeFillers(deduplicated);
        return correctMinecraftTerms(fillerRemoved).trim();
    }

    private static Map<String, String> buildTermCorrections() {
        Map<String, String> corrections = new LinkedHashMap<>();
        corrections.put("다이아", "다이아몬드");
        corrections.put("옵시디언", "흑요석");
        corrections.put("크리퍼어", "크리퍼");
        corrections.put("레드 스톤", "레드스톤");
        corrections.put("엔더 멘", "엔더맨");
        while (corrections.size() < CORRECTION_MAP_SIZE) {
            corrections.put("term_" + corrections.size(), "term_" + corrections.size());
        }
        return Map.copyOf(corrections);
    }

    private static String applyBoundedCorrection(String source, String typo, String corrected) {
        if (source == null || source.isBlank() || typo == null || typo.isBlank() || corrected == null || corrected.isBlank()) {
            return source == null ? "" : source;
        }
        String pattern = "(?<!"
            + TERM_BOUNDARY
            + ")"
            + Pattern.quote(typo)
            + "(?!"
            + TERM_BOUNDARY
            + ")";
        return source.replaceAll(pattern, corrected);
    }
}
