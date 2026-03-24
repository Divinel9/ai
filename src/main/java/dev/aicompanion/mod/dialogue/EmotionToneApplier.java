package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.util.Locale;

/**
 * 감정을 텍스트에 적용하는 변환기.
 * HAPPY: 감탄사, 긍정 단어 추가.
 * SAD: 짧은 문장, 차분한 톤.
 * AFRAID: 말더듬, 긴급함.
 * EXCITED: 대문자, 다중 감탄부호.
 */
public final class EmotionToneApplier {
    public static final String STATUS_TONE_APPLIED = "dialogue:tone_applied";

    public String apply(String text, EmotionState emotion) {
        try {
            String normalized = text == null ? "" : text.trim();
            if (normalized.isBlank()) {
                return normalized;
            }
            EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
            return switch (resolved) {
                case HAPPY -> applyHappy(normalized);
                case EXCITED -> applyExcited(normalized);
                case SAD -> applySad(normalized);
                case AFRAID -> applyAfraid(normalized);
                case ALERT -> applyAlert(normalized);
                case TIRED -> applyTired(normalized);
                case BORED -> applyBored(normalized);
                case CALM -> normalized;
            };
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("EmotionToneApplier: apply failed", e);
            return text == null ? "" : text;
        }
    }

    public String getStatusCode(EmotionState emotion) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        return STATUS_TONE_APPLIED + ":" + resolved.name().toLowerCase(Locale.ROOT);
    }

    private String applyHappy(String text) {
        String result = text;
        if (!result.endsWith("!") && !result.endsWith("~")) {
            result = result + "!";
        }
        if (!result.startsWith("ㅎ") && !result.contains("좋")) {
            result = "좋아, " + result;
        }
        return result;
    }

    private String applyExcited(String text) {
        String result = text.replace(".", "!").replace("?", "?!");
        if (!result.endsWith("!!")) {
            result = result + "!!";
        }
        return result;
    }

    private String applySad(String text) {
        String result = text;
        if (result.endsWith("!")) {
            result = result.substring(0, result.length() - 1) + ".";
        }
        if (result.length() > 30) {
            int cut = result.indexOf('.', 15);
            if (cut > 0 && cut < result.length() - 1) {
                result = result.substring(0, cut + 1);
            }
        }
        return result + "..";
    }

    private String applyAfraid(String text) {
        String result = text;
        if (result.length() > 2) {
            result = result.charAt(0) + "..." + result.substring(1);
        }
        if (!result.contains("!")) {
            result = result + "!";
        }
        return result;
    }

    private String applyAlert(String text) {
        String result = text.replace(".", "!").replace(",", "!");
        if (!result.endsWith("!")) {
            result = result + "!";
        }
        return result;
    }

    private String applyTired(String text) {
        String result = text;
        if (result.endsWith("!")) {
            result = result.substring(0, result.length() - 1) + "...";
        } else if (!result.endsWith("...")) {
            result = result + "...";
        }
        return result;
    }

    private String applyBored(String text) {
        String result = text;
        if (result.endsWith("!")) {
            result = result.substring(0, result.length() - 1) + ".";
        }
        return result;
    }
}
