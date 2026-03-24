package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.Locale;
import java.util.Map;

/**
 * 다국어 지원.
 * 입력 언어 감지 (한국어/영어), 같은 언어로 응답,
 * 상태 코드 번역, 언어별 템플릿 키 매핑.
 */
public final class MultilingualSupport {
    public static final String STATUS_LANG = "dialogue:lang";
    public static final String LANG_KOREAN = "ko";
    public static final String LANG_ENGLISH = "en";

    private static final Map<String, String> STATUS_TRANSLATIONS_KO = Map.ofEntries(
        Map.entry("idle", "대기 중"),
        Map.entry("following", "따라가는 중"),
        Map.entry("mining", "채굴 중"),
        Map.entry("combat", "전투 중"),
        Map.entry("building", "건축 중"),
        Map.entry("exploring", "탐험 중"),
        Map.entry("farming", "농사 중"),
        Map.entry("guarding", "경비 중"),
        Map.entry("patrolling", "순찰 중"),
        Map.entry("gathering", "수집 중"),
        Map.entry("crafting", "제작 중"),
        Map.entry("trading", "거래 중"),
        Map.entry("resting", "휴식 중")
    );

    private static final Map<String, String> STATUS_TRANSLATIONS_EN = Map.ofEntries(
        Map.entry("대기", "idle"),
        Map.entry("따라가", "following"),
        Map.entry("채굴", "mining"),
        Map.entry("전투", "combat"),
        Map.entry("건축", "building"),
        Map.entry("탐험", "exploring"),
        Map.entry("농사", "farming"),
        Map.entry("경비", "guarding"),
        Map.entry("순찰", "patrolling"),
        Map.entry("수집", "gathering"),
        Map.entry("제작", "crafting"),
        Map.entry("거래", "trading"),
        Map.entry("휴식", "resting")
    );

    public String detectLanguage(String input) {
        try {
            String text = input == null ? "" : input.trim();
            if (text.isBlank()) {
                return LANG_KOREAN;
            }
            int koreanCount = 0;
            int latinCount = 0;
            for (char c : text.toCharArray()) {
                if (c >= '\uAC00' && c <= '\uD7AF') {
                    koreanCount++;
                } else if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')) {
                    latinCount++;
                }
            }
            return koreanCount >= latinCount ? LANG_KOREAN : LANG_ENGLISH;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MultilingualSupport: detectLanguage failed", e);
            return LANG_KOREAN;
        }
    }

    public String translateStatusCode(String statusCode, String targetLanguage) {
        try {
            String normalized = statusCode == null ? "" : statusCode.trim().toLowerCase(Locale.ROOT);
            if (normalized.isBlank()) {
                return normalized;
            }
            String lang = targetLanguage == null ? LANG_KOREAN : targetLanguage;
            if (LANG_KOREAN.equals(lang)) {
                return STATUS_TRANSLATIONS_KO.getOrDefault(normalized, normalized);
            }
            return STATUS_TRANSLATIONS_EN.getOrDefault(normalized, normalized);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MultilingualSupport: translateStatusCode failed", e);
            return statusCode == null ? "" : statusCode;
        }
    }

    public String getTemplateKey(String baseKey, String language) {
        try {
            String key = baseKey == null ? "" : baseKey.trim();
            String lang = language == null ? LANG_KOREAN : language;
            if (LANG_ENGLISH.equals(lang)) {
                String englishKey = key + ".en";
                if (ResponseTemplateLoader.hasKey(englishKey)) {
                    return englishKey;
                }
            }
            return key;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MultilingualSupport: getTemplateKey failed", e);
            return baseKey == null ? "" : baseKey;
        }
    }

    public String respondInSameLanguage(String playerInput, String koreanResponse, String englishResponse) {
        try {
            String detectedLang = detectLanguage(playerInput);
            if (LANG_ENGLISH.equals(detectedLang)) {
                return englishResponse == null || englishResponse.isBlank()
                    ? (koreanResponse == null ? "" : koreanResponse)
                    : englishResponse;
            }
            return koreanResponse == null ? "" : koreanResponse;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MultilingualSupport: respondInSameLanguage failed", e);
            return koreanResponse == null ? "" : koreanResponse;
        }
    }

    public String getStatusCode(String language) {
        return STATUS_LANG + ":" + (language == null ? LANG_KOREAN : language);
    }
}
